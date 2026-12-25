package com.ornek.ilachatirlatici;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

public class Store {
    private static final String PREF="ilac_hatirlatici";
    private static final String MEDS="medicines";
    private static final String TAKEN="taken";
    private static SharedPreferences p(Context c){ return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    public static List<Medicine> getMedicines(Context c) {
        List<Medicine> out=new ArrayList<>();
        try {
            JSONArray a=new JSONArray(p(c).getString(MEDS,"[]"));
            for(int i=0;i<a.length();i++) out.add(Medicine.fromJson(a.getJSONObject(i)));
        } catch(Exception ignored) {}
        return out;
    }

    public static void saveMedicines(Context c, List<Medicine> list) {
        JSONArray a=new JSONArray();
        try { for(Medicine m:list) a.put(m.toJson()); } catch(Exception ignored) {}
        p(c).edit().putString(MEDS,a.toString()).apply();
    }

    public static String today(){ return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    public static boolean isTaken(Context c, String id, String date) {
        return p(c).getBoolean("taken_"+date+"_"+id,false);
    }
    public static void markTaken(Context c,String id,String date) {
        p(c).edit().putBoolean("taken_"+date+"_"+id,true).apply();
    }
    public static int streak(Context c) {
        List<Medicine> meds=getMedicines(c);
        if(meds.isEmpty()) return 0;
        Calendar cal=Calendar.getInstance();
        int count=0;
        // Count consecutive fully completed days, starting today if all scheduled doses are complete.
        for(int back=0;back<366;back++){
            String date=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(cal.getTime());
            int scheduled=0, done=0;
            int weekday=cal.get(Calendar.DAY_OF_WEEK);
            for(Medicine m:meds){
                if(m.everyDay || m.days.contains(weekday)){
                    scheduled++;
                    if(isTaken(c,m.id,date)) done++;
                }
            }
            if(scheduled==0 || done<scheduled) break;
            count++;
            cal.add(Calendar.DAY_OF_YEAR,-1);
        }
        return count;
    }
}
