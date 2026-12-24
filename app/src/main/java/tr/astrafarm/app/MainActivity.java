package tr.astrafarm.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.widget.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff10151d, CARD=0xff1a2430, TEXT=0xffe6f0f3, MUTED=0xff9caebd, MINT=0xff66d6b0;
    private Prefs prefs;
    private LinearLayout root;
    private TextView serviceStatus, calStatus, summary;
    private CheckBox[] enabled=new CheckBox[Prefs.SKILLS];
    private EditText[] cooldown=new EditText[Prefs.SKILLS], room=new EditText[3];
    private CheckBox route,attack,hp,consent,retry;
    private EditText hpLimit,minutes,battery,temp;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); prefs=new Prefs(this);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20),dp(20),dp(20),dp(28));
        scroll.addView(root); setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{ android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()); v.setPadding(a.left,a.top,a.right,a.bottom); return insets; });
        TextView heading=text("ASTRA FARM  2",28,MINT,true); root.addView(heading);
        root.addView(text("Örümcek Zindanı   /   Üç oda",14,MUTED,false));
        LinearLayout status=card();
        status.addView(text("Bağlantı",19,TEXT,true)); serviceStatus=text("Kontrol ediliyor…",15,MUTED,false);status.addView(serviceStatus);
        summary=text("",13,MINT,false);status.addView(summary);
        calStatus=text("Kalibrasyon yok",14,MUTED,false);status.addView(calStatus);
        status.addView(text("İlk deneme için eski Astra hizmetini kapat. Oyunda önce Oku ile ekranı kontrol et, sonra Kurulum ile becerileri seç.",14,TEXT,false));
        consent=check("Oyun kurallarını kontrol ettim; otomasyon iznim var ve hesap riski bana ait.",prefs.consent()); status.addView(consent);
        consent.setOnCheckedChangeListener((buttonView,v)->{prefs.consent(v);if(!v&&FarmService.instance!=null)FarmService.instance.emergencyStop("Onay kaldırıldı");});
        button(status,"Erişilebilirlik ayarlarını aç",false,()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        LinearLayout intel=card();
        intel.addView(text("Ekran analizi",19,TEXT,true));
        hp=check("Akıllı mod · can, hedef, EXP ve geçiş kontrolü",prefs.smart());intel.addView(hp);
        intel.addView(text("Ekran yalnızca cihazda işlenir. Yakın hedef yoksa saldırı bekler. Üç boş okumadan sonra oda değişebilir. Kapalıysa yalnızca zamanlayıcı çalışır.",13,MUTED,false));
        hpLimit=number(prefs.hpLimit()); addRow(intel,"Düşük can eşiği (%)",hpLimit);
        LinearLayout skills=card();skills.addView(text("Beceriler",19,TEXT,true));
        skills.addView(text("Süreleri kendi beceri bekleme sürelerine göre ayarla. Noktaları oyun içinde seç.",13,MUTED,false));
        for(int i=0;i<Prefs.SKILLS;i++){
            LinearLayout row=new LinearLayout(this); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            enabled[i]=check("Beceri "+(i+1),prefs.skillEnabled(i)); row.addView(enabled[i],new LinearLayout.LayoutParams(0,-2,1));
            cooldown[i]=number(prefs.cd(i)); row.addView(cooldown[i],new LinearLayout.LayoutParams(dp(75),-2)); row.addView(text(" sn",14,MUTED,false)); skills.addView(row);
        }
        attack=check("Normal saldırı dokunuşu (oyun AUTO açıksa kapalı bırak)",prefs.attackEnabled());skills.addView(attack);
        LinearLayout path=card();path.addView(text("Üç oda rotası",19,TEXT,true));
        route=check("A → B → C → A turunu kullan",prefs.routeEnabled());path.addView(route);
        path.addView(text("Geçişleri sırayla kaydet. Akıllı modda oda süresi 20 sn aşılırsa ve oda hâlâ doluysa otomasyon durur.",13,MUTED,false));
        for(int i=0;i<3;i++){
            LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.addView(text("Oda "+(char)('A'+i)+" savaş süresi",15,TEXT,false),new LinearLayout.LayoutParams(0,-2,1));
            room[i]=number(prefs.roomSeconds(i));row.addView(room[i],new LinearLayout.LayoutParams(dp(75),-2));row.addView(text(" sn",14,MUTED,false));path.addView(row);
        }
        retry=check("Geçişte hareket yoksa kayıtlı yolu bir kez daha dene",prefs.retry());path.addView(retry);
        LinearLayout safety=card();safety.addView(text("Kontroller",19,TEXT,true));
        battery=number(prefs.minBattery());addRow(safety,"En düşük pil (%)",battery);
        temp=number(prefs.maxTemp());addRow(safety,"Pil sıcaklık sınırı (°C)",temp);
        minutes=number(prefs.maxMinutes()); addRow(safety,"En fazla çalışma (dk)",minutes);
        safety.addView(text("Oyun arka plana geçerse, ekran kilitlenirse, boyutu değişirse veya süre biterse bot durur. Otomatik yeniden başlamaz.",13,MUTED,false));
        button(root,"Kaydet ve Mark2’yi aç",true,()->{if(save())launch();});
        button(root,"Ayarları kaydet",false,()->{if(save())toast("Ayarlar kaydedildi.");});
        button(root,"Kalibrasyon / rotaları temizle",false,()->new AlertDialog.Builder(this).setTitle("Kalibrasyon silinsin mi?").setMessage("Beceri noktaları ve üç oda geçişi yeniden kaydedilecek.").setNegativeButton("Vazgeç",null).setPositiveButton("Sil",(d,w)->{if(FarmService.instance!=null)FarmService.instance.emergencyStop("Kalibrasyon temizlendi");prefs.clearCalibration();refresh();}).show());
        root.addView(text("Deneysel sürüm. Ağ durumunu kontrol eder, verileri internete göndermez. Sıcaklık ölçümü cihaz desteğine bağlıdır.",12,MUTED,false));
    }
    @Override protected void onResume(){super.onResume();refresh();}
    private void refresh(){ if(serviceStatus==null)return;summary.setText(prefs.p.getString("lastRun","")); boolean on=isServiceEnabled();serviceStatus.setText(on?"Erişilebilirlik: Açık":"Erişilebilirlik: Kapalı");serviceStatus.setTextColor(on?MINT:0xffffb86c);
        int n=0;for(int i=0;i<Prefs.SKILLS;i++)if(prefs.point("skill"+i)!=null)n++;int[] r=prefs.routeSizes();calStatus.setText("Beceri: "+n+"/4   ·   A→B: "+r[0]+"   B→C: "+r[1]+"   C→A: "+r[2]); }
    private boolean isServiceEnabled(){ AccessibilityManager a=(AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);for(AccessibilityServiceInfo i:a.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){if(new ComponentName(getPackageName(),FarmService.class.getName()).equals(ComponentName.unflattenFromString(i.getId())))return true;}return false; }
    private boolean save(){
        try {
            android.content.SharedPreferences.Editor e=prefs.p.edit();
            for(int i=0;i<Prefs.SKILLS;i++)e.putBoolean("enabled"+i,enabled[i].isChecked()).putInt("cd"+i,range(cooldown[i],2,180));
            for(int i=0;i<3;i++)e.putInt("room"+i,range(room[i],10,300));
            e.putBoolean("route",route.isChecked()).putBoolean("attack",attack.isChecked()).putBoolean("smart",hp.isChecked()).putBoolean("retry",retry.isChecked()).putInt("battery",range(battery,5,80)).putInt("temp",range(temp,35,45)).putInt("hpLimit",range(hpLimit,10,80)).putInt("minutes",range(minutes,1,180)).putBoolean("consent",consent.isChecked()).apply();
            return true;
        }catch(IllegalArgumentException ex){toast("Süre ve eşikleri geçerli aralıklarda gir. Beceri: 2–180 sn, oda: 10–300 sn, can: %10–80, çalışma: 1–180 dk, pil: %5–80, sıcaklık: 35–45 °C.");return false;}
    }
    private int range(EditText e,int min,int max){int n;try{n=Integer.parseInt(e.getText().toString().trim());}catch(Exception x){throw new IllegalArgumentException();}if(n<min||n>max)throw new IllegalArgumentException();return n;}
    private void launch(){ if(!prefs.consent()){toast("Önce kullanım iznini ve riski onayla."); return;} if(!isServiceEnabled()){toast("Önce erişilebilirlik hizmetini aç.");startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));return;}Intent i=getPackageManager().getLaunchIntentForPackage(Prefs.GAME);if(i==null){toast("Resmî Mark2 mobil uygulaması bulunamadı.");return;}startActivity(i); }
    private void addRow(LinearLayout parent,String name,EditText input){LinearLayout row=new LinearLayout(this);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.addView(text(name,15,TEXT,false),new LinearLayout.LayoutParams(0,-2,1));row.addView(input,new LinearLayout.LayoutParams(dp(80),-2));parent.addView(row);}
    private EditText number(int value){EditText e=new EditText(this);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);e.setSingleLine(true);e.setTextColor(TEXT);e.setText(String.valueOf(value));e.setTextSize(15);return e;}
    private CheckBox check(String s,boolean v){CheckBox x=new CheckBox(this);x.setText(s);x.setTextColor(TEXT);x.setChecked(v);x.setTextSize(14);return x;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(16),dp(14),dp(16),dp(14));c.setBackground(bg(CARD,16));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(16),0,0);root.addView(c,p);return c;}
    private void button(LinearLayout p,String label,boolean primary,Runnable run){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(primary?BG:TEXT);b.setBackground(bg(primary?MINT:0xff2a3846,10));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(10);p.addView(b,lp);b.setOnClickListener(v->run.run());}
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
}
