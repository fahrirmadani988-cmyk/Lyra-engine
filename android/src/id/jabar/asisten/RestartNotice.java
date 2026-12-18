package id.jabar.asisten;

import android.app.*;
import android.content.*;
import android.os.Build;

public final class RestartNotice extends BroadcastReceiver {
    static final int ID=55;
    @Override public void onReceive(Context c,Intent i){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
        if(!c.getSharedPreferences("listener",0).getBoolean("wake",false)||Companion.wake)return;
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return;
        if(c.checkSelfPermission("android.permission.RECORD_AUDIO")!=0)return;
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("resume","Pengingat setelah mulai ulang",NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open=PendingIntent.getActivity(c,ID,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        nm.notify(ID,new Notification.Builder(c,"resume").setSmallIcon(c.getApplicationInfo().icon)
                .setContentTitle("Lanjutkan Hai Jabar")
                .setContentText("Ketuk untuk mengaktifkan kembali mikrofon setelah HP dimulai ulang.")
                .setContentIntent(open).setAutoCancel(true).build());
    }
}
