package id.lyra.engine;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView page;
    private byte[] pending;
    private ValueCallback<Uri[]> chooser;
    private void notifyUser(String s) { Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus) getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    public final class Files {
        @JavascriptInterface public void save(String name,String encoded) {
            if(encoded.length()>33000000 || !name.matches("[A-Za-z0-9_. -]+[.](lyra|html|png)"))return;
            final byte[] bytes=Base64.decode(encoded,Base64.DEFAULT);
            runOnUiThread(()->{
                if(pending!=null)return;
                pending=bytes;
                try{
                    Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType(name.endsWith(".html")?"text/html":name.endsWith(".png")?"image/png":"application/octet-stream");
                    intent.putExtra(Intent.EXTRA_TITLE,name);
                    startActivityForResult(intent,9);
                } catch(Exception ex){pending=null;notifyUser("Pemilih file tidak tersedia");}
            });
        }
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        page=new WebView(this);
        setContentView(page);
        page.setBackgroundColor(0xff191d24);
        WebSettings s=page.getSettings();
        s.setAllowFileAccess(false);
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setBlockNetworkLoads(false);
        page.addJavascriptInterface(new Files(),"Lyra");
        page.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){ return true; }
        });
        page.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(chooser!=null)chooser.onReceiveValue(null);
                chooser=cb;
                try{
                    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),8);
                }catch(Exception e){chooser=null;cb.onReceiveValue(null);}
                return true;
            }
        });
        try(InputStream stream=getAssets().open("index.html");ByteArrayOutputStream data=new ByteArrayOutputStream()){
            byte[] buf=new byte[16384];
            int n;
            while((n=stream.read(buf))!=-1)data.write(buf,0,n);
            page.loadDataWithBaseURL("https://lyra.invalid/",new String(data.toByteArray(),StandardCharsets.UTF_8),"text/html","utf-8",null);
        } catch(IOException e){notifyUser("Gagal membuka editor");}
    }
    @Override protected void onActivityResult(int req,int result,Intent intent){
        super.onActivityResult(req,result,intent);
        Uri uri=(result==RESULT_OK && intent!=null)?intent.getData():null;
        if(req==8 && chooser!=null){
            chooser.onReceiveValue(uri!=null&&"content".equals(uri.getScheme())?new Uri[]{uri}:null);
            chooser=null;
        }
        if(req==9){
            byte[] bytes=pending;
            pending=null;
            if(uri==null || bytes==null)return;
            try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                out.write(bytes);notifyUser("File disimpan");
            }catch(Exception e){notifyUser("Gagal menyimpan");}
        }
    }
    @Override public void onBackPressed(){
        page.evaluateJavascript("if(document.querySelector('dialog[open]'))document.querySelector('dialog').close();else if(document.body.classList.contains('play'))document.getElementById('play').click();else document.getElementById('file').click();",null);
    }
}
