#!/usr/bin/env bash
set -Eeuo pipefail
umask 027
[[ $EUID -eq 0 ]] || { echo "Run as root"; exit 1; }
. /etc/os-release
[[ $ID == ubuntu && $VERSION_ID == 24.04 ]] || { echo "Ubuntu 24.04 required"; exit 1; }
SRC="$(cd "$(dirname "$0")/.." && pwd)"
APP=/opt/delta-animation
CONF=/etc/delta-animation
UNIT=delta-animation.service
PROXY=delta-animation-proxy.service
DOMAIN=""
if [[ $# -gt 0 ]]; then DOMAIN="$1"; elif [[ -t 0 ]]; then
  read -r -p "HTTPS domain (e.g. studio.example.com), or Enter for local-only: " DOMAIN
fi
if [[ -n "$DOMAIN" && ! "$DOMAIN" =~ ^[A-Za-z0-9]([A-Za-z0-9.-]*[A-Za-z0-9])?\.[A-Za-z]{2,63}$ ]]; then echo "Invalid DNS hostname"; exit 1; fi
if [[ -n "$DOMAIN" && "$DOMAIN" == *..* ]]; then echo "Invalid DNS hostname"; exit 1; fi
if ! systemctl is-active --quiet "$UNIT" && [[ -n "$(ss -H -ltn 'sport = :18765')" ]]; then echo "Port 18765 already in use; no changes made"; exit 1; fi
if [[ -n "$DOMAIN" ]] && ! systemctl is-active --quiet "$PROXY" && [[ -n "$(ss -H -ltn '( sport = :80 or sport = :443 )')" ]]; then
  echo "80/443 already in use; refusing to replace other services. Run without a domain or configure your existing reverse proxy."
  exit 1
fi
export DEBIAN_FRONTEND=noninteractive NEEDRESTART_MODE=l
apt-get update
apt-get install -y --no-install-recommends python3 espeak-ng ffmpeg ca-certificates curl
id delta-animation >/dev/null 2>&1 || useradd --system --user-group --home-dir /var/lib/delta-animation --shell /usr/sbin/nologin delta-animation
install -d -m 0755 "$APP"
install -d -m 0700 "$CONF"
install -m 0644 "$SRC/server/studio.py" "$SRC/server/dashboard.html" "$APP/"
if [[ ! -e "$CONF/studio.env" ]]; then
  (umask 077; printf 'DELTA_TOKEN=%s\nDELTA_AI=0\nDELTA_MODEL=qwen2.5:1.5b\nDELTA_PORT=18765\n' "$(python3 -c 'import secrets; print(secrets.token_urlsafe(36))')" > "$CONF/studio.env")
fi
chmod 0600 "$CONF/studio.env"
python3 "$APP/studio.py" --self-test
cat > /etc/systemd/system/"$UNIT" <<'EOF'
[Unit]
Description=Delta Animation Studio API
After=network.target
[Service]
Type=simple
User=delta-animation
Group=delta-animation
EnvironmentFile=/etc/delta-animation/studio.env
ExecStart=/usr/bin/python3 /opt/delta-animation/studio.py
Restart=on-failure
RestartSec=3
StateDirectory=delta-animation
PrivateTmp=true
NoNewPrivileges=true
ProtectSystem=strict
ProtectHome=true
MemoryMax=500M
CPUQuota=100%
TasksMax=40
[Install]
WantedBy=multi-user.target
EOF
systemctl daemon-reload
systemctl enable "$UNIT"
systemctl restart "$UNIT"
for n in {1..15}; do curl -fsS --max-time 2 http://127.0.0.1:18765/health >/dev/null && break; sleep 1; done
curl -fsS --max-time 5 http://127.0.0.1:18765/health
echo
if [[ -n "$DOMAIN" ]]; then
  # Extract only the Caddy binary. Do not install/start its distro service or edit global Caddy files.
  tmp="$(mktemp -d)"
  trap 'rm -rf "$tmp"' EXIT
  chmod 0755 "$tmp"
  (cd "$tmp"; apt-get download caddy; dpkg-deb -x ./*.deb extracted)
  install -m 0755 "$tmp/extracted/usr/bin/caddy" "$APP/caddy"
  cat > "$APP/Caddyfile" <<EOF
{
  admin off
}
$DOMAIN {
  reverse_proxy 127.0.0.1:18765
}
EOF
  chmod 0644 "$APP/Caddyfile"
  "$APP/caddy" adapt --config "$APP/Caddyfile" --adapter caddyfile >/dev/null
  "$APP/caddy" validate --config "$APP/Caddyfile" --adapter caddyfile
  cat > /etc/systemd/system/"$PROXY" <<'EOF'
[Unit]
Description=Delta Animation HTTPS gateway
After=network-online.target delta-animation.service
Wants=network-online.target
[Service]
User=delta-animation
Group=delta-animation
Environment=HOME=/var/lib/delta-animation
Environment=XDG_DATA_HOME=/var/lib/delta-animation/caddy-data
Environment=XDG_CONFIG_HOME=/var/lib/delta-animation/caddy-config
ExecStart=/opt/delta-animation/caddy run --config /opt/delta-animation/Caddyfile --adapter caddyfile
Restart=on-failure
RestartSec=4
StateDirectory=delta-animation
AmbientCapabilities=CAP_NET_BIND_SERVICE
CapabilityBoundingSet=CAP_NET_BIND_SERVICE
NoNewPrivileges=true
ProtectSystem=strict
ProtectHome=true
PrivateTmp=true
MemoryMax=350M
[Install]
WantedBy=multi-user.target
EOF
  systemctl daemon-reload
  systemctl enable "$PROXY"
  systemctl restart "$PROXY"
  echo "HTTPS address: https://$DOMAIN (verify DNS, firewall and certificate)"
  echo "Panel user: delta"
  if curl -fsS --connect-timeout 5 --max-time 10 "https://$DOMAIN/health"; then echo; echo "HTTPS verified"; else echo "HTTPS not verified yet; check DNS and journalctl -u $PROXY"; fi
else
  echo "Local API: http://127.0.0.1:18765"
  if systemctl is-active --quiet "$PROXY"; then echo "Existing Delta HTTPS gateway was preserved."; fi
  echo "Use an SSH tunnel to access the local panel, or rerun with a DNS hostname."
fi
echo "Retrieve the secret locally: sudo sed -n 's/^DELTA_TOKEN=//p' /etc/delta-animation/studio.env"
echo "Keep it private; do not send it to chat."
echo "Status: systemctl status delta-animation --no-pager"
echo "Logs: journalctl -u delta-animation -n 50 --no-pager"
