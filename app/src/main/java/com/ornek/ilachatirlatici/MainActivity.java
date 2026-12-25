package com.ornek.ilachatirlatici;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final String PREF = "borc_defteri";
    private static final int GREEN = Color.rgb(22,128,91);
    private static final int LGREEN = Color.rgb(226,244,232);
    private static final int RED = Color.rgb(190,55,55);
    private static final int LRED = Color.rgb(255,235,235);
    private static final int DARK = Color.rgb(35,40,38);
    private static final int GRAY = Color.rgb(110,115,112);
    private static final int LGRAY = Color.rgb(245,247,246);
    private static final int BLUE = Color.rgb(45,105,190);
    private static final int ORANGE = Color.rgb(220,140,30);
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final String[] MONTHS = {"Ocak","Şubat","Mart","Nisan","Mayıs","Haziran",
            "Temmuz","Ağustos","Eylül","Ekim","Kasım","Aralık"};
    private static final String[] CURS = {"TL","USD","EUR","ALTIN"};

    private SharedPreferences prefs;
    private LinearLayout root, bottomNav;
    private String tab = "month";
    private int monthOffset = 0;
    private final List<Entry> entries = new ArrayList<>();

    private static class Entry {
        String id, templateId, month, name, kind, currency = "TL", status = "pending";
        double amount, paid;
        int day = 1, instCur = 0, instTotal = 0;
        boolean recurring;
        double remaining(){ return Math.max(0, amount - paid); }
        boolean isIncome(){ return "INCOME".equals(kind) || "RECEIVE".equals(kind); }
        boolean isPerson(){ return "PAY".equals(kind) || "RECEIVE".equals(kind); }
    }

    private int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density+0.5f); }

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        prefs = getSharedPreferences(PREF, MODE_PRIVATE);
        createChannel(); askNotifPermission(); load();
        ensureMonth(monthKey(0));
        scheduleAll();
        render();
    }

    // ---------- VERİ ----------
    private void load(){
        entries.clear();
        try{
            JSONArray a = new JSONArray(prefs.getString("entries","[]"));
            for(int i=0;i<a.length();i++){
                JSONObject o=a.getJSONObject(i); Entry e=new Entry();
                e.id=o.getString("id"); e.templateId=o.optString("templateId",e.id);
                e.month=o.getString("month"); e.name=o.getString("name");
                e.kind=o.getString("kind"); e.currency=o.optString("currency","TL");
                e.status=o.optString("status","pending");
                e.amount=o.getDouble("amount"); e.paid=o.optDouble("paid",0);
                e.day=o.optInt("day",1); e.instCur=o.optInt("instCur",0);
                e.instTotal=o.optInt("instTotal",0); e.recurring=o.optBoolean("recurring",false);
                entries.add(e);
            }
        }catch(Exception ex){ ex.printStackTrace(); }
    }
    private void save(){
        try{
            JSONArray a=new JSONArray();
            for(Entry e:entries){
                JSONObject o=new JSONObject();
                o.put("id",e.id); o.put("templateId",e.templateId); o.put("month",e.month);
                o.put("name",e.name); o.put("kind",e.kind); o.put("currency",e.currency);
                o.put("status",e.status); o.put("amount",e.amount); o.put("paid",e.paid);
                o.put("day",e.day); o.put("instCur",e.instCur); o.put("instTotal",e.instTotal);
                o.put("recurring",e.recurring);
                a.put(o);
            }
            prefs.edit().putString("entries",a.toString()).apply();
        }catch(Exception ex){ ex.printStackTrace(); }
    }

    private Calendar monthCal(int offset){
        Calendar c=Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH,1);
        c.add(Calendar.MONTH,offset);
        return c;
    }
    private String monthKey(int offset){
        return new SimpleDateFormat("yyyy-MM",Locale.US).format(monthCal(offset).getTime());
    }
    private String prevMonthKey(String mk){
        try{
            Calendar c=Calendar.getInstance();
            c.setTime(new SimpleDateFormat("yyyy-MM",Locale.US).parse(mk));
            c.add(Calendar.MONTH,-1);
            return new SimpleDateFormat("yyyy-MM",Locale.US).format(c.getTime());
        }catch(Exception e){ return mk; }
    }
    private String nextMonthKey(String mk){
        try{
            Calendar c=Calendar.getInstance();
            c.setTime(new SimpleDateFormat("yyyy-MM",Locale.US).parse(mk));
            c.add(Calendar.MONTH,1);
            return new SimpleDateFormat("yyyy-MM",Locale.US).format(c.getTime());
        }catch(Exception e){ return mk; }
    }

    private void ensureMonth(String mk){
        if(prefs.getBoolean("gen_"+mk,false)) return;
        String prev = prevMonthKey(mk);
        List<Entry> add = new ArrayList<>();
        for(Entry e:entries){
            if(!e.month.equals(prev)) continue;
            boolean exists=false;
            for(Entry x:entries)
                if(x.month.equals(mk) && x.templateId.equals(e.templateId)) exists=true;
            if(exists) continue;
            if(e.instTotal>0){
                if(e.instCur>=e.instTotal) continue;
                if("carried".equals(e.status)) continue;
                Entry n=copy(e,mk); n.instCur=e.instCur+1; add.add(n);
            }else if(e.recurring){
                add.add(copy(e,mk));
            }
        }
        entries.addAll(add);
        prefs.edit().putBoolean("gen_"+mk,true).apply();
        save();
    }
    private Entry copy(Entry e,String mk){
        Entry n=new Entry();
        n.id=UUID.randomUUID().toString(); n.templateId=e.templateId; n.month=mk;
        n.name=e.name; n.kind=e.kind; n.currency=e.currency; n.amount=e.amount;
        n.day=e.day; n.instCur=e.instCur; n.instTotal=e.instTotal; n.recurring=e.recurring;
        return n;
    }

    // ---------- EKRAN ----------
    private void baseLayout(){
        LinearLayout outer=new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(Color.WHITE);
        ScrollView sv=new ScrollView(this);
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(16),dp(16),dp(8));
        sv.addView(root,new ScrollView.LayoutParams(MATCH,WRAP));
        outer.addView(sv,new LinearLayout.LayoutParams(MATCH,0,1));
        bottomNav=new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setPadding(dp(8),dp(6),dp(8),dp(6));
        outer.addView(bottomNav,new LinearLayout.LayoutParams(MATCH,dp(70)));
        setContentView(outer);
    }
    private void render(){
        if("graph".equals(tab)) showGraph();
        else if("persons".equals(tab)) showPersons();
        else showMonth();
    }

    private void showMonth(){
        tab="month";
        String mk=monthKey(monthOffset);
        ensureMonth(mk);
        baseLayout();

        LinearLayout head=new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(head,params(MATCH,56,0,0,0,10));
        Button prev=button("◀",LGRAY,DARK,20);
        Button next=button("▶",LGRAY,DARK,20);
        Calendar c=monthCal(monthOffset);
        TextView title=text(MONTHS[c.get(Calendar.MONTH)]+" "+c.get(Calendar.YEAR),24,true,DARK);
        title.setGravity(Gravity.CENTER);
        head.addView(prev,new LinearLayout.LayoutParams(dp(56),dp(56)));
        head.addView(title,new LinearLayout.LayoutParams(0,MATCH,1));
        head.addView(next,new LinearLayout.LayoutParams(dp(56),dp(56)));
        prev.setOnClickListener(v->{ monthOffset--; showMonth(); });
        next.setOnClickListener(v->{ monthOffset++; showMonth(); });

        double income=0, expense=0, paidSum=0, remainSum=0;
        for(Entry e:entries){
            if(!e.month.equals(mk)) continue;
            double tl=toTl(e.amount,e.currency);
            if(e.isIncome()) income+=tl;
            else { expense+=tl; paidSum+=toTl(e.paid,e.currency); remainSum+=toTl(e.remaining(),e.currency); }
        }
        TextView sum=text("Gelir: "+money(income)+" ₺\nÖdeme: "+money(expense)+" ₺  •  Ödenen: "
                +money(paidSum)+" ₺\nKalan ödeme: "+money(remainSum)+" ₺  •  Ay sonu: "
                +money(income-expense)+" ₺",16,true,DARK);
        sum.setBackground(round(LGREEN,14));
        sum.setPadding(dp(14),dp(14),dp(14),dp(14));
        root.addView(sum,params(MATCH,WRAP,0,0,0,16));

        root.addView(text("Gelirler / Alacaklar",20,true,GREEN),params(MATCH,WRAP,0,0,0,8));
        boolean anyIn=false;
        for(Entry e:entries) if(e.month.equals(mk)&&e.isIncome()){ entryRow(e); anyIn=true; }
        if(!anyIn) root.addView(text("Bu ay gelir kaydı yok.",15,false,GRAY),params(MATCH,WRAP,0,0,0,8));

        root.addView(text("Ödemeler / Borçlar",20,true,RED),params(MATCH,WRAP,0,12,0,8));
        boolean anyOut=false;
        for(Entry e:entries) if(e.month.equals(mk)&&!e.isIncome()){ entryRow(e); anyOut=true; }
        if(!anyOut) root.addView(text("Bu ay ödeme kaydı yok.",15,false,GRAY),params(MATCH,WRAP,0,0,0,8));

        Button add=button("+ Kalem Ekle",GREEN,Color.WHITE,20);
        root.addView(add,params(MATCH,62,0,14,0,12));
        add.setOnClickListener(v->entryDialog(null,mk));
        bottomMenu();
    }

    private void entryRow(Entry e){
        int bg = "paid".equals(e.status) ? LGREEN : "carried".equals(e.status) ? LGRAY
                : e.paid>0 ? Color.rgb(255,243,220) : LRED;
        if(e.isIncome() && !"paid".equals(e.status)) bg=LGREEN;
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12),dp(10),dp(12),dp(10));
        card.setBackground(round(bg,12));
        root.addView(card,params(MATCH,WRAP,0,0,0,8));

        String inst = e.instTotal>0 ? "  •  "+e.instCur+"/"+e.instTotal+" taksit" : "";
        String cur = "TL".equals(e.currency) ? "₺" : "ALTIN".equals(e.currency) ? "gr altın" : e.currency;
        card.addView(text(e.name+inst,18,true,DARK),params(MATCH,WRAP,0,0,0,2));
        String detail = money(e.amount)+" "+cur+"  •  Ayın "+e.day+"'i";
        if(e.paid>0 && !"paid".equals(e.status))
            detail += "  •  Ödenen: "+money(e.paid)+"  •  Kalan: "+money(e.remaining());
        if("paid".equals(e.status)) detail += "  •  ✓ Tamamlandı";
        if("carried".equals(e.status)) detail += "  •  → Gelecek aya aktarıldı";
        card.addView(text(detail,15,false,GRAY),params(MATCH,WRAP,0,0,0,8));

        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(row,new LinearLayout.LayoutParams(MATCH,dp(48)));
        Button ok=button("✓ Ödendi",GREEN,Color.WHITE,14);
        Button part=button("Kısmi",ORANGE,Color.WHITE,14);
        Button carry=button("Aktar →",BLUE,Color.WHITE,14);
        Button edit=button("✏️",LGRAY,DARK,14);
        equal(row,ok); equal(row,part); equal(row,carry); equal(row,edit);

        ok.setOnClickListener(v->{
            e.paid=e.amount; e.status="paid"; save(); scheduleAll(); showMonth();
        });
        part.setOnClickListener(v->partialDialog(e));
        carry.setOnClickListener(v->{
            if(e.remaining()<=0){ toast("Kalan tutar yok."); return; }
            String nmk=nextMonthKey(e.month);
            ensureMonth(nmk);
            Entry n=copy(e,nmk);
            n.amount=e.remaining(); n.paid=0;
            entries.add(n);
            e.status="carried";
            save(); scheduleAll(); showMonth();
            toast("Kalan "+money(n.amount)+" gelecek aya aktarıldı.");
        });
        edit.setOnClickListener(v->entryDialog(e,e.month));
    }

    private void partialDialog(Entry e){
        EditText input=new EditText(this);
        input.setHint("Ödenen tutar (kalan: "+money(e.remaining())+")");
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        new AlertDialog.Builder(this)
            .setTitle(e.name+" - kısmi ödeme")
            .setView(input)
            .setNegativeButton("Vazgeç",null)
            .setPositiveButton("Kaydet",(d,w)->{
                double v=parse(input.getText().toString());
                if(v<=0) return;
                e.paid=Math.min(e.amount,e.paid+v);
                if(e.remaining()<=0) e.status="paid";
                save(); showMonth();
            }).show();
    }

    private void entryDialog(Entry editing,String mk){
        ScrollView sv=new ScrollView(this);
        LinearLayout form=new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(10),dp(20),dp(10));
        sv.addView(form);

        EditText name=field(form,"İsim (örn. Kira, Kredi 1, Mahmut)",
                editing!=null?editing.name:"");
        EditText amount=field(form,"Tutar",editing!=null?num(editing.amount):"");
        amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText day=field(form,"Ödeme günü (1-31)",editing!=null?""+editing.day:"1");
        day.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);

        form.addView(text("Tip",16,true,DARK),params(MATCH,WRAP,0,10,0,4));
        RadioGroup kinds=new RadioGroup(this);
        String[] kindNames={"Gelir (maaş vb.)","Sabit gider (kira, fatura, market)",
                "Kredi / taksitli borç","Elden borcum var (kişiye vereceğim)",
                "Alacağım var (kişi bana ödeyecek)"};
        String[] kindVals={"INCOME","EXPENSE","EXPENSE","PAY","RECEIVE"};
        RadioButton[] kr=new RadioButton[5];
        for(int i=0;i<5;i++){
            kr[i]=new RadioButton(this); kr[i].setText(kindNames[i]); kr[i].setTextSize(15);
            kinds.addView(kr[i]);
        }
        int sel=1;
        if(editing!=null){
            if("INCOME".equals(editing.kind)) sel=0;
            else if(editing.instTotal>0) sel=2;
            else if("PAY".equals(editing.kind)) sel=3;
            else if("RECEIVE".equals(editing.kind)) sel=4;
        }
        kr[sel].setChecked(true);
        form.addView(kinds);

        LinearLayout instRow=new LinearLayout(this);
        instRow.setOrientation(LinearLayout.HORIZONTAL);
        form.addView(instRow,params(MATCH,WRAP,0,6,0,0));
        EditText instCur=new EditText(this);
        instCur.setHint("Kaçıncı taksit");
        instCur.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        if(editing!=null&&editing.instCur>0) instCur.setText(""+editing.instCur);
        EditText instTotal=new EditText(this);
        instTotal.setHint("Toplam taksit");
        instTotal.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        if(editing!=null&&editing.instTotal>0) instTotal.setText(""+editing.instTotal);
        instRow.addView(instCur,new LinearLayout.LayoutParams(0,WRAP,1));
        instRow.addView(instTotal,new LinearLayout.LayoutParams(0,WRAP,1));

        form.addView(text("Para birimi",16,true,DARK),params(MATCH,WRAP,0,10,0,4));
        RadioGroup curs=new RadioGroup(this);
        curs.setOrientation(LinearLayout.HORIZONTAL);
        RadioButton[] cr=new RadioButton[4];
        for(int i=0;i<4;i++){
            cr[i]=new RadioButton(this);
            cr[i].setText("ALTIN".equals(CURS[i])?"Altın(gr)":CURS[i]);
            cr[i].setTextSize(14);
            if(editing!=null ? CURS[i].equals(editing.currency) : i==0) cr[i].setChecked(true);
            curs.addView(cr[i]);
        }
        form.addView(curs);

        CheckBox rec=new CheckBox(this);
        rec.setText("Her ay otomatik gelsin (sabit kalem)");
        rec.setTextSize(15);
        rec.setChecked(editing!=null && editing.recurring);
        form.addView(rec,params(MATCH,WRAP,0,10,0,0));

        AlertDialog.Builder b=new AlertDialog.Builder(this)
            .setTitle(editing==null?"Kalem ekle":"Kalemi düzenle")
            .setView(sv)
            .setNegativeButton("Vazgeç",null)
            .setPositiveButton("Kaydet",(d,w)->{
                String n=name.getText().toString().trim();
                double a=parse(amount.getText().toString());
                if(n.isEmpty()||a<=0){ toast("İsim ve tutar gerekli."); return; }
                int kindIdx=1;
                for(int i=0;i<5;i++) if(kr[i].isChecked()) kindIdx=i;
                Entry e = editing!=null ? editing : new Entry();
                if(editing==null){
                    e.id=UUID.randomUUID().toString(); e.templateId=e.id; e.month=mk;
                }
                e.name=n; e.amount=a; e.kind=kindVals[kindIdx];
                e.day=Math.max(1,Math.min(31,(int)parse(day.getText().toString())));
                if(kindIdx==2){
                    e.instCur=Math.max(1,(int)parse(instCur.getText().toString()));
                    e.instTotal=Math.max(e.instCur,(int)parse(instTotal.getText().toString()));
                    e.recurring=false;
                }else{
                    e.instCur=0; e.instTotal=0;
                    e.recurring=rec.isChecked();
                }
                for(int i=0;i<4;i++) if(cr[i].isChecked()) e.currency=CURS[i];
                if(e.paid>=e.amount && e.amount>0){ e.paid=e.amount; e.status="paid"; }
                else if("paid".equals(e.status)) e.status="pending";
                if(editing==null) entries.add(e);
                save(); scheduleAll(); render();
            });
        if(editing!=null){
            b.setNeutralButton("Sil",(d,w)->{
                entries.remove(editing); save(); render();
            });
        }
        b.show();
    }

    // ---------- GRAFİKLER ----------
    private void showGraph(){
        tab="graph"; baseLayout();
        root.addView(text("Borç Durumu Grafiği",24,true,DARK),params(MATCH,WRAP,0,0,0,14));

        double max=1;
        double[][] data=new double[6][2];
        String[] labels=new String[6];
        for(int i=0;i<6;i++){
            int off=i-5;
            String mk=monthKey(off);
            Calendar c=monthCal(off);
            labels[i]=MONTHS[c.get(Calendar.MONTH)];
            for(Entry e:entries){
                if(!e.month.equals(mk)||e.isIncome()) continue;
                data[i][0]+=toTl(e.paid,e.currency);
                data[i][1]+=toTl(e.remaining(),e.currency);
            }
            max=Math.max(max,data[i][0]+data[i][1]);
        }
        for(int i=0;i<6;i++){
            root.addView(text(labels[i]+"  •  Ödenen "+money(data[i][0])
                    +" ₺  •  Kalan "+money(data[i][1])+" ₺",14,true,DARK),
                    params(MATCH,WRAP,0,8,0,4));
            LinearLayout bar=new LinearLayout(this);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setBackground(round(LGRAY,8));
            root.addView(bar,params(MATCH,26,0,0,0,4));
            View0(bar,GREEN,(float)(data[i][0]/max));
            View0(bar,RED,(float)(data[i][1]/max));
        }
        root.addView(text("Yeşil: ödenen   Kırmızı: kalan",13,false,GRAY),
                params(MATCH,WRAP,0,8,0,16));

        root.addView(text("Taksitli Borçlarda Kalan",20,true,DARK),params(MATCH,WRAP,0,6,0,8));
        Map<String,Entry> latest=new LinkedHashMap<>();
        for(Entry e:entries){
            if(e.instTotal<=0) continue;
            Entry old=latest.get(e.templateId);
            if(old==null||e.month.compareTo(old.month)>0) latest.put(e.templateId,e);
        }
        if(latest.isEmpty())
            root.addView(text("Taksitli borç yok.",15,false,GRAY),params(MATCH,WRAP,0,0,0,8));
        for(Entry e:latest.values()){
            int left=Math.max(0,e.instTotal-e.instCur)+("paid".equals(e.status)?0:1);
            if("paid".equals(e.status) && e.instCur>=e.instTotal) left=0;
            double totalLeft=left*e.amount;
            TextView t=text(e.name+": "+e.instCur+"/"+e.instTotal
                    +"  •  Kalan "+left+" taksit  •  Toplam "+money(totalLeft)+" ₺",16,false,DARK);
            t.setBackground(round(LGRAY,10));
            t.setPadding(dp(12),dp(12),dp(12),dp(12));
            root.addView(t,params(MATCH,WRAP,0,0,0,8));
        }
        bottomMenu();
    }
    private void View0(LinearLayout bar,int color,float weight){
        if(weight<=0) return;
        android.view.View v=new android.view.View(this);
        v.setBackgroundColor(color);
        bar.addView(v,new LinearLayout.LayoutParams(0,MATCH,weight));
        android.view.View spacer=new android.view.View(this);
        bar.addView(spacer,new LinearLayout.LayoutParams(0,MATCH,0.0001f));
    }

    // ---------- KİŞİLER ----------
    private void showPersons(){
        tab="persons"; baseLayout();
        root.addView(text("Kişiler (Alacak / Borç)",24,true,DARK),params(MATCH,WRAP,0,0,0,6));
        root.addView(text("Bakiye, 1. sayfadaki kişili satırlardan otomatik hesaplanır. "
                +"Artı: alacağın var, eksi: borcun var.",13,false,GRAY),params(MATCH,WRAP,0,0,0,12));

        root.addView(text("Güncel kurlar (TL karşılığı)",17,true,DARK),params(MATCH,WRAP,0,0,0,6));
        LinearLayout rateRow=new LinearLayout(this);
        rateRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(rateRow,params(MATCH,WRAP,0,0,0,6));
        EditText usd=rateField(rateRow,"USD",rate("USD"));
        EditText eur=rateField(rateRow,"EUR",rate("EUR"));
        EditText gold=rateField(rateRow,"Altın gr",rate("ALTIN"));
        Button saveRate=button("Kurları Kaydet",BLUE,Color.WHITE,15);
        root.addView(saveRate,params(MATCH,50,0,0,0,16));
        saveRate.setOnClickListener(v->{
            prefs.edit()
                .putFloat("rate_USD",(float)parse(usd.getText().toString()))
                .putFloat("rate_EUR",(float)parse(eur.getText().toString()))
                .putFloat("rate_ALTIN",(float)parse(gold.getText().toString()))
                .apply();
            showPersons();
        });

        Map<String,Double> bal=new LinkedHashMap<>();
        for(Entry e:entries){
            if(!e.isPerson()||"carried".equals(e.status)) continue;
            double sign="RECEIVE".equals(e.kind)?1:-1;
            String key=e.name+"|"+e.currency;
            bal.put(key,(bal.containsKey(key)?bal.get(key):0)+sign*e.remaining());
        }
        double grand=0; boolean any=false;
        for(Map.Entry<String,Double> en:bal.entrySet()){
            if(Math.abs(en.getValue())<0.01) continue;
            any=true;
            String[] parts=en.getKey().split("\\|");
            double v=en.getValue();
            double tl=toTl(v,parts[1]);
            grand+=tl;
            String cur="TL".equals(parts[1])?"₺":"ALTIN".equals(parts[1])?"gr altın":parts[1];
            String line=parts[0]+"   "+(v>0?"+":"")+money(v)+" "+cur;
            if(!"TL".equals(parts[1]))
                line+="   ≈ "+(tl>0?"+":"")+money(tl)+" ₺";
            TextView t=text(line,18,true,v>0?GREEN:RED);
            t.setBackground(round(v>0?LGREEN:LRED,10));
            t.setPadding(dp(12),dp(14),dp(12),dp(14));
            root.addView(t,params(MATCH,WRAP,0,0,0,8));
        }
        if(!any)
            root.addView(text("Kişi bakiyesi yok. 1. sayfadan kişili kalem ekle.",15,false,GRAY),
                    params(MATCH,WRAP,0,0,0,8));
        TextView total=text("Genel toplam: "+(grand>0?"+":"")+money(grand)+" ₺",
                20,true,grand>=0?GREEN:RED);
        total.setGravity(Gravity.CENTER);
        total.setBackground(round(LGRAY,12));
        total.setPadding(dp(12),dp(16),dp(12),dp(16));
        root.addView(total,params(MATCH,WRAP,0,10,0,12));
        bottomMenu();
    }
    private EditText rateField(LinearLayout row,String hint,double val){
        EditText e=new EditText(this);
        e.setHint(hint); e.setTextSize(14);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if(val>0) e.setText(num(val));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(56),1);
        p.setMargins(dp(3),0,dp(3),0);
        row.addView(e,p);
        return e;
    }
    private double rate(String cur){
        if("TL".equals(cur)) return 1;
        return prefs.getFloat("rate_"+cur,0);
    }
    private double toTl(double amount,String cur){
        double r=rate(cur);
        return r>0 ? amount*r : amount;
    }

    // ---------- BİLDİRİM ----------
    private void createChannel(){
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.O){
            NotificationChannel ch=new NotificationChannel("odeme_hatirlatma",
                    "Ödeme hatırlatmaları",NotificationManager.IMPORTANCE_HIGH);
            NotificationManager nm=getSystemService(NotificationManager.class);
            if(nm!=null) nm.createNotificationChannel(ch);
        }
    }
    private void askNotifPermission(){
        if(Build.VERSION.SDK_INT>=33 &&
           checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},101);
        }
    }
    private void scheduleAll(){
        AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
        if(am==null) return;
        Calendar now=Calendar.getInstance();
        for(Entry e:entries){
            if(e.isIncome()||"paid".equals(e.status)||"carried".equals(e.status)) continue;
            try{
                Calendar c=Calendar.getInstance();
                c.setTime(new SimpleDateFormat("yyyy-MM",Locale.US).parse(e.month));
                int maxDay=c.getActualMaximum(Calendar.DAY_OF_MONTH);
                c.set(Calendar.DAY_OF_MONTH,Math.min(e.day,maxDay));
                c.set(Calendar.HOUR_OF_DAY,9); c.set(Calendar.MINUTE,0);
                c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0);
                if(!c.after(now)) continue;
                Intent i=new Intent(this,AlarmReceiver.class);
                i.putExtra("title","Ödeme günü: "+e.name);
                i.putExtra("text",money(e.remaining())+" "+e.currency+" ödemen var.");
                int code=e.id.hashCode()&0x7fffffff;
                PendingIntent pi=PendingIntent.getBroadcast(this,code,i,
                        PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                try{
                    if(Build.VERSION.SDK_INT>=31&&am.canScheduleExactAlarms())
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,c.getTimeInMillis(),pi);
                    else
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,c.getTimeInMillis(),pi);
                }catch(SecurityException ex){
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,c.getTimeInMillis(),pi);
                }
            }catch(Exception ex){ ex.printStackTrace(); }
        }
    }

    // ---------- YARDIMCI ----------
    private void bottomMenu(){
        bottomNav.removeAllViews();
        Button m=button("Bu Ay","month".equals(tab)?GREEN:LGRAY,
                "month".equals(tab)?Color.WHITE:DARK,15);
        Button g=button("Grafikler","graph".equals(tab)?GREEN:LGRAY,
                "graph".equals(tab)?Color.WHITE:DARK,15);
        Button p=button("Kişiler","persons".equals(tab)?GREEN:LGRAY,
                "persons".equals(tab)?Color.WHITE:DARK,15);
        equal(bottomNav,m); equal(bottomNav,g); equal(bottomNav,p);
        m.setOnClickListener(v->showMonth());
        g.setOnClickListener(v->showGraph());
        p.setOnClickListener(v->showPersons());
    }
    private void equal(LinearLayout parent,Button b){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,MATCH,1);
        p.setMargins(dp(3),dp(2),dp(3),dp(2));
        parent.addView(b,p);
    }
    private EditText field(LinearLayout form,String hint,String val){
        EditText e=new EditText(this);
        e.setHint(hint); e.setText(val); e.setTextSize(16);
        form.addView(e,new LinearLayout.LayoutParams(MATCH,dp(56)));
        return e;
    }
    private TextView text(String v,int size,boolean bold,int color){
        TextView t=new TextView(this);
        t.setText(v); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        if(bold) t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private Button button(String v,int bg,int fg,int size){
        Button b=new Button(this);
        b.setText(v); b.setTextSize(size); b.setTextColor(fg);
        b.setAllCaps(false); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(4),dp(4),dp(4),dp(4));
        b.setBackground(round(bg,12));
        return b;
    }
    private GradientDrawable round(int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        return d;
    }
    private LinearLayout.LayoutParams params(int w,int h,int l,int t,int r,int b){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h>0?dp(h):h);
        p.setMargins(dp(l),dp(t),dp(r),dp(b));
        return p;
    }
    private double parse(String s){
        try{ return Double.parseDouble(s.trim().replace(",",".")); }
        catch(Exception e){ return 0; }
    }
    private String num(double v){
        return v==Math.floor(v) ? ""+(long)v : ""+v;
    }
    private String money(double v){
        return String.format(new Locale("tr","TR"),"%,.0f",v);
    }
    private void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
}
