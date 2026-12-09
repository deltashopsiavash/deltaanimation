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
JOBS={}
JOBS_LOCK=threading.Lock()
JOB_TTL=1800
JOB_MAX=24
JOB_ACTIVE_MAX=3
ROOT=Path(__file__).resolve().parent
LIMIT=32768
VOICE_DIR=Path("/opt/delta-animation/voices")
VOICE_READY=VOICE_DIR/"ready"
ENV=["room","lab","city","beach","forest","mars","desert","ocean","underwater","battlefield","road","car_interior","school","hospital","mountain","park"]
MOVE=["talk","idle","walk","run","jump","sit","point","fall","wave","dance","cry","row","swim","dive","fight","enter_car","exit_car","drive","hug","phone","look","crouch","attack"]
MOOD=["happy","sad","scared","angry"]
WEATHER=["none","rain","snow","fog","fire"]
CAMERA=["fixed","zoom","pan","shake","tracking"]
PROPS=["boat","oar","scuba","shark","pirate_ship","car","traffic","trees","chair","phone","table","lamp","tank","smoke","rocks","fish","door","computer","bed","book","dog","cat","sword","shield","bike","bus","flower","bag","umbrella"]
CAST=["none","girl","man","woman","child","zombie","pirate","police","soldier","monster"]
HAIR=["round","short","spiky","bald","long","bob","ponytail","braid","curly","bun","side","mohawk","wavy","afro","fade","bangs"]
COLORS=["brown","black","blonde","red","green","blue","white","purple","pink"]
def has(t,*words):
    # Short nouns must be whole words: میزنه is not a table or a woman.
    exact={"میز","زن","مرد","سگ","سنگ","مه","گل","در","شب","برف","شهر"}
    return any(bool(re.search(r"(?<!\w)"+re.escape(w)+r"(?!\w)",t)) if w in exact else w in t for w in words)
