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
    private static byte[] requestOnce(String base,String token,String path,JSONObject data,int max)throws Exception{
        if(token==null || token.length()<32)throw new IOException("کلید اتصال معتبر نیست");
        URL url=new URL(normalize(base)+path);
        HttpsURLConnection c=(HttpsURLConnection)url.openConnection();
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(240000);
        c.setRequestProperty("Authorization","Bearer "+token);
        try{
            if(data!=null){c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");byte[] b=data.toString().getBytes(StandardCharsets.UTF_8);c.setFixedLengthStreamingMode(b.length);try(OutputStream out=c.getOutputStream()){out.write(b);}}
            int code=c.getResponseCode();if(code==429)throw new BusyException();if(code!=200)throw new IOException(code==401?"کلید اتصال نامعتبر است":"HTTP "+code);
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("پاسخ بیش از حد بزرگ است");out.write(b,0,n);}return out.toByteArray();
            }
        }finally{c.disconnect();}
    }
    static JSONObject status(String base,String token)throws Exception{return new JSONObject(new String(request(base,token,"/api/status",null,262144),StandardCharsets.UTF_8));}
    static JSONObject plan(String base,String token,String story)throws Exception{return new JSONObject(new String(request(base,token,"/api/plan",new JSONObject().put("story",story).put("engine","auto"),262144),StandardCharsets.UTF_8));}
    static byte[] speech(String base,String token,String text,String voice,String mood)throws Exception{return request(base,token,"/api/tts",new JSONObject().put("text",text).put("voice",voice).put("mood",mood),16000000);}
}
