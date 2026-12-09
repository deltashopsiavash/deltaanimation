#!/usr/bin/env bash
set -Eeuo pipefail
[[ $EUID -eq 0 ]] || { echo "Run as root"; exit 1; }
command -v ollama >/dev/null || { echo "Install Ollama separately first; do not install on a shared host without checking resources."; exit 1; }
curl -fsS --max-time 5 http://127.0.0.1:11434/api/tags >/dev/null
MODEL=qwen2.5:1.5b
if [[ $# -gt 0 ]]; then MODEL="$1"; fi
case "$MODEL" in qwen2.5:0.5b|qwen2.5:1.5b) ;; *) echo "Use a small model on this host"; exit 1;; esac
available=$(awk '/^MemAvailable:/{print $2}' /proc/meminfo)
if (( available < 1700000 )); then echo "Less than ~1.6 GiB available; aborting to protect existing services"; exit 1; fi
ollama pull "$MODEL"
python3 - "$MODEL" <<'PY'
import os,sys
from pathlib import Path
p=Path("/etc/delta-animation/studio.env")
s=p.read_text().splitlines()
s=[x for x in s if not x.startswith(("DELTA_AI=","DELTA_MODEL="))]
s.extend(["DELTA_AI=1","DELTA_MODEL="+sys.argv[1]])
q=p.with_suffix(".tmp")
fd=os.open(q,os.O_WRONLY|os.O_CREAT|os.O_TRUNC,0o600)
with os.fdopen(fd,"w") as f:f.write("\n".join(s)+"\n")
os.replace(q,p)
PY
systemctl restart delta-animation
echo "AI configured. Test from dashboard; low RAM/CPU may cause slow responses or rule-based fallback."
