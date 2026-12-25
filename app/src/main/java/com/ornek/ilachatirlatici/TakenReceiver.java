package com.ornek.ilachatirlatici;

import android.content.*;
import android.app.*;

public class TakenReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        String id=i.getStringExtra("medicineId"), date=i.getStringExtra("date");
        if(id==null || date==null) return;
        Store.markTaken(c,id,date);
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm!=null) nm.cancel(id.hashCode());
    }
}
