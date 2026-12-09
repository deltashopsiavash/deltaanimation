package com.delta.animation;

import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import javax.net.ssl.HttpsURLConnection;

final class StudioApi {
    static String normalize(String raw) throws Exception {
        URI u = new URI(raw.trim());
        if (!"https".equalsIgnoreCase(u.getScheme()) || u.getHost()==null || u.getUserInfo()!=null || u.getQuery()!=null || u.getFragment()!=null || !(u.getPath().isEmpty() || "/".equals(u.getPath())))
            throw new IOException("آدرس باید HTTPS و بدون مسیر باشد");
        return new URI("https", null, u.getHost(), u.getPort(), null, null, null).toString();
    }
    static byte[] request(String base, String token, String path, JSONObject data, int max) throws Exception {
        long deadline=android.os.SystemClock.elapsedRealtime()+300000;
        for(int attempt=0;;attempt++){
            try{return requestOnce(base,token,path,data,max);}
            catch(BusyException e){
                if(attempt>=10 || android.os.SystemClock.elapsedRealtime()+5000>=deadline)throw new IOException("سرور مشغول است؛ کمی بعد دوباره تلاش کنید");
                Thread.sleep(5000);
            }
        }
    }
    private static final class BusyException extends IOException {}
    private static final class HttpError extends IOException { final int code; HttpError(int n){super(n==401?"کلید اتصال نامعتبر است":"HTTP "+n);code=n;} }
    private static byte[] requestOnce(String base,String token,String path,JSONObject data,int max)throws Exception{
        if(token==null || token.length()<32)throw new IOException("کلید اتصال معتبر نیست");
        URL url=new URL(normalize(base)+path);
        HttpsURLConnection c=(HttpsURLConnection)url.openConnection();
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(path.startsWith("/api/jobs")?15000:240000);
        c.setRequestProperty("Authorization","Bearer "+token);
        c.setRequestProperty("Connection","close");
        try{
            if(data!=null){c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");byte[] b=data.toString().getBytes(StandardCharsets.UTF_8);c.setFixedLengthStreamingMode(b.length);try(OutputStream out=c.getOutputStream()){out.write(b);}}
            int code=c.getResponseCode();if(code==429)throw new BusyException();if(code!=200)throw new HttpError(code);
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("پاسخ بیش از حد بزرگ است");out.write(b,0,n);}return out.toByteArray();
            }
        }finally{c.disconnect();}
    }
    static JSONObject status(String base,String token)throws Exception{return new JSONObject(new String(request(base,token,"/api/status",null,262144),StandardCharsets.UTF_8));}
    static JSONObject jobRequest(String base,String token,String path,JSONObject body,long deadline)throws Exception{
        int failures=0;
        while(android.os.SystemClock.elapsedRealtime()<deadline){
            try{return new JSONObject(new String(requestOnce(base,token,path,body,262144),StandardCharsets.UTF_8));}
            catch(HttpError e){if(e.code!=502&&e.code!=503&&e.code!=504)throw e;}
            catch(javax.net.ssl.SSLHandshakeException e){throw e;}
            catch(IOException e){/* Safe retry: same job UUID, or read-only polling. */}
            if(++failures>=15)throw new IOException("ارتباط با سرور برقرار نشد؛ اینترنت و وضعیت سرور را بررسی کنید");
            Thread.sleep(4000);
        }
        throw new IOException("زمان انتظار پردازش پایان یافت");
    }
    static JSONObject plan(String base,String token,String story)throws Exception{
        long deadline=android.os.SystemClock.elapsedRealtime()+720000;
        String id=java.util.UUID.randomUUID().toString();
        JSONObject body=new JSONObject().put("story",story).put("engine","auto").put("id",id);
        JSONObject job;
        try{job=jobRequest(base,token,"/api/jobs",body,deadline);}
        catch(HttpError e){if(e.code==404)throw new IOException("ابتدا سرور دلتا را به نسخه جدید آپدیت کنید");throw e;}
        while(android.os.SystemClock.elapsedRealtime()<deadline){
            String state=job.optString("state");
            if(state.equals("done"))return job.getJSONObject("result");
            if(state.equals("failed"))throw new IOException("پردازش داستان در سرور ناموفق بود");
            if(!state.equals("queued")&&!state.equals("running"))throw new IOException("وضعیت پردازش نامعتبر است");
            Thread.sleep(2500);
            try{job=jobRequest(base,token,"/api/jobs/"+id,null,deadline);}
            catch(HttpError e){if(e.code==404)throw new IOException("نتیجه پردازش موجود نیست؛ ممکن است سرور دوباره راه‌اندازی شده باشد");throw e;}
        }
        throw new IOException("زمان انتظار پردازش پایان یافت");
    }
    static byte[] speech(String base,String token,String text,String voice,String mood)throws Exception{return request(base,token,"/api/tts",new JSONObject().put("text",text).put("voice",voice).put("mood",mood),16000000);}
}
