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
  for(Scene a:scenes){s=a;if(t<a.seconds)break;t-=a.seconds;}t=Math.min(t,s.seconds-.001f);float u=t/s.seconds;
  c.save();float zoom=s.camera.equals("zoom")?1+u*.16f:s.camera.equals("pan")?1.12f:s.camera.equals("shake")?1.035f:1; c.scale(zoom,zoom,180,360);if(s.camera.equals("pan"))c.translate((u-.5f)*28,0);if(s.camera.equals("shake"))c.translate((float)Math.sin(t*35)*3,(float)Math.cos(t*31)*2);
  background(c,s,t);
  float x=s.second?118:180;if(s.move.equals("walk")||s.move.equals("run"))x=65+u*(s.second?95:230);
  actor(c,s,x,475,t,false);if(s.second)actor(c,s,255,475,t+.7f,true);
  effects(c,s,t);c.restore();
  String subtitle=s.caption();if(s.captions&&!subtitle.isEmpty()){tp.setColor(s.captionColor);tp.setTextSize(s.captionSize);tp.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));StaticLayout sl=StaticLayout.Builder.obtain(subtitle,0,subtitle.length(),tp,320).setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(3).setEllipsize(TextUtils.TruncateAt.END).setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL).build();float y=605-sl.getHeight();round(c,10,y-8,340,sl.getHeight()+16,9,0xc8111827);c.save();c.translate(20,y);sl.draw(c);c.restore();}
  if(s.transition.equals("fade")){float opacity=Math.max(0,1-Math.min(t,s.seconds-t)/.35f);rect(c,0,0,W,H,((int)(opacity*235))<<24);}
  c.restore();
 }
 void background(Canvas c,Scene s,float t){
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
  String m=other?"talk":s.move;float phase=t*(m.equals("run")?12:7);float sw=(float)Math.sin(phase);boolean walking=m.equals("walk")||m.equals("run");
  float jump=m.equals("jump")?Math.abs((float)Math.sin(t*2.7))*55:0;float bob=walking?Math.abs(sw)*5:0;
  oval(c,x-30,y-3,60,10,0x45000000);c.save();c.translate(x,y-jump-bob);c.scale(other?.85f:1,other?.85f:1);
  if(m.equals("fall")){c.translate(0,-12);c.rotate(Math.min(85,t*60),0,-20);}
  if(m.equals("sit"))c.translate(0,20);if(m.equals("dance")){c.translate((float)Math.sin(t*5)*13,-Math.abs((float)Math.sin(t*5))*12);c.rotate((float)Math.sin(t*5)*9,0,-70);}
  int ink=0xff22252c,skin=other?0xffffe1c2:s.skin,shirt=other?0xffc64b67:s.shirt,hair=other?0xff492b34:s.hair;
  float l=walking||m.equals("dance")?sw*24:0,r=-l;float ly=walking?Math.max(0,sw)*11:0,ry=walking?Math.max(0,-sw)*11:0;
  if(m.equals("sit")){limb(c,-9,-66,12,-38,12,-18,s.pants);limb(c,9,-66,30,-38,30,-18,s.pants);}else{limb(c,-9,-66,-10+l*.45f,-35,-12+l,-6-ly,s.pants);limb(c,9,-66,10+r*.45f,-35,12+r,-6-ry,s.pants);}
  float footX=m.equals("sit")?24:0,footY=m.equals("sit")?-12:0;round(c,-21+l+footX,-9-ly+footY,20,9,4,ink);round(c,4+r+footX,-9-ry+footY,20,9,4,ink);round(c,-19+l+footX,-8-ly+footY,16,5,3,0xffe8edf0);round(c,6+r+footX,-8-ry+footY,16,5,3,0xffe8edf0);
  float hx=29,hy=-70; if(m.equals("talk")){hx=32+(float)Math.sin(t*3)*6;hy=-100+(float)Math.cos(t*4)*9;}else if(m.equals("point")){hx=52;hy=-108;}else if(m.equals("wave")){hx=39+(float)Math.sin(t*9)*9;hy=-149;}else if(m.equals("dance")){hx=48;hy=-105+(float)Math.sin(t*5)*38;}else if(m.equals("cry")){hx=17;hy=-144;}else if(m.equals("jump")){hx=35;hy=-141;}else if(walking){hx=27-sw*17;hy=-74+Math.abs(sw)*9;}
  limb(c,-19,-110,-29,-89,-29+(walking?sw*15:0),-71,shirt);limb(c,19,-110,29,-91,hx,hy,shirt);oval(c,hx-6,hy-6,12,12,ink);oval(c,hx-4,hy-4,8,8,skin);
  round(c,-21,-117,42,55,9,ink);round(c,-18,-114,36,49,7,shirt);rect(c,-18,-96,36,6,0xfff1bc61);rect(c,-18,-85,36,5,0xfff1bc61);
  if(other)round(c,-28,-173,56,66,18,hair);
  round(c,-24,-175,48,58,18,ink);round(c,-21,-172,42,52,15,skin);
  if(!other&&s.hairStyle.equals("short"))round(c,-23,-180,46,16,6,hair);
  else if(!other&&s.hairStyle.equals("spiky"))poly(c,hair,-26,-158,-26,-182,-18,-190,-11,-181,-3,-194,5,-181,14,-190,25,-177,24,-157,15,-169,-17,-169);
  else if(!other&&s.hairStyle.equals("bald")){}
  else{oval(c,-27,-186,54,30,hair);oval(c,-26,-176,17,20,hair);oval(c,12,-176,13,15,hair);}
  oval(c,-13,-152,5,6,ink);oval(c,8,-152,5,6,ink);
  if(s.glasses&&!other){p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawRoundRect(-18,-156,-2,-143,4,4,p);c.drawRoundRect(2,-156,18,-143,4,4,p);p.setStyle(Paint.Style.FILL);line(c,-2,-150,2,-150,2,ink);}
  if(s.mood.equals("angry")){line(c,-15,-159,-3,-155,2,ink);line(c,3,-155,15,-159,2,ink);}float mouth=s.mouth==null?-1:s.mouth[Math.min(s.mouth.length-1,Math.max(0,(int)(t*30)))];if(!other&&mouth>=0){oval(c,-5,-137-mouth*4,10,2+mouth*9,ink);}else if(s.mood.equals("scared")||m.equals("talk")&&Math.sin(t*13)>.05)oval(c,-5,-139,10,9,ink);else{p.setColor(ink);p.setStrokeWidth(2);p.setStyle(Paint.Style.STROKE);c.drawArc(-7,-141,7,-130,s.mood.equals("sad")?190:10,160,false,p);p.setStyle(Paint.Style.FILL);}if(m.equals("cry")){oval(c,-15,-145+(t*22)%13,4,8,0xff63c5ef);oval(c,11,-145+(t*22+5)%13,4,8,0xff63c5ef);}c.restore();
 }
 void effects(Canvas c,Scene s,float t){
  if(s.weather.equals("rain")||s.weather.equals("snow"))for(int i=0;i<80;i++){float x=(i*83+360-(t*12)%360)%360,y=(i*113+t*(s.weather.equals("rain")?240:35))%640;if(s.weather.equals("rain"))line(c,x,y,x-5,y+18,1,0x779fdcf1);else oval(c,x,y,3,3,0xccffffff);}
  if(s.weather.equals("fog"))for(int i=0;i<5;i++)oval(c,(i*105+t*9)%470-100,150+i*80,200,48,0x337faac1);
  if(s.weather.equals("fire"))for(int i=0;i<7;i++){float x=24+i*48,h=18+12*(float)Math.sin(t*9+i);poly(c,0xffef6a25,x-12,404,x,370-h,x+15,404);poly(c,0xffffcf55,x-5,404,x+2,386-h*.4f,x+7,404);oval(c,x-10,340-h-t*3,35,25,0x55464a50);}
 }
}
