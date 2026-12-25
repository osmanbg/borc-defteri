package com.ornek.ilachatirlatici;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent){
        NotificationManager nm=(NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm==null) return;
        Uri sound=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        AudioAttributes attrs=new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.O){
            NotificationChannel ch=new NotificationChannel("odeme_hatirlatma",
                    "Ödeme hatırlatmaları",NotificationManager.IMPORTANCE_HIGH);
            ch.setSound(sound,attrs); ch.enableVibration(true);
            nm.createNotificationChannel(ch);
        }
        Intent open=new Intent(context,MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi=PendingIntent.getActivity(context,1,open,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=Build.VERSION_CODES.O
                ? new Notification.Builder(context,"odeme_hatirlatma")
                : new Notification.Builder(context);
        b.setSmallIcon(android.R.drawable.ic_dialog_info)
         .setContentTitle(intent.getStringExtra("title"))
         .setContentText(intent.getStringExtra("text"))
         .setContentIntent(pi).setAutoCancel(true)
         .setSound(sound,attrs)
         .setVibrate(new long[]{0,400,200,400})
         .setPriority(Notification.PRIORITY_HIGH);
        nm.notify((int)(System.currentTimeMillis()%100000),b.build());
    }
}