def base_scene(t):
    original=t;t=t.replace("ي","ی").replace("ك","ک").replace("\u200c","")
    env="room"; move="idle"; mood="happy"; weather="none"
    for k,words in [("underwater",("زیر آب","داخل آب","درون آب","غواص","کپسول غواصی")),("ocean",("قایق","پارو","دزدان دریایی","وسط دریا","روی آب","کشتی")),("beach",("ساحل",)),("battlefield",("میدان جنگ","نبرد زمینی","جنگ است","جنگ هست")),("mars",("مریخ","فضا")),("forest",("جنگل",)),("car_interior",("داخل ماشین","داخل خودرو")),("city",("شهر","خیابان")),("road",("جاده",)),("school",("مدرسه","کلاس")),("hospital",("بیمارستان",)),("mountain",("کوه",)),("park",("پارک",)),("lab",("آزمایشگاه","استودیو")),("desert",("بیابان","غرب وحشی")),("beach",("دریا",))]:
        if has(t,*words): env=k; break
    for k,words in [("row",("پارو",)),("enter_car",("سوار ماشین","سوار خودرو","سوار یه ماشین")),("exit_car",("پیاده می","پیاده شد")),("drive",("رانندگی","پشت فرمان")),("fight",("می‌جنگ","میجنگ","مبارزه","درگیر")),("run",("فرار","دوید","می‌دود","میدود","تعقیب")),("phone",("گوشی","موبایل","تلفن")),("dive",("غواص",)),("swim",("شنا",)),("walk",("قدم","راه رفت","راه می")),("jump",("پرید","پرش")),("sit",("نشست","نشسته","صندلی")),("fall",("افتاد","سقوط")),("hug",("بغل","آغوش")),("cry",("گریه",)),("dance",("رقص",)),("wave",("دست تکان",)),("point",("اشاره",)),("look",("نگاه",)),("talk",("صحبت","حرف","گفت","می‌گوید"))]:
        if has(t,*words): move=k; break
    for k,words in [("scared",("ترس","وحشت","فرار")),("sad",("گریه","غم","ناراحت")),("angry",("عصبانی","خشم","مبارزه","میجنگ"))]:
        if has(t,*words): mood=k; break
    for k,words in [("rain",("باران","بارون")),("snow",("برف",)),("fog",("مه‌آلود","مه آلود")),("fire",("آتش","سوخت"))]:
        if has(t,*words): weather=k; break
    props=[]
    for k,words in [("boat",("قایق",)),("oar",("پارو",)),("scuba",("غواص","کپسول")),("shark",("کوسه",)),("pirate_ship",("دزد دریایی","دزدان دریایی","کشتی")),("traffic",("پر از ماشین","ماشین زیاد","خیابان شلوغ","ترافیک")),("car",("ماشین","خودرو")),("trees",("درخت","جنگل")),("chair",("صندلی",)),("phone",("گوشی","موبایل","تلفن")),("table",("میز",)),("lamp",("چراغ",)),("tank",("تانک",)),("smoke",("دود",)),("rocks",("سنگ",)),("fish",("ماهی",)),("door",("در را","درب")),("computer",("کامپیوتر","رایانه")),("bed",("تخت",)),("book",("کتاب",)),("dog",("سگ",)),("cat",("گربه",)),("sword",("شمشیر",)),("shield",("سپر",)),("bike",("دوچرخه",)),("bus",("اتوبوس",)),("flower",("گل رز","دسته گل")),("bag",("کیف",)),("umbrella",("چتر",))]:
        if has(t,*words): props.append(k)
    cast="none"
    for k,words in [("zombie",("زامبی",)),("pirate",("دزد دریایی","دزدان دریایی")),("girl",("با دختر","با یک دختر","با یه دختر","همراه دختر","دختری همراه")),("police",("پلیس",)),("soldier",("سرباز",)),("monster",("هیولا",)),("child",("کودک","بچه")),("woman",("خانم","با زن","با یک زن","خبرنگار")),("man",("مرد","دوستش","دو نفر"))]:
        if has(t,*words): cast=k;break
    if move in ("enter_car","exit_car","drive") and env=="room":env="road"
    if move=="row":props=list(dict.fromkeys(props+["boat","oar"]))
    hair="blonde" if has(t,"طلایی","بلوند","موطلایی") else "black" if has(t,"مشکی") else "brown"
    style="long" if has(t,"موهای بلند","موی بلند","مو بلند") or cast in ("girl","woman") else "short"
    return dict(text=original,env=env,move=move,mood=mood,weather=weather,camera="tracking" if move in ("run","drive","swim","dive","row") else "fixed",seconds=max(4,min(20,3+len(t.split())//2)),second=cast!="none",cast=cast,cast_count=3 if cast=="zombie" else 2 if cast=="pirate" else 1,cast_hair=hair,cast_style=style,cast_eyes="blue" if has(t,"چشم آبی","چشمش آبی","چشمهاش آبی") else "brown",cast_heels=has(t,"پاشنه","پاشته"),props=props,custom=[],night=has(t,"شب","تاریک"),captions=False)
def rules(story):
    return [base_scene(t.strip()[:500]) for t in re.split(r"[\n.!؟?؛]+",story) if t.strip()][:20] or [base_scene(story[:500])]
def custom_assets(value):
    out=[]
    if not isinstance(value,list):return out
    for a in value[:3]:
        if not isinstance(a,dict):continue
        name=a.get("name")
        if not isinstance(name,str) or not name.strip():continue
        def bounded(v,lo,hi,default):
            return max(lo,min(hi,v)) if type(v) is int else default
        shapes=[]
        raw=a.get("shapes")
        if not isinstance(raw,list):continue
        for p in raw[:10]:
            if not isinstance(p,dict) or p.get("kind") not in ("rect","ellipse","triangle","line"):continue
            color=p.get("color")
            if not isinstance(color,str) or not re.fullmatch(r"#[0-9a-fA-F]{6}",color):continue
            shapes.append(dict(kind=p["kind"],color=color,x=bounded(p.get("x"),0,100,10),y=bounded(p.get("y"),0,100,10),w=bounded(p.get("w"),1,100,35),h=bounded(p.get("h"),1,100,35)))
        if shapes:out.append(dict(name=name[:40],x=bounded(a.get("x"),0,100,50),y=bounded(a.get("y"),0,100,65),size=bounded(a.get("size"),10,65,25),shapes=shapes))
    return out
def validate(s):
    if not isinstance(s,dict) or not isinstance(s.get("text"),str) or not s["text"].strip(): raise ValueError("Invalid scene")
    out=base_scene(s["text"].strip()[:500])
    for key,vals in [("env",ENV),("move",MOVE),("mood",MOOD),("weather",WEATHER),("camera",CAMERA),("cast",CAST),("cast_hair",COLORS),("cast_style",HAIR),("cast_eyes",COLORS)]:
        if s.get(key) in vals: out[key]=s[key]
    if type(s.get("seconds")) is int: out["seconds"]=max(2,min(30,s["seconds"]))
    for key in ["second","night","cast_heels"]:
        if type(s.get(key)) is bool: out[key]=s[key]
    if isinstance(s.get("props"),list):out["props"]=list(dict.fromkeys(out["props"]+[p for p in s["props"] if isinstance(p,str) and p in PROPS]))[:12]
    if type(s.get("cast_count")) is int:out["cast_count"]=max(1,min(4,s["cast_count"]))
    out["custom"]=custom_assets(s.get("custom"))
    out["second"]=out["cast"]!="none" or out["second"]
    return out
def storyboard_schema():
    fields={"text":{"type":"string","minLength":1,"maxLength":500},"seconds":{"type":"integer","minimum":2,"maximum":30},"second":{"type":"boolean"},"night":{"type":"boolean"}}
    for name,values in (("env",ENV),("move",MOVE),("mood",MOOD),("weather",WEATHER),("camera",CAMERA)):
        fields[name]={"type":"string","enum":values}
    fields.update({"props":{"type":"array","maxItems":10,"items":{"type":"string","enum":PROPS}},"cast":{"type":"string","enum":CAST},"cast_count":{"type":"integer","minimum":1,"maximum":4},"cast_hair":{"type":"string","enum":COLORS},"cast_style":{"type":"string","enum":HAIR},"cast_eyes":{"type":"string","enum":COLORS},"cast_heels":{"type":"boolean"}})
    number={"type":"integer","minimum":0,"maximum":100}
    shape={"type":"object","properties":{"kind":{"type":"string","enum":["rect","ellipse","triangle","line"]},"color":{"type":"string"},"x":number,"y":number,"w":number,"h":number},"required":["kind","color","x","y","w","h"],"additionalProperties":False}
    asset={"type":"object","properties":{"name":{"type":"string"},"x":number,"y":number,"size":number,"shapes":{"type":"array","maxItems":10,"items":shape}},"required":["name","x","y","size","shapes"],"additionalProperties":False}
    fields["custom"]={"type":"array","maxItems":3,"items":asset}
    return {"type":"object","properties":{"scenes":{"type":"array","minItems":1,"maxItems":8,"items":{"type":"object","properties":fields,"required":list(fields),"additionalProperties":False}}},"required":["scenes"],"additionalProperties":False}
def parse_storyboard(raw):
    if not isinstance(raw,dict) or not raw.get("done"):raise ValueError("incomplete Ollama response")
    if raw.get("done_reason")=="length":raise ValueError("model output reached token limit")
    if not isinstance(raw.get("response"),str) or not raw["response"].strip():raise ValueError("empty model response")
    arr=json.loads(raw["response"])["scenes"]
    if not isinstance(arr,list) or not 1<=len(arr)<=8:raise ValueError("invalid storyboard length")
    return [validate(s) for s in arr]
def ollama(story):
    prompt=("Split the Persian story into 1 to 4 distinct visual scenes, one for a single action. Preserve explicit objects, actor actions, appearance and setting. Write text in Persian; do not invent weather, people or actions. "
            "Use props and cast fields to represent objects and secondary characters; the main character is fixed by the app. Choose supported enum values only. Optional custom assets: for explicit objects absent from props, draw up to 3 simple vector assets, 2-6 shapes each with #RRGGBB and normalized 0-100 coordinates. No text labels or code. Do not invent objects. "
            "Return only the JSON storyboard. Story:\n"+story)
    payload=json.dumps(dict(model=MODEL,prompt=prompt,format=storyboard_schema(),stream=False,keep_alive=0,options=dict(num_ctx=4096,num_predict=1600,temperature=0,num_thread=AI_THREADS))).encode()
    req=urllib.request.Request("http://127.0.0.1:11434/api/generate",data=payload,headers={"Content-Type":"application/json"})
    try:
        with urllib.request.urlopen(req,timeout=200) as resp: raw=json.loads(resp.read(262144))
    except urllib.error.HTTPError as exc:
        # Journal diagnostic from the local service, not user prompt or credentials.
        detail=exc.read(2048).decode("utf-8","replace")
        try: detail=str(json.loads(detail).get("error",""))
        except (ValueError,TypeError,AttributeError): detail=""
        detail=re.sub(r"[\r\n\x00-\x1f]"," ",detail)[:250]
        print("OLLAMA_HTTP_ERROR",exc.code,detail,file=sys.stderr,flush=True)
        raise RuntimeError("Ollama HTTP "+str(exc.code)) from exc
    return ground_story(story,parse_storyboard(raw))
def ground_story(story,planned):
    source=rules(story)
    def merge(p,explicit):
        p["text"]=explicit["text"];p["weather"]=explicit["weather"];p["night"]=explicit["night"]
        if explicit["env"]!="room":p["env"]=explicit["env"]
        if explicit["move"]!="idle":p["move"]=explicit["move"]
        p["props"]=list(dict.fromkeys(explicit["props"]+p["props"]))[:12]
        if explicit["cast"]!="none":
            for k in ("cast","cast_count","cast_hair","cast_style","cast_eyes","cast_heels","second"):p[k]=explicit[k]
        elif not has(explicit["text"],"همراه","با ","کنار","دو نفر"):
            p["cast"]="none";p["second"]=False
        p["captions"]=False
        return p
    if len(source)==1:
        planned=[merge(planned[0],source[0])]
    elif len(source)==len(planned):
        planned=[merge(p,e) for p,e in zip(planned,source)]
    else:
        # Keep each explicit beat in order rather than losing it when the model
        # merges multiple sentences. Match distinctive objects and movement.
        remaining=list(planned);result=[]
        for e in source[:8]:
            def score(p):
                return 3*len(set(e["props"])&set(p["props"]))+2*(e["move"]==p["move"])+2*(e["env"]==p["env"])+(e["cast"]!="none" and e["cast"]==p["cast"])
            match=max(remaining,key=score) if remaining else None
            if match is not None and score(match)>=2:
                remaining.remove(match);result.append(merge(match,e))
            else:result.append(e)
        planned=result
    for p in planned:
        if p["move"] in ("enter_car","exit_car","drive") and p["env"]=="room":p["env"]="road"
    return planned
def neural_speak(text,voice,mood):
    name="mana" if voice in ("female","female_soft","female_fast") else "amir"
    scale={"normal":1.0,"sad":1.2,"angry":0.92,"excited":0.85}.get(mood,1.0) if isinstance(mood,str) else 1.0
    scale*= {"male_deep":1.12,"male_fast":0.86,"female_soft":1.10,"female_fast":0.87}.get(voice,1.0) if isinstance(voice,str) else 1.0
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
    variant={"female":"fa+f3","female_soft":"fa+f2","female_fast":"fa+f4","male_deep":"fa+m2","male_fast":"fa+m4"}.get(voice,"fa+m3") if isinstance(voice,str) else "fa+m3"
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
    return dict(status="ok",version="0.4.1",async_plan=True,processing_busy=not _lock_idle(),ai_enabled=USE_AI,model=MODEL if USE_AI else None,voice_engine="piper (Amir / Mana)" if VOICE_READY.is_file() else ("espeak-ng" if shutil.which("espeak-ng") else None),ffmpeg=bool(shutil.which("ffmpeg")),ram_mb=mem,cpu=os.cpu_count(),disk_free_gb=round(disk.free/1024**3,1),load=round(os.getloadavg()[0],2))
def plan_result(t,engine):
    if USE_AI and engine!="rules":
        try:return {"engine":"ollama","scenes":ollama(t)}
        except Exception as exc:
            print("AI_FALLBACK",type(exc).__name__,file=sys.stderr,flush=True)
            return {"engine":"rules","warning":"Local AI unavailable or invalid response","diagnostic":type(exc).__name__,"scenes":rules(t)}
    return {"engine":"rules","scenes":rules(t)}
def prune_jobs():
    now=time.monotonic()
    for key in list(JOBS):
        if JOBS[key]["state"] in ("done","failed") and now-JOBS[key]["updated"]>JOB_TTL:del JOBS[key]
def job_view(job):
    return {k:v for k,v in job.items() if k not in ("story","engine","updated")}
def job_worker(key,t,engine):
    acquired=False
    try:
        if USE_AI and engine!="rules":
            acquired=LOCK.acquire(timeout=450)
            if not acquired:raise RuntimeError("queue timeout")
        with JOBS_LOCK:JOBS[key].update(state="running",updated=time.monotonic())
        result=plan_result(t,engine)
        with JOBS_LOCK:JOBS[key].update(state="done",result=result,updated=time.monotonic())
    except Exception as exc:
        print("PLAN_JOB_FAILED",type(exc).__name__,file=sys.stderr,flush=True)
        with JOBS_LOCK:JOBS[key].update(state="failed",error="Planning failed",updated=time.monotonic())
    finally:
        if acquired:LOCK.release()
def submit_job(key,t,engine):
    with JOBS_LOCK:
        prune_jobs()
        if key in JOBS:
            job=JOBS[key]
            if job["story"]!=t or job["engine"]!=engine:return 409,{"error":"Request id already used"}
            return 200,job_view(job)
        if sum(j["state"] in ("queued","running") for j in JOBS.values())>=JOB_ACTIVE_MAX:return 429,{"error":"Server queue full","retry_after":5}
        if len(JOBS)>=JOB_MAX:
            completed=[k for k,j in JOBS.items() if j["state"] in ("done","failed")]
            if not completed:return 429,{"error":"Server queue full","retry_after":5}
            del JOBS[min(completed,key=lambda k:JOBS[k]["updated"])]
        job={"id":key,"story":t,"engine":engine,"state":"queued","updated":time.monotonic()}
        JOBS[key]=job
        try:threading.Thread(target=job_worker,args=(key,t,engine),daemon=True).start()
        except Exception:
            del JOBS[key];return 503,{"error":"Unable to start job"}
        return 200,job_view(job)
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
        try:
            self.end_headers();self.wfile.write(data)
        except (BrokenPipeError,ConnectionResetError,TimeoutError):pass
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
        elif re.fullmatch(r"/api/jobs/[0-9a-f-]{36}",path):
            with JOBS_LOCK:
                prune_jobs();job=JOBS.get(path.rsplit("/",1)[1]);result=job_view(job) if job else None
            self.send(200,result) if result is not None else self.send(404,{"error":"Job not found"})
        else:self.send(404,{"error":"Not found"})
    def do_POST(self):
        path=urlsplit(self.path).path
        if not self.guard():return
        if path not in ("/api/plan","/api/tts","/api/jobs"):self.send(404,{"error":"Not found"});return
        if self.headers.get_content_type()!="application/json":self.send(415,{"error":"JSON required"});return
        try:
            n=int(self.headers.get("Content-Length","0"))
            if not 0<n<=LIMIT: self.send(413,{"error":"Invalid request size"});return
            body=json.loads(self.rfile.read(n))
            if not isinstance(body,dict):raise ValueError()
            t=body.get("story" if path in ("/api/plan","/api/jobs") else "text","")
            if not isinstance(t,str) or not t.strip() or len(t)>3000:raise ValueError()
        except (ValueError,TypeError,UnicodeError):self.send(400,{"error":"Text must contain 1–3000 characters"});return
        if path=="/api/jobs":
            key=body.get("id","");engine=body.get("engine","auto")
            if not isinstance(key,str) or not re.fullmatch(r"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",key) or engine not in ("auto","rules"):
                self.send(400,{"error":"Invalid job id or engine"});return
            code,result=submit_job(key,t,engine);self.send(code,result);return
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
        for text,env,move,prop,cast in [("داخل آب با کپسول غواصی با کوسه میجنگه","underwater","fight","shark","none"),("در خیابان پر از ماشین از دست زامبی فرار میکنه","city","run","traffic","zombie"),("روی قایق پارو میزنه","ocean","row","boat","none"),("با دختر موهای بلند طلایی چشمش آبی سوار ماشین میشه","road","enter_car","car","girl")]:
            x=base_scene(text);assert (x["env"],x["move"],x["cast"])==(env,move,cast) and prop in x["props"] and not x["captions"],x
        grounded=ground_story("روی قایق پارو میزنه. داخل آب با کوسه میجنگه",[base_scene("در اتاق برف میبارد")])
        assert len(grounded)==2 and grounded[0]["env"]=="ocean" and grounded[1]["move"]=="fight" and all(x["weather"]=="none" for x in grounded)
        assert base_scene("یک دختر روی صندلی نشسته و با گوشی کار میکنه")["move"]=="phone"
        assert not base_scene("یک دختر روی صندلی نشسته و با گوشی کار میکنه")["second"]
        assert len(custom_assets([{"name":"rocket","shapes":[{"kind":"ellipse","color":"#ffffff","x":20,"y":10,"w":50,"h":80}]}]))==1
        assert not custom_assets([{"name":"bad","shapes":[{"kind":"script","color":"#ffffff"}]}])
        assert basic_speak("سلام","female","normal").startswith(b"RIFF")
        print("Planner and WAV smoke tests OK");sys.exit(0)
    if len(KEY)<32:sys.exit("Set DELTA_TOKEN to a strong random secret")
    Server(("127.0.0.1",PORT),Handler).serve_forever()
