package com.delta.animation;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class MainActivity extends Activity {
 final int bg=0xff101827, panel=0xff202d40, mint=0xff51d7b6, white=0xfff0f4fa;
 ArrayList<Scene> scenes=new ArrayList<>(); LinearLayout root, body, editor; EditText story; Spinner scenePicker; Preview preview; TextView status; boolean playing=false, busy=false; long start; int selected=0; float time=0; TextToSpeech tts; boolean speechReady=false; boolean apiBusy=false; android.media.MediaPlayer remotePlayer; java.io.File remoteAudio;
 int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);restore();build();tts=new TextToSpeech(this,result->{if(result==TextToSpeech.SUCCESS){int v=tts.setLanguage(new Locale("fa","IR"));speechReady=v>=TextToSpeech.LANG_AVAILABLE;}});}
 void restore(){try{JSONArray a=new JSONArray(getPreferences(0).getString("scenes","[]"));for(int i=0;i<a.length();i++)scenes.add(Scene.read(a.getJSONObject(i)));}catch(Exception ignored){}if(scenes.isEmpty())scenes=Scene.plan("شخصیت در اتاق صحبت می‌کند. در خیابان بارانی راه می‌رود. کنار ساحل با یک خبرنگار صحبت می‌کند.");}
 void save(){try{JSONArray a=new JSONArray();for(Scene s:scenes)a.put(s.json());getPreferences(0).edit().putString("scenes",a.toString()).putString("story",story==null?"":story.getText().toString()).apply();}catch(Exception e){toast(e.getMessage());}}
 GradientDrawable rounded(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(12));return d;}
 TextView text(String t,int size){TextView v=new TextView(this);v.setText(t);v.setTextColor(white);v.setTextSize(size);v.setGravity(Gravity.RIGHT);return v;}
 void title(LinearLayout p,String t){TextView v=text(t,18);v.setTypeface(null,Typeface.BOLD);v.setPadding(0,dp(14),0,dp(6));p.addView(v);}
 Button button(LinearLayout p,String s,Runnable action){Button b=new Button(this);b.setText(s);b.setTextColor(bg);b.setAllCaps(false);b.setBackgroundTintList(ColorStateList.valueOf(mint));b.setOnClickListener(v->action.run());p.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));return b;}
 LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
 EditText input(String hint,String value){EditText e=new EditText(this);e.setTextColor(white);e.setHintTextColor(0xffa0b0c1);e.setHint(hint);e.setText(value);e.setGravity(Gravity.RIGHT|Gravity.TOP);e.setTextSize(15);e.setBackground(rounded(panel));e.setPadding(dp(12),dp(10),dp(12),dp(10));return e;}
 void build(){
  root=column();root.setBackgroundColor(bg);root.setPadding(dp(14),dp(12),dp(14),dp(8));setContentView(root);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  TextView header=text("DELTA ANIMATION STUDIO",21);header.setTextColor(mint);header.setGravity(Gravity.CENTER);header.setTypeface(null,Typeface.BOLD);root.addView(header);
  TextView sub=text("استودیو ساخت انیمیشن | نسخه آزمایشی ۰.۲",13);sub.setGravity(Gravity.CENTER);root.addView(sub);
  ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=column();scroll.addView(body);
  LinearLayout serverCard=column();serverCard.setPadding(dp(14),dp(10),dp(14),dp(10));serverCard.setBackground(rounded(0xff223747));body.addView(serverCard);
  title(serverCard,"✦  DELTA AI SERVER");
  TextView info=text("تحلیل داستان و گویندگی روی سرور اختصاصی",14);serverCard.addView(info);
  button(serverCard,"تنظیم اتصال امن سرور",this::serverSettings);
  button(serverCard,"بررسی اتصال سرور",()->remoteTask("status",null,null));
  title(body,"۱. داستان فارسی");
  story=input("داستان را بنویسید...",getPreferences(0).getString("story","شخصیت در اتاق صحبت می‌کند. در خیابان بارانی راه می‌رود. کنار ساحل با یک خبرنگار صحبت می‌کند."));story.setMinLines(3);story.setMaxLines(6);body.addView(story);
  button(body,"تقسیم داستان به صحنه‌ها",()->{if(story.getText().toString().trim().isEmpty()){toast("ابتدا داستان را بنویسید");return;}stop();scenes=Scene.plan(story.getText().toString());selected=0;time=0;refreshPicker();save();toast("صحنه‌ها با قوانین داخلی ساخته شدند");});
  button(body,"ساخت صحنه با سرور",()->{String t=story.getText().toString().trim();if(t.isEmpty()){toast("ابتدا داستان را بنویسید");return;}remoteTask("plan",t,null);});
  title(body,"۲. پیش‌نمایش انیمیشن");
  preview=new Preview();body.addView(preview,new LinearLayout.LayoutParams(-1,dp(360)));status=text("",13);status.setGravity(Gravity.CENTER);body.addView(status);
  button(body,"پخش / توقف",()->{if(playing){stop();}else{if(time>=Scene.total(scenes)-.05f)time=0;start=SystemClock.uptimeMillis()-(long)(time*1000);playing=true;preview.invalidate();}});
  button(body,"پخش گویندگی صحنه (در صورت نصب صدای فارسی)",()->{if(!speechReady){toast("موتور گویندگی فارسی در تنظیمات گوشی موجود نیست");return;}tts.speak(scenes.get(selected).text,TextToSpeech.QUEUE_FLUSH,null,"scene");});
  button(body,"گویندگی فارسی سرور • مرد / زن",()->voiceDialog());
  title(body,"۳. تنظیم صحنه و شخصیت");
  scenePicker=new Spinner(this);body.addView(scenePicker);
  scenePicker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){} public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){if(pos>=scenes.size())return;selected=pos;stop();time=offset(pos);rebuildEditor();preview.invalidate();}});
  editor=column();body.addView(editor);
  button(body,"افزودن صحنه",()->{stop();scenes.add(new Scene());selected=scenes.size()-1;refreshPicker();save();});
  button(body,"حذف صحنه انتخابی",()->{if(scenes.size()==1){toast("حداقل یک صحنه لازم است");return;}stop();scenes.remove(selected);selected=Math.min(selected,scenes.size()-1);refreshPicker();save();});
  title(body,"۴. ذخیره و خروجی");
  button(body,"ذخیره پروژه در گوشی",()->{save();toast("پروژه ذخیره شد");});
  button(body,"خروجی MP4 بدون صدا • 720p",()->export(720,1280));
  button(body,"خروجی MP4 بدون صدا • 1080p",()->export(1080,1920));
  TextView note=text("نسخه ۰.۲: تحلیل داستان محلی قانون‌محور است. سرور در صورت فعال بودن مدل محلی از آن استفاده می‌کند. صدای مصنوعی سرور و گوشی فعلاً فقط پیش‌شنوی است؛ خروجی ویدیو بدون صدا است.",13);note.setPadding(0,dp(10),0,dp(10));body.addView(note);
  refreshPicker();
 }
 void refreshPicker(){ArrayList<String> a=new ArrayList<>();for(int i=0;i<scenes.size();i++)a.add("صحنه "+(i+1)+" • "+scenes.get(i).seconds+" ثانیه");ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,a);scenePicker.setAdapter(adapter);scenePicker.setSelection(selected);time=offset(selected);rebuildEditor();preview.invalidate();}
 float offset(int index){int n=0;for(int i=0;i<index;i++)n+=scenes.get(i).seconds;return n;}
 void change(){stop();time=offset(selected);preview.invalidate();save();}
 interface Setter {void set(String x);}
 void choice(String name,String[] names,String[] vals,String current,Setter f){
  editor.addView(text(name,14));Spinner sp=new Spinner(this);sp.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));int index=Arrays.asList(vals).indexOf(current);sp.setSelection(Math.max(0,index));editor.addView(sp);sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){} public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){f.set(vals[pos]);change();}});
 }
 void check(String n,boolean val,java.util.function.Consumer<Boolean> f){CheckBox ch=new CheckBox(this);ch.setText(n);ch.setChecked(val);editor.addView(ch);ch.setOnCheckedChangeListener((b,x)->{f.accept(x);change();});}
 void rebuildEditor(){editor.removeAllViews();Scene s=scenes.get(selected);
  EditText dialogue=input("متن صحنه / زیرنویس",s.text);editor.addView(dialogue);dialogue.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence a,int st,int c,int af){}public void onTextChanged(CharSequence a,int st,int before,int count){s.text=a.toString();preview.invalidate();}public void afterTextChanged(android.text.Editable e){save();}});
  choice("محیط",new String[]{"اتاق","استودیو","خیابان","ساحل","جنگل","مریخ","بیابان"},new String[]{"room","lab","city","beach","forest","mars","desert"},s.env,x->s.env=x);
  choice("حرکت",new String[]{"صحبت","ایستادن","راه رفتن","دویدن","پرش","نشستن","اشاره","افتادن"},new String[]{"talk","idle","walk","run","jump","sit","point","fall"},s.move,x->s.move=x);
  choice("حالت چهره",new String[]{"خوشحال","ناراحت","ترسیده","عصبانی"},new String[]{"happy","sad","scared","angry"},s.mood,x->s.mood=x);
  choice("افکت محیط",new String[]{"بدون افکت","باران","برف","مه","آتش"},new String[]{"none","rain","snow","fog","fire"},s.weather,x->s.weather=x);
  choice("دوربین",new String[]{"ثابت","زوم آرام","حرکت افقی","لرزش"},new String[]{"fixed","zoom","pan","shake"},s.camera,x->s.camera=x);
  choice("رنگ مو",new String[]{"قهوه‌ای","مشکی","سبز","طلایی","بنفش"},new String[]{"#493127","#222222","#23804e","#d6ae4d","#8051ad"},String.format("#%06x",s.hair&0xffffff),x->s.hair=Color.parseColor(x));
  choice("رنگ لباس",new String[]{"نارنجی","آبی","سبز","قرمز","سفید","مشکی"},new String[]{"#ed803b","#3e7ed1","#42a26b","#db4e53","#e9e9e9","#353535"},String.format("#%06x",s.shirt&0xffffff),x->s.shirt=Color.parseColor(x));
  check("عینک",s.glasses,x->s.glasses=x);check("شخصیت دوم",s.second,x->s.second=x);check("شب",s.night,x->s.night=x);check("زیرنویس",s.captions,x->s.captions=x);
  TextView dur=text("مدت صحنه: "+s.seconds+" ثانیه",14);editor.addView(dur);SeekBar seek=new SeekBar(this);seek.setMax(28);seek.setProgress(s.seconds-2);editor.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar a){}public void onStopTrackingTouch(SeekBar a){change();}public void onProgressChanged(SeekBar a,int p,boolean user){if(user){s.seconds=p+2;dur.setText("مدت صحنه: "+s.seconds+" ثانیه");}}});
 }
 void serverSettings(){
  LinearLayout form=column();form.setPadding(dp(18),dp(8),dp(18),dp(8));
  EditText url=input("https://studio.example.com",getPreferences(0).getString("server_url",""));url.setSingleLine(true);url.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);url.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);form.addView(url);
  EditText token=input("کلید خصوصی اتصال",getPreferences(0).getString("server_token",""));token.setSingleLine(true);token.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);form.addView(token);
  form.addView(text("آدرس باید HTTPS باشد. کلید فقط داخل برنامه ذخیره می‌شود.",13));
  AlertDialog d=new AlertDialog.Builder(this).setTitle("تنظیمات سرور").setView(form).setPositiveButton("ذخیره",null).setNegativeButton("لغو",null).setNeutralButton("قطع اتصال",(a,b)->{getPreferences(0).edit().remove("server_url").remove("server_token").apply();toast("تنظیمات سرور پاک شد");}).create();d.show();
  d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{String base=StudioApi.normalize(url.getText().toString()),key=token.getText().toString().trim();if(key.length()<32)throw new java.io.IOException("کلید اتصال کوتاه است");getPreferences(0).edit().putString("server_url",base).putString("server_token",key).apply();d.dismiss();toast("تنظیمات ذخیره شد؛ اتصال را بررسی کنید");}catch(Exception e){toast(e.getMessage());}});
 }
 void voiceDialog(){
  LinearLayout form=column();form.setPadding(dp(18),dp(8),dp(18),dp(8));
  Spinner voices=new Spinner(this);voices.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"مرد مصنوعی","زن مصنوعی"}));form.addView(voices);
  Spinner moods=new Spinner(this);moods.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"عادی","غمگین (تقریبی)","عصبانی (تقریبی)","پرهیجان (تقریبی)"}));form.addView(moods);
  form.addView(text("تولید فایل WAV از سرور؛ کیفیت پایه مصنوعی",13));
  new AlertDialog.Builder(this).setTitle("گویندگی سرور").setView(form).setPositiveButton("تولید و پخش",(d,b)->{String[] m={"normal","sad","angry","excited"};remoteTask("voice",scenes.get(selected).text,new String[]{voices.getSelectedItemPosition()==0?"male":"female",m[moods.getSelectedItemPosition()]});}).setNegativeButton("لغو",null).show();
 }
 void remoteTask(String action,String value,String[] voice){
  if(apiBusy||busy){toast("یک عملیات دیگر در حال اجرا است");return;}
  String base=getPreferences(0).getString("server_url",""),key=getPreferences(0).getString("server_token","");
  if(base.isEmpty()||key.isEmpty()){serverSettings();return;}
  apiBusy=true;stop();ProgressDialog d=new ProgressDialog(this);d.setMessage("در حال ارتباط با سرور دلتا");d.setCancelable(false);d.show();
  new Thread(()->{
   try{
    if(action.equals("status")){
     JSONObject j=StudioApi.status(base,key);runOnUiThread(()->{finishRemote(d);if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("اتصال برقرار است").setMessage("نسخه سرور: "+j.optString("version")+"\\nمدل هوش مصنوعی: "+(j.optBoolean("ai_enabled")?j.optString("model"):"غیرفعال (قانون‌محور)")+"\\nموتور صوت: "+j.optString("voice_engine")).setPositiveButton("بستن",null).show();});
    }else if(action.equals("plan")){
     JSONObject j=StudioApi.plan(base,key,value);JSONArray a=j.getJSONArray("scenes");if(a.length()<1||a.length()>20)throw new java.io.IOException("تعداد صحنه نامعتبر");ArrayList<Scene> result=new ArrayList<>();for(int i=0;i<a.length();i++)result.add(Scene.read(a.getJSONObject(i)));
     runOnUiThread(()->{finishRemote(d);if(isFinishing()||isDestroyed())return;scenes=result;selected=0;time=0;refreshPicker();save();toast("موتور: "+(j.optString("engine").equals("ollama")?"هوش مصنوعی":"قانون‌محور")+(j.has("warning")?"؛ مدل محلی پاسخ معتبر نداد":""));});
    }else{
     byte[] wav=StudioApi.speech(base,key,value,voice[0],voice[1]);java.io.File file=java.io.File.createTempFile("delta-voice-",".wav",getCacheDir());try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)){out.write(wav);}
     runOnUiThread(()->{finishRemote(d);if(isFinishing()||isDestroyed()){file.delete();return;}try{releaseRemoteAudio();remoteAudio=file;remotePlayer=new android.media.MediaPlayer();remotePlayer.setDataSource(file.getAbsolutePath());remotePlayer.setOnPreparedListener(p->p.start());remotePlayer.setOnCompletionListener(p->releaseRemoteAudio());remotePlayer.setOnErrorListener((p,w,e)->{releaseRemoteAudio();toast("خطای پخش صوت");return true;});remotePlayer.prepareAsync();}catch(Exception e){releaseRemoteAudio();toast("خطای پخش صوت");}});
    }
   }catch(Exception e){runOnUiThread(()->{finishRemote(d);if(!isFinishing()&&!isDestroyed())toast("خطای سرور: "+e.getMessage());});}
  }).start();
 }
 void finishRemote(ProgressDialog d){apiBusy=false;if(!isDestroyed())d.dismiss();}
 void releaseRemoteAudio(){if(remotePlayer!=null){remotePlayer.release();remotePlayer=null;}if(remoteAudio!=null){remoteAudio.delete();remoteAudio=null;}}
 void stop(){playing=false;}
 void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
 void export(int w,int h){if(busy)return;stop();save();ArrayList<Scene> copy=new ArrayList<>();try{for(Scene s:scenes)copy.add(Scene.read(s.json()));}catch(Exception e){toast(e.toString());return;}busy=true;ProgressDialog d=new ProgressDialog(this);d.setTitle("ساخت ویدیو");d.setMessage("در حال رندر روی گوشی");d.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);d.setMax(100);d.setCancelable(false);d.show();
  new Thread(()->{try{android.net.Uri uri=VideoExport.write(this,copy,w,h,p->runOnUiThread(()->d.setProgress(p)));runOnUiThread(()->{d.dismiss();busy=false;new AlertDialog.Builder(this).setTitle("ویدیو ذخیره شد").setMessage("فایل MP4 بدون صدا در گالری، پوشه Movies/DeltaAnimation ذخیره شد.").setPositiveButton("نمایش",(a,b)->{try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(uri,"video/mp4");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);}catch(Exception e){toast("ویدیو را از گالری باز کنید");}}).setNegativeButton("بستن",null).show();});}catch(Exception e){runOnUiThread(()->{d.dismiss();busy=false;toast("خطای خروجی: "+e.getMessage());});}}).start();
 }
 class Preview extends View {Stage stage=new Stage();Preview(){super(MainActivity.this);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);if(playing){time=(SystemClock.uptimeMillis()-start)/1000f;if(time>=Scene.total(scenes)){time=Scene.total(scenes)-.001f;playing=false;}}float w=Math.min(getWidth(),getHeight()*9f/16f),h=w*16f/9f;c.drawColor(0xff080e18);c.save();c.translate((getWidth()-w)/2,(getHeight()-h)/2);stage.render(c,(int)w,(int)h,scenes,time);c.restore();status.setText(String.format(Locale.US,"%.1f / %d s",time,Scene.total(scenes)));if(playing)postInvalidateOnAnimation();}
 }
 @Override protected void onPause(){super.onPause();stop();save();releaseRemoteAudio();if(tts!=null)tts.stop();}
 @Override protected void onDestroy(){releaseRemoteAudio();if(tts!=null)tts.shutdown();super.onDestroy();}
}
