package id.jabar.asisten;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.media.MediaPlayer;
import android.provider.Settings;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public final class Companion extends Service implements RecognitionListener {
    static Companion current;
    static boolean floating, wake, retrying;
    private MediaPlayer greeting;
    private final Runnable watchdog=()->{
        if(!wake||this.muted||greeting!=null||this.replying)return;
        retry();
    };
    private static SharedPreferences config(Context c){return c.getSharedPreferences("listener",0);}
    private static void remember(Context c,boolean show,boolean hear){
        SharedPreferences.Editor edit=config(c).edit().putBoolean("floating",show).putBoolean("wake",hear);
        if(!hear)edit.remove("voiceConsent");
        edit.apply();
    }
    static void restore(Context c){
        SharedPreferences options=config(c);
        boolean hear=options.getBoolean("wake",false)&&permitted(c)&&c.checkSelfPermission("android.permission.RECORD_AUDIO")==0;
        boolean show=options.getBoolean("floating",false)&&Settings.canDrawOverlays(c);
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return;
        if(hear||show)try{change(c,show,hear);}catch(Exception ignored){}
    }
    private static String pending,token;
    private static long validUntil;
    private View controls;
    private boolean quiet(){return getSharedPreferences("options",0).getBoolean("quiet",false);}
    private final Runnable resetNote=()->{
        pending=null;token=null;
        if(wake||floating)post(wake?"Mikrofon aktif · Ucapkan “Hai Jabar”":"Panel mengambang aktif");
    };
    static String take(String id){
        if(id==null||!id.equals(token))return null;
        String result=SystemClock.elapsedRealtime()<validUntil?pending:null;
        token=null;pending=null;
        if(current!=null){current.h.removeCallbacks(current.resetNote);current.resetNote.run();}
        return result;
    }
    private void post(String text){
        getSystemService(NotificationManager.class).notify(3,note(text));
    }
    private void status(String message){
        h.removeCallbacks(resetNote);token=null;pending=null;
        post(message);h.postDelayed(resetNote,9000);
    }
    private void defer(String command){
        h.removeCallbacks(resetNote);
        pending=command;validUntil=SystemClock.elapsedRealtime()+30000;
        token=java.util.UUID.randomUUID().toString();
        post("Ketuk dalam 30 detik untuk melanjutkan");
        h.postDelayed(resetNote,30000);
    }
    private SpeechRecognizer recognizer;
    private TextToSpeech voice;
    private WindowManager windows;
    private View bubble;
    private final Handler h=new Handler(Looper.getMainLooper());
    private int failures;
    private boolean muted,ready;
    private long followUp;
    private final Runnable listen=()->{
        if(!wake||this.muted||greeting!=null||this.replying)return;
        try{
            if(recognizer==null){
                String mode=voiceMode(this);
                if(!permitted(this)){onError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS);return;}
                recognizer="local".equals(mode)&&Build.VERSION.SDK_INT>=31?
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(this):SpeechRecognizer.createSpeechRecognizer(this);
                recognizer.setRecognitionListener(this);
            }
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"id-ID");
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,sensitive()?5:1);
            i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
            h.removeCallbacks(watchdog);h.postDelayed(watchdog,45000);
            recognizer.startListening(i);
        }catch(Exception e){retry();}
    };
    static String voiceMode(Context c){
        int sdk=Build.VERSION.SDK_INT;
        boolean local=sdk>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(c);
        return Preferences.voice(sdk,local,!local&&sdk>=30&&SpeechRecognizer.isRecognitionAvailable(c));
    }
    static boolean permitted(Context c){
        return Preferences.canListen(voiceMode(c),config(c).getString("voiceConsent",""));
    }
    static void consent(Context c,String mode){
        config(c).edit().putString("voiceConsent",mode).apply();
    }
    static void change(Context c,boolean show,boolean hear){
        remember(c,show,hear);
        Intent i=new Intent(c,Companion.class).putExtra("float",show).putExtra("wake",hear);
        if(!show&&!hear)c.stopService(i);
        else c.startForegroundService(i);
    }
    static void pause(boolean state){
        if(current==null || !wake)return;
        Companion s=current;s.muted=state;
        s.h.removeCallbacks(s.listen);s.h.removeCallbacks(s.watchdog);
        if(state){s.abortReply();s.stopGreeting();s.followUp=0;}
        if(state && s.recognizer!=null)s.recognizer.cancel();
        if(!state)s.later(400);
    }
    private void later(int delay){h.removeCallbacks(listen);if(!muted&&wake&&!replying)h.postDelayed(listen,delay);}
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();current=this;
        windows=getSystemService(WindowManager.class);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("jabar","Pintasan dan suara",NotificationManager.IMPORTANCE_LOW));
    }
    private Notification note(String line){
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
        Intent target=new Intent(this,MainActivity.class);
        if(token!=null)target.putExtra("request",token);
        PendingIntent open=PendingIntent.getActivity(this,0,target,flags);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Companion.class).setAction("stop"),flags);
        return new Notification.Builder(this,"jabar").setSmallIcon(getApplicationInfo().icon)
            .setOngoing(true).setOnlyAlertOnce(true).setContentTitle("Jabar Asisten").setContentText(line)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open)
            .addAction(mediaAction("toggle","Putar / jeda",2))
            .addAction(mediaAction("next","Berikutnya",3))
            .addAction(new Notification.Action.Builder(null,"Hentikan",stop).build()).build();
    }
    private Notification.Action mediaAction(String action,String label,int request){
        PendingIntent click=PendingIntent.getService(this,request,new Intent(this,Companion.class).setAction(action),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Action.Builder(null,label,click).build();
    }
    public int onStartCommand(Intent i,int flags,int id){
        if(i!=null&&("next".equals(i.getAction())||"toggle".equals(i.getAction()))){
            if(!wake&&!floating){stopSelf();return START_NOT_STICKY;}
            status(DeviceActions.run(this,i.getAction(),""));
            return wake?START_STICKY:START_NOT_STICKY;
        }
        if(i!=null && "stop".equals(i.getAction())){
            remember(this,false,false);stopSelf();return START_NOT_STICKY;
        }
        if(i==null)i=new Intent().putExtra("float",config(this).getBoolean("floating",false))
            .putExtra("wake",config(this).getBoolean("wake",false));
        floating=i.getBooleanExtra("float",false)&&Settings.canDrawOverlays(this);
        wake=i.getBooleanExtra("wake",false)&&permitted(this)&&checkSelfPermission("android.permission.RECORD_AUDIO")==0;
        if(!floating&&!wake){stopSelf();return START_NOT_STICKY;}
        try{
            Notification n=note(wake?"Mikrofon aktif · Ucapkan “Hai Jabar”":"Tombol mengambang aktif");
            if(Build.VERSION.SDK_INT>=30){
                int types=wake?ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE:0;
                if(floating && Build.VERSION.SDK_INT>=34)types|=ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
                startForeground(3,n,types);
            }else startForeground(3,n);
            if(floating && bubble==null)showButton();
            if(!floating)hideButton();
            if(!wake)endListening();
            else if(voice==null){
                failures=0;
                voice=new TextToSpeech(this,status->{if(status==0&&voice!=null)ready=voice.setLanguage(Locale.forLanguageTag("id-ID"))>=0;});
                later(750);
            }
        }catch(Exception e){Toast.makeText(this,"Android menolak layanan. Periksa izin.",Toast.LENGTH_LONG).show();stopSelf();}
        MainActivity.refresh();
        return wake?START_STICKY:START_NOT_STICKY;
    }
    static void recolor(){
        Companion c=current;
        if(c==null||c.bubble==null)return;
        int[] palette=Appearance.colors(c);
        ((GradientDrawable)c.bubble.getBackground()).setColor(palette[2]);
        if(c.controls!=null)((GradientDrawable)c.controls.getBackground()).setColors(new int[]{palette[2],palette[3]});
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration configuration){
        super.onConfigurationChanged(configuration);recolor();
    }
    private void showButton(){
        int size=(int)(54*getResources().getDisplayMetrics().density);
        TextView button=new TextView(this);button.setText("J");button.setTextColor(Color.WHITE);
        button.setTextSize(26);button.setTypeface(Typeface.SERIF,Typeface.BOLD);button.setGravity(Gravity.CENTER);
        button.setContentDescription("Panel media Jabar");
        GradientDrawable circle=new GradientDrawable();circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Appearance.colors(this)[2]);circle.setStroke(dp(1),0xc0ffffff);button.setBackground(circle);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.y=4*size;p.x=12;
        button.setOnClickListener(v->{
            if(controls!=null)hideControls();
            else if(!getSystemService(KeyguardManager.class).isDeviceLocked())showControls(p);
        });
        button.setOnTouchListener(new View.OnTouchListener(){
            float x,y;int a,b;boolean moved;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==0){x=e.getRawX();y=e.getRawY();a=p.x;b=p.y;moved=false;}
                else if(e.getAction()==2){
                    float dx=e.getRawX()-x,dy=e.getRawY()-y;
                    if(Math.hypot(dx,dy)>size*.16)moved=true;
                    if(moved){hideControls();p.x=Math.max(0,Math.min(getResources().getDisplayMetrics().widthPixels-size,(int)(a+dx)));p.y=Math.max(0,Math.min(getResources().getDisplayMetrics().heightPixels-size,(int)(b+dy)));windows.updateViewLayout(button,p);}
                }else if(e.getAction()==1&&!moved)v.performClick();
                return true;
            }
        });
        windows.addView(button,p);bubble=button;
    }
    private int dp(int value){return (int)(value*getResources().getDisplayMetrics().density+.5f);}
    private final Runnable collapse=this::hideControls;
    private void hideControls(){
        h.removeCallbacks(collapse);
        if(controls!=null){try{windows.removeView(controls);}catch(Exception ignored){}controls=null;}
    }
    private void showControls(WindowManager.LayoutParams source){
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER);
        int[] colors=Appearance.colors(this);
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{colors[2],colors[3]});
        glass.setCornerRadius(dp(28));glass.setStroke(dp(1),0x99f1f9ff);bar.setBackground(glass);
        String[] icons={"−","⏮","⏯","⏭","+","J","×"};
        String[] labels={"Turunkan volume","Sebelumnya","Putar atau jeda","Berikutnya","Naikkan volume","Buka Jabar","Tutup"};
        String[] actions={"volume","previous","toggle","next","volume","app","close"};
        for(int i=0;i<icons.length;i++){
            final int idx=i;
            TextView v=new TextView(this);v.setText(icons[i]);v.setTextSize(19);v.setTextColor(Color.WHITE);
            v.setGravity(Gravity.CENTER);v.setContentDescription(labels[i]);
            v.setOnClickListener(b->{
                if(getSystemService(KeyguardManager.class).isDeviceLocked()){hideControls();return;}
                if(idx>=5){hideControls();if(idx==5)try{openApp();}catch(Exception ignored){}return;}
                status(DeviceActions.run(this,actions[idx],idx==0?"down":idx==4?"up":""));
                h.removeCallbacks(collapse);h.postDelayed(collapse,5500);
            });
            bar.addView(v,new LinearLayout.LayoutParams(0,dp(54),1f));
        }
        int width=getResources().getDisplayMetrics().widthPixels,height=getResources().getDisplayMetrics().heightPixels;
        int size=Math.min(width-dp(12),dp(344));
        WindowManager.LayoutParams pos=new WindowManager.LayoutParams(size,dp(54),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
             WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        pos.gravity=Gravity.TOP|Gravity.LEFT;pos.x=Math.max(0,Math.min(width-size,source.x));
        pos.y=source.y+dp(128)<height?source.y+dp(58):Math.max(0,source.y-dp(58));
        try{windows.addView(bar,pos);controls=bar;h.postDelayed(collapse,5500);}catch(Exception ignored){}
    }
    private void hideButton(){hideControls();if(bubble!=null){try{windows.removeView(bubble);}catch(Exception ignored){}bubble=null;}}
    private void openApp(){startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP));}
    private void stopGreeting(){
        if(greeting!=null){greeting.release();greeting=null;}
    }
    private void greet(){
        h.removeCallbacks(listen);stopGreeting();
        try{
            greeting=Greeting.play(this,()->{
                stopGreeting();followUp=SystemClock.elapsedRealtime()+(sensitive()?18000:12000);later(180);
            });
        }catch(Exception e){followUp=SystemClock.elapsedRealtime()+15000;say(Greeting.TEXT);}
    }
    private long lastMeter;
    private volatile int turn;
    private boolean replying;
    private boolean sensitive(){return getSharedPreferences("options",0).getBoolean("sensitive",true);}
    private boolean canChat(){
        return !quiet()&&getSharedPreferences("options",0).getBoolean("bgChat",false)
            &&!getSystemService(KeyguardManager.class).isDeviceLocked();
    }
    static void cancelReply(){
        if(current!=null&&current.replying){current.abortReply();current.later(350);}
    }
    private void abortReply(){
        turn++;replying=false;h.removeCallbacks(guardChat);
        if(voice!=null)voice.stop();
        h.removeCallbacks(timeout);
    }
    private final Runnable timeout=()->{abortReply();later(400);};
    private int beginReply(){
        h.removeCallbacks(listen);h.removeCallbacks(watchdog);h.removeCallbacks(timeout);
        replying=true;h.postDelayed(timeout,65000);return ++turn;
    }
    private final Runnable guardChat=new Runnable(){
        public void run(){
            if(!replying)return;
            if(!canChat())timeout.run();
            else h.postDelayed(this,300);
        }
    };
    private void askBackground(String command){
        int id=beginReply();
        h.postDelayed(guardChat,300);
        status("Jabar sedang menyiapkan jawaban…");
        new Thread(()->{
            if(turn!=id||!canChat()){h.post(()->{if(turn==id)timeout.run();});return;}
            String result;
            try{result=new OpenRouter(this).chat(command)[0];}
            catch(Exception e){result="Maaf, obrolan belum tersambung. Periksa internet dan kunci obrolan.";}
            String answer=result.length()>550?result.substring(0,547)+"…":result;
            h.post(()->{
                if(turn!=id)return;
                if(!canChat()){timeout.run();return;}
                status("Jawaban suara siap");say(answer);
            });
        },"JabarChat").start();
    }
    private void say(String text){
        int id=beginReply();
        if(ready){
            voice.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener(){
                public void onStart(String key){}
                public void onDone(String key){finish(key,false);}
                public void onError(String key){finish(key,true);}
                private void finish(String key,boolean failed){
                    h.post(()->{
                        if(turn!=id||!Integer.toString(id).equals(key))return;
                        if(failed)status("Periksa suara bahasa Indonesia di pengaturan Android.");
                        h.removeCallbacks(guardChat);h.removeCallbacks(timeout);replying=false;later(350);
                    });
                }
            });
            if(voice.speak(text,TextToSpeech.QUEUE_FLUSH,null,Integer.toString(id))==TextToSpeech.SUCCESS)return;
        }
        status("Pasang suara bahasa Indonesia di setelan teks ke ucapan Android.");
        timeout.run();
    }
    public void onResults(Bundle results){
        h.removeCallbacks(watchdog);
        if(muted||!wake||greeting!=null||this.replying)return;
        recovered();
        java.util.ArrayList<String> list=results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        String raw=list==null||list.isEmpty()?"":list.get(0);
        if(raw.trim().isEmpty()){later(300);return;}
        String command=Commands.detect(list,sensitive());
        if(command==null && SystemClock.elapsedRealtime()<followUp)command=raw;
        if(command==null){later(sensitive()?200:400);return;}
        followUp=0;
        if(command.isEmpty()){
            if(!getSystemService(KeyguardManager.class).isDeviceLocked()&&quiet()&&!MainActivity.inFront()){
                followUp=SystemClock.elapsedRealtime()+(sensitive()?18000:12000);status("Silakan ucapkan perintah");later(220);
            }else greet();
            return;
        }
        if(getSystemService(KeyguardManager.class).isDeviceLocked()){
            if("clock".equals(Commands.parse(command)[0]))say("Sekarang pukul "+android.text.format.DateFormat.getTimeFormat(this).format(new java.util.Date()));
            else say("Buka kunci layar untuk melanjutkan.");
            return;
        }
        if(!MainActivity.dispatch(command)){
            String[] parts=Commands.parse(command);
            if(Commands.local(parts[0])){
                String answer=DeviceActions.run(this,parts[0],parts[1]);
                status(answer);
                if(!quiet()){say(answer);return;}
            }else if("chat".equals(parts[0])&&canChat()){
                askBackground(command);return;
            }else defer(command);
        }
        later(1600);
    }
    public void onError(int code){
        h.removeCallbacks(watchdog);
        if(muted||!wake||greeting!=null||this.replying)return;
        if(code==6||code==7){recovered();later(sensitive()?220:450);return;}
        if(code==9||code==12||code==13){
            Toast.makeText(this,"Periksa izin mikrofon dan pengenal suara bahasa Indonesia.",Toast.LENGTH_LONG).show();
            wake=false;endListening();change(this,floating,false);MainActivity.refresh();
            return;
        }
        retry();
    }
    private void resetRecognizer(){
        h.removeCallbacks(watchdog);
        if(recognizer!=null){recognizer.destroy();recognizer=null;}
    }
    private void retry(){
        if(!wake||muted)return;
        resetRecognizer();
        failures=Math.min(failures+1,6);
        if(!retrying){
            retrying=true;MainActivity.refresh();
            getSystemService(NotificationManager.class).notify(3,note("Menyambungkan ulang mikrofon…"));
        }
        later(Math.min(30000,600*(1<<failures)));
    }
    private void recovered(){
        failures=0;
        if(retrying){
            retrying=false;MainActivity.refresh();
            getSystemService(NotificationManager.class).notify(3,note("Mikrofon aktif · Ucapkan “Hai Jabar”"));
        }
    }
    private void endListening(){
        h.removeCallbacks(listen);muted=false;followUp=0;retrying=false;
        resetRecognizer();abortReply();stopGreeting();
        if(voice!=null){voice.shutdown();voice=null;ready=false;}
    }
    public void onDestroy(){
        wake=floating=false;current=null;pending=token=null;h.removeCallbacks(resetNote);endListening();hideButton();MainActivity.refresh();
        super.onDestroy();
    }
    public void onReadyForSpeech(Bundle b){if(wake&&retrying)recovered();}public void onBeginningOfSpeech(){}public void onRmsChanged(float v){
        long now=SystemClock.elapsedRealtime();
        if(wake&&!muted&&!replying&&now-lastMeter>95){
            lastMeter=now;MainActivity.meter(Math.min(100,Math.max(0,Math.round((v+2)*7))));
        }
    }
    public void onBufferReceived(byte[] b){}public void onEndOfSpeech(){}public void onPartialResults(Bundle b){}public void onEvent(int a,Bundle b){}
}
