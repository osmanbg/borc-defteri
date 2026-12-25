package com.ornek.ilachatirlatici;

import android.app.*;
import android.content.*;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String CHANNEL="ilac_hatirlatma";
    @Override public void onReceive(Context context, Intent intent) {
        String id=intent.getStringExtra("medicineId");
        String name=intent.getStringExtra("name");
        String amount=intent.getStringExtra("amount");
        String date=intent.getStringExtra("date");
        if(id==null || date==null) return;
        if(Store.isTaken(context,id,date)) { scheduleNext(context,id); return; }

        createChannel(context);
        Intent taken=new Intent(context,TakenReceiver.class);
        taken.putExtra("medicineId",id); taken.putExtra("date",date);
        PendingIntent action=PendingIntent.getBroadcast(context, id.hashCode() ^ date.hashCode(), taken,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26
                ? new Notification.Builder(context,CHANNEL)
                : new Notification.Builder(context);
        b.setSmallIcon(android.R.drawable.ic_dialog_info)
         .setContentTitle("İlaç zamanı: "+name)
         .setContentText("Alınacak miktar: "+amount+". Aldıysanız işaretleyin.")
         .setAutoCancel(true)
         .addAction(android.R.drawable.checkbox_on_background,"Aldım",action);
        NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm!=null) nm.notify(id.hashCode(),b.build());

        // 15-minute follow-up, unless marked as taken before then.
        AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        Intent again=new Intent(context,FollowUpReceiver.class);
        again.putExtras(intent);
        PendingIntent f=PendingIntent.getBroadcast(context,id.hashCode() ^ 1515,again,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(am!=null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,System.currentTimeMillis()+15*60*1000L,f);
        scheduleNext(context,id);
    }

    private void scheduleNext(Context c,String id){
        for(Medicine m:Store.getMedicines(c)) if(m.id.equals(id)){ Scheduler.scheduleNext(c,m); break; }
    }
    static void createChannel(Context c){
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel ch=new NotificationChannel(CHANNEL,"İlaç hatırlatmaları",NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("İlaç saatlerinde hatırlatma ve 15 dakika sonra tekrar bildirim.");
            NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
            if(nm!=null) nm.createNotificationChannel(ch);
        }
    }
}
