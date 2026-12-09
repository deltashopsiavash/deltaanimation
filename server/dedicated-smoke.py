#!/usr/bin/env python3
"""Actual installed-host smoke test. Never prints API credentials."""
import io,json,sys,urllib.request,wave
from pathlib import Path
cfg=dict(line.split("=",1) for line in Path("/etc/delta-animation/studio.env").read_text().splitlines() if "=" in line and not line.startswith("#"))
base="http://127.0.0.1:"+cfg.get("DELTA_PORT","18765")
def call(path,data=None,timeout=180):
    req=urllib.request.Request(base+path,data=None if data is None else json.dumps(data).encode(),headers={"Authorization":"Bearer "+cfg["DELTA_TOKEN"],"Content-Type":"application/json"})
    with urllib.request.urlopen(req,timeout=timeout) as response:return response.read()
status=json.loads(call("/api/status"))
print("SERVER:",status["status"],"MODEL:",status["model"],"RAM AVAILABLE MB:",status["ram_mb"].get("MemAvailable"))
with wave.open(io.BytesIO(call("/api/tts",{"text":"سلام به استودیو دلتا خوش آمدید","voice":"female","mood":"normal"})), "rb") as wav:
    assert wav.getnframes()>0
print("VOICE_WAV_OK")
plan=json.loads(call("/api/plan",{"story":"یک پسر در خیابان بارانی راه می‌رود. سپس کنار ساحل می‌دود.","engine":"auto"}))
print("PLANNER_ENGINE:",plan.get("engine"),"SCENES:",len(plan.get("scenes",[])))
if plan.get("engine")!="ollama" or not plan.get("scenes"):
    print("AI_TEST_FAILED:",plan.get("diagnostic","unknown"),"— rule-based fallback; API and voice remain available.")
    print("Inspect: journalctl -u delta-animation -n 40 --no-pager")
    sys.exit(2)
print("AI_TEST_OK")
