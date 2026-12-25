package com.ornek.ilachatirlatici;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.util.*;

public class Scheduler {
    public static int requestCode(String id){ return id.hashCode() & 0x7fffffff; }

    public static void scheduleNext(Context c, Medicine m) {
        Calendar now=Calendar.getInstance();
        Calendar next=Calendar.getInstance();
        next.set(Calendar.SECOND,0); next.set(Calendar.MILLISECOND,0);
        next.set(Calendar.HOUR_OF_DAY,m.hour); next.set(Calendar.MINUTE,m.minute);
        boolean found=false;
        for(int i=0;i<8;i++){
            int dow=next.get(Calendar.DAY_OF_WEEK);
            boolean dayOk=m.everyDay || m.days.contains(dow);
            if(dayOk && next.after(now)){ found=true; break; }
            next.add(Calendar.DAY_OF_YEAR,1);
        }
        if(!found) return;
        Intent in=new Intent(c,AlarmReceiver.class);
        in.putExtra("medicineId",m.id);
        in.putExtra("name",m.name);
        in.putExtra("amount",m.amount);
        in.putExtra("date", StoreDate.format(next));
        PendingIntent pi=PendingIntent.getBroadcast(c,requestCode(m.id),in,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        if(am==null) return;
        try {
            if(Build.VERSION.SDK_INT>=31 && am.canScheduleExactAlarms())
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),pi);
            else
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),pi);
        } catch(SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),pi);
        }
    }

    public static void cancel(Context c, Medicine m) {
        Intent in=new Intent(c,AlarmReceiver.class);
        PendingIntent pi=PendingIntent.getBroadcast(c,requestCode(m.id),in,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        if(am!=null) am.cancel(pi);
    }
}
class StoreDate {
    static String format(Calendar c) {
        return new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US).format(c.getTime());
    }
}
