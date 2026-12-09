package com.delta.animation;
import org.json.*;
import java.util.*;

final class Scene {
 String text="", env="room", move="talk", weather="none", camera="zoom", mood="happy";
 String dialogue=null, subtitle=null; int voiceVolume=85, fxVolume=50, captionSize=15, captionColor=0xffffffff;
 String speech(){return dialogue==null?text:dialogue;} String caption(){return subtitle==null?text:subtitle;}
 String voice="male", voiceMood="normal", sound="auto", transition="fade", hairStyle="round";
 int skin=0xffffe1c2, pants=0xff343e50; boolean narration=true; transient float[] mouth;
 int hair=0xff493127, shirt=0xffed803b, seconds=5;
 boolean glasses=true, second=false, night=false, captions=true;
 JSONObject json() throws JSONException {
  return new JSONObject().put("text",text).put("env",env).put("move",move).put("weather",weather).put("camera",camera).put("mood",mood).put("hair",hair).put("shirt",shirt).put("seconds",seconds).put("glasses",glasses).put("second",second).put("night",night).put("captions",captions).put("voice",voice).put("voiceMood",voiceMood).put("sound",sound).put("transition",transition).put("hairStyle",hairStyle).put("skin",skin).put("pants",pants).put("narration",narration).put("dialogue",dialogue).put("subtitle",subtitle).put("voiceVolume",voiceVolume).put("fxVolume",fxVolume).put("captionSize",captionSize).put("captionColor",captionColor);
 }
 static Scene read(JSONObject j) {
  Scene s=new Scene();s.text=j.optString("text");s.env=j.optString("env","room");s.move=j.optString("move","talk");s.weather=j.optString("weather","none");s.camera=j.optString("camera","zoom");s.mood=j.optString("mood","happy");s.hair=j.optInt("hair",s.hair);s.shirt=j.optInt("shirt",s.shirt);s.seconds=Math.max(2,Math.min(30,j.optInt("seconds",5)));s.glasses=j.optBoolean("glasses",true);s.second=j.optBoolean("second");s.night=j.optBoolean("night");s.captions=j.optBoolean("captions",true);s.voice=j.optString("voice","male");s.voiceMood=j.optString("voiceMood","normal");s.sound=j.optString("sound","auto");s.transition=j.optString("transition","fade");s.hairStyle=j.optString("hairStyle","round");s.skin=j.optInt("skin",s.skin);s.pants=j.optInt("pants",s.pants);s.narration=j.optBoolean("narration",true);s.dialogue=j.has("dialogue")?j.optString("dialogue"):null;s.subtitle=j.has("subtitle")?j.optString("subtitle"):null;s.voiceVolume=Math.max(0,Math.min(100,j.optInt("voiceVolume",85)));s.fxVolume=Math.max(0,Math.min(100,j.optInt("fxVolume",50)));s.captionSize=Math.max(12,Math.min(22,j.optInt("captionSize",15)));s.captionColor=j.optInt("captionColor",0xffffffff);return s;
 }
 static boolean has(String x,String... words){for(String w:words)if(x.contains(w))return true;return false;}
 static ArrayList<Scene> plan(String story) {
  ArrayList<Scene> scenes=new ArrayList<>();
  for(String raw:story.split("[\\n.!؟?؛]+")){
   String t=raw.trim(); if(t.isEmpty())continue; Scene s=new Scene();s.text=t;
   if(has(t,"ساحل","دریا"))s.env="beach";else if(has(t,"مریخ","فضا"))s.env="mars";else if(has(t,"جنگل","درخت"))s.env="forest";else if(has(t,"خیابان","شهر","ساختمان"))s.env="city";else if(has(t,"آزمایشگاه","کامپیوتر","استودیو"))s.env="lab";else if(has(t,"غرب وحشی","بیابان"))s.env="desert";
   if(has(t,"دوید","دویدن","می‌دود","میدود"))s.move="run";else if(has(t,"راه رفت","قدم","راه می"))s.move="walk";else if(has(t,"پرید","پرش","می‌پرد"))s.move="jump";else if(has(t,"افتاد","سقوط"))s.move="fall";else if(has(t,"نشست","نشسته"))s.move="sit";else if(has(t,"اشاره"))s.move="point";else if(has(t,"ایستاد","ایستاده"))s.move="idle";
   if(has(t,"باران","بارون"))s.weather="rain";else if(has(t,"برف"))s.weather="snow";else if(has(t,"مه"))s.weather="fog";else if(has(t,"آتش","سوخت"))s.weather="fire";
   if(has(t,"شب","تاریک"))s.night=true;if(has(t,"خانم","دوستش","خبرنگار","دو نفر","همراه","زن"))s.second=true;
   if(has(t,"ترس","وحشت"))s.mood="scared";else if(has(t,"گریه","غم","ناراحت"))s.mood="sad";else if(has(t,"عصبانی","خشم"))s.mood="angry";
   if(has(t,"موی سبز","موهای سبز"))s.hair=0xff23804e;
   if(has(t,"بدون عینک"))s.glasses=false;
   s.seconds=Math.max(4,Math.min(20,2+t.split("\\s+").length/2));scenes.add(s);if(scenes.size()==20)break;
  }if(scenes.isEmpty())scenes.add(new Scene());return scenes;
 }
 static int total(java.util.List<Scene> a){int n=0;for(Scene s:a)n+=s.seconds;return n;}
}
