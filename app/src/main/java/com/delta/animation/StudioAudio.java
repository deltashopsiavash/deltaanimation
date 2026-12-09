package com.delta.animation;

import android.media.*;
import android.os.SystemClock;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.function.IntConsumer;

/** Original synthesized ambience plus server narration, encoded to AAC on device. */
final class StudioAudio {
 static final int RATE=22050;
 static short[] readWav(byte[] data)throws IOException {
  if(data.length<44)throw new IOException("WAV header");
  ByteBuffer b=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
  int rate=0,channels=0,bits=0,format=0,start=-1,len=0;
  if(b.getInt(0)!=0x46464952||b.getInt(8)!=0x45564157)throw new IOException("Not WAV");
  for(int p=12;p+8<=data.length;){
   int id=b.getInt(p),n=b.getInt(p+4);if(n<0||n>data.length-p-8)throw new IOException("Invalid WAV chunk");
   if(id==0x20746d66&&n>=16){format=b.getShort(p+8)&65535;channels=b.getShort(p+10)&65535;rate=b.getInt(p+12);bits=b.getShort(p+22)&65535;}
   if(id==0x61746164){start=p+8;len=n;break;}p+=8+n+(n&1);
  }
  if(format!=1||bits!=16||channels<1||channels>2||rate<8000||rate>96000||start<0)throw new IOException("Unsupported WAV format");
  int count=len/(channels*2);if(count==0)throw new IOException("Empty audio");
  int size=(int)((long)count*RATE/rate);if(size>RATE*30)throw new IOException("گفتار بیشتر از ۳۰ ثانیه؛ صحنه را تقسیم کنید");
  short[] out=new short[size];for(int i=0;i<size;i++){int index=Math.min(count-1,(int)((long)i*rate/RATE));int v=b.getShort(start+index*channels*2);if(channels==2)v=(v+b.getShort(start+index*channels*2+2))/2;out[i]=(short)v;}return out;
 }
 static short[] mix(Scene s,short[] speech){
  int size=s.seconds*RATE;short[] out=new short[size];s.mouth=new float[s.seconds*30];Random rng=new Random(31);
  String fx=s.sound.equals("auto")?(s.weather.equals("rain")?"rain":s.move.equals("walk")||s.move.equals("run")?"steps":(s.env.equals("beach")||s.env.equals("ocean")||s.env.equals("underwater")||s.move.equals("row"))?"waves":s.weather.equals("fire")?"fire":"none"):s.sound;
  double low=0;
  for(int i=0;i<size;i++){double t=i/(double)RATE,noise=rng.nextDouble()*2-1;low=.94*low+.06*noise;double effect=0;
   switch(fx){case "rain":effect=noise*950+low*1800;break;case "waves":effect=low*6500*(.4+.6*Math.pow(Math.sin(t*.9),2));break;case "wind":effect=low*4500*(.5+.5*Math.sin(t*1.7));break;case "fire":effect=low*2200+(rng.nextInt(160)==0?noise*5000:0);break;case "steps":double phase=t%(s.move.equals("run")?.30:.48);effect=Math.exp(-phase*34)*(Math.sin(t*2*Math.PI*95)*1800+noise*1600);break;case "music":double fade=Math.min(1,Math.min(t*2,(s.seconds-t)*2));effect=fade*(Math.sin(t*2*Math.PI*220)+.45*Math.sin(t*2*Math.PI*330)+.25*Math.sin(t*2*Math.PI*440))*380;break;default:break;}
   int spoken=i<speech.length?speech[i]:0;int frame=Math.min(s.mouth.length-1,(int)(i*30L/RATE));s.mouth[frame]=Math.max(s.mouth[frame],Math.min(1,Math.abs(spoken)/12000f));out[i]=(short)Math.max(-32768,Math.min(32767,spoken*(s.voiceVolume/100.0)+effect*(s.fxVolume/50.0)));
  }return out;
 }
 static void writeEffectPreview(Scene scene,File target)throws Exception{
  Scene s=Scene.read(scene.json());s.seconds=4;short[] pcm=mix(s,new short[0]);ByteBuffer bytes=ByteBuffer.allocate(44+pcm.length*2).order(ByteOrder.LITTLE_ENDIAN);
  bytes.putInt(0x46464952).putInt(36+pcm.length*2).putInt(0x45564157).putInt(0x20746d66).putInt(16).putShort((short)1).putShort((short)1).putInt(RATE).putInt(RATE*2).putShort((short)2).putShort((short)16).putInt(0x61746164).putInt(pcm.length*2);for(short sample:pcm)bytes.putShort(sample);
  try(FileOutputStream out=new FileOutputStream(target)){out.write(bytes.array());}
 }
 static void prepare(List<Scene> scenes,String base,String token,File target,IntConsumer progress)throws Exception{
  MediaCodec encoder=MediaCodec.createEncoderByType("audio/mp4a-latm");MediaMuxer mux=null;boolean started=false,muxStarted=false;int track=-1;
  try{
   MediaFormat fmt=MediaFormat.createAudioFormat("audio/mp4a-latm",RATE,1);fmt.setInteger(MediaFormat.KEY_AAC_PROFILE,MediaCodecInfo.CodecProfileLevel.AACObjectLC);fmt.setInteger(MediaFormat.KEY_BIT_RATE,64000);encoder.configure(fmt,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);encoder.start();started=true;
   mux=new MediaMuxer(target.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();long samples=0;int index=0,position=0;short[] pcm=null;boolean sentEnd=false,done=false;long last=SystemClock.elapsedRealtime();
   while(!done){
    if(!sentEnd&&pcm==null&&index<scenes.size()){
     Scene s=scenes.get(index);short[] speech=new short[0];if(s.narration&&!s.speech().trim().isEmpty()){speech=readWav(StudioApi.speech(base,token,s.speech(),s.voice,s.voiceMood));s.seconds=Math.max(s.seconds,(speech.length+RATE-1)/RATE);}
     pcm=mix(s,speech);position=0;index++;progress.accept(index*20/scenes.size());last=SystemClock.elapsedRealtime();
    }
    if(!sentEnd){int in=encoder.dequeueInputBuffer(10000);if(in>=0){ByteBuffer buffer=encoder.getInputBuffer(in);if(buffer==null)throw new IOException("AAC input missing");buffer.clear();buffer.order(ByteOrder.LITTLE_ENDIAN);if(pcm==null){encoder.queueInputBuffer(in,0,0,samples*1000000/RATE,MediaCodec.BUFFER_FLAG_END_OF_STREAM);sentEnd=true;}else{int n=Math.min(buffer.remaining()/2,pcm.length-position);if(n<=0)throw new IOException("AAC input capacity");for(int k=0;k<n;k++)buffer.putShort(pcm[position+k]);encoder.queueInputBuffer(in,0,n*2,samples*1000000/RATE,0);samples+=n;position+=n;if(position==pcm.length)pcm=null;}last=SystemClock.elapsedRealtime();}}
    int o=encoder.dequeueOutputBuffer(info,10000);
    if(o==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){if(muxStarted)throw new IOException("AAC format changed");track=mux.addTrack(encoder.getOutputFormat());mux.start();muxStarted=true;last=SystemClock.elapsedRealtime();}
    else if(o>=0){ByteBuffer out=encoder.getOutputBuffer(o);if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){if(!muxStarted||out==null)throw new IOException("AAC output missing");out.position(info.offset);out.limit(info.offset+info.size);mux.writeSampleData(track,out,info);}done=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;encoder.releaseOutputBuffer(o,false);last=SystemClock.elapsedRealtime();}
    if(SystemClock.elapsedRealtime()-last>30000)throw new IOException("AAC timeout");
   }
   if(!muxStarted)throw new IOException("AAC not produced");mux.stop();muxStarted=false;
  }finally{if(started)try{encoder.stop();}catch(Exception ignored){}encoder.release();if(mux!=null)mux.release();}
 }
 static void combine(File video,File audio,File output,long durationUs)throws IOException{
  MediaExtractor v=new MediaExtractor(),a=new MediaExtractor();MediaMuxer m=null;boolean running=false;
  try{v.setDataSource(video.getAbsolutePath());a.setDataSource(audio.getAbsolutePath());int vi=find(v,"video/"),ai=find(a,"audio/");v.selectTrack(vi);a.selectTrack(ai);m=new MediaMuxer(output.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);int vt=m.addTrack(v.getTrackFormat(vi)),at=m.addTrack(a.getTrackFormat(ai));m.start();running=true;ByteBuffer b=ByteBuffer.allocateDirect(4*1024*1024);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
   while(true){long x=v.getSampleTime(),y=a.getSampleTime();if(y>=durationUs)y=-1;if(x<0&&y<0)break;boolean takeVideo=x>=0&&(y<0||x<=y);MediaExtractor e=takeVideo?v:a;b.clear();int n=e.readSampleData(b,0);if(n<0)throw new IOException("Track ended unexpectedly");info.set(0,n,e.getSampleTime(),(e.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_SYNC)!=0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);m.writeSampleData(takeVideo?vt:at,b,info);e.advance();}
   m.stop();running=false;
  }finally{v.release();a.release();if(m!=null){if(running)try{m.stop();}catch(Exception ignored){}m.release();}}
 }
 static int find(MediaExtractor e,String type)throws IOException{for(int i=0;i<e.getTrackCount();i++){String mime=e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.startsWith(type))return i;}throw new IOException("Missing "+type+" track");}
}
