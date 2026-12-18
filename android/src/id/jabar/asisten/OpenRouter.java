package id.jabar.asisten;

import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.io.*;
import java.net.*;
import org.json.*;

final class OpenRouter {
    private final SharedPreferences prefs;
    private static final String ALIAS="jabar.private.v1";
    private final JSONArray history=new JSONArray();
    private long epoch;
    OpenRouter(Context context) { prefs=context.getSharedPreferences("vault",0); }

    private synchronized SecretKey secret() throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) return (SecretKey)ks.getKey(ALIAS,null);
        KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
        return gen.generateKey();
    }
    boolean has(String name){return prefs.contains(name);}
    void save(String name,String value) throws Exception {
        SharedPreferences.Editor e=prefs.edit();
        if(value.isEmpty()){e.remove(name).apply();return;}
        e.putString(name,seal(name,value)).apply();
    }
    void activate(String[] pair) throws Exception {
        String chat=seal("chat",pair[0]);
        String voice=seal("voice",pair[1]);
        prefs.edit().putString("chat",chat).putString("voice",voice).apply();
    }
    private String seal(String name,String value)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,secret());
        c.updateAAD(name.getBytes("UTF-8"));
        return Base64.encodeToString(c.getIV(),2)+"."+Base64.encodeToString(c.doFinal(value.getBytes("UTF-8")),2);
    }
    private String key(String name) throws Exception {
        String[] both=prefs.getString(name,"").split("[.]");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,secret(),new GCMParameterSpec(128,Base64.decode(both[0],2)));
        c.updateAAD(name.getBytes("UTF-8"));
        return new String(c.doFinal(Base64.decode(both[1],2)),"UTF-8");
    }
    static byte[] read(InputStream src,int max) throws IOException {
        try(InputStream in=src;ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192]; int n;
            while((n=in.read(b))!=-1){
                if(out.size()+n>max) throw new IOException();
                out.write(b,0,n);
            }
            return out.toByteArray();
        }
    }
    static final class Status extends IOException {
        private static final long serialVersionUID=1L;
        final int code;
        Status(int code){this.code=code;}
    }
    private byte[] post(boolean speech,JSONObject data) throws Exception {
        URL u=URI.create("https://openrouter.ai/api/v1/"+(speech?"audio/speech":"chat/completions")).toURL();
        HttpURLConnection c=(HttpURLConnection)u.openConnection();
        try {
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(10000);c.setReadTimeout(speech?20000:45000);
            c.setRequestMethod("POST");c.setDoOutput(true);
            c.setRequestProperty("Authorization","Bearer "+key(speech?"voice":"chat"));
            c.setRequestProperty("Content-Type","application/json");
            c.setRequestProperty("X-Title","Jabar Asisten");
            try(OutputStream out=c.getOutputStream()){out.write(data.toString().getBytes("UTF-8"));}
            int status=c.getResponseCode();
            if(status!=200) throw new Status(status);
            return read(c.getInputStream(),speech?6000000:1000000);
        } finally {c.disconnect();}
    }
    synchronized void clear(){epoch++;while(history.length()>0)history.remove(0);}
    private JSONObject line(String role,String body) throws JSONException {
        return new JSONObject().put("role",role).put("content",body);
    }
    String[] chat(String prompt) throws Exception {
        JSONArray msgs=new JSONArray().put(line("system","Kamu Jabar Asisten. Jawab ringkas, ramah, dan jelas dalam bahasa pengguna. Gunakan teks biasa. Kamu hanya dapat menjawab percakapan. Jangan mengaku telah menjalankan perintah HP atau memindai berkas."));
        long session;
        synchronized(this){
            session=epoch;
            for(int i=0;i<history.length();i++)msgs.put(history.get(i));
        }
        msgs.put(line("user",prompt));
        JSONObject body=new JSONObject().put("messages",msgs).put("max_tokens",900)
            .put("provider",new JSONObject().put("max_price",new JSONObject().put("prompt",0).put("completion",0)));
        for(String model:new String[]{"meta/muse-ember:free","openrouter/free"}){
            try{
                JSONObject r=new JSONObject(new String(post(false,body.put("model",model)),"UTF-8"));
                String answer=r.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content","").trim();
                if(answer.isEmpty()||answer.equals("null")) throw new Status(503);
                synchronized(this){
                    if(epoch==session){
                        history.put(line("user",prompt)).put(line("assistant",answer));
                        while(history.length()>12)history.remove(0);
                    }
                }
                return new String[]{answer,r.optString("model",model)};
            }catch(Status e){
                if(e.code==401||e.code==403||e.code==402||model.equals("openrouter/free"))throw e;
            }
        }
        throw new IOException();
    }
    byte[] speech(String text)throws Exception{
        return post(true,new JSONObject().put("model","fish-audio/s3-pro:free").put("input",text).put("response_format","mp3"));
    }
}
