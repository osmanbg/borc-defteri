package com.ornek.ilachatirlatici;

import android.app.*;
import android.content.*;
import android.os.Build;

public class FollowUpReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        String id=i.getStringExtra("medicineId"), date=i.getStringExtra("date");
        if(id==null || date==null || Store.isTaken(c,id,date)) return;
        String name=i.getStringExtra("name");
        AlarmReceiver.createChannel(c);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"ilac_hatirlatma"):new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_dialog_info)
         .setContentTitle("İlaç hatırlatması")
         .setContentText((name==null?"İlacınız":name)+" henüz alındı olarak işaretlenmedi.")
         .setAutoCancel(true);
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm!=null) nm.notify((id.hashCode() ^ 1515),b.build());
    }
}
