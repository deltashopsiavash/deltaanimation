"""Verify jobs survive separate HTTP connections and duplicate submissions."""
import json, threading, time, urllib.request, urllib.error, uuid
import studio
studio.KEY="test-token-for-job-regression-only"
studio.USE_AI=True
started=threading.Event()
release=threading.Event()
calls=[]
def plan(story):
    calls.append(story);started.set()
    if not release.wait(5):raise RuntimeError("test timed out")
    return studio.rules(story)
studio.ollama=plan
server=studio.Server(("127.0.0.1",0),studio.Handler)
threading.Thread(target=server.serve_forever,daemon=True).start()
base="http://127.0.0.1:"+str(server.server_port)
def call(path,body=None,auth=True):
    headers={"Content-Type":"application/json","Connection":"close"}
    if auth:headers["Authorization"]="Bearer "+studio.KEY
    req=urllib.request.Request(base+path,data=None if body is None else json.dumps(body).encode(),headers=headers)
    try:
        with urllib.request.urlopen(req,timeout=3) as res:return res.status,json.load(res)
    except urllib.error.HTTPError as exc:return exc.code,json.load(exc)
try:
    key=str(uuid.uuid4());body={"id":key,"story":"در خیابان فرار می‌کند","engine":"auto"}
    t=time.monotonic()
    code,job=call("/api/jobs",body)
    assert code==200 and job["id"]==key and time.monotonic()-t<2
    assert started.wait(2)
    assert call("/api/jobs/"+key,auth=False)[0]==401
    assert call("/api/jobs",body)[0]==200
    assert call("/api/jobs",{**body,"story":"different"})[0]==409
    assert call("/api/jobs/"+key)[1]["state"]=="running"
    assert call("/health",auth=False)[0]==200
    # Fill remaining queue slots, reject further submissions.
    other=[]
    for i in range(2):
        k=str(uuid.uuid4());other.append(k)
        assert call("/api/jobs",{**body,"id":k})[0]==200
    assert call("/api/jobs",{**body,"id":str(uuid.uuid4())})[0]==429
    release.set()
    for k in [key]+other:
        for i in range(40):
            status,job=call("/api/jobs/"+k)
            if job["state"]=="done":break
            time.sleep(.05)
        assert status==200 and job["state"]=="done" and job["result"]["engine"]=="ollama",job
    assert len(calls)==3,calls
finally:
    release.set();server.shutdown();server.server_close()
print("ASYNC_JOB_TEST_OK: short requests, auth, idempotency, bounded queue, polling")
