#!/usr/bin/env bash
# Optional neural Persian voices; no hosted API key or subscription.
set -Eeuo pipefail
umask 022
[[ $EUID -eq 0 ]] || { echo "Run as root"; exit 1; }
APP=/opt/delta-animation
VOICES="$APP/voices"
[[ -f "$APP/studio.py" ]] || { echo "Update Delta Studio first"; exit 1; }
grep -q 'def neural_speak' "$APP/studio.py" || { echo "Update Delta Studio first"; exit 1; }
exec 9>/run/lock/delta-animation-deploy.lock
flock -n 9 || { echo "Another deployment is running."; exit 1; }
if (( $(awk '/^MemAvailable:/{print $2}' /proc/meminfo) < 1500000 )); then echo "Not enough available RAM for voice installation"; exit 1; fi
export DEBIAN_FRONTEND=noninteractive NEEDRESTART_MODE=l
apt-get update
apt-get install -y --no-install-recommends python3-venv ca-certificates curl
install -d -m 0755 "$VOICES"
if [[ ! -x "$VOICES/venv/bin/python" ]]; then python3 -m venv "$VOICES/venv"; fi
"$VOICES/venv/bin/python" -m pip install --disable-pip-version-check --only-binary=:all: 'piper-tts==1.8.0'
download(){
    url="$1"; dst="$2"
    if [[ -s "$dst" ]]; then return; fi
    curl -fsSL --retry 3 --connect-timeout 20 "$url" -o "$dst.part"
    chmod 0644 "$dst.part"
    mv "$dst.part" "$dst"
}
for ext in onnx onnx.json; do
    download "https://huggingface.co/rhasspy/piper-voices/resolve/main/fa/fa_IR/amir/medium/fa_IR-amir-medium.$ext" "$VOICES/fa_IR-amir-medium.$ext"
    download "https://huggingface.co/MahtaFetrat/Mana-Persian-Piper/resolve/main/fa_IR-mana-medium.$ext" "$VOICES/fa_IR-mana-medium.$ext"
done
download "https://huggingface.co/rhasspy/piper-voices/resolve/main/fa/fa_IR/amir/medium/MODEL_CARD" "$VOICES/AMIR_MODEL_CARD"
download "https://huggingface.co/MahtaFetrat/Mana-Persian-Piper/resolve/main/README.md" "$VOICES/MANA_MODEL_CARD.md"
runuser -u delta-animation -- python3 "$APP/studio.py" --neural-test
install -d -m 0755 /etc/systemd/system/delta-animation.service.d
cat > /etc/systemd/system/delta-animation.service.d/90-neural-voice.conf <<'EOF'
[Service]
MemoryMax=1G
CPUQuota=200%
EOF
touch "$VOICES/ready"
chmod 0644 "$VOICES/ready"
systemctl daemon-reload
systemctl restart delta-animation
for n in {1..15}; do curl -fs --max-time 2 http://127.0.0.1:18765/health >/dev/null && break; sleep 1; done
if ! (cd /opt/deltaanimation-src && python3 - <<'PY'
import os,runpy
from pathlib import Path
cfg=dict(x.split("=",1) for x in Path("/etc/delta-animation/studio.env").read_text().splitlines() if "=" in x and not x.startswith("#"))
os.environ["DELTA_TOKEN"]=cfg["DELTA_TOKEN"]
os.environ["DELTA_PORT"]=cfg.get("DELTA_PORT","18765")
runpy.run_path("server/smoke.py",run_name="__main__")
PY
); then
    rm -f "$VOICES/ready"
    systemctl restart delta-animation
    echo "Neural voice test failed; basic eSpeak restored."
    exit 1
fi
echo "NEURAL_VOICES_ENABLED: Amir / Mana"
echo "Prosody presets adjust speaking pace, not genuine crying/laughing."
