package com.ornek.ilachatirlatici;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class Medicine {
    public String id;
    public String name;
    public String amount;
    public int hour;
    public int minute;
    public boolean everyDay;
    public List<Integer> days = new ArrayList<>(); // Calendar: Sunday=1 ... Saturday=7

    public JSONObject toJson() throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", id); o.put("name", name); o.put("amount", amount);
        o.put("hour", hour); o.put("minute", minute); o.put("everyDay", everyDay);
        JSONArray a = new JSONArray();
        for (int d : days) a.put(d);
        o.put("days", a);
        return o;
    }

    public static Medicine fromJson(JSONObject o) throws Exception {
        Medicine m = new Medicine();
        m.id=o.getString("id"); m.name=o.getString("name"); m.amount=o.getString("amount");
        m.hour=o.getInt("hour"); m.minute=o.getInt("minute"); m.everyDay=o.getBoolean("everyDay");
        JSONArray a=o.getJSONArray("days");
        for(int i=0;i<a.length();i++) m.days.add(a.getInt(i));
        return m;
    }
}
