package com.gametork.torkai;
import android.content.*;
public final class LearningBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())&&LearningWorker.prefs(c).getBoolean("auto",true)){LearningWorker.schedule(c);LearningNotification.waiting(c);}}
}
