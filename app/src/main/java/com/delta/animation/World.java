package com.delta.animation;

import android.graphics.Canvas;
import android.graphics.Color;

/** Composable vector scenery, props and secondary actors; no downloaded art required. */
final class World {
 static boolean any(String t,String... words){for(String w:words){if(java.util.Arrays.asList("میز","زن","مرد","سگ","سنگ","مه","گل","در","شب","برف","شهر").contains(w)){if(java.util.regex.Pattern.compile("(?<![\\p{L}\\p{N}])"+java.util.regex.Pattern.quote(w)+"(?![\\p{L}\\p{N}])").matcher(t).find())return true;}else if(t.contains(w))return true;}return false;}
 static void add(Scene s,String p){if(!s.props.contains(p))s.props.add(p);}
 static void enrich(Scene s,String t){
  String n=t.replace('ي','ی').replace('ك','ک').replace("\u200c","");
  if(any(n,"زیر آب","داخل آب","درون آب","غواص","کپسول غواصی"))s.env="underwater";
  else if(any(n,"قایق","پارو","دزدان دریایی","روی آب","کشتی"))s.env="ocean";
  else if(any(n,"میدان جنگ","جنگ است","جنگ هست"))s.env="battlefield";
  else if(any(n,"داخل ماشین","داخل خودرو"))s.env="car_interior";
  else if(any(n,"جاده"))s.env="road";
  else if(any(n,"مدرسه","کلاس"))s.env="school";
  else if(any(n,"بیمارستان"))s.env="hospital";
  else if(any(n,"کوه"))s.env="mountain";
  else if(any(n,"پارک"))s.env="park";
  String[][] props={{"boat","قایق"},{"oar","پارو"},{"scuba","غواص","کپسول"},{"shark","کوسه"},{"pirate_ship","دزدان دریایی","دزد دریایی","کشتی"},{"traffic","پر از ماشین","ماشین زیاد","خیابان شلوغ","ترافیک"},{"car","ماشین","خودرو"},{"trees","درخت","جنگل"},{"chair","صندلی"},{"phone","گوشی","موبایل","تلفن"},{"table","میز"},{"lamp","چراغ"},{"tank","تانک"},{"smoke","دود"},{"rocks","سنگ"},{"fish","ماهی"},{"door","درب","در را"},{"computer","کامپیوتر","رایانه"},{"bed","تخت"},{"book","کتاب"},{"dog","سگ"},{"cat","گربه"},{"sword","شمشیر"},{"shield","سپر"},{"bike","دوچرخه"},{"bus","اتوبوس"},{"flower","دسته گل","گل رز"},{"bag","کیف"},{"umbrella","چتر"}};
  for(String[] p:props)for(int i=1;i<p.length;i++)if(any(n,p[i])){add(s,p[0]);break;}
  if(any(n,"پارو"))s.move="row";
  else if(any(n,"سوار ماشین","سوار خودرو","سوار یه ماشین"))s.move="enter_car";
  else if(any(n,"پیاده می","پیاده شد","پیادهمی"))s.move="exit_car";
  else if(any(n,"رانندگی","پشت فرمان"))s.move="drive";
  else if(any(n,"میجنگ","مبارزه","درگیر"))s.move="fight";
  else if(any(n,"فرار","تعقیب")){s.move="run";s.mood="scared";}
  else if(any(n,"گوشی","موبایل","تلفن"))s.move="phone";
  else if(any(n,"غواص"))s.move="dive";
  else if(any(n,"شنا"))s.move="swim";
  else if(any(n,"نشسته","نشست","صندلی"))s.move="sit";
  else if(any(n,"بغل","آغوش"))s.move="hug";
  else if(any(n,"گریه"))s.move="cry";
  else if(any(n,"نگاه"))s.move="look";
  else if(any(n,"رقص"))s.move="dance";
  if(s.move.equals("row")){add(s,"boat");add(s,"oar");s.env="ocean";}
  if(s.move.equals("enter_car")||s.move.equals("exit_car")||s.move.equals("drive")){add(s,"car");if(s.env.equals("room"))s.env="road";}
  if(s.env.equals("underwater")&&s.move.equals("fight"))add(s,"scuba");
  if(any(n,"زامبی")){s.cast="zombie";s.castCount=3;}
  else if(any(n,"دزد دریایی","دزدان دریایی")){s.cast="pirate";s.castCount=2;}
  else if(any(n,"با یک دختر","با یه دختر","با دختر","دختری همراه","همراه دختر"))s.cast="girl";
  else if(any(n,"پلیس"))s.cast="police";
  else if(any(n,"سرباز"))s.cast="soldier";
  else if(any(n,"هیولا"))s.cast="monster";
  else if(any(n,"خبرنگار","خانم","با زن"))s.cast="woman";
  else if(any(n,"کودک","بچه"))s.cast="child";
  else if(any(n,"دوستش","دو نفر","با مرد"))s.cast="man";
  s.second=!s.cast.equals("none");
  if(any(n,"طلایی","بلوند"))s.castHair="blonde";
  if(any(n,"موهای بلند","موی بلند","مو بلند")||s.cast.equals("girl"))s.castStyle="long";
  if(any(n,"چشم آبی","چشمش آبی","چشمهاش آبی","چشم های آبی"))s.castEyes="blue";
  s.castHeels=any(n,"پاشنه","پاشته");
  if(any(s.move,"run","row","swim","dive","drive"))s.camera="tracking";
  s.captions=false;
 }
 static int color(String name){switch(name){case "black":return 0xff242731;case "blonde":return 0xffe4b85b;case "red":return 0xffa64c38;case "green":return 0xff428f66;case "blue":return 0xff59a9e3;case "white":return 0xffe8e4df;case "purple":return 0xff78549b;case "pink":return 0xffdb829b;default:return 0xff55392d;}}
 static boolean background(Stage g,Canvas c,Scene s,float t){
  switch(s.env){
   case "ocean":
    g.gradient(c,s.night?0xff13243b:0xff66b9df,0xffd7e8e8);g.oval(c,260,55,48,48,s.night?0xffd1e6f4:0xffffe0a1);
    g.rect(c,-50,263,460,420,0xff257f9f);for(int i=0;i<13;i++){float y=285+i*29,x=(i*83+t*12)%440-40;g.line(c,x,y,x+42+i%3*13,y,2,0xff87ced8);g.line(c,x-85,y+12,x-55,y+12,1.5f,0xff4aa0bb);}return true;
   case "underwater":
    g.gradient(c,0xff3dabc7,0xff082943);for(int i=0;i<5;i++)g.poly(c,0x126ad9f1,25+i*65,0,45+i*65,0,125+i*57,520,20+i*58,520);
    g.poly(c,0xff24505c,0,550,70,520,145,555,240,526,360,550,360,640,0,640);
    for(int i=0;i<8;i++){float x=i*53%360;for(int j=0;j<3;j++)g.line(c,x,578,x+(float)Math.sin(t*1.5+i+j)*12+j*4,530-j*13,5,0xff387f73);g.oval(c,x-8,574,22,10,0xff46636c);}
    for(int i=0;i<18;i++){float x=(i*79)%360,y=560-(i*61+t*22)%560;g.p.setStyle(android.graphics.Paint.Style.STROKE);g.p.setColor(0x779ce6ef);g.p.setStrokeWidth(1.5f);c.drawCircle(x,y,2+i%4,g.p);g.p.setStyle(android.graphics.Paint.Style.FILL);}return true;
   case "battlefield":
    g.gradient(c,0xff777b7e,0xffd8ac7c);g.poly(c,0xff68756b,-10,400,80,260,170,380,270,240,380,405);g.rect(c,-40,415,440,260,0xff887257);
    for(int i=0;i<9;i++){g.oval(c,i*67%360,465+i*17%110,35,10,0xff6a5849);g.poly(c,0xff51473e,i*53%360,430,i*53%360+8,394,i*53%360+16,430);}return true;
   case "road":
    g.gradient(c,s.night?0xff172d49:0xff7ac7de,0xffdce9b9);g.poly(c,0xff638e76,0,360,70,235,135,350,240,220,360,360);g.rect(c,0,365,360,275,0xff748d61);g.poly(c,0xff384651,140,365,220,365,360,640,0,640);
    for(int i=0;i<5;i++){float y=380+i*i*12;g.line(c,180,y,180,y+8+i*3,3+i,0xffe9cf89);}return true;
   case "car_interior":
    g.gradient(c,0xff94c9df,0xff4f7183);g.round(c,15,145,330,225,18,0xff263544);g.round(c,28,158,304,190,10,0xff98c3ce);g.poly(c,0xff505c65,0,350,360,350,360,640,0,640);g.round(c,25,400,310,175,25,0xff263544);g.oval(c,245,325,76,76,0xff172332);g.oval(c,255,335,56,56,0xff6a7a84);return true;
   case "school":case "hospital":
    g.gradient(c,0xffc7dce2,0xff91aeb7);g.rect(c,0,430,360,210,0xffa68c72);g.round(c,35,100,290,150,8,s.env.equals("school")?0xff365e54:0xffedf4f3);if(s.env.equals("hospital")){g.rect(c,168,145,24,65,0xffcf5a5c);g.rect(c,147,166,66,23,0xffcf5a5c);}else{g.line(c,55,145,250,145,3,0xffe4e6d8);g.line(c,55,169,200,169,3,0xffe4e6d8);}return true;
   case "park":case "mountain":
    g.gradient(c,0xff79b9db,0xffeff0bf);g.poly(c,0xff739b9f,0,410,70,140,160,410,245,120,360,410);g.poly(c,0xffedf1e9,40,255,70,140,102,260,70,235);g.poly(c,0xffeef3eb,207,250,245,120,284,250,245,222);g.rect(c,0,418,360,222,0xff779b68);g.poly(c,0xffd0b998,135,418,205,418,305,640,60,640);return true;
   default:return false;
  }
 }
 static void tree(Stage g,Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);g.round(c,-6,-80,12,80,3,0xff775b44);g.oval(c,-34,-122,68,70,0xff3e7861);g.oval(c,-24,-138,52,65,0xff56976e);g.oval(c,1,-107,45,43,0xff38715a);c.restore();}
 static void car(Stage g,Canvas c,float x,float y,float scale,int color,boolean door){c.save();c.translate(x,y);c.scale(scale,scale);g.oval(c,-79,-5,158,14,0x38000000);g.round(c,-78,-52,156,48,12,color);g.poly(c,color,-51,-50,-32,-86,39,-86,62,-50);g.poly(c,0xffb5e1e9,-41,-55,-26,-79,-2,-79,-2,-55);g.poly(c,0xffa4cad9,5,-79,33,-79,49,-55,5,-55);g.line(c,0,-49,0,-12,1.5f,0xff23313d);g.line(c,12,-43,25,-43,2,0xffdce3e6);g.round(c,-74,-33,14,12,3,0xffffd09a);g.round(c,63,-34,11,12,3,0xffe96b61);for(int n:new int[]{-49,49}){g.oval(c,n-17,-30,34,34,0xff202a36);g.oval(c,n-9,-22,18,18,0xffa6b0bd);}if(door){g.poly(c,0xff527b8f,4,-47,41,-37,41,-5,4,-14);g.line(c,4,-47,4,-14,2,0xff253340);}c.restore();}
 static void boat(Stage g,Canvas c,float x,float y,float t,boolean ship){c.save();c.translate(x,y+(float)Math.sin(t*2)*4);c.rotate((float)Math.sin(t*1.7)*2);if(ship){g.poly(c,0xff4a3431,-79,-26,79,-26,60,3,-58,3);g.line(c,0,-25,0,-135,5,0xff51423b);g.poly(c,0xffe6d5bd,4,-125,4,-45,60,-45);g.rect(c,0,-144,34,20,0xff293039);g.oval(c,9,-139,11,10,Color.WHITE);}else{g.poly(c,0xff603d2e,-86,-20,86,-20,61,23,-60,23);g.poly(c,0xffad784c,-85,-19,84,-19,75,-5,-73,-5);g.line(c,-57,8,57,8,3,0xffd0a16c);}c.restore();}
 static void shark(Stage g,Canvas c,float x,float y,float size,float t){c.save();c.translate(x,y);c.scale(size,size);c.rotate((float)Math.sin(t*3)*3);g.poly(c,0xff587b91,-65,0,-105,-32,-96,0,-105,32);g.oval(c,-82,-27,146,55,0xff5d849b);g.poly(c,0xff496c84,-18,-17,0,-61,23,-19);g.poly(c,0xff4c7188,-6,9,-28,43,25,15);g.oval(c,9,3,53,22,0xffd3e5e9);g.oval(c,43,-13,7,8,0xff1a2e3e);g.poly(c,0xff23384a,40,9,64,5,57,21,30,17);for(int i=0;i<4;i++)g.poly(c,Color.WHITE,36+i*6,10,40+i*6,10,38+i*6,15);c.restore();}
 static void chair(Stage g,Canvas c,float x,float y){g.round(c,x-28,y-100,56,58,8,0xff855943);g.round(c,x-31,y-49,62,12,4,0xffad7952);g.line(c,x-23,y-38,x-25,y,6,0xff573d31);g.line(c,x+23,y-38,x+25,y,6,0xff573d31);}
 static void furniture(Stage g,Canvas c,Scene s,float t){
  if(s.hasProp("chair")||s.move.equals("sit")||s.move.equals("phone"))chair(g,c,180,492);
  if(s.hasProp("table")||s.hasProp("computer")){g.round(c,12,385,110,12,3,0xffb5845d);g.line(c,23,397,23,475,7,0xff604c3e);g.line(c,111,397,111,475,7,0xff604c3e);if(s.hasProp("computer")){g.round(c,30,330,72,48,5,0xff203241);g.rect(c,35,335,62,34,0xff87c5d6);g.line(c,65,378,65,385,5,0xff263542);}}
  if(s.hasProp("bed")){g.round(c,15,420,135,48,8,0xffd6e5e8);g.round(c,22,431,119,33,5,0xff649bb0);g.round(c,20,420,36,19,5,0xfff5e8d6);g.line(c,20,467,20,480,5,0xff634a40);g.line(c,142,467,142,480,5,0xff634a40);}
  if(s.hasProp("door")){g.round(c,276,268,67,164,5,0xff8c5c45);g.rect(c,283,278,53,144,0xffa87655);g.oval(c,292,350,6,6,0xffedc577);}
  if(s.hasProp("lamp")){g.line(c,318,300,318,435,5,0xff495765);g.poly(c,0xfff3cf83,297,314,307,279,329,279,340,314);g.oval(c,299,431,38,7,0xff58616b);}
  if(s.hasProp("trees"))for(int i=0;i<5;i++)tree(g,c,15+i*84,420,.8f+(i%2)*.35f);
  if(s.hasProp("rocks"))for(int i=0;i<5;i++)g.poly(c,0xff7c8585,i*72,505,i*72+14,479,i*72+36,486,i*72+45,505);
  if(s.hasProp("traffic"))for(int i=0;i<4;i++)car(g,c,(i*112+t*24)%448-44,418+i%2*34,.56f+i%2*.08f,new int[]{0xffbb5b57,0xff547fb4,0xffe0b36a,0xff809399}[i],false);
  if(s.hasProp("bus")){g.round(c,6,362,140,70,9,0xffd4a84e);for(int i=0;i<4;i++)g.round(c,15+i*30,374,24,25,3,0xffa4cbd7);g.oval(c,24,418,24,24,0xff25313c);g.oval(c,110,418,24,24,0xff25313c);}
  if(s.hasProp("tank")){g.round(c,210,408,140,29,12,0xff414c3d);g.round(c,220,382,120,30,6,0xff68745a);g.round(c,245,365,58,24,8,0xff536349);g.line(c,295,376,345,369,8,0xff536349);}
  if(s.hasProp("smoke"))for(int i=0;i<7;i++)g.oval(c,245+(float)Math.sin(t+i)*10,385-(t*12+i*25)%170,36+i*4,32+i*4,0x55717879);
  if(s.hasProp("pirate_ship"))boat(g,c,268,325,t,true);
  if(s.hasProp("fish"))for(int i=0;i<5;i++){float x=(i*77+t*10)%360;g.oval(c,x,170+i*43,20,10,0xffe2b464);g.poly(c,0xffe2b464,x,175+i*43,x-9,168+i*43,x-9,182+i*43);}
  if(s.hasProp("bike")){for(int i=0;i<2;i++){g.oval(c,22+i*52,449,34,34,0xff26313b);g.oval(c,27+i*52,454,24,24,0xffc3d3d8);}g.line(c,38,466,67,430,4,0xffd4a75d);g.line(c,67,430,90,466,4,0xffd4a75d);g.line(c,38,466,90,466,4,0xffd4a75d);g.line(c,61,428,73,428,5,0xff273340);}
  for(String a:new String[]{"dog","cat"})if(s.hasProp(a)){float x=43+(float)Math.sin(t)*8;g.oval(c,x,459,44,21,0xffa77952);g.oval(c,x+29,448,22,22,0xffa77952);g.poly(c,0xff694c3b,x+32,452,x+34,440,x+43,451);g.oval(c,x+43,455,4,4,0xff1e2830);g.line(c,x+4,473,x+4,486,4,0xff694c3b);g.line(c,x+32,473,x+32,486,4,0xff694c3b);g.line(c,x,466,x-13,453,4,0xff694c3b);}
 }
 static Scene secondary(Scene s,int index){Scene a=new Scene();a.glasses=false;a.hair=color(s.castHair);a.hairStyle=s.castStyle;a.eyes=color(s.castEyes);a.shirt=0xffaf6990;a.pants=0xff3a4659;a.shoes=0xff263442;a.stature=.92f;a.move="talk";a.mood="happy";
  switch(s.cast){case "zombie":a.skin=0xff83a674;a.hair=0xff485c40;a.hairStyle="spiky";a.shirt=0xff6f7770;a.mood="angry";a.move="attack";break;
  case "pirate":a.skin=0xffd5a176;a.hair=0xff433334;a.beard="full";a.shirt=0xff8e4845;a.move="attack";a.mood="angry";break;
  case "police":case "soldier":a.shirt=s.cast.equals("police")?0xff365d8a:0xff687553;a.hairStyle="short";a.move="walk";break;
  case "monster":a.skin=0xff8d85bd;a.hairStyle="mohawk";a.shirt=0xff59566f;a.move="attack";a.mood="angry";a.build=1.2f;break;
  case "child":a.stature=.72f;a.shirt=0xffe1ae62;a.move="wave";break;
  case "man":a.hairStyle="short";a.shirt=0xff508eaa;break;
  case "girl":case "woman":a.face="oval";a.hairStyle=s.castStyle;a.shoes=s.castHeels?0xffa54469:0xff344251;a.heels=s.castHeels;a.stature=.93f;break;default:break;}
  if(s.move.equals("enter_car")||s.move.equals("exit_car"))a.move=s.move;
  if(s.move.equals("hug"))a.move="hug";
  if(index%2==1)a.stature*=.92f;return a;
 }
 static void scene(Stage g,Canvas c,Scene s,float t,float u){
  furniture(g,c,s,t);custom(g,c,s);
  boolean ocean=s.env.equals("ocean")||s.hasProp("boat"),under=s.env.equals("underwater"),car=s.hasProp("car")||s.move.equals("enter_car")||s.move.equals("exit_car")||s.move.equals("drive");
  float x=s.second?118:180,y=475;
  if(s.move.equals("walk")||s.move.equals("run"))x=65+u*(s.second?195:230);
  if(s.move.equals("phone")||s.move.equals("sit"))x=180;if(s.move.equals("hug"))x=155;
  if(ocean&&s.hasProp("boat")){x=180;y=430+(float)Math.sin(t*2)*4;boat(g,c,180,y+18,t,false);}
  if(under){x=130+u*50;y=377+(float)Math.sin(t*2)*10;}
  if(car){car(g,c,244,487,.95f,0xff6389ae,s.move.equals("enter_car")||s.move.equals("exit_car"));if(s.move.equals("enter_car"))x=65+u*135;if(s.move.equals("exit_car"))x=200-u*135;if(s.move.equals("drive")){x=224;y=443;}}
  if(s.hasProp("shark")){float sx=270-(s.move.equals("fight")?Math.max(0,(float)Math.sin(t*2))*35:0);c.save();c.scale(-1,1,sx,300);shark(g,c,sx,290+(float)Math.sin(t*2)*15,.85f,t);c.restore();}
  if(s.second||!s.cast.equals("none"))for(int i=0;i<s.castCount;i++){Scene a=secondary(s,i);float sx=s.cast.equals("zombie")?Math.max(24,x-65-i*39):s.cast.equals("pirate")?238+i*28:258-i*30;float sy=s.cast.equals("pirate")?320:475;if(s.move.equals("enter_car")){sx=92+u*133;if(u>.82f)continue;}if(s.move.equals("hug"))sx=x+43;g.actor(c,a,sx,sy,t+i*.37f,false);}
  boolean entering=s.move.equals("enter_car")&&u>.82f,exiting=s.move.equals("exit_car")&&u<.12f;
  if(!entering&&!exiting){c.save();if(under){c.rotate(-65,x,y-86);g.actor(c,s,x,y,t,false);}else g.actor(c,s,x,y,t,false);c.restore();}
  if(s.move.equals("drive")&&car){g.round(c,170,403,147,55,10,0x806389ae);g.line(c,174,404,313,404,3,0xff557999);}if(ocean&&s.hasProp("boat")){g.poly(c,0xff8c583b,96,y+7,264,y+7,241,y+31,119,y+31);g.line(c,103,y+10,257,y+10,3,0xffc69160);}
 }
 static float bounded(org.json.JSONObject obj,String key,int fallback){return Math.max(0,Math.min(100,obj.optInt(key,fallback)));}
 static void custom(Stage g,Canvas c,Scene s){
  for(int i=0;i<Math.min(3,s.custom.length());i++){org.json.JSONObject a=s.custom.optJSONObject(i);if(a==null)continue;org.json.JSONArray shapes=a.optJSONArray("shapes");if(shapes==null)continue;float size=Math.max(36,Math.min(234,bounded(a,"size",25)*3.6f));float x=bounded(a,"x",50)*3.6f-size/2,y=bounded(a,"y",65)*6.4f-size/2;
   c.save();c.translate(x,y);c.scale(size/100f,size/100f);c.clipRect(0,0,100,100);
   for(int k=0;k<Math.min(10,shapes.length());k++){org.json.JSONObject p=shapes.optJSONObject(k);if(p==null)continue;String col=p.optString("color");if(!col.matches("#[0-9a-fA-F]{6}"))continue;int color=Color.parseColor(col);float px=bounded(p,"x",10),py=bounded(p,"y",10),w=Math.max(1,bounded(p,"w",35)),h=Math.max(1,bounded(p,"h",35));switch(p.optString("kind")){case "rect":g.round(c,px,py,w,h,2,color);break;case "ellipse":g.oval(c,px,py,w,h,color);break;case "triangle":g.poly(c,color,px+w/2,py,px+w,py+h,px,py+h);break;case "line":g.line(c,px,py,px+w,py+h,3,color);break;default:break;}}
   c.restore();
  }
 }
 static void hair(Stage g,Canvas c,String style,int hair){
  switch(style){
   case "bald":break;case "short":g.round(c,-23,-180,46,16,6,hair);break;
   case "spiky":g.poly(c,hair,-26,-158,-26,-182,-18,-190,-11,-181,-3,-194,5,-181,14,-190,25,-177,24,-157,15,-169,-17,-169);break;
   case "long":case "wavy":g.oval(c,-26,-187,52,28,hair);g.round(c,-25,-176,10,52,5,hair);g.round(c,15,-176,10,52,5,hair);if(style.equals("wavy"))for(int i=0;i<4;i++){g.oval(c,-28,-172+i*12,12,16,hair);g.oval(c,16,-172+i*12,12,16,hair);}break;
   case "bob":g.oval(c,-26,-187,52,30,hair);g.round(c,-25,-177,10,37,5,hair);g.round(c,15,-177,10,37,5,hair);break;
   case "ponytail":case "braid":g.oval(c,-25,-186,50,27,hair);g.oval(c,18,-179,17,27,hair);if(style.equals("braid"))for(int i=0;i<5;i++)g.oval(c,22+i%2*3,-160+i*8,12,12,hair);else g.round(c,23,-170,12,43,6,hair);break;
   case "bun":g.oval(c,-26,-185,52,27,hair);g.oval(c,-12,-202,24,24,hair);break;
   case "curly":case "afro":for(int i=0;i<7;i++)g.oval(c,-31+i*8,-185-(i%3)*5,19,23,hair);if(style.equals("afro")){g.oval(c,-33,-189,66,23,hair);g.oval(c,-33,-176,15,24,hair);g.oval(c,18,-176,15,24,hair);}break;
   case "side":g.poly(c,hair,-25,-168,-25,-182,-6,-191,26,-178,23,-159,15,-170,-10,-166);break;
   case "mohawk":g.poly(c,hair,-13,-176,-7,-195,0,-204,8,-195,14,-176);break;
   case "fade":g.round(c,-23,-178,46,15,7,hair);g.oval(c,-17,-188,34,20,hair);break;
   case "bangs":g.oval(c,-25,-186,50,28,hair);g.poly(c,hair,-24,-173,24,-173,17,-156,7,-165,-2,-155,-10,-165,-20,-158);break;
   default:g.oval(c,-27,-186,54,30,hair);g.oval(c,-26,-176,17,20,hair);g.oval(c,12,-176,13,15,hair);
  }
 }
}
