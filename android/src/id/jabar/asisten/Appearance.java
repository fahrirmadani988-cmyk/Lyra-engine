package id.jabar.asisten;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;

final class Appearance {
    static String choice(Context c){
        return Preferences.theme(c.getSharedPreferences("options",0).getString("theme","glass"));
    }
    static String active(Context c){
        boolean night=(c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        return Preferences.resolve(choice(c),night);
    }
    static int[] colors(Context c){
        switch(active(c)){
            case "dawn":return new int[]{0xffffedcf,0xfffff3e5,0xff964828,0xff66321e};
            case "forest":return new int[]{0xff0c332f,0xff071f1e,0xff206055,0xff0d3935};
            case "oled":return new int[]{0xff000000,0xff000000,0xff303033,0xff101012};
            default:return new int[]{0xff142943,0xff0d223b,0xff385579,0xff102a47};
        }
    }
    @SuppressWarnings("deprecation")
    static int apply(Activity a){
        int[] palette=colors(a);
        boolean light=active(a).equals("dawn");
        Window w=a.getWindow();
        if(Build.VERSION.SDK_INT<35){
            w.setStatusBarColor(palette[0]);w.setNavigationBarColor(palette[1]);
        }
        if(Build.VERSION.SDK_INT>=30){
            WindowInsetsController ctl=w.getDecorView().getWindowInsetsController();
            int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if(ctl!=null)ctl.setSystemBarsAppearance(light?flags:0,flags);
        }else{
            View v=w.getDecorView();
            int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            v.setSystemUiVisibility((v.getSystemUiVisibility() & ~flags)|(light?flags:0));
        }
        return palette[0];
    }
}
