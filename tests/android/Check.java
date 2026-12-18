package id.jabar.asisten.check;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.ViewGroup;
import android.webkit.WebView;
import java.util.concurrent.*;

/** Smoke test the real packaged WebView, Java bridge and Android preferences. */
public final class Check extends Instrumentation {
    private boolean second;
    private WebView page;
    public void onCreate(Bundle args){
        super.onCreate(args);
        second="restore".equals(args.getString("phase"));
        start();
    }
    private String js(String expression) throws Exception{
        ArrayBlockingQueue<String> value=new ArrayBlockingQueue<>(1);
        runOnMainSync(()->page.evaluateJavascript(expression,v->value.offer(v==null?"":v)));
        String output=value.poll(45,TimeUnit.SECONDS);
        if(output==null)throw new AssertionError("No WebView result for "+expression);
        if(!"false".equals(output))android.util.Log.i("JabarCheck",expression+" -> "+output);
        return output;
    }
    private void until(String condition) throws Exception{
        for(int n=0;n<75;n++){
            if("true".equals(js(condition)))return;
            SystemClock.sleep(180);
        }
        String view=js("JSON.stringify([document.readyState,typeof window.receive,document.title,document.documentElement.dataset.look,document.getElementById('setup') && document.getElementById('setup').hidden])");
        throw new AssertionError("Timeout: "+condition+" UI="+view);
    }
    public void onStart(){
        Bundle result=new Bundle();
        try{
            if(Build.VERSION.SDK_INT!=30)throw new AssertionError("Expected Android 11");
            Context app=getTargetContext();
            Intent open=new Intent(Intent.ACTION_MAIN).setClassName(app,"id.jabar.asisten.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Activity a=startActivitySync(open);
            runOnMainSync(()->page=(WebView)((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0));
            until("typeof window.receive==='function' && document.readyState==='complete'");
            SharedPreferences prefs=app.getSharedPreferences("options",0);
            if(second){
                until("document.documentElement.dataset.look==='forest'");
                if(!"forest".equals(prefs.getString("theme",null)))throw new AssertionError("Choice not saved");
            }else{
                until("!document.getElementById('setup').hidden");
                until("!document.getElementById('oldFound').hidden");
                js("document.getElementById('oldFound').click()");
                until("!document.getElementById('manage').hidden && !document.getElementById('legacySection').hidden");
                js("document.querySelector('#manage [data-back]').click()");
                js("document.querySelector('#setup .primary').click();document.querySelector('[data-page=settings]').click();document.querySelector('[data-page=themes]').click()");
                for(String choice:new String[]{"dawn","oled","glass","forest"}){
                    js("document.querySelector('[data-theme="+choice+"]').click()");
                    until("document.documentElement.dataset.look==='"+choice+"'");
                }
                until("document.querySelector('[data-theme=forest]').getAttribute('aria-checked')==='true'");
                if(!"forest".equals(prefs.getString("theme",null)))throw new AssertionError("No preference");
                runOnMainSync(a::finish);
                waitForIdleSync();
            }
            result.putString("status","JABAR_OK");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable e){
            result.putString("error",android.util.Log.getStackTraceString(e));
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}
