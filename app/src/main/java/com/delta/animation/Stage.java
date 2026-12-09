package com.delta.animation;
import android.graphics.*;
import android.text.*;
import java.util.List;

final class Stage {
 static final int W=360,H=640;
 final Paint p=new Paint(3); final TextPaint tp=new TextPaint(3);
 int col(String x){return Color.parseColor(x);}
 void rect(Canvas c,float x,float y,float w,float h,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRect(x,y,x+w,y+h,p);}
 void round(Canvas c,float x,float y,float w,float h,float r,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
 void line(Canvas c,float x,float y,float a,float b,float size,int color){p.setColor(color);p.setStrokeWidth(size);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);c.drawLine(x,y,a,b,p);p.setStyle(Paint.Style.FILL);}
 void oval(Canvas c,float x,float y,float w,float h,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawOval(x,y,x+w,y+h,p);}
 void poly(Canvas c,int color,float... q){Path a=new Path();a.moveTo(q[0],q[1]);for(int i=2;i<q.length;i+=2)a.lineTo(q[i],q[i+1]);a.close();p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawPath(a,p);}
 void gradient(Canvas c,int top,int bottom){p.setShader(new LinearGradient(0,0,0,H,top,bottom,Shader.TileMode.CLAMP));c.drawRect(0,0,W,H,p);p.setShader(null);}
 void render(Canvas c,int width,int height,List<Scene> scenes,float time){
  c.save();c.clipRect(0,0,width,height);rect(c,0,0,width,height,0xff141e32);c.scale(width/(float)W,height/(float)H);Scene s=scenes.get(0);float t=Math.max(0,time);
  for(int i=0;i<scenes.size();i++){s=scenes.get(i);if(t<s.seconds||i==scenes.size()-1)break;t-=s.seconds;}t=Math.max(0,Math.min(t,s.seconds-.001f));float u=t/s.seconds;
  c.save();float zoom=s.camera.equals("zoom")?1+u*.16f:s.camera.equals("pan")?1.12f:s.camera.equals("shake")?1.035f:s.camera.equals("tracking")?1.07f:1; c.scale(zoom,zoom,180,360);if(s.camera.equals("pan")||s.camera.equals("tracking"))c.translate((.5f-u)*24,0);if(s.camera.equals("shake"))c.translate((float)Math.sin(t*35)*3,(float)Math.cos(t*31)*2);
  background(c,s,t);
  World.scene(this,c,s,t,u);
  effects(c,s,t);c.restore();
  String subtitle=s.caption();if(s.captions&&!subtitle.isEmpty()){tp.setColor(s.captionColor);tp.setTextSize(s.captionSize);tp.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));StaticLayout sl=StaticLayout.Builder.obtain(subtitle,0,subtitle.length(),tp,320).setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(3).setEllipsize(TextUtils.TruncateAt.END).setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL).build();float y=605-sl.getHeight();round(c,10,y-8,340,sl.getHeight()+16,9,0xc8111827);c.save();c.translate(20,y);sl.draw(c);c.restore();}
  if(s.transition.equals("fade")){float opacity=Math.max(0,1-Math.min(t,s.seconds-t)/.35f);rect(c,0,0,W,H,((int)(opacity*235))<<24);}
  c.restore();
 }
 void background(Canvas c,Scene s,float t){
  if(World.background(this,c,s,t))return;
  int dark=0xff141e32;
  switch(s.env){
   case "beach":gradient(c,s.night?dark:0xff55bce5,0xffffd6a0);oval(c,260,55,49,49,s.night?0xffe1e9fa:0xffffedaa);rect(c,-40,250,450,155,0xff218eab);for(int i=0;i<8;i++){float x=(i*57+t*12)%440-40;line(c,x,290+i%3*26,x+35,290+i%3*26,3,0xff9edee5);}rect(c,-40,405,450,300,0xffdcb77b);line(c,-20,400,390,400,8,0xffe8ddae);for(int i=0;i<6;i++)rect(c,i*70,355,5,50,0xff765136);line(c,-20,361,390,361,6,0xff765136);break;
   case "city":gradient(c,s.night?0xff09152d:0xff5d9bb5,0xffb3bec8);oval(c,275,45,38,38,0xffffe8b3);for(int i=0;i<9;i++){float x=i*47-25;int h=135+(i*83)%210;rect(c,x,405-h,43,h,0xff34465d);for(int j=0;j<h/25-1;j++)for(int k=0;k<2;k++)rect(c,x+6+k*19,415-h+j*25,12,16,(j+i+k)%3==0?0xffffca65:0xff7299b4);}rect(c,-30,405,420,65,0xff737f8b);rect(c,-30,470,420,240,0xff303a48);for(int i=0;i<7;i++)rect(c,i*70,530,43,5,0xffe5d6aa);break;
   case "forest":gradient(c,s.night?dark:0xff87bec5,0xffa8cba2);poly(c,0xff598777,-50,415,65,195,170,420,245,210,410,420);for(int i=0;i<7;i++){int x=i*67-18;rect(c,x,245,14,192,0xff6b5240);for(int j=0;j<3;j++)poly(c,0xff285f53,x-40,330-j*55,x+7,230-j*55,x+53,330-j*55);}rect(c,-30,430,420,250,0xff5e8557);poly(c,0xffb9a17c,140,430,205,430,350,640,20,640);break;
   case "mars":case "desert":gradient(c,s.night?dark:0xffb45237,0xffffb16d);oval(c,240,48,50,50,0xffffdeb0);poly(c,0xffa94a37,-20,405,90,200,170,340,250,190,410,410);rect(c,-40,415,440,280,0xffb76b41);if(s.env.equals("mars")){oval(c,220,317,125,175,0xffe2e8ee);rect(c,240,397,85,69,0xffb7c8d9);round(c,267,410,29,44,4,0xff459ad2);}else{rect(c,22,295,110,130,0xff875036);rect(c,15,282,123,18,0xff633b2c);rect(c,60,350,33,75,0xff3f2d2c);}for(int i=0;i<10;i++)oval(c,i*43%360,485+i*17%110,20,6,0xff8e4934);break;
   default:gradient(c,0xff26364e,0xff43536c);rect(c,-30,432,420,250,0xff8d6145);rect(c,230,62,102,151,0xff141e2e);rect(c,237,69,88,137,s.night?0xff203b64:0xff81c4e7);line(c,281,70,281,205,4,0xff152438);line(c,237,137,325,137,4,0xff152438);poly(c,0x24f7e1b5,237,207,325,207,210,432,65,432);rect(c,21,155,116,8,0xffb27a50);for(int i=0;i<5;i++)rect(c,25+i*13,119+i%2*9,10,36-i%2*9,new int[]{0xffd8694e,0xffe7b749,0xff4a9eb3,0xff57aa82,0xffad81c9}[i]);if(s.env.equals("lab")){rect(c,23,340,106,65,0xff141b28);for(int i=0;i<5;i++)rect(c,31,348+i*10,20+i*11,4,0xff50cfb4);rect(c,12,407,125,12,0xffa47755);rect(c,20,419,8,50,0xff2b3441);}else{round(c,16,365,99,66,8,0xff607e8a);round(c,9,395,113,48,7,0xff4a6575);}break;
  }
 }
 void limb(Canvas c,float x,float y,float ex,float ey,float hx,float hy,int color){line(c,x,y,ex,ey,13,0xff20242c);line(c,ex,ey,hx,hy,13,0xff20242c);line(c,x,y,ex,ey,8,color);line(c,ex,ey,hx,hy,8,color);}
 void actor(Canvas c,Scene s,float x,float y,float t,boolean other){
  String m=other?"talk":s.move;boolean run=m.equals("run"),walk=m.equals("walk"),stride=run||walk,swim=m.equals("swim")||m.equals("dive"),seated=m.equals("sit")||m.equals("phone")&&s.hasProp("chair")||m.equals("row")||m.equals("drive")||m.equals("enter_car")&&t>s.seconds*.65f||m.equals("exit_car")&&t<s.seconds*.3f;
  float phase=t*(run?12:walk?6.6f:swim?5.5f:4.2f),sw=(float)Math.sin(phase),cw=(float)Math.cos(phase);
  float jump=m.equals("jump")?Math.max(0,(float)Math.sin(t*3))*55:0,bob=stride?Math.abs(sw)*(run?8:3):swim?(float)Math.sin(t*2)*4:0;
  if(!swim)oval(c,x-30,y-3,60,10,0x35000000);c.save();c.translate(x,y-jump-bob);c.scale(s.build*(other?.85f:1),s.stature*(other?.85f:1));
  if(run)c.rotate(9,0,-66);if(swim)c.rotate(12*sw,0,-66);if(m.equals("fall"))c.rotate(Math.min(85,t*60),0,-20);
  if(seated)c.translate(0,22);if(m.equals("crouch"))c.translate(0,22);if(m.equals("dance")){c.translate(sw*12,-Math.abs(sw)*10);c.rotate(sw*10,0,-70);}
  int ink=0xff242b32,skin=s.skin,shirt=s.shirt,hair=s.hair,pants=s.pants;
  if(s.hasProp("scuba")){round(c,-30,-116,23,54,9,0xff293a49);round(c,-27,-113,16,48,7,0xffaebac2);rect(c,-27,-100,16,5,0xffe6c45b);shirt=0xff233a50;pants=0xff243949;}
  float[] endX={-12,12},endY={-5,-5};
  for(int k=0;k<2;k++){
   float hip=k==0?-9:9,a=phase+k*(float)Math.PI,knee=hip,ky=-34,fx=hip,fy=-5;
   if(stride||swim){float hipAngle=(float)Math.sin(a)*(run?48:walk?29:22),bend=Math.max(0,(float)Math.cos(a))*(run?65:walk?35:25);float angle=(float)Math.toRadians(hipAngle),kangle=(float)Math.toRadians(hipAngle-bend);knee=hip+33*(float)Math.sin(angle);ky=-66+33*(float)Math.cos(angle);fx=knee+31*(float)Math.sin(kangle);fy=ky+31*(float)Math.cos(kangle);}
   if(seated){knee=hip+29;ky=-57;fx=knee;fy=-23;}else if(m.equals("crouch")){knee=hip+(k==0?-19:19);ky=-36;fx=hip+(k==0?-8:8);fy=-12;}else if(m.equals("jump")){knee=hip+(k==0?-12:16);ky=-40;fx=hip;fy=-22;}
   limb(c,hip,-66,knee,ky,fx,fy,pants);endX[k]=fx;endY[k]=fy;
   if(s.heels){poly(c,s.shoes,fx-7,fy-6,fx+8,fy-2,fx+12,fy+2,fx-7,fy+1);line(c,fx-6,fy,fx-6,fy+8,3,s.shoes);}else{round(c,fx-8,fy-3,19,9,4,ink);round(c,fx-7,fy-2,16,6,3,s.shoes);}if(s.hasProp("scuba"))poly(c,0xffe4bc4d,fx-5,fy,fx+18,fy-2,fx+25,fy+8,fx-7,fy+7);
  }
  float lx=-28,ly=-73,rx=29,ry=-73;
  if(stride){lx=-24-sw*(run?29:20);rx=24+sw*(run?29:20);ly=-82-cw*10;ry=-82+cw*10;}
  else if(swim){lx=-35+sw*22;ly=-112-cw*30;rx=35-sw*22;ry=-112+cw*30;}
  else if(m.equals("row")){lx=-33+sw*14;rx=34+sw*14;ly=-86+cw*10;ry=-85-cw*10;}
  else if(m.equals("fight")||m.equals("attack")){lx=-36+Math.max(0,sw)*17;ly=-135+cw*7;rx=31+Math.max(0,cw)*25;ry=-118+sw*12;}
  else if(m.equals("phone")){lx=-14;ly=-89;rx=18;ry=-91+(float)Math.sin(t*8)*2;}
  else if(m.equals("drive")){lx=-30;ly=-103;rx=29;ry=-104;}
  else if(m.equals("hug")){lx=-37;ly=-108;rx=43;ry=-108;}
  else if(m.equals("enter_car")||m.equals("exit_car")){lx=-27;ly=-92;rx=44;ry=-101;}
  else if(m.equals("talk")){rx=32+sw*8;ry=-100+cw*9;}
  else if(m.equals("point")){rx=54;ry=-111;}
  else if(m.equals("wave")){rx=39+sw*12;ry=-149;}
  else if(m.equals("dance")){lx=-45;ly=-110+sw*29;rx=45;ry=-110-sw*29;}
  else if(m.equals("cry")){rx=17;ry=-144;}
  else if(m.equals("jump")){lx=-39;ly=-138;rx=39;ry=-138;}
  if(m.equals("row")){line(c,lx-36,ly-24,rx+40,ry+72,5,0xff8a6040);poly(c,0xffb98a53,rx+31,ry+56,rx+43,ry+58,rx+56,ry+82,rx+41,ry+91);}
  limb(c,-19,-110,(lx-19)/2-5,(-110+ly)/2+7,lx,ly,shirt);limb(c,19,-110,(rx+19)/2+5,(-110+ry)/2+7,rx,ry,shirt);
  oval(c,lx-5,ly-5,10,10,skin);oval(c,rx-5,ry-5,10,10,skin);
  round(c,-21,-117,42,55,9,ink);round(c,-18,-114,36,49,7,shirt);rect(c,-17,-97,34,4,0x25ffffff);rect(c,-17,-84,34,3,0x15ffffff);
  if(s.hasProp("bag")){round(c,-31,-101,16,27,4,0xff8a5a43);line(c,-23,-114,16,-70,3,0xff8a5a43);}
  if(s.hasProp("umbrella")){line(c,rx,ry,rx,-213,3,0xff4b5662);poly(c,0xffb35d65,rx-45,-199,rx-28,-216,rx,-224,rx+28,-216,rx+45,-199);}
  if(s.hasProp("sword")){line(c,rx,ry,rx+22,ry-46,6,0xffd0dbe0);line(c,rx-6,ry-7,rx+10,ry+2,4,0xff9a7744);}
  if(s.hasProp("shield")){oval(c,lx-17,ly-24,30,44,0xffa6b3bc);oval(c,lx-12,ly-19,20,34,0xff5d7b91);}
  if(s.hasProp("book")){round(c,rx-11,ry-12,20,25,2,0xff825d9d);line(c,rx-7,ry-7,rx+5,ry-7,2,0xffe4d8c8);}
  if(s.hasProp("flower")){line(c,rx,ry+5,rx,ry-25,3,0xff4c8258);for(int k=0;k<3;k++)oval(c,rx-10+k*6,ry-29-k%2*4,11,11,0xffd77b89);}
  if(m.equals("phone")||s.hasProp("phone")){c.save();c.rotate(-15,rx,ry);round(c,rx-7,ry-14,13,22,3,ink);round(c,rx-5,ry-12,9,17,2,0xff7cc3e2);c.restore();}
  if(m.equals("look"))c.rotate(sw*9,0,-150);
  float fw=s.face.equals("oval")?21:s.face.equals("square")?25:24,fr=s.face.equals("square")?8:18;
  round(c,-fw,-175,fw*2,58,fr,ink);round(c,-fw+3,-172,fw*2-6,52,Math.max(5,fr-3),skin);
  World.hair(this,c,s.hairStyle,hair);
  float blink=(t%4.2f>.0f&&t%4.2f<.11f)?1:6;oval(c,-13,-152,6,blink,s.eyes);oval(c,7,-152,6,blink,s.eyes);if(blink>2){oval(c,-11,-151,3,4,ink);oval(c,9,-151,3,4,ink);}
  if(s.glasses){p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawRoundRect(-18,-156,-2,-143,4,4,p);c.drawRoundRect(2,-156,18,-143,4,4,p);p.setStyle(Paint.Style.FILL);line(c,-2,-150,2,-150,2,ink);}
  if(!s.beard.equals("none")){if(s.beard.equals("full"))round(c,-15,-138,30,18,8,hair);else if(s.beard.equals("goatee"))round(c,-5,-133,10,12,4,hair);else{oval(c,-12,-141,12,5,hair);oval(c,0,-141,12,5,hair);}}
  if(s.hasProp("scuba")){round(c,-20,-158,40,18,7,0xff273b4d);round(c,-17,-155,34,12,5,0xff84c9d7);line(c,-1,-155,-1,-143,2,ink);oval(c,-8,-140,16,9,0xff354b58);line(c,-5,-136,-27,-110,4,0xff516c76);}
  else{if(s.mood.equals("angry")||m.equals("attack")){line(c,-15,-159,-3,-155,2,ink);line(c,3,-155,15,-159,2,ink);}float mouth=s.mouth==null||s.mouth.length==0?-1:s.mouth[Math.min(s.mouth.length-1,Math.max(0,(int)(t*30)))];if(mouth>=0)oval(c,-5,-137-mouth*4,10,2+mouth*9,ink);else if(s.mood.equals("scared")||m.equals("talk")&&Math.sin(t*13)>.05)oval(c,-5,-139,10,9,ink);else{p.setColor(ink);p.setStrokeWidth(2);p.setStyle(Paint.Style.STROKE);c.drawArc(-7,-141,7,-130,s.mood.equals("sad")?190:10,160,false,p);p.setStyle(Paint.Style.FILL);}}
  if(m.equals("cry")){oval(c,-15,-145+(t*22)%13,4,8,0xff63c5ef);oval(c,11,-145+(t*22+5)%13,4,8,0xff63c5ef);}c.restore();
 }
 void effects(Canvas c,Scene s,float t){
  if(s.weather.equals("rain")||s.weather.equals("snow"))for(int i=0;i<80;i++){float x=(i*83+360-(t*12)%360)%360,y=(i*113+t*(s.weather.equals("rain")?240:35))%640;if(s.weather.equals("rain"))line(c,x,y,x-5,y+18,1,0x779fdcf1);else oval(c,x,y,3,3,0xccffffff);}
  if(s.weather.equals("fog"))for(int i=0;i<5;i++)oval(c,(i*105+t*9)%470-100,150+i*80,200,48,0x337faac1);
  if(s.weather.equals("fire"))for(int i=0;i<7;i++){float x=24+i*48,h=18+12*(float)Math.sin(t*9+i);poly(c,0xffef6a25,x-12,404,x,370-h,x+15,404);poly(c,0xffffcf55,x-5,404,x+2,386-h*.4f,x+7,404);oval(c,x-10,340-h-t*3,35,25,0x55464a50);}
 }
}
