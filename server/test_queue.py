"""Regression test: concurrent requests wait, fast rules bypass, overflow stays bounded."""
import concurrent.futures
import json
import threading
import time
import urllib.request
import urllib.error
import studio

studio.KEY="test-token-for-queue-regression-only"
studio.USE_AI=True
studio.QUEUE_WAIT=0.25
entered=threading.Event()
release=threading.Event()
def slow_plan(story):
    entered.set()
    if not release.wait(5):
        raise RuntimeError("test timed out")
    return studio.rules(story)
studio.ollama=slow_plan
server=studio.Server(("127.0.0.1",0),studio.Handler)
thread=threading.Thread(target=server.serve_forever,daemon=True)
thread.start()
url="http://127.0.0.1:"+str(server.server_port)
def plan(engine="auto"):
    req=urllib.request.Request(url+"/api/plan",data=json.dumps({"story":"سلام","engine":engine}).encode(),headers={"Content-Type":"application/json","Authorization":"Bearer "+studio.KEY})
    try:
        with urllib.request.urlopen(req,timeout=5) as res:
            return res.status,json.load(res),None
    except urllib.error.HTTPError as exc:
        return exc.code,json.load(exc),exc.headers.get("Retry-After")
try:
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        first=pool.submit(plan)
        assert entered.wait(2)
        assert plan("rules")[0]==200
        code,body,retry=plan()
        assert code==429 and retry=="5" and body["retry_after"]==5
        second=pool.submit(plan)
        time.sleep(0.05)
        release.set()
        assert first.result()[0]==200
        assert second.result()[0]==200
finally:
    release.set()
    server.shutdown()
    server.server_close()
print("QUEUE_TEST_OK: bounded waiting, retry metadata, and rule planner bypass")
