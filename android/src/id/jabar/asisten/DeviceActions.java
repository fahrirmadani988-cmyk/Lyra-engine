package id.jabar.asisten;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.hardware.camera2.*;
import android.media.AudioManager;
import android.media.session.*;
import android.os.*;
import android.provider.Settings;
import android.view.KeyEvent;
import java.util.*;
import org.json.*;

/** Only explicit, local control verbs. AI responses never reach this class. */
final class DeviceActions {
    // A selection lives only for this process. Never fall back to another app on failure.
    private static String preferred="";
    static String preferred(){return preferred;}
    static boolean select(Context c,String id){
        if(id.isEmpty()){preferred="";return true;}
        for(MediaController session:sessions(c)){
            if(id.equals(session.getPackageName())){preferred=id;return true;}
        }
        return false;
    }
    static boolean granted(Context c){
        try{return hasListener(c);}catch(SecurityException ignored){return false;}
    }
    private static boolean hasListener(Context c){
        ComponentName service=new ComponentName(c,SessionAccess.class);
        if(Build.VERSION.SDK_INT>=27)return c.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(service);
        String value=Settings.Secure.getString(c.getContentResolver(),"enabled_notification_listeners");
        if(value!=null)for(String entry:value.split(":"))if(service.equals(ComponentName.unflattenFromString(entry)))return true;
        return false;
    }
    static List<MediaController> sessions(Context c){
        try{
            if(granted(c))return c.getSystemService(MediaSessionManager.class)
                .getActiveSessions(new ComponentName(c,SessionAccess.class));
        }catch(Exception ignored){}
        return Collections.emptyList();
    }
    static String label(Context c,String pkg){
        try{
            PackageManager pm=c.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();
        }catch(Exception e){return pkg;}
    }
    static String list(Context c){
        JSONArray list=new JSONArray();Set<String> shown=new HashSet<>();
        for(MediaController controller:sessions(c)){
            String pkg=controller.getPackageName();
            if(!shown.add(pkg))continue;
            try{
                PlaybackState status=controller.getPlaybackState();
                list.put(new JSONObject().put("id",pkg).put("name",label(c,pkg))
                    .put("playing",status!=null&&status.getState()==PlaybackState.STATE_PLAYING));
            }catch(Exception ignored){}
        }
        return list.toString();
    }
    private static String media(Context c,String action,String app){
        if(app.isEmpty())app=preferred;
        if(app.isEmpty()){
            int key;
            switch(action){
                case "toggle":key=KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;break;
                case "play":key=KeyEvent.KEYCODE_MEDIA_PLAY;break;
                case "pause":key=KeyEvent.KEYCODE_MEDIA_PAUSE;break;
                case "next":key=KeyEvent.KEYCODE_MEDIA_NEXT;break;
                case "previous":key=KeyEvent.KEYCODE_MEDIA_PREVIOUS;break;
                default:return "Perintah tidak tersedia.";
            }
            AudioManager audio=c.getSystemService(AudioManager.class);
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));
            return "Perintah dikirim ke pemutar Android.";
        }
        if(!granted(c))return "Untuk memilih aplikasi, izinkan kontrol pemutar di menu Media.";
        MediaController target=null;
        for(MediaController controller:sessions(c)){
            String pkg=controller.getPackageName();
            if(app.contains(".")){
                if(!app.equals(pkg))continue;
            }else if(!Commands.normalize(label(c,pkg)).replace(" ","").equals(app.replace(" ","")))continue;
            if(target!=null&&!pkg.equals(target.getPackageName()))return "Ada beberapa aplikasi dengan nama ini. Pilih lewat Media.";
            if(target==null)target=controller;
        }
        if(target==null)return "Pemutar ini tidak aktif. Mulai media dari aplikasinya dahulu.";
        MediaController.TransportControls ctl=target.getTransportControls();
        PlaybackState state=target.getPlaybackState();
        if(action.equals("toggle"))action=state!=null&&state.getState()==PlaybackState.STATE_PLAYING?"pause":"play";
        long supported=state==null?0:state.getActions();
        long needed="previous".equals(action)?PlaybackState.ACTION_SKIP_TO_PREVIOUS:
            "next".equals(action)?PlaybackState.ACTION_SKIP_TO_NEXT:
            ("pause".equals(action)?PlaybackState.ACTION_PAUSE:PlaybackState.ACTION_PLAY)|PlaybackState.ACTION_PLAY_PAUSE;
        if(supported!=0&&(supported&needed)==0)return "Pemutar tidak mendukung perintah ini.";
        switch(action){
            case "play":ctl.play();break;
            case "pause":ctl.pause();break;
            case "next":ctl.skipToNext();break;
            case "previous":ctl.skipToPrevious();break;
            default:return "Perintah tidak tersedia.";
        }
        return "Perintah dikirim ke "+label(c,target.getPackageName())+".";
    }
    static String run(Context c,String action,String arg){
        if(c.getSystemService(KeyguardManager.class).isDeviceLocked())return "Buka kunci layar terlebih dahulu.";
        if(!Commands.local(action))return "Perintah memerlukan layar.";
        try{
            switch(action){
                case "clock":return "Sekarang pukul "+android.text.format.DateFormat.getTimeFormat(c).format(new Date())+".";
                case "battery":
                    int percent=c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                    return percent>=0&&percent<=100?"Baterai tersisa "+percent+" persen.":"Informasi baterai tidak tersedia.";
                case "volume":
                    AudioManager audio=c.getSystemService(AudioManager.class);
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,"up".equals(arg)?1:-1,0);
                    return "Volume media "+audio.getStreamVolume(AudioManager.STREAM_MUSIC)+" dari "+audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)+".";
                case "torch":
                    CameraManager cm=c.getSystemService(CameraManager.class);
                    for(String id:cm.getCameraIdList()){
                        CameraCharacteristics info=cm.getCameraCharacteristics(id);
                        if(Boolean.TRUE.equals(info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))&&Integer.valueOf(1).equals(info.get(CameraCharacteristics.LENS_FACING))){
                            cm.setTorchMode(id,"on".equals(arg));return "on".equals(arg)?"Senter menyala.":"Senter mati.";
                        }
                    }
                    return "Senter tidak tersedia.";
                default:return media(c,action,arg);
            }
        }catch(Exception e){return "Kontrol tidak tersedia. Periksa izin dan pemutar.";}
    }
}
