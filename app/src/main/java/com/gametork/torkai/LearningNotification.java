package com.gametork.torkai;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;

final class LearningNotification {
    static final String CHANNEL="tork_learning";
    static final int ID=4104;
    static androidx.work.ForegroundInfo info(Context c,String detail,int id){
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Tork AI öğrenme durumu",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL):new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("Tork AI öğreniyor").setContentText(detail).setStyle(new Notification.BigTextStyle().bigText(detail)).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false);
        return new androidx.work.ForegroundInfo(id,b.build(),Build.VERSION.SDK_INT>=29?android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC:0);
    }
    static void cancel(Context c){NotificationManager m=c.getSystemService(NotificationManager.class);if(m!=null)m.cancel(ID);}
    static void waiting(Context c){ /* WorkManager owns active notifications; never post an idle one. */ }
}
