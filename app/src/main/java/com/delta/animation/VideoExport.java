package com.delta.animation;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.opengl.*;
import android.os.*;
import android.provider.MediaStore;
import android.view.Surface;
import java.io.*;
import java.nio.*;
import java.util.List;
import java.util.function.IntConsumer;
import static android.opengl.GLES20.*;

final class VideoExport {
 static Uri write(Context ctx,List<Scene> scenes,int w,int h,IntConsumer progress)throws Exception{
  return write(ctx,scenes,w,h,false,"","",progress);
 }
 static Uri write(Context ctx,List<Scene> scenes,int w,int h,boolean audio,String base,String token,IntConsumer progress)throws Exception{
  File file=File.createTempFile("delta-", ".mp4",ctx.getCacheDir());
  File voice=null,combined=null;
  MediaCodec codec=null;MediaMuxer mux=null;GL gl=null;Surface surface=null;Bitmap bitmap=null;boolean started=false;
  try{
   if(audio){voice=File.createTempFile("delta-audio-", ".m4a",ctx.getCacheDir());StudioAudio.prepare(scenes,base,token,voice,progress);}
   MediaFormat fmt=MediaFormat.createVideoFormat("video/avc",w,h);fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);fmt.setInteger(MediaFormat.KEY_BIT_RATE,w>=1080?8000000:4000000);fmt.setInteger(MediaFormat.KEY_FRAME_RATE,30);fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
   codec=MediaCodec.createEncoderByType("video/avc");codec.configure(fmt,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);surface=codec.createInputSurface();gl=new GL(surface,w,h);codec.start();started=true;
   mux=new MediaMuxer(file.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);Drain drain=new Drain(codec,mux);
   bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(bitmap);Stage stage=new Stage();int count=Scene.total(scenes)*30;
   for(int i=0;i<count;i++){drain.run(false);stage.render(c,w,h,scenes,i/30f);gl.draw(bitmap,i*1000000000L/30);if(i%15==0)progress.accept((audio?20:0)+i*(audio?70:95)/count);}
   codec.signalEndOfInputStream();drain.run(true);if(!drain.started)throw new IOException("Encoder did not produce video");mux.stop();mux.release();mux=null;codec.stop();started=false;progress.accept(92);
   File source=file;if(audio){combined=File.createTempFile("delta-mixed-", ".mp4",ctx.getCacheDir());StudioAudio.combine(file,voice,combined,Scene.total(scenes)*1000000L);source=combined;}progress.accept(97);
   ContentValues v=new ContentValues();v.put(MediaStore.Video.Media.DISPLAY_NAME,"Delta_"+System.currentTimeMillis()+".mp4");v.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");v.put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/DeltaAnimation");v.put(MediaStore.Video.Media.IS_PENDING,1);
   ContentResolver cr=ctx.getContentResolver();Uri uri=cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,v);if(uri==null)throw new IOException("Cannot create gallery file");
   try{try(InputStream in=new FileInputStream(source);OutputStream out=cr.openOutputStream(uri)){if(out==null)throw new IOException("Cannot open gallery file");byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}v.clear();v.put(MediaStore.Video.Media.IS_PENDING,0);cr.update(uri,v,null,null);}catch(Exception e){cr.delete(uri,null,null);throw e;}progress.accept(100);return uri;
  }finally{if(bitmap!=null)bitmap.recycle();if(gl!=null)gl.close();if(surface!=null)surface.release();if(codec!=null){if(started)try{codec.stop();}catch(Exception ignored){}codec.release();}if(mux!=null)try{mux.release();}catch(Exception ignored){}file.delete();if(voice!=null)voice.delete();if(combined!=null)combined.delete();}
 }
 static class Drain {
  final MediaCodec c;final MediaMuxer m;int track=-1;boolean started=false;
  Drain(MediaCodec c,MediaMuxer m){this.c=c;this.m=m;}
  void run(boolean eos)throws IOException{MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();long deadline=SystemClock.elapsedRealtime()+30000;
   while(true){int i=c.dequeueOutputBuffer(info,eos?10000:0);if(i==MediaCodec.INFO_TRY_AGAIN_LATER){if(!eos)return;if(SystemClock.elapsedRealtime()>deadline)throw new IOException("Encoder timeout");continue;}
    if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){if(started)throw new IOException("Unexpected format change");track=m.addTrack(c.getOutputFormat());m.start();started=true;continue;}
    if(i<0)continue;ByteBuffer b=c.getOutputBuffer(i);if(b!=null&&info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){if(!started)throw new IOException("No track");b.position(info.offset);b.limit(info.offset+info.size);m.writeSampleData(track,b,info);}boolean end=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;c.releaseOutputBuffer(i,false);if(end)return;
   }
  }
 }
 static class GL {
  EGLDisplay display=EGL14.EGL_NO_DISPLAY;EGLContext context=EGL14.EGL_NO_CONTEXT;EGLSurface window=EGL14.EGL_NO_SURFACE;int program,tex;boolean allocated=false;final int w,h;FloatBuffer coords;
  GL(Surface surface,int w,int h)throws IOException{this.w=w;this.h=h;try{
   display=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);int[] version=new int[2];if(!EGL14.eglInitialize(display,version,0,version,1))throw new IOException("EGL initialize");
   int[] attr={EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_RENDERABLE_TYPE,4,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_WINDOW_BIT,0x3142,1,EGL14.EGL_NONE};EGLConfig[] configs=new EGLConfig[1];int[] n=new int[1];
   if(!EGL14.eglChooseConfig(display,attr,0,configs,0,1,n,0)||n[0]==0)throw new IOException("No encoder EGL config");
   context=EGL14.eglCreateContext(display,configs[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE},0);window=EGL14.eglCreateWindowSurface(display,configs[0],surface,new int[]{EGL14.EGL_NONE},0);
   if(!EGL14.eglMakeCurrent(display,window,window,context))throw new IOException("EGL make current");
   int vs=shader(GL_VERTEX_SHADER,"attribute vec2 a;attribute vec2 uv;varying vec2 v;void main(){gl_Position=vec4(a,0.,1.);v=uv;}");
   int fs=shader(GL_FRAGMENT_SHADER,"precision mediump float;varying vec2 v;uniform sampler2D image;void main(){gl_FragColor=texture2D(image,v);}");
   program=glCreateProgram();glAttachShader(program,vs);glAttachShader(program,fs);glLinkProgram(program);int[] ok=new int[1];glGetProgramiv(program,GL_LINK_STATUS,ok,0);if(ok[0]==0)throw new IOException(glGetProgramInfoLog(program));glDeleteShader(vs);glDeleteShader(fs);glUseProgram(program);
   int[] ts=new int[1];glGenTextures(1,ts,0);tex=ts[0];glBindTexture(GL_TEXTURE_2D,tex);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
   coords=ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer();coords.put(new float[]{-1,-1,0,1,1,-1,1,1,-1,1,0,0,1,1,1,0}).position(0);
   int a=glGetAttribLocation(program,"a"),uv=glGetAttribLocation(program,"uv");coords.position(0);glVertexAttribPointer(a,2,GL_FLOAT,false,16,coords);glEnableVertexAttribArray(a);coords.position(2);glVertexAttribPointer(uv,2,GL_FLOAT,false,16,coords);glEnableVertexAttribArray(uv);glUniform1i(glGetUniformLocation(program,"image"),0);glViewport(0,0,w,h);
   }catch(Exception e){close();throw new IOException(e);}
  }
  int shader(int type,String src)throws IOException{int s=glCreateShader(type);glShaderSource(s,src);glCompileShader(s);int[] ok=new int[1];glGetShaderiv(s,GL_COMPILE_STATUS,ok,0);if(ok[0]==0)throw new IOException(glGetShaderInfoLog(s));return s;}
  void draw(Bitmap b,long nanos)throws IOException{glBindTexture(GL_TEXTURE_2D,tex);if(!allocated){GLUtils.texImage2D(GL_TEXTURE_2D,0,b,0);allocated=true;}else GLUtils.texSubImage2D(GL_TEXTURE_2D,0,0,0,b);glDrawArrays(GL_TRIANGLE_STRIP,0,4);if(glGetError()!=GL_NO_ERROR)throw new IOException("OpenGL render error");EGLExt.eglPresentationTimeANDROID(display,window,nanos);if(!EGL14.eglSwapBuffers(display,window))throw new IOException("EGL swap error");}
  void close(){if(display!=EGL14.EGL_NO_DISPLAY){EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);if(window!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(display,window);if(context!=EGL14.EGL_NO_CONTEXT)EGL14.eglDestroyContext(display,context);EGL14.eglTerminate(display);EGL14.eglReleaseThread();}}
 }
}
