package com.ornek.ilachatirlatici;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class MainActivity extends Activity {
    private LinearLayout root, list;
    private final int green=Color.rgb(22,128,91);
    private static final int REQ_NOTIF=77;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        if(Build.VERSION.SDK_INT>=23) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        requestNotificationPermission();
        AlarmReceiver.createChannel(this);
        build();
        rescheduleAll();
    }

    private void requestNotificationPermission(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},REQ_NOTIF);
    }

    private void build(){
        ScrollView scroll=new ScrollView(this);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24,24,24,24); root.setBackgroundColor(Color.WHITE);
        scroll.addView(root); setContentView(scroll);

        TextView title=text("İlaç Hatırlatıcı",28,true,Color.BLACK);
        root.addView(title);
        TextView subtitle=text("İlacını unutma • Günlük takip",16,false,Color.DKGRAY);
        root.addView(subtitle,params(0,WRAP,0,8));

        int streak=Store.streak(this);
        TextView streakView=text("🔥  "+streak+" gündür düzenli içiyorsun",20,true,green);
        streakView.setGravity(Gravity.CENTER);
        streakView.setPadding(12,20,12,20);
        streakView.setBackgroundColor(Color.rgb(226,244,232));
        root.addView(streakView,params(MATCH,WRAP,0,20));

        Button add=button("+ İlaç Ekle",green);
        root.addView(add,params(MATCH,64,0,18));
        add.setOnClickListener(v->showAddDialog());

        TextView heading=text("İlaçlarım",23,true,Color.BLACK);
        root.addView(heading,params(0,WRAP,0,10));
        list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        renderList();
        TextView note=text("Hatırlatma: İlaç kullanımınızı doktorunuzun önerdiği şekilde takip edin.",13,false,Color.GRAY);
        note.setPadding(0,24,0,12); root.addView(note);
    }

    private void renderList(){
        list.removeAllViews();
        String today=Store.today();
        Calendar cal=Calendar.getInstance();
        int dow=cal.get(Calendar.DAY_OF_WEEK);
        List<Medicine> meds=Store.getMedicines(this);
        boolean any=false;
        for(Medicine m:meds){
            if(!(m.everyDay || m.days.contains(dow))) continue;
            any=true;
            boolean taken=Store.isTaken(this,m.id,today);
            LinearLayout card=new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(16,14,16,14);
            card.setBackgroundColor(taken?Color.rgb(225,245,230):Color.rgb(246,248,247));
            LinearLayout.LayoutParams cp=params(MATCH,WRAP,0,10); list.addView(card,cp);
            TextView name=text(m.name,21,true,Color.BLACK); card.addView(name);
            TextView detail=text(String.format(Locale.getDefault(),"%02d:%02d  •  %s",m.hour,m.minute,m.amount),17,false,Color.DKGRAY);
            card.addView(detail,params(0,WRAP,0,8));
            LinearLayout actions=new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL); card.addView(actions);
            Button takenBtn=button(taken?"✓ Aldım":"Aldım",taken?green:Color.rgb(65,105,225));
            actions.addView(takenBtn,new LinearLayout.LayoutParams(0,58,1));
            takenBtn.setEnabled(!taken);
            takenBtn.setOnClickListener(v->{Store.markTaken(this,m.id,today); renderAll();});
            Button delete=button("Sil",Color.rgb(160,65,65));
            LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(WRAP,58); dp.leftMargin=8; actions.addView(delete,dp);
            delete.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("İlaç silinsin mi?")
                    .setMessage(m.name+" kaydı ve hatırlatması silinecek.")
                    .setNegativeButton("Vazgeç",null).setPositiveButton("Sil",(d,w)->{
                        Scheduler.cancel(this,m); meds.remove(m); Store.saveMedicines(this,meds); renderAll();
                    }).show());
        }
        if(!any){
            TextView empty=text(meds.isEmpty()?"Henüz ilaç eklenmedi.\\n\\nBaşlamak için “İlaç Ekle” butonuna dokun.":"Bugün için planlanmış ilaç yok.",18,false,Color.GRAY);
            empty.setGravity(Gravity.CENTER); empty.setPadding(12,32,12,32); list.addView(empty);
        }
    }

    private void showAddDialog(){
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(24,8,24,0);
        EditText name=new EditText(this); name.setTextSize(19); name.setHint("İlaç adı"); box.addView(name);
        EditText amount=new EditText(this); amount.setTextSize(19); amount.setHint("Kaç adet? Örn. 1 tablet"); amount.setText("1"); box.addView(amount);
        final Calendar chosen=Calendar.getInstance();
        Button time=button("Saat seç: "+String.format(Locale.getDefault(),"%02d:%02d",chosen.get(Calendar.HOUR_OF_DAY),chosen.get(Calendar.MINUTE)),green);
        box.addView(time); time.setOnClickListener(v->new TimePickerDialog(this,(view,h,m)->{
            chosen.set(Calendar.HOUR_OF_DAY,h); chosen.set(Calendar.MINUTE,m);
            time.setText(String.format(Locale.getDefault(),"Saat: %02d:%02d",h,m));
        },chosen.get(Calendar.HOUR_OF_DAY),chosen.get(Calendar.MINUTE),true).show());

        TextView daysTitle=text("Tekrar günleri",18,true,Color.BLACK); daysTitle.setPadding(0,12,0,4); box.addView(daysTitle);
        CheckBox daily=new CheckBox(this); daily.setText("Her gün"); daily.setTextSize(17); daily.setChecked(true); box.addView(daily);
        String[] labels={"Pazartesi","Salı","Çarşamba","Perşembe","Cuma","Cumartesi","Pazar"};
        int[] calendarDays={Calendar.MONDAY,Calendar.TUESDAY,Calendar.WEDNESDAY,Calendar.THURSDAY,Calendar.FRIDAY,Calendar.SATURDAY,Calendar.SUNDAY};
        CheckBox[] checks=new CheckBox[7];
        LinearLayout days=new LinearLayout(this); days.setOrientation(LinearLayout.VERTICAL); box.addView(days);
        for(int i=0;i<7;i++){ checks[i]=new CheckBox(this); checks[i].setText(labels[i]); checks[i].setTextSize(16); checks[i].setChecked(true); days.addView(checks[i]); }
        daily.setOnCheckedChangeListener((b,checked)->{ for(CheckBox c:checks)c.setEnabled(!checked); });
        for(CheckBox c:checks)c.setEnabled(false);

        new AlertDialog.Builder(this).setTitle("Yeni ilaç ekle").setView(box)
            .setNegativeButton("İptal",null)
            .setPositiveButton("Kaydet",(d,w)->{
                String n=name.getText().toString().trim(), a=amount.getText().toString().trim();
                if(n.isEmpty() || a.isEmpty()){ Toast.makeText(this,"İlaç adı ve miktar gerekli.",Toast.LENGTH_LONG).show(); return; }
                Medicine m=new Medicine(); m.id=UUID.randomUUID().toString(); m.name=n; m.amount=a;
                m.hour=chosen.get(Calendar.HOUR_OF_DAY); m.minute=chosen.get(Calendar.MINUTE); m.everyDay=daily.isChecked();
                for(int i=0;i<7;i++) if(checks[i].isChecked()) m.days.add(calendarDays[i]);
                if(!m.everyDay && m.days.isEmpty()){ Toast.makeText(this,"En az bir gün seçmelisin.",Toast.LENGTH_LONG).show(); return; }
                List<Medicine> meds=Store.getMedicines(this); meds.add(m); Store.saveMedicines(this,meds);
                Scheduler.scheduleNext(this,m); renderAll();
            }).show();
    }

    private void rescheduleAll(){ for(Medicine m:Store.getMedicines(this)) Scheduler.scheduleNext(this,m); }
    private void renderAll(){ build(); }
    @Override protected void onResume(){ super.onResume(); if(root!=null) renderAll(); }

    private TextView text(String s,int size,boolean bold,int color){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(null,1); return t;
    }
    private Button button(String s,int color){
        Button b=new Button(this); b.setText(s); b.setTextSize(18); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color)); return b;
    }
    private LinearLayout.LayoutParams params(int width,int height,int top,int bottom){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(width==0?WRAP_CONTENT:width,height);
        p.topMargin=top; p.bottomMargin=bottom; return p;
    }
    private static final int MATCH=LinearLayout.LayoutParams.MATCH_PARENT, WRAP=LinearLayout.LayoutParams.WRAP_CONTENT;
}
