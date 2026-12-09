#!/usr/bin/env bash
# Install only application files; preserve credentials, state, model and proxy.
set -Eeuo pipefail
umask 077
cd "$(dirname "$0")/.."
APP=/opt/delta-animation
CONF=/etc/delta-animation/studio.env
[[ $EUID -eq 0 && -f "$CONF" && -f "$APP/studio.py" && -f "$APP/dashboard.html" ]] || { echo "Studio is not installed. Run install.sh first."; exit 1; }
for cmd in python3 espeak-ng ffmpeg curl systemctl; do command -v "$cmd" >/dev/null || { echo "Missing dependency: $cmd. Run installer to repair."; exit 1; }; done
echo "Checking incoming server code..."
python3 -m py_compile server/studio.py server/smoke.py server/dedicated-smoke.py
python3 server/studio.py --self-test
python3 server/test_jobs.py
BACKUP="$(mktemp -d "$APP/.update.XXXXXXXX")"
cp -a "$APP/studio.py" "$APP/dashboard.html" "$BACKUP/"
if [[ -f "$APP/DEPLOYED_COMMIT" ]]; then cp -a "$APP/DEPLOYED_COMMIT" "$BACKUP/"; fi
rollback(){
    code=$?
    trap - EXIT
    if (( code != 0 )); then
        echo "Update failed; restoring previous application files..."
        install -m 0644 "$BACKUP/studio.py" "$BACKUP/dashboard.html" "$APP/"
        if [[ -f "$BACKUP/DEPLOYED_COMMIT" ]]; then cp -a "$BACKUP/DEPLOYED_COMMIT" "$APP/"; else rm -f "$APP/DEPLOYED_COMMIT"; fi
        if ! systemctl restart delta-animation.service; then echo "Rollback restart failed; inspect journalctl -u delta-animation."; fi
        echo "Previous configuration and model were not modified."
    fi
    rm -rf "$BACKUP"
    exit "$code"
}
trap rollback EXIT
install -m 0644 server/studio.py "$APP/.studio.py.new"
install -m 0644 server/dashboard.html "$APP/.dashboard.html.new"
mv -f "$APP/.studio.py.new" "$APP/studio.py"
mv -f "$APP/.dashboard.html.new" "$APP/dashboard.html"
systemctl restart delta-animation.service
for n in {1..20}; do curl -fsS --max-time 2 http://127.0.0.1:18765/health >/dev/null && break; sleep 1; done
curl -fsS --max-time 5 http://127.0.0.1:18765/health >/dev/null
# Authenticated rule planner and speech test, no costly AI inference on routine updates.
python3 - <<'PY'
import os,runpy
from pathlib import Path
cfg=dict(line.split("=",1) for line in Path("/etc/delta-animation/studio.env").read_text().splitlines() if "=" in line and not line.startswith("#"))
os.environ["DELTA_TOKEN"]=cfg["DELTA_TOKEN"]
os.environ["DELTA_PORT"]=cfg.get("DELTA_PORT","18765")
runpy.run_path("server/smoke.py",run_name="__main__")
PY
git rev-parse HEAD > "$APP/DEPLOYED_COMMIT"
echo "UPDATE_OK"
echo "Deployed commit: $(cat "$APP/DEPLOYED_COMMIT")"
echo "Credentials, domain, installed model and application state preserved."
