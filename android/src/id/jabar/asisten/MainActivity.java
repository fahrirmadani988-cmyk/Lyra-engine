package id.jabar.asisten;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;

import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.speech.*;
import android.speech.tts.*;
import android.text.InputType;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static MainActivity visible;
    private WebView page;
    private OpenRouter api;
    private TextToSpeech tts;
    private boolean ready,busy,auto,speaking,loaded,recording;
    private int audioID,session;
    private ScannerJob job;
    private MediaPlayer player;
    private SharedPreferences prefs;
    private final ExecutorService workers=Executors.newFixedThreadPool(3);
    private static final String MIC="android.permission.RECORD_AUDIO",NOTIFY="android.permission.POST_NOTIFICATIONS";
    private static final String ORIGIN="https://jabar.invalid/";
    private String permissionAction="";
    private boolean restoreChecked,assistInvocation;
    private String pendingToken;
    private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private boolean locked(){return getSystemService(KeyguardManager.class).isDeviceLocked();}
    static boolean inFront(){return visible!=null&&visible.hasWindowFocus();}
    static void meter(int value){
        if(inFront())visible.event("level",""+value);
    }
    static void refresh(){if(visible!=null)visible.state();}
    static boolean dispatch(String input){
        MainActivity a=visible;
        if(a==null||a.locked()||!a.loaded||a.busy||a.recording||!a.hasWindowFocus())return false;
        a.ask(input);return true;
    }
    private void resumeCommand(){
        if(!loaded||visible!=this||locked())return;
        if(pendingToken==null)return;
        String s=Companion.take(pendingToken);
        pendingToken=null;
        if(s!=null)ask(s);
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        pendingToken=getIntent().getStringExtra("request");
        assistInvocation=Intent.ACTION_ASSIST.equals(getIntent().getAction());
        api=new OpenRouter(this);
        prefs=getSharedPreferences("options",0);
        tts=new TextToSpeech(this,status->{
            if(status==0 && tts!=null){
                ready=tts.setLanguage(Locale.forLanguageTag("id-ID"))>=0;
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                    public void onStart(String id){}
                    public void onDone(String id){runOnUiThread(()->audioDone(id));}
                    public void onError(String id){onDone(id);}
                });
            }
        });
        page=new WebView(this);
        if(Build.VERSION.SDK_INT>=35)page.setOnApplyWindowInsetsListener((v,in)->{
            android.graphics.Insets x=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(x.left,x.top,x.right,x.bottom);return WindowInsets.CONSUMED;
        });
        WebSettings w=page.getSettings();w.setJavaScriptEnabled(true);w.setAllowFileAccess(false);
        w.setAllowContentAccess(false);w.setBlockNetworkLoads(true);
        page.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            public void onPageFinished(WebView v,String url){loaded=true;state();resumeCommand();showAssist();}
        });
        page.addJavascriptInterface(new Bridge(),"Device");
        setContentView(page);
        // Android 11 creates the window decor when content is installed.
        page.setBackgroundColor(Appearance.apply(this));
        try{
            String html=new String(OpenRouter.read(getAssets().open("index.html"),500000),"UTF-8");
            page.loadDataWithBaseURL(ORIGIN,html,"text/html","UTF-8",null);
        }catch(Exception e){toast("Halaman tidak bisa dimuat.");}
    }
    public final class Bridge{
        @JavascriptInterface public void send(String action,String text){
            if(text==null||text.length()>4100)return;
            runOnUiThread(()->{
                if(visible!=MainActivity.this||locked())return;
                try{handle(action,text);}catch(Exception e){toast("Fitur tidak tersedia pada HP ini.");}
            });
        }
    }
    private void event(String type,String... data){
        if(!loaded||isDestroyed())return;
        JSONArray a=new JSONArray();a.put(type);for(String item:data)a.put(item);
        page.evaluateJavascript("window.receive.apply(null,"+a.toString()+")",null);
    }
    private void applyAppearance(){
        page.setBackgroundColor(Appearance.apply(this));
        Companion.recolor();
        event("theme",Appearance.choice(this),Appearance.active(this));
    }
    @Override public void onConfigurationChanged(Configuration next){
        super.onConfigurationChanged(next);
        applyAppearance();
    }
    private void state(){
        String voiceMode=Companion.voiceMode(this);
        event("theme",Appearance.choice(this),Appearance.active(this));
        event("voiceOptions",""+prefs.getBoolean("sensitive",true),""+prefs.getBoolean("bgChat",false));
        event("version",Installations.version(this));
        event("state",""+api.has("chat"),""+api.has("voice"),""+prefs.getBoolean("speak",true),
            ""+Companion.floating,""+Companion.wake,""+Installations.hasLegacy(this),""+!"none".equals(voiceMode),""+speaking,
            ""+Assistant.selected(this),""+prefs.getBoolean("introSeen",false),""+Companion.retrying,""+prefs.getBoolean("quiet",false),voiceMode);
    }
    private void mediaList(){
        event("sessions",DeviceActions.list(this),""+DeviceActions.granted(this),DeviceActions.preferred());
    }
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        pendingToken=intent.getStringExtra("request");resumeCommand();
        assistInvocation=Intent.ACTION_ASSIST.equals(intent.getAction());
        showAssist();
    }
    private void showAssist(){
        if(!assistInvocation||!loaded||visible!=this||locked())return;
        assistInvocation=false;
        event("assist");
    }
    protected void onResume(){
        super.onResume();visible=this;state();resumeCommand();showAssist();
        getSystemService(NotificationManager.class).cancel(RestartNotice.ID);
        if(!restoreChecked&&!locked()){
            restoreChecked=true;
            page.post(()->{
                if(visible==this&&Companion.current==null&&!locked())Companion.restore(this);
            });
        }
    }
    protected void onPause(){visible=null;super.onPause();}
    private boolean allowBackgroundAudio(){
        return Companion.wake&&!prefs.getBoolean("quiet",false)&&!locked();
    }
    private final android.os.Handler playback=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable checkPlayback=new Runnable(){
        public void run(){
            if(!speaking||visible==MainActivity.this)return;
            if(!allowBackgroundAudio())stopAudio();
            else playback.postDelayed(this,300);
        }
    };
    protected void onStop(){
        playback.removeCallbacks(checkPlayback);
        checkPlayback.run();
        super.onStop();
    }
    protected void onDestroy(){
        if(job!=null)job.cancelled=true;
        loaded=false;session++;stopAudio();workers.shutdownNow();
        if(tts!=null)tts.shutdown();
        page.destroy();super.onDestroy();
    }
    public void onBackPressed(){
        page.evaluateJavascript("window.backPage()",value->{if(!"true".equals(value))moveTaskToBack(true);});
    }
    private void handle(String action,String s){
        switch(action){
            case "theme":
                if(s.equals(Preferences.theme(s))){
                    prefs.edit().putString("theme",s).apply();
                    applyAppearance();
                }
                break;
            case "ask":ask(s.trim());break;
            case "sensitive":
                prefs.edit().putBoolean("sensitive",!prefs.getBoolean("sensitive",true)).apply();state();break;
            case "bgChat":
                if(prefs.getBoolean("bgChat",false)){
                    prefs.edit().putBoolean("bgChat",false).apply();Companion.cancelReply();state();
                }else if(!api.has("chat"))toast("Hubungkan kunci obrolan di Pengaturan dulu.");
                else dialogBuilder().setTitle("Izinkan obrolan latar belakang?")
                    .setMessage("Saat HP terbuka, pertanyaan setelah panggilan Hai Jabar dikirim sebagai teks ke OpenRouter. Suara HP membacakan jawaban dan orang di sekitar bisa mendengarnya. Mode senyap akan dimatikan.")
                    .setNegativeButton("Batal",null).setPositiveButton("Izinkan",(dialog,which)->{
                        prefs.edit().putBoolean("bgChat",true).putBoolean("quiet",false).apply();state();
                    }).show();
                break;
            case "quiet":
                Companion.cancelReply();
                prefs.edit().putBoolean("quiet",!prefs.getBoolean("quiet",false)).apply();state();break;
            case "sessions":mediaList();break;
            case "choose":
                if(!DeviceActions.select(this,s))event("control","Sesi tidak tersedia. Perbarui daftar pemutar.");
                else event("control",s.isEmpty()?"Mengikuti pemutar utama Android.":"Pilihan ini juga berlaku untuk panel dan notifikasi.");
                mediaList();break;
            case "mediaAccess":
                if(DeviceActions.granted(this))startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                else confirm("Kontrol pemutar tertentu?","Android meminta akses notifikasi yang luas untuk melihat sesi media. Jabar hanya memakai nama aplikasi dan status pemutar. Isi notifikasi tidak diproses atau dikirim. Tanpa izin ini, kamu tetap bisa mengontrol pemutar utama.","Ke pengaturan",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
                break;
            case "control":
                String[] input=s.split(":",2);
                if(input.length!=2||!input[0].matches("play|pause|next|previous|toggle|volume"))return;
                event("control",DeviceActions.run(this,input[0],input[1]));
                page.postDelayed(()->{if(visible==this&&loaded)mediaList();},550);break;
            case "role":Assistant.request(this);break;
            case "rolesettings":Assistant.openSettings(this);break;
            case "introSeen":prefs.edit().putBoolean("introSeen",true).apply();break;
            case "activate":keyDialog("profile");break;
            case "preview":greeting();break;
            case "mic":if(!busy)enable("mic");break;
            case "chat":case "voice":keyDialog(action);break;
            case "adminSettings":Installations.adminSettings(this);break;
            case "legacyDetails":Installations.details(this,true);break;
            case "appDetails":Installations.details(this,false);break;
            case "stopServices":
                stopAudio();Companion.change(this,false,false);state();break;
            case "float":
                if(Companion.floating)Companion.change(this,false,Companion.wake);
                else confirm("Tombol mengambang","Geser tombol di atas aplikasi lain. Ketuk untuk kontrol media dan volume tanpa pindah aplikasi. Hentikan lewat notifikasi.","Lanjut",()->enable("float"));
                break;
            case "wake":
                if(Companion.wake)Companion.change(this,Companion.floating,false);
                else requestWake();
                break;
            case "speak":
                prefs.edit().putBoolean("speak",!prefs.getBoolean("speak",true)).apply();
                stopAudio();state();break;
            case "read":speak(s);break;
            case "stop":stopAudio();break;
            case "cancel":if(job!=null)job.cancelled=true;break;
            case "new":
                if(job!=null){toast("Hentikan pemindaian dahulu.");break;}
                stopAudio();session++;api.clear();busy=false;event("clear");break;
            case "scan":
                if(busy||job!=null)break;
                auto="auto".equals(s);
                if(auto)confirm("Hapus permanen di folder pilihan?","Berkas yang cocok persis dengan daftar deteksi akan dihapus tanpa masuk sampah. Termasuk berkas uji EICAR. Hanya berlaku satu kali.","Pilih folder",this::pick);
                else pick();
                break;
        }
    }
    private void pick(){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|(auto?Intent.FLAG_GRANT_WRITE_URI_PERMISSION:0)),26);}
    private AlertDialog.Builder dialogBuilder(){
        boolean light="dawn".equals(Appearance.active(this));
        return new AlertDialog.Builder(this,light?android.R.style.Theme_Material_Light_Dialog_Alert:android.R.style.Theme_Material_Dialog_Alert);
    }
    private void confirm(String title,String body,String yes,Runnable task){
        dialogBuilder().setTitle(title).setMessage(body).setNegativeButton("Batal",null)
            .setPositiveButton(yes,(d,w)->{try{task.run();}catch(Exception e){toast("Tidak dapat melanjutkan.");}}).show();
    }
    private void keyDialog(String name){
        AlertDialog.Builder host=dialogBuilder();
        EditText field=new EditText(host.getContext());
        boolean profile="profile".equals(name);
        field.setHint(profile?"Tempel kode aktivasi":"Kunci OpenRouter baru");
        field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        AlertDialog.Builder dialog=host.setTitle(profile?"Aktifkan profil pribadi":name.equals("chat")?"Kunci obrolan":"Kunci Fish Audio")
            .setMessage(profile?"Kode membuka dua kunci terenkripsi dan menggantikan kunci lama. Chat dan teks yang dibacakan dikirim ke OpenRouter. Kode tetap di HP.":"Disimpan terenkripsi di HP. "+(name.equals("chat")?"Pertanyaan dan konteks obrolan dikirim ke OpenRouter.":"Teks yang dibacakan akan dikirim ke OpenRouter untuk membuat suara."))
            .setView(field).setNegativeButton("Batal",null).setPositiveButton("Simpan",(d,w)->{
                String value=field.getText().toString().trim();
                field.setText("");
                if(profile){
                    try{
                        api.activate(Profile.open(value,OpenRouter.read(getAssets().open("profile.bin"),4096)));
                        state();toast("Obrolan dan Fish Audio aktif.");
                    }catch(Exception e){toast("Profil belum terbuka. Periksa kode aktivasi.");}
                    return;
                }
                if(!value.startsWith("sk-or-")||value.length()<20||value.matches(".*\\s.*")){toast("Format kunci tidak sesuai.");return;}
                save(name,value);
            });
        if(api.has(name))dialog.setNeutralButton("Hapus",(d,w)->save(name,""));
        AlertDialog d=dialog.create();d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();
    }
    private void save(String name,String value){
        try{api.save(name,value);state();toast(value.isEmpty()?"Kunci dihapus.":"Kunci tersimpan.");}
        catch(Exception e){toast("Penyimpanan aman tidak tersedia.");}
    }
    private void requestWake(){
        String mode=Companion.voiceMode(this);
        if("none".equals(mode)){
            toast(Build.VERSION.SDK_INT<30?"Hai Jabar memerlukan Android 11 ke atas.":"Aktifkan pengenal suara Android dan paket bahasa Indonesia.");
            return;
        }
        String privacy="local".equals(mode)?"Pengenalan suara berlangsung di HP.":
            "Pengenal suara Android akan menerima audio selama mode ini aktif. Jabar meminta mode luring, tetapi penyedia dapat mengirim audio ke servernya.";
        confirm("Dengarkan “Hai Jabar”?",privacy+" Mikrofon tetap aktif di latar belakang dan saat layar terkunci. Ini memakai baterai. Matikan lewat notifikasi. Setelah mulai ulang, ketuk pengingat untuk melanjutkan.","Aktifkan",()->{
            Companion.consent(this,mode);
            enable("wake");
        });
    }
    private void enable(String action){
        permissionAction=action;
        if(!"float".equals(action)&&checkSelfPermission(MIC)!=0){requestPermissions(new String[]{MIC},20);return;}
        if(!"mic".equals(action)&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(NOTIFY)!=0){requestPermissions(new String[]{NOTIFY},20);return;}
        if("float".equals(action)&&!Settings.canDrawOverlays(this)){
            startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())),21);return;
        }
        if("mic".equals(action)){
            stopAudio();recording=true;Companion.pause(true);
            try{
                startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"id-ID").putExtra(RecognizerIntent.EXTRA_PROMPT,"Bicara dengan Jabar"),22);
            }catch(Exception e){recording=false;Companion.pause(false);toast("Pengenal suara Android tidak tersedia.");}
        }else Companion.change(this,Companion.floating||action.equals("float"),Companion.wake||action.equals("wake"));
    }
    public void onRequestPermissionsResult(int code,String[] items,int[] results){
        super.onRequestPermissionsResult(code,items,results);
        if(code!=20)return;
        if(results.length==0||results[0]!=0){toast("Izin belum diberikan.");return;}
        page.post(()->{try{enable(permissionAction);}catch(Exception e){toast("Layanan tidak tersedia.");}});
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==33){
            if(result!=RESULT_OK&&!Assistant.selected(this))event("roleHelp");
            state();
        }
        if(code==21&&Settings.canDrawOverlays(this))page.post(()->{try{enable("float");}catch(Exception e){toast("Coba aktifkan kembali.");}});
        if(code==22){
            recording=false;Companion.pause(false);
            if(result==RESULT_OK&&data!=null){
                ArrayList<String> list=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if(list!=null&&!list.isEmpty())ask(list.get(0));
            }
        }
        if(code==26&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri tree=data.getData();
            if(!"content".equals(tree.getScheme())||!DocumentsContract.isTreeUri(tree))return;
            ScannerJob task=new ScannerJob(this);job=task;boolean delete=auto;auto=false;
            event("scan","Memindai folder…","true");
            workers.execute(()->{
                String message;
                try{message=task.run(tree,delete);}catch(Exception e){message="Tidak dapat membaca folder.";}
                final String resultText=message;
                runOnUiThread(()->{job=null;event("scan",resultText,"false");});
            });
        }
    }
    private void ask(String text){
        if(busy||text.isEmpty()||text.length()>4000||locked())return;
        stopAudio();
        String[] cmd=Commands.parse(text);String arg=cmd[1];
        if("scan".equals(cmd[0])){event("security");return;}
        event("user",text);
        try{
            switch(cmd[0]){
                case "hi":event("reply","Ya, aku dengar. Ada yang bisa kubantu?","Fish Audio S3 Pro");
                    if(prefs.getBoolean("speak",true))greeting();return;
                case "clock":case "battery":case "torch":
                    reply(DeviceActions.run(this,cmd[0],arg));return;
                case "play":case "pause":case "toggle":case "next":case "previous":case "volume":
                    event("reply",DeviceActions.run(this,cmd[0],arg),"Perangkat");return;
                case "lock":
                    event("reply","Versi ini tidak meminta hak admin. Gunakan tombol daya HP untuk mengunci layar.","Perangkat");return;
                case "timer":
                    startActivity(new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH,Integer.parseInt(arg)).putExtra(AlarmClock.EXTRA_SKIP_UI,false));
                    event("reply","Periksa durasi di aplikasi Jam.","Perangkat");return;
                case "maps":startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(arg))));event("reply","Peta dibuka.","Perangkat");return;
                case "open":open(arg);return;
                default:chat(text);
            }
        }catch(Exception e){event("reply","Perintah ini tidak tersedia. Periksa aplikasi dan izin HP.","Perangkat");}
    }
    private void open(String name){
        Intent target=null;
        switch(name){
            case "pengaturan":target=new Intent(Settings.ACTION_SETTINGS);break;
            case "wifi":case "wi fi":target=new Intent(Settings.ACTION_WIFI_SETTINGS);break;
            case "bluetooth":target=new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);break;
            case "kamera":target=new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);break;
            case "telepon":target=new Intent(Intent.ACTION_DIAL);break;
            case "kalkulator":target=Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_CALCULATOR);break;
            default:
                PackageManager pm=getPackageManager();
                Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                for(ResolveInfo r:pm.queryIntentActivities(query,0)){
                    if(Commands.normalize(r.loadLabel(pm).toString()).replace(" ","").equals(name.replace(" ",""))){
                        target=pm.getLaunchIntentForPackage(r.activityInfo.packageName);break;
                    }
                }
        }
        if(target==null){reply("Aplikasi tidak ditemukan. Sebutkan nama sesuai ikon di HP.");return;}
        startActivity(target);event("reply","Membuka "+name+".","Perangkat");
    }
    private void reply(String s){answer(s,"Perangkat");}
    private void answer(String text,String model){
        event("reply",text,model);
        if(prefs.getBoolean("speak",true)&&!locked()&&(visible==this||
            (allowBackgroundAudio()&&prefs.getBoolean("bgChat",false))))speak(text);
    }
    private void chat(String text){
        if(!api.has("chat")){event("reply","Hubungkan OpenRouter untuk mengobrol. Perintah HP tetap bisa dipakai tanpa kunci.","Obrolan AI","chat");return;}
        busy=true;int id=session;event("busy");
        workers.execute(()->{
            try{
                String[] r=api.chat(text);
                runOnUiThread(()->{if(id==session){busy=false;answer(r[0],r[1]);}});
            }catch(Exception error){
                int status=error instanceof OpenRouter.Status?((OpenRouter.Status)error).code:0;
                String msg=status==401||status==403?"Akses ditolak. Periksa kunci obrolan.":status==429?"Batas penggunaan tercapai. Coba lagi nanti.":"Belum dapat jawaban. Periksa internet dan ketersediaan model gratis.";
                runOnUiThread(()->{if(id==session){busy=false;event("reply",msg,"OpenRouter",status==401?"chat":"");}});
            }
        });
    }
    private void greeting(){
        stopAudio();speaking=true;state();Companion.pause(true);
        final int id=audioID;
        try{
            player=Greeting.play(this,()->audioDone(""+id));
        }catch(Exception e){localVoice(Greeting.TEXT,id);}
    }
    private void audioDone(String id){if(id.equals(""+audioID))stopAudio();}
    private void stopAudio(){
        playback.removeCallbacks(checkPlayback);audioID++;
        if(player!=null){player.release();player=null;}
        if(tts!=null)tts.stop();
        if(speaking){speaking=false;Companion.pause(false);state();}
    }
    private void localVoice(String text,int id){
        if(id!=audioID)return;
        if(!ready||tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,""+id)<0){stopAudio();toast("Pasang suara bahasa Indonesia di setelan Android.");}
    }
    private void speak(String full){
        if(full.isEmpty()||locked())return;
        stopAudio();speaking=true;state();Companion.pause(true);
        final int id=audioID;
        if(visible!=this)checkPlayback.run();
        String text=full.substring(0,Math.min(full.length(),Math.min(3900,TextToSpeech.getMaxSpeechInputLength())));
        if(!api.has("voice")){localVoice(text,id);return;}
        workers.execute(()->{
            try{
                byte[] bytes=api.speech(text);
                runOnUiThread(()->{
                    if(id!=audioID)return;
                    try{
                        File f=File.createTempFile("audio",".mp3",getCacheDir());
                        try{
                            try(FileOutputStream out=new FileOutputStream(f)){out.write(bytes);}
                            player=new MediaPlayer();
                            try(FileInputStream in=new FileInputStream(f)){player.setDataSource(in.getFD());}
                        }finally{f.delete();}
                        player.setOnCompletionListener(p->audioDone(""+id));
                        player.setOnErrorListener((p,w,e)->{localVoice(text,id);return true;});
                        player.setOnPreparedListener(p->{if(id==audioID)p.start();});player.prepareAsync();
                    }catch(Exception e){localVoice(text,id);}
                });
            }catch(Exception e){runOnUiThread(()->{if(id==audioID){toast("Fish Audio tidak tersedia. Memakai suara HP.");localVoice(text,id);}});}
        });
    }
}
