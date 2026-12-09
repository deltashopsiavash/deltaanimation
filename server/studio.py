#!/usr/bin/env python3
"""Delta Studio lightweight, authenticated local backend."""
import io, wave, base64, hmac, http.server, json, os, re, shutil, subprocess, threading, urllib.request, urllib.error, sys, time
from pathlib import Path
from urllib.parse import urlsplit
KEY=os.environ.get("DELTA_TOKEN","")
MODEL=os.environ.get("DELTA_MODEL","qwen2.5:1.5b")
USE_AI=os.environ.get("DELTA_AI","0")=="1"
AI_THREADS=max(1,min(4,int(os.environ.get("DELTA_AI_THREADS","1"))))
PORT=int(os.environ.get("DELTA_PORT","18765"))
LOCK=threading.BoundedSemaphore(1)
WAITERS=threading.BoundedSemaphore(3)
QUEUE_WAIT=15
ROOT=Path(__file__).resolve().parent
LIMIT=32768
VOICE_DIR=Path("/opt/delta-animation/voices")
VOICE_READY=VOICE_DIR/"ready"
ENV=["room","lab","city","beach","forest","mars","desert"]
MOVE=["talk","idle","walk","run","jump","sit","point","fall"]
MOOD=["happy","sad","scared","angry"]
WEATHER=["none","rain","snow","fog","fire"]
CAMERA=["fixed","zoom","pan","shake"]
def has(t,*words): return any(w in t for w in words)
def base_scene(t):
    env="room"; move="talk"; mood="happy"; weather="none"
    for k,words in [("beach",("ساحل","دریا")),("mars",("مریخ","فضا")),("forest",("جنگل",)),("city",("شهر","خیابان")),("lab",("آزمایشگاه","استودیو")),("desert",("بیابان","غرب وحشی"))]:
        if has(t,*words): env=k; break
    for k,words in [("run",("دوید","می‌دود","میدود")),("walk",("قدم","راه رفت","راه می")),("jump",("پرید","پرش")),("sit",("نشست","نشسته")),("fall",("افتاد","سقوط")),("point",("اشاره",)),("idle",("ایستاد","ایستاده"))]:
        if has(t,*words): move=k; break
    for k,words in [("scared",("ترس","وحشت")),("sad",("گریه","غم","ناراحت")),("angry",("عصبانی","خشم"))]:
        if has(t,*words): mood=k; break
    for k,words in [("rain",("باران","بارون")),("snow",("برف",)),("fog",("مه‌آلود","مه آلود")),("fire",("آتش","سوخت"))]:
        if has(t,*words): weather=k; break
    return dict(text=t,env=env,move=move,mood=mood,weather=weather,camera="zoom",seconds=max(4,min(20,2+len(t.split())//2)),second=has(t,"خانم","خبرنگار","دو نفر","دوستش","دختر"),night=has(t,"شب","تاریک"),glasses=not has(t,"بدون عینک"),hair=-14450610 if has(t,"موی سبز","موهای سبز") else -11980505,shirt=-1212357,captions=True)
def rules(story):
    return [base_scene(t.strip()[:500]) for t in re.split(r"[\n.!؟?؛]+",story) if t.strip()][:20] or [base_scene(story[:500])]
def validate(s):
    if not isinstance(s,dict) or not isinstance(s.get("text"),str) or not s["text"].strip(): raise ValueError("Invalid scene")
    out=base_scene(s["text"].strip()[:500])
    for key,vals in [("env",ENV),("move",MOVE),("mood",MOOD),("weather",WEATHER),("camera",CAMERA)]:
        if s.get(key) in vals: out[key]=s[key]
    if type(s.get("seconds")) is int: out["seconds"]=max(2,min(30,s["seconds"]))
    for key in ["second","night","glasses","captions"]:
        if type(s.get(key)) is bool: out[key]=s[key]
    for key in ["hair","shirt"]:
        if type(s.get(key)) is int and -16777216<=s[key]<=-1: out[key]=s[key]
    return out
def storyboard_schema():
    fields={"text":{"type":"string","minLength":1,"maxLength":500},"seconds":{"type":"integer","minimum":2,"maximum":30},"second":{"type":"boolean"},"night":{"type":"boolean"}}
    for name,values in (("env",ENV),("move",MOVE),("mood",MOOD),("weather",WEATHER),("camera",CAMERA)):
        fields[name]={"type":"string","enum":values}
    return {"type":"object","properties":{"scenes":{"type":"array","minItems":1,"maxItems":8,"items":{"type":"object","properties":fields,"required":list(fields),"additionalProperties":False}}},"required":["scenes"],"additionalProperties":False}
def parse_storyboard(raw):
    if not isinstance(raw,dict) or not raw.get("done"):raise ValueError("incomplete Ollama response")
    if raw.get("done_reason")=="length":raise ValueError("model output reached token limit")
    if not isinstance(raw.get("response"),str) or not raw["response"].strip():raise ValueError("empty model response")
    arr=json.loads(raw["response"])["scenes"]
    if not isinstance(arr,list) or not 1<=len(arr)<=8:raise ValueError("invalid storyboard length")
    return [validate(s) for s in arr]
def ollama(story):
    prompt=("Split the Persian story into 1 to 8 short visual scenes. Preserve meaning, write text in Persian. "
            "Choose env, move, mood, weather and camera from the schema. second means a second character; night means nighttime. "
            "Return only the JSON storyboard. Story:\n"+story)
    payload=json.dumps(dict(model=MODEL,prompt=prompt,format=storyboard_schema(),stream=False,keep_alive=0,options=dict(num_ctx=4096,num_predict=1200,temperature=0,num_thread=AI_THREADS))).encode()
    req=urllib.request.Request("http://127.0.0.1:11434/api/generate",data=payload,headers={"Content-Type":"application/json"})
    try:
        with urllib.request.urlopen(req,timeout=160) as resp: raw=json.loads(resp.read(262144))
    except urllib.error.HTTPError as exc:
        # Journal diagnostic from the local service, not user prompt or credentials.
        detail=exc.read(2048).decode("utf-8","replace")
        try: detail=str(json.loads(detail).get("error",""))
        except (ValueError,TypeError,AttributeError): detail=""
        detail=re.sub(r"[\r\n\x00-\x1f]"," ",detail)[:250]
        print("OLLAMA_HTTP_ERROR",exc.code,detail,file=sys.stderr,flush=True)
        raise RuntimeError("Ollama HTTP "+str(exc.code)) from exc
    return parse_storyboard(raw)
def neural_speak(text,voice,mood):
    name="mana" if voice=="female" else "amir"
    scale={"normal":1.0,"sad":1.2,"angry":0.92,"excited":0.85}.get(mood,1.0) if isinstance(mood,str) else 1.0
    program="""import sys,io,wave
try:
    from piper import PiperVoice,SynthesisConfig
except ImportError:
    from piper_tts import PiperVoice,SynthesisConfig
v=PiperVoice.load(sys.argv[1])
buf=io.BytesIO()
with wave.open(buf,'wb') as w:
    v.synthesize_wav(sys.stdin.read(),w,syn_config=SynthesisConfig(length_scale=float(sys.argv[2])))
sys.stdout.buffer.write(buf.getvalue())
"""
    p=subprocess.run([str(VOICE_DIR/"venv/bin/python"),"-c",program,str(VOICE_DIR/("fa_IR-"+name+"-medium.onnx")),str(scale)],input=text.encode(),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=80,check=True,env={**os.environ,"OMP_NUM_THREADS":"2","OPENBLAS_NUM_THREADS":"1","MKL_NUM_THREADS":"1"})
    with wave.open(io.BytesIO(p.stdout),"rb") as src:
        if src.getnframes()<1 or src.getsampwidth()!=2:raise RuntimeError("Invalid neural speech")
    if len(p.stdout)>16000000:raise RuntimeError("Audio too large")
    return p.stdout
def speak(text,voice,mood):
    if VOICE_READY.is_file():return neural_speak(text,voice,mood)
    return basic_speak(text,voice,mood)
def basic_speak(text,voice,mood):
    if not shutil.which("espeak-ng"): raise RuntimeError("Speech engine unavailable")
    variant="fa+f3" if voice=="female" else "fa+m3"
    if not isinstance(mood,str): mood="normal"
    speed,pitch={"normal":(145,50),"sad":(120,36),"angry":(170,62),"excited":(165,68)}.get(mood,(145,50))
    p=subprocess.run(["espeak-ng","-v",variant,"-s",str(speed),"-p",str(pitch),"--stdout","--stdin"],input=text.encode(),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=20,check=True)
    if not p.stdout.startswith(b"RIFF") or len(p.stdout)<44: raise RuntimeError("Invalid speech output")
    # eSpeak streaming WAV may contain placeholder lengths; write a proper RIFF file.
    with wave.open(io.BytesIO(p.stdout),"rb") as src:
        params=src.getparams(); pcm=src.readframes(src.getnframes())
    out=io.BytesIO()
    with wave.open(out,"wb") as dst:
        dst.setparams(params);dst.writeframes(pcm)
    if len(out.getvalue())>16000000:raise RuntimeError("Audio too large")
    return out.getvalue()
def _lock_idle():
    if LOCK.acquire(blocking=False):
        LOCK.release();return True
    return False
def stats():
    mem={}
    try:
        for line in Path("/proc/meminfo").read_text().splitlines():
            if line.startswith(("MemTotal:","MemAvailable:")): k,v=line.split(":",1);mem[k]=int(v.split()[0])//1024
    except OSError: pass
    disk=shutil.disk_usage("/")
    return dict(status="ok",version="0.3.1",processing_busy=not _lock_idle(),ai_enabled=USE_AI,model=MODEL if USE_AI else None,voice_engine="piper (Amir / Mana)" if VOICE_READY.is_file() else ("espeak-ng" if shutil.which("espeak-ng") else None),ffmpeg=bool(shutil.which("ffmpeg")),ram_mb=mem,cpu=os.cpu_count(),disk_free_gb=round(disk.free/1024**3,1),load=round(os.getloadavg()[0],2))
class Handler(http.server.BaseHTTPRequestHandler):
    server_version="DeltaStudio"
    sys_version=""
    def setup(self):
        super().setup();self.connection.settimeout(20)
    def log_message(self,fmt,*args): pass
    def send(self,status,data,mime="application/json; charset=utf-8",auth=False):
        if not isinstance(data,bytes): data=json.dumps(data,ensure_ascii=False).encode()
        self.send_response(status);self.send_header("Content-Type",mime);self.send_header("Content-Length",str(len(data)));self.send_header("Cache-Control","no-store");self.send_header("X-Content-Type-Options","nosniff");self.send_header("X-Frame-Options","DENY");self.send_header("Referrer-Policy","no-referrer")
        if auth:self.send_header("WWW-Authenticate",'Basic realm="Delta Studio", charset="UTF-8"')
        if status==429:self.send_header("Retry-After","5")
        self.end_headers();self.wfile.write(data)
    def authenticated(self):
        a=self.headers.get("Authorization","")
        if a.startswith("Bearer "): return hmac.compare_digest(a[7:].encode(),KEY.encode())
        if a.startswith("Basic "):
            try: return hmac.compare_digest(base64.b64decode(a[6:],validate=True),("delta:"+KEY).encode())
            except Exception:return False
        return False
    def guard(self):
        if not self.authenticated(): self.send(401,{"error":"Authentication required"},auth=True);return False
        return True
    def do_GET(self):
        path=urlsplit(self.path).path
        if path=="/health": self.send(200,{"status":"ok"});return
        if not self.guard():return
        if path=="/":self.send(200,(ROOT/"dashboard.html").read_bytes(),"text/html; charset=utf-8")
        elif path=="/api/status":self.send(200,stats())
        else:self.send(404,{"error":"Not found"})
    def do_POST(self):
        path=urlsplit(self.path).path
        if not self.guard():return
        if path not in ("/api/plan","/api/tts"):self.send(404,{"error":"Not found"});return
        if self.headers.get_content_type()!="application/json":self.send(415,{"error":"JSON required"});return
        try:
            n=int(self.headers.get("Content-Length","0"))
            if not 0<n<=LIMIT: self.send(413,{"error":"Invalid request size"});return
            body=json.loads(self.rfile.read(n))
            if not isinstance(body,dict):raise ValueError()
            t=body.get("story" if path=="/api/plan" else "text","")
            if not isinstance(t,str) or not t.strip() or len(t)>3000:raise ValueError()
        except (ValueError,TypeError,UnicodeError):self.send(400,{"error":"Text must contain 1–3000 characters"});return
        # Local rule planning is lightweight and never competes for the inference lock.
        if path=="/api/plan" and (not USE_AI or body.get("engine")=="rules"):
            self.send(200,{"engine":"rules","scenes":rules(t)});return
        if not WAITERS.acquire(blocking=False):
            self.send(429,{"error":"Server queue full","retry_after":5});return
        try:
            acquired=LOCK.acquire(timeout=QUEUE_WAIT)
        finally:WAITERS.release()
        if not acquired:
            self.send(429,{"error":"Server processing another task","retry_after":5});return
        try:
            if path=="/api/plan":
                if USE_AI and body.get("engine")!="rules":
                    try:self.send(200,{"engine":"ollama","scenes":ollama(t)});return
                    except Exception as exc:
                        print("AI_FALLBACK",type(exc).__name__,str(exc)[:180] if isinstance(exc,(RuntimeError,ValueError,TimeoutError,urllib.error.URLError)) else "",file=sys.stderr,flush=True)
                        self.send(200,{"engine":"rules","warning":"Local AI unavailable or invalid response","diagnostic":type(exc).__name__,"scenes":rules(t)});return
                self.send(200,{"engine":"rules","scenes":rules(t)})
            else:
                self.send(200,speak(t,body.get("voice"),body.get("mood")),"audio/wav")
        except (OSError,ValueError,subprocess.SubprocessError,RuntimeError):self.send(503,{"error":"Processing failed"})
        finally:LOCK.release()
class Server(http.server.ThreadingHTTPServer):
    daemon_threads=True
    slots=threading.BoundedSemaphore(12)
    def process_request(self,request,address):
        if not self.slots.acquire(False): self.shutdown_request(request);return
        try:super().process_request(request,address)
        except Exception:self.slots.release();raise
    def process_request_thread(self,request,address):
        try:super().process_request_thread(request,address)
        finally:self.slots.release()
if __name__=="__main__":
    if "--neural-test" in sys.argv:
        for gender in ("male","female"):
            data=neural_speak("سلام، به استودیو دلتا خوش آمدید.",gender,"normal")
            with wave.open(io.BytesIO(data),"rb") as wav:
                assert wav.getnframes()>0
            print("NEURAL_VOICE_OK",gender)
        sys.exit(0)
    if "--self-test" in sys.argv:
        a=rules("کنار ساحل می‌دود. در خیابان بارانی راه می‌رود")
        assert len(a)==2 and a[0]["env"]=="beach" and a[0]["move"]=="run" and a[1]["weather"]=="rain"
        assert validate({"text":"سلام","seconds":999})["seconds"]==30
        assert parse_storyboard({"done":True,"response":json.dumps({"scenes":[{"text":"سلام","env":"city","move":"walk"}]})})[0]["env"]=="city"
        assert storyboard_schema()["properties"]["scenes"]["items"]["properties"]["move"]["enum"]==MOVE
        assert basic_speak("سلام","female","normal").startswith(b"RIFF")
        print("Planner and WAV smoke tests OK");sys.exit(0)
    if len(KEY)<32:sys.exit("Set DELTA_TOKEN to a strong random secret")
    Server(("127.0.0.1",PORT),Handler).serve_forever()
