package com.ornek.ilachatirlatici;

import android.content.*;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        for(Medicine m:Store.getMedicines(c)) Scheduler.scheduleNext(c,m);
    }
}
