package id.jabar.asisten;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.*;
import android.os.Build;
import android.provider.Settings;

final class Assistant {
    static boolean selected(Activity a) {
        try {
            if(Build.VERSION.SDK_INT>=29){
                RoleManager rm=a.getSystemService(RoleManager.class);
                if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT))return rm.isRoleHeld(RoleManager.ROLE_ASSISTANT);
            }
            String name=Settings.Secure.getString(a.getContentResolver(),"assistant");
            return name!=null && name.startsWith(a.getPackageName()+"/");
        }catch(Exception ignored){return false;}
    }
    static void request(Activity a){
        if(!selected(a)&&Build.VERSION.SDK_INT>=29){
            try{
                RoleManager rm=a.getSystemService(RoleManager.class);
                if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT)){
                    a.startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT),33);
                    return;
                }
            }catch(Exception ignored){}
        }
        openSettings(a);
    }
    static void openSettings(Activity a){
        try{a.startActivity(new Intent("android.settings.VOICE_INPUT_SETTINGS"));}
        catch(ActivityNotFoundException e){a.startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));}
    }
}
