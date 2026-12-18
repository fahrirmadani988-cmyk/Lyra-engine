package id.jabar.asisten;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

final class Installations {
    private static final String OLD="id.jabar.asisten";
    static boolean hasLegacy(Context c){
        try{c.getPackageManager().getApplicationInfo(OLD,0);return true;}
        catch(PackageManager.NameNotFoundException e){return false;}
    }
    static String version(Context c){
        try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}
        catch(PackageManager.NameNotFoundException e){return "";}
    }
    static void details(Activity a,boolean previous){
        if(previous&&!hasLegacy(a))return;
        String id=previous?OLD:a.getPackageName();
        a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",id,null)));
    }
    static void adminSettings(Activity a){
        if(!hasLegacy(a))return;
        try{
            a.startActivity(new Intent().setClassName("com.android.settings",
                    "com.android.settings.Settings$DeviceAdminSettingsActivity"));
        }catch(ActivityNotFoundException|SecurityException e){
            a.startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
        }
    }
}
