#!/usr/bin/env bash
# Dedicated Ubuntu 24.04 host; preserves existing API token on re-run.
set -Eeuo pipefail
umask 027
[[ $EUID -eq 0 ]] || { echo "Run as root"; exit 1; }
. /etc/os-release
[[ $ID == ubuntu && $VERSION_ID == 24.04 ]] || { echo "Ubuntu 24.04 required"; exit 1; }
cd "$(dirname "$0")"
mem=$(awk '/^MemAvailable:/{print $2}' /proc/meminfo)
if [[ ! -f /etc/delta-animation/studio.env ]] && (( mem < 4500000 )); then echo "Dedicated AI installation needs at least ~4.3 GiB available memory"; exit 1; fi
if (( $(nproc) < 4 )); then echo "Dedicated profile requires at least four logical CPUs"; exit 1; fi
if (( $(df -Pk / | awk 'NR==2 {print $4}') < 15000000 )); then echo "Not enough disk space"; exit 1; fi
DOMAIN=""
if [[ $# -gt 0 ]]; then DOMAIN="$1"; elif [[ -t 0 ]]; then
  read -r -p "HTTPS hostname (DNS points here), or Enter for local-only: " DOMAIN
fi
MODEL=qwen3:4b-instruct
if [[ -f /etc/delta-animation/studio.env ]] && grep -qx "DELTA_AI=1" /etc/delta-animation/studio.env; then
  saved_model=$(sed -n 's/^DELTA_MODEL=//p' /etc/delta-animation/studio.env)
  if [[ -n "$saved_model" ]]; then MODEL="$saved_model"; fi
fi
echo "Installing Delta Studio base services..."
bash server/install-base.sh "$DOMAIN"
export DEBIAN_FRONTEND=noninteractive NEEDRESTART_MODE=l
apt-get install -y --no-install-recommends zstd curl ca-certificates
if ! command -v ollama >/dev/null; then
  if [[ -n "$(ss -H -ltn 'sport = :11434')" ]]; then echo "Port 11434 is occupied; refusing to replace existing service"; exit 1; fi
  tmp="$(mktemp)"
  trap 'rm -f "$tmp"' EXIT
  curl -fsSL --retry 3 https://ollama.com/install.sh -o "$tmp"
  bash "$tmp"
fi
systemctl cat ollama.service >/dev/null
install -d -m 0755 /etc/systemd/system/ollama.service.d
cat > /etc/systemd/system/ollama.service.d/90-delta-dedicated.conf <<'EOF'
[Service]
Environment=OLLAMA_HOST=127.0.0.1:11434
Environment=OLLAMA_NUM_PARALLEL=1
Environment=OLLAMA_MAX_LOADED_MODELS=1
Environment=OLLAMA_CONTEXT_LENGTH=2048
MemoryMax=5G
CPUQuota=300%
EOF
systemctl daemon-reload
systemctl enable ollama.service
systemctl restart ollama.service
for n in {1..30}; do curl -fs --max-time 2 http://127.0.0.1:11434/api/tags >/dev/null && break; sleep 1; done
curl -fsS --max-time 5 http://127.0.0.1:11434/api/tags >/dev/null
if OLLAMA_HOST=127.0.0.1:11434 ollama show "$MODEL" >/dev/null 2>&1; then
  echo "Reusing existing model: $MODEL"
else
  echo "Downloading local model: $MODEL"
  OLLAMA_HOST=127.0.0.1:11434 ollama pull "$MODEL"
fi
# Change API settings only after successful model installation.
python3 - "$MODEL" <<'PY'
import os,sys
from pathlib import Path
p=Path("/etc/delta-animation/studio.env")
s=p.read_text().splitlines()
s=[x for x in s if not x.startswith(("DELTA_AI=","DELTA_MODEL=","DELTA_AI_THREADS="))]
s.extend(["DELTA_AI=1","DELTA_MODEL="+sys.argv[1],"DELTA_AI_THREADS=3"])
q=p.with_suffix(".tmp")
fd=os.open(q,os.O_WRONLY|os.O_CREAT|os.O_TRUNC,0o600)
with os.fdopen(fd,"w") as f:f.write("\n".join(s)+"\n")
os.replace(q,p)
PY
systemctl restart delta-animation
for n in {1..15}; do curl -fs --max-time 2 http://127.0.0.1:18765/health >/dev/null && break; sleep 1; done
echo "Testing AI storyboard and voice on this machine..."
python3 server/dedicated-smoke.py
git rev-parse HEAD > /opt/delta-animation/DEPLOYED_COMMIT
echo "Delta dedicated setup finished."
echo "Read the private token locally (never send it in chat):"
echo "sed -n 's/^DELTA_TOKEN=//p' /etc/delta-animation/studio.env"
if [[ -n "$DOMAIN" ]]; then
  echo "Panel: https://$DOMAIN ; username: delta"
  if curl -fsS --connect-timeout 5 --max-time 10 "https://$DOMAIN/health"; then echo; echo "HTTPS_OK"; else echo "HTTPS_PENDING: inspect DNS and journalctl -u delta-animation-proxy"; fi
fi
