import json, os, urllib.request, urllib.error, wave, io
base="http://127.0.0.1:"+os.environ.get("DELTA_PORT","18765")
key=os.environ["DELTA_TOKEN"]
def request(path,body=None,auth=True):
    headers={"Authorization":"Bearer "+key} if auth else {}
    if body is not None:headers["Content-Type"]="application/json"
    req=urllib.request.Request(base+path,data=None if body is None else json.dumps(body).encode(),headers=headers)
    with urllib.request.urlopen(req,timeout=30) as resp:return resp.read()
try:request("/api/status",auth=False);raise AssertionError("Auth bypass")
except urllib.error.HTTPError as exc:assert exc.code==401
assert json.loads(request("/api/status"))["status"]=="ok"
assert json.loads(request("/health?source=test",auth=False))["status"]=="ok"
assert b"DELTA STUDIO" in request("/?utm_source=chat")
assert b"DELTA STUDIO" in request("/")
assert json.loads(request("/api/status?refresh=1"))["status"]=="ok"
try:request("/?utm_source=chat",auth=False);raise AssertionError("Dashboard auth bypass")
except urllib.error.HTTPError as exc:assert exc.code==401
try:request("/missing?source=test");raise AssertionError("Unknown path should return 404")
except urllib.error.HTTPError as exc:assert exc.code==404
plan=json.loads(request("/api/plan",{"story":"در خیابان بارانی راه می‌رود. کنار ساحل می‌دود.","engine":"rules"}))
assert plan["engine"]=="rules" and len(plan["scenes"])==2 and plan["scenes"][0]["weather"]=="rain"
with wave.open(io.BytesIO(request("/api/tts",{"text":"سلام به استودیو دلتا","voice":"female","mood":"sad"}))) as wav:
    assert wav.getnframes()>0 and len(wav.readframes(wav.getnframes()))>0
print("HTTP auth, scene planning and WAV smoke tests OK")
