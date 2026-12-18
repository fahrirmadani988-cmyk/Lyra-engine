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
        if(!wake||this.muted||greeting!=null)return;
        retry();
    };
    private static SharedPreferences config(Context c){return c.getSharedPreferences("listener",0);}
    private static void remember(Context c,boolean show,boolean hear){
        config(c).edit().putBoolean("floating",show).putBoolean("wake",hear).apply();
    }
    static void restore(Context c){
        SharedPreferences options=config(c);
        boolean hear=options.getBoolean("wake",false)&&supported(c)&&c.checkSelfPermission("android.permission.RECORD_AUDIO")==0;
        boolean show=options.getBoolean("floating",false)&&Settings.canDrawOverlays(c);
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return;
        if(hear||show)try{change(c,show,hear);}catch(Exception ignored){}
    }
    static String pending;
    static long validUntil;
    private SpeechRecognizer recognizer;
    private TextToSpeech voice;
    private WindowManager windows;
    private View bubble;
    private final Handler h=new Handler(Looper.getMainLooper());
    private int failures;
    private boolean muted,ready;
    private long followUp;
    private final Runnable listen=()->{
        if(!wake||this.muted||greeting!=null)return;
        try{
            if(recognizer==null){
                recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
                recognizer.setRecognitionListener(this);
            }
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"id-ID");
            i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
            h.removeCallbacks(watchdog);h.postDelayed(watchdog,45000);
            recognizer.startListening(i);
        }catch(Exception e){retry();}
    };
    static boolean supported(Context c){
        return Build.VERSION.SDK_INT>=31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(c);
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
        if(state){s.stopGreeting();s.followUp=0;}
        if(state && s.recognizer!=null)s.recognizer.cancel();
        if(!state)s.later(400);
    }
    private void later(int delay){h.removeCallbacks(listen);if(!muted&&wake)h.postDelayed(listen,delay);}
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();current=this;
        windows=getSystemService(WindowManager.class);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("jabar","Pintasan dan suara",NotificationManager.IMPORTANCE_LOW));
    }
    private Notification note(String line){
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),flags);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Companion.class).setAction("stop"),flags);
        return new Notification.Builder(this,"jabar").setSmallIcon(getApplicationInfo().icon)
            .setOngoing(true).setOnlyAlertOnce(true).setContentTitle("Jabar Asisten").setContentText(line)
            .setContentIntent(open).addAction(new Notification.Action.Builder(null,"Hentikan",stop).build()).build();
    }
    public int onStartCommand(Intent i,int flags,int id){
        if(i!=null && "stop".equals(i.getAction())){
            remember(this,false,false);stopSelf();return START_NOT_STICKY;
        }
        if(i==null)i=new Intent().putExtra("float",config(this).getBoolean("floating",false))
            .putExtra("wake",config(this).getBoolean("wake",false));
        floating=i.getBooleanExtra("float",false)&&Settings.canDrawOverlays(this);
        wake=i.getBooleanExtra("wake",false)&&supported(this)&&checkSelfPermission("android.permission.RECORD_AUDIO")==0;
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
    private void showButton(){
        int size=(int)(54*getResources().getDisplayMetrics().density);
        TextView button=new TextView(this);button.setText("J");button.setTextColor(Color.WHITE);
        button.setTextSize(26);button.setTypeface(Typeface.SERIF,Typeface.BOLD);button.setGravity(Gravity.CENTER);
        button.setContentDescription("Buka Jabar Asisten");
        GradientDrawable circle=new GradientDrawable();circle.setShape(GradientDrawable.OVAL);
        circle.setColor(0xffb8421e);button.setBackground(circle);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.y=4*size;p.x=12;
        button.setOnClickListener(v->openApp());
        button.setOnTouchListener(new View.OnTouchListener(){
            float x,y;int a,b;boolean moved;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==0){x=e.getRawX();y=e.getRawY();a=p.x;b=p.y;moved=false;}
                else if(e.getAction()==2){
                    float dx=e.getRawX()-x,dy=e.getRawY()-y;
                    if(Math.hypot(dx,dy)>size*.16)moved=true;
                    if(moved){p.x=Math.max(0,(int)(a+dx));p.y=Math.max(0,(int)(b+dy));windows.updateViewLayout(button,p);}
                }else if(e.getAction()==1&&!moved)v.performClick();
                return true;
            }
        });
        windows.addView(button,p);bubble=button;
    }
    private void hideButton(){if(bubble!=null){try{windows.removeView(bubble);}catch(Exception ignored){}bubble=null;}}
    private void openApp(){startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP));}
    private void stopGreeting(){
        if(greeting!=null){greeting.release();greeting=null;}
    }
    private void greet(){
        h.removeCallbacks(listen);stopGreeting();
        try{
            greeting=Greeting.play(this,()->{
                stopGreeting();followUp=SystemClock.elapsedRealtime()+12000;later(180);
            });
        }catch(Exception e){followUp=SystemClock.elapsedRealtime()+15000;say(Greeting.TEXT);}
    }
    private void say(String text){
        if(ready)voice.speak(text,TextToSpeech.QUEUE_FLUSH,null,"wake");
        else Toast.makeText(this,text,Toast.LENGTH_SHORT).show();
        later(2800);
    }
    public void onResults(Bundle results){
        h.removeCallbacks(watchdog);
        if(muted||!wake||greeting!=null)return;
        recovered();
        java.util.ArrayList<String> list=results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        String raw=list==null||list.isEmpty()?"":list.get(0);
        String command=Commands.wake(raw);
        if(command==null && SystemClock.elapsedRealtime()<followUp)command=raw;
        if(command==null){later(400);return;}
        followUp=0;
        if(command.isEmpty()){
            greet();return;
        }
        if(getSystemService(KeyguardManager.class).isDeviceLocked()){
            if("clock".equals(Commands.parse(command)[0]))say("Sekarang pukul "+android.text.format.DateFormat.getTimeFormat(this).format(new java.util.Date()));
            else say("Buka kunci layar untuk melanjutkan.");
            return;
        }
        if(!MainActivity.dispatch(command)){
            pending=command;validUntil=SystemClock.elapsedRealtime()+15000;
            getSystemService(NotificationManager.class).notify(3,note("Ketuk untuk melanjutkan perintah suara"));
            if(floating)try{openApp();}catch(Exception ignored){}
        }
        later(1600);
    }
    public void onError(int code){
        h.removeCallbacks(watchdog);
        if(muted||!wake||greeting!=null)return;
        if(code==6||code==7){recovered();later(450);return;}
        if(code==9||code==12||code==13){
            Toast.makeText(this,"Periksa izin mikrofon dan paket suara lokal bahasa Indonesia.",Toast.LENGTH_LONG).show();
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
        resetRecognizer();stopGreeting();
        if(voice!=null){voice.shutdown();voice=null;ready=false;}
    }
    public void onDestroy(){
        wake=floating=false;current=null;pending=null;endListening();hideButton();MainActivity.refresh();
        super.onDestroy();
    }
    public void onReadyForSpeech(Bundle b){if(wake&&retrying)recovered();}public void onBeginningOfSpeech(){}public void onRmsChanged(float v){}
    public void onBufferReceived(byte[] b){}public void onEndOfSpeech(){}public void onPartialResults(Bundle b){}public void onEvent(int a,Bundle b){}
}
