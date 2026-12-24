package tr.astrafarm.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Local, user-started, foreground-only runner. No network, root, hooks or game memory. */
public final class FarmService extends AccessibilityService {
    static FarmService instance;
    private static final int MINT=0xff66d6b0, BG=0xff18232f, TEXT=0xffe6f0f3;
    private final Handler h=new Handler(Looper.getMainLooper());
    private final Runnable tickTask=this::tick, pollTask=new Runnable(){public void run(){reconcile();h.postDelayed(this,450);}};
    private WindowManager wm; private Prefs prefs;
    private LinearLayout panel, setupArea; private TextView status;
    private WindowManager.LayoutParams panelParams;
    private boolean expanded=false, running=false, busy=false, moving=false;
    private int generation=0, room=0, routeStep=0, tour=0, screenW,screenH,gestureCount=0;
    private long started, roomStarted, nextAttack, nextHealth, routeNextAt;
    private final long[] due=new long[Prefs.SKILLS];
    private final boolean[] skillEnabled=new boolean[Prefs.SKILLS];
    private final Point[] skills=new Point[Prefs.SKILLS];
    private final List<List<RouteStep>> routes=new ArrayList<>();
    private Point attackPoint, hpLeft,hpRight;
    private FrameLayout capture; private TextView captureLabel;
    private String captureKey; private int captureRoute=-1;
    private List<RouteStep> recorded; private long lastRecordFinished=0; private Point pendingHpLeft;
    private boolean recordingDispatch=false;
    private String lastStatus="Hazır";

    @Override protected void onServiceConnected(){super.onServiceConnected();instance=this;wm=(WindowManager)getSystemService(WINDOW_SERVICE);prefs=new Prefs(this);h.post(pollTask);}
    @Override public void onAccessibilityEvent(AccessibilityEvent event){if(event==null||prefs==null)return;reconcile();}
    @Override public void onInterrupt(){emergencyStop("Hizmet kesildi");abortCapture();}
    @Override public void onDestroy(){reader.close();h.removeCallbacksAndMessages(null);running=false;generation++;abortCapture();hidePanel();instance=null;super.onDestroy();}
    private long now(){return SystemClock.elapsedRealtime();}
    private int dp(float x){return (int)(getResources().getDisplayMetrics().density*x+.5f);}
    private int[] displaySize(){DisplayMetrics d=new DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(d);return new int[]{d.widthPixels,d.heightPixels};}
    private boolean interactive(){return ((PowerManager)getSystemService(POWER_SERVICE)).isInteractive();}
    private boolean locked(){return ((KeyguardManager)getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked();}
    private boolean gameForeground(){
        if(wm==null)return false;
        // An unknown window is not a trusted target. Never rely on stale package events.
        try {
            AccessibilityNodeInfo node=getRootInActiveWindow();
            if(node!=null&&node.getPackageName()!=null){
                String p=node.getPackageName().toString();
                if(Prefs.GAME.equals(p))return true;
                if(!getPackageName().equals(p))return false;
            }
            for(AccessibilityWindowInfo w:getWindows()){
                if(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION || (!w.isActive()&&!w.isFocused()))continue;
                AccessibilityNodeInfo root=w.getRoot();
                if(root!=null&&root.getPackageName()!=null)return Prefs.GAME.contentEquals(root.getPackageName());
            }
        }catch(RuntimeException ignored){}
        return false;
    }
    private boolean safe(){int[] s=displaySize();return FarmLogic.canContinue(gameForeground(),interactive(),locked(),s[0]==screenW&&s[1]==screenH);}
    private void reconcile(){
        if(prefs==null)return;boolean visible=prefs.consent()&&interactive()&&!locked()&&gameForeground();
        if(!visible){if(previewing){previewing=false;generation++;}if(running)emergencyStop("Oyun ön planda değil");if(captureKey!=null||captureRoute>=0)abortCapture();hidePanel();return;}
        if(running&&!safe())emergencyStop("Ekran boyutu değişti");
        if(captureKey==null&&captureRoute<0&&!recordingDispatch&&panel==null)showPanel();
    }
    private GradientDrawable background(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView label(String t,int size,int color){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);return v;}
    private Button btn(String t,Runnable action){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setTextSize(12);b.setTextColor(TEXT);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(9),0,dp(9),0);b.setBackground(background(0xff304252,8));b.setOnClickListener(v->action.run());return b;}
    private void addBtn(LinearLayout row,String t,Runnable action){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(38));lp.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(btn(t,action),lp);}
    private void showPanel(){
        if(panel!=null||!gameForeground())return;
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(5),dp(4),dp(5),dp(4));panel.setBackground(background(0xe9192533,12));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView title=label("✦ ASTRA",13,MINT);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);title.setPadding(dp(8),0,dp(8),0);row.addView(title);
        addBtn(row,"Oku",this::preview);addBtn(row,"▶ Başlat",this::startRun);addBtn(row,"■ Dur",()->emergencyStop("Kullanıcı durdurdu"));addBtn(row,"Kurulum",()->{if(running)return;expanded=!expanded;setupArea.setVisibility(expanded?View.VISIBLE:View.GONE);});panel.addView(row);
        status=label(lastStatus,12,TEXT);status.setPadding(dp(9),dp(2),dp(9),dp(3));panel.addView(status);
        setupArea=new LinearLayout(this);setupArea.setOrientation(LinearLayout.VERTICAL);
        LinearLayout r1=new LinearLayout(this);for(int i=0;i<Prefs.SKILLS;i++){final int k=i;addBtn(r1,"B"+(i+1),()->startCalibration("skill"+k));}addBtn(r1,"Saldırı",()->startCalibration("attack"));addBtn(r1,"Can",()->startCalibration("hpLeft"));setupArea.addView(r1);
        LinearLayout r2=new LinearLayout(this);for(int i=0;i<3;i++){final int k=i;addBtn(r2,Prefs.ROUTES[i],()->startRecording(k));}setupArea.addView(r2);panel.addView(setupArea);setupArea.setVisibility(expanded?View.VISIBLE:View.GONE);
        panelParams=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);panelParams.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;panelParams.y=dp(12);panelParams.setFitInsetsTypes(0);
        try{wm.addView(panel,panelParams);}catch(RuntimeException e){panel=null;status=null;return;}
        final float[] drag={0,0};final int[] initial={0,0};title.setOnTouchListener((v,e)->{switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:drag[0]=e.getRawX();drag[1]=e.getRawY();initial[0]=panelParams.x;initial[1]=panelParams.y;return true;case MotionEvent.ACTION_MOVE:panelParams.x=initial[0]+(int)(e.getRawX()-drag[0]);panelParams.y=Math.max(0,initial[1]+(int)(e.getRawY()-drag[1]));try{wm.updateViewLayout(panel,panelParams);}catch(RuntimeException ignored){}return true;default:return true;}});
    }
    private void hidePanel(){if(panel!=null){try{wm.removeViewImmediate(panel);}catch(RuntimeException ignored){}panel=null;status=null;setupArea=null;}}
    private void setStatus(String s){lastStatus=s;if(status!=null)status.setText(s);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();setStatus(s);}
    void emergencyStop(String message){
        boolean wasRunning=running;
        generation++;running=false;busy=false;moving=false;previewing=false;
        h.removeCallbacks(tickTask);
        setStatus("Durdu · "+message);
        if(wasRunning){
            long time=now();
            String summary="Son oturum · "+((time-started)/1000)+" sn · "+tour+" tur · "+gestureCount+" işlem";
            if(prefs.smart()&&session!=null)summary+="\n"+session.xpLine(time);
            prefs.p.edit().putString("lastRun",summary+"\n"+message).apply();
            if(!message.equals("Kullanıcı durdurdu")){
                android.os.Vibrator vibrator=getSystemService(android.os.Vibrator.class);
                if(vibrator!=null&&vibrator.hasVibrator())vibrator.vibrate(android.os.VibrationEffect.createOneShot(260,android.os.VibrationEffect.DEFAULT_AMPLITUDE));
            }
        }
    }
    private boolean ensureCalibration(){int[] s=displaySize();if(s[0]<=s[1]){toast("Oyunu yatay aç.");return false;}if(!prefs.bindDisplay(s[0],s[1])){toast("Ekran boyutu değişmiş. Kalibrasyonu uygulamadan temizle.");return false;}return true;}
    private void startCalibration(String key){
        if(previewing)return;if(running)emergencyStop("Kalibrasyon");if(!gameForeground()||!ensureCalibration())return;
        captureKey=key;captureRoute=-1;pendingHpLeft=null;hidePanel();showCapture();
    }
    private void startRecording(int index){
        if(previewing)return;if(running)emergencyStop("Rota kaydı");if(!gameForeground()||!ensureCalibration())return;
        captureKey=null;captureRoute=index;recorded=new ArrayList<>();lastRecordFinished=0;hidePanel();showCapture();
    }
    private void showCapture(){
        if(capture!=null||!gameForeground()||locked()||!interactive()){abortCapture();return;}
        capture=new FrameLayout(this);capture.setBackgroundColor(Color.TRANSPARENT);
        TouchSurface surface=new TouchSurface(this);capture.addView(surface,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout toolbar=new LinearLayout(this);toolbar.setGravity(Gravity.CENTER_VERTICAL);toolbar.setPadding(dp(8),dp(4),dp(4),dp(4));toolbar.setBackground(background(0xf018232f,10));
        captureLabel=label(captureRoute>=0?"ROTA "+Prefs.ROUTES[captureRoute]+" · hareket et, sonra Bitir ("+recorded.size()+")":captureKey.equals("hpLeft")?"Can çubuğu: tam doluyken sol kırmızı uca dokun":captureKey.equals("hpRight")?"Can çubuğunun sağ kırmızı ucuna dokun":captureKey.equals("attack")?"Normal saldırı düğmesine dokun":"Beceri "+(Integer.parseInt(captureKey.substring(5))+1)+" düğmesine dokun",12,TEXT);toolbar.addView(captureLabel);
        if(captureRoute>=0)addBtn(toolbar,"Bitir",this::finishRecording);addBtn(toolbar,"İptal",()->{abortCapture();reconcile();});
        FrameLayout.LayoutParams barParams=new FrameLayout.LayoutParams(-2,-2,captureKey!=null&&captureKey.startsWith("hp")?Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL:Gravity.TOP|Gravity.CENTER_HORIZONTAL);barParams.topMargin=dp(12);barParams.bottomMargin=dp(12);capture.addView(toolbar,barParams);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.setFitInsetsTypes(0);p.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        try{wm.addView(capture,p);}catch(RuntimeException e){capture=null;abortCapture();reconcile();toast("Kalibrasyon ekranı açılamadı");}
    }
    private void removeCapture(){if(capture!=null){try{wm.removeViewImmediate(capture);}catch(RuntimeException ignored){}capture=null;captureLabel=null;}}
    private void abortCapture(){removeCapture();captureKey=null;captureRoute=-1;pendingHpLeft=null;recorded=null;recordingDispatch=false;}
    private void finishRecording(){if(captureRoute<0||recorded==null)return;if(recorded.isEmpty()){toast("Önce hareket kaydet.");return;}int idx=captureRoute,n=recorded.size();long tail=lastRecordFinished==0?1000:now()-lastRecordFinished;boolean ok=prefs.putRoute(idx,recorded,tail);abortCapture();reconcile();toast(ok?Prefs.ROUTES[idx]+" kaydedildi · "+n+" adım":"Rota kaydedilemedi");}
    private final class TouchSurface extends View {
        final ArrayList<Point> points=new ArrayList<>();long begin;int activePointer=-1;boolean multi=false;
        TouchSurface(Context c){super(c);setClickable(true);}
        private Point point(float x,float y){int[] s=displaySize();return new Point(Math.max(0,Math.min(1,x/s[0])),Math.max(0,Math.min(1,y/s[1])));}
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:points.clear();begin=now();activePointer=e.getPointerId(0);multi=false;points.add(point(e.getRawX(),e.getRawY()));return true;
                case MotionEvent.ACTION_POINTER_DOWN:multi=true;return true;
                case MotionEvent.ACTION_MOVE:if(points.size()<895&&!multi&&e.findPointerIndex(activePointer)>=0)points.add(point(e.getRawX(),e.getRawY()));return true;
                case MotionEvent.ACTION_UP:if(!multi&&!points.isEmpty()){points.add(point(e.getRawX(),e.getRawY()));if(captureRoute>=0)recordGesture(new ArrayList<>(points),now()-begin);else calibrate(points.get(points.size()-1));}else toast("Tek parmakla hareket kaydet.");points.clear();activePointer=-1;return true;
                case MotionEvent.ACTION_CANCEL:points.clear();activePointer=-1;return true;
                default:return true;
            }
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
    private void calibrate(Point point){
        if(captureKey==null||!point.valid())return;
        if(captureKey.equals("hpLeft")){pendingHpLeft=point;captureKey="hpRight";removeCapture();showCapture();return;}
        if(captureKey.equals("hpRight")){
            if(pendingHpLeft==null||point.x-pendingHpLeft.x<0.015f||Math.abs(point.y-pendingHpLeft.y)>.025f){abortCapture();reconcile();toast("Can çubuğu yatay olmalı; tekrar seç.");return;}
            prefs.putPoint("hpLeft",pendingHpLeft);prefs.putPoint("hpRight",point);
        }else prefs.putPoint(captureKey,point);
        abortCapture();reconcile();toast("Nokta kaydedildi");
    }
    private void recordGesture(List<Point> path,long duration){
        if(captureRoute<0||recorded==null||recordingDispatch)return;
        if(recorded.size()>=120){toast("120 hareket sınırı; geçişi bitir.");return;}
        long delay=lastRecordFinished==0?0:Math.max(0,now()-duration-lastRecordFinished);
        // A 12s cap avoids long, uncancellable gestures. Split longer movements manually.
        if(duration>12000){toast("12 saniyeden uzun hareketi böl.");return;}
        RouteStep s=new RouteStep(path,duration,delay);if(!s.valid())return;int idx=captureRoute;
        removeCapture();recordingDispatch=true;h.postDelayed(()->{
            if(captureRoute!=idx||recorded==null||!gameForeground()||!interactive()||locked()){abortCapture();reconcile();return;}
            boolean accepted=sendGesture(s.path,s.durationMs,()->{if(captureRoute!=idx||recorded==null)return;recorded.add(s);lastRecordFinished=now();recordingDispatch=false;showCapture();},()->{abortCapture();reconcile();toast("Hareket iptal edildi; geçişi yeniden kaydet.");});
            if(!accepted){abortCapture();reconcile();toast("Hareket gönderilemedi");}
        },100);
    }
    private boolean sendGesture(List<Point> path,long duration,Runnable done,Runnable cancel){
        if(!gameForeground()||!interactive()||locked()||path.isEmpty())return false;
        int[] sz=displaySize();if(!prefs.displayMatches(sz[0],sz[1]))return false;
        Path p=new Path();Point first=path.get(0);p.moveTo(first.x*(sz[0]-1),first.y*(sz[1]-1));for(int i=1;i<path.size();i++){Point t=path.get(i);p.lineTo(t.x*(sz[0]-1),t.y*(sz[1]-1));}
        try{
            GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,Math.max(50,Math.min(12000,duration)))).build();
            return dispatchGesture(g,new GestureResultCallback(){@Override public void onCompleted(GestureDescription d){done.run();}@Override public void onCancelled(GestureDescription d){cancel.run();}},h);
        }catch(RuntimeException e){return false;}
    }
    private void startRun(){
        if(previewing)return;if(running){toast("Zaten çalışıyor");return;}if(captureKey!=null||captureRoute>=0||recordingDispatch)return;if(!prefs.consent()||!gameForeground()||!interactive()||locked())return;
        int[] size=displaySize();if(size[0]<=size[1]||!prefs.displayMatches(size[0],size[1])){toast("Önce yatay ekranda kalibrasyon yap.");return;}screenW=size[0];screenH=size[1];
        int count=0;for(int i=0;i<Prefs.SKILLS;i++){skills[i]=prefs.point("skill"+i);skillEnabled[i]=prefs.skillEnabled(i);if(skillEnabled[i]){count++;if(skills[i]==null){toast("Beceri "+(i+1)+" noktasını Kurulum’dan seç.");return;}}}
        attackPoint=prefs.point("attack");if(prefs.attackEnabled()&&attackPoint==null){toast("Saldırı noktasını seç.");return;}
        if(count==0&&!prefs.attackEnabled()){toast("En az bir beceri veya saldırı etkin olmalı.");return;}
        routes.clear();for(int i=0;i<3;i++)routes.add(prefs.route(i));if(prefs.routeEnabled()&&!FarmLogic.routeComplete(prefs.routeSizes())){toast("Üç geçişi sırayla kaydet.");return;}
        hpLeft=prefs.point("hpLeft");hpRight=prefs.point("hpRight");
        // Keep the panel compact before playback so it cannot cover calibrated controls.
        expanded=false;if(setupArea!=null)setupArea.setVisibility(View.GONE);
        session=new Session();nextGuard=0;lastAction=0;requestAt=0;generation++;running=true;busy=false;moving=false;room=0;tour=0;gestureCount=0;started=roomStarted=now();nextAttack=started;nextHealth=started;for(int i=0;i<due.length;i++)due[i]=started+i*160;setStatus("Çalışıyor · Oda A");schedule(200);
    }
    private void schedule(long ms){h.removeCallbacks(tickTask);if(running)h.postDelayed(tickTask,Math.max(50,ms));}
    private final FrameReader reader=new FrameReader();
    private Session session;
    private long nextGuard,settleAt,lastAction,requestAt;
    private int[] beforeMove;
    private boolean previewing;
    private String phase(){return moving?Prefs.ROUTES[room]:"Oda "+(char)('A'+room);}
    private void preview(){
        if(running||previewing||!gameForeground()||!interactive()||locked())return;
        int[] s=displaySize();
        if(s[0]<=s[1]){toast("Yatay tam ekran gerekli");return;}
        expanded=false;
        if(setupArea!=null)setupArea.setVisibility(View.GONE);
        previewing=true;
        final int token=++generation;
        setStatus("Ekran okunuyor…");
        reader.read(this,s[0],s[1],prefs.point("hpLeft"),prefs.point("hpRight"),v->{
            previewing=false;
            if(token!=generation||!gameForeground())return;
            if(v==null||!v.hud){setStatus("HUD okunamadı · yatay görünümü denetle");return;}
            String xp=v.xp<0?"—":String.format(java.util.Locale.ROOT,"%.1f%%",v.xp/10.);
            setStatus("Can %"+v.hp+"   ·   EXP "+xp+"   ·   "+(v.menu?"Menü açık":v.enemies?"Yakın hedef":"Hedef yok"));
        });
        h.postDelayed(()->{if(token==generation&&previewing){previewing=false;generation++;setStatus("Ekran yanıt vermedi");}},4500);
    }
    private void sample(){
        final int token=generation;
        busy=true;requestAt=now();
        reader.read(this,screenW,screenH,hpLeft,hpRight,v->{
            if(token!=generation||!running)return;
            busy=false;requestAt=0;
            if(!safe()){emergencyStop("Oyun odağı kayboldu");return;}
            if(v==null){emergencyStop("Ekran alınamadı");return;}
            long time=now();
            String reason=session.observe(time,v,prefs.hpLimit());
            if(reason!=null){emergencyStop(reason);return;}
            if(moving)session.movement(beforeMove);
            nextHealth=time+1650;
            setStatus(phase()+" · Tur "+tour+" · Can %"+session.hp+" · "+
                (moving?"Geçiş":session.enemies?"Hedef var":"Bekle")+"\n"+session.xpLine(time));
            schedule(60);
        });
    }
    private void depart(long t){
        moving=true;routeStep=0;settleAt=0;
        beforeMove=session.terrain;
        routeNextAt=t+routes.get(room).get(0).delayMs;
        setStatus((session.retried?"Tekrar · ":"Geçiş · ")+phase());
        schedule(80);
    }
    private void routeTick(long t){
        if(t<routeNextAt){schedule(Math.min(250,routeNextAt-t));return;}
        List<RouteStep> seg=routes.get(room);
        if(routeStep<seg.size()){
            RouteStep step=seg.get(routeStep);
            runGesture(step.path,step.durationMs,()->{
                routeStep++;
                routeNextAt=now()+(routeStep<seg.size()?seg.get(routeStep).delayMs:prefs.routeTail(room));
            });
            return;
        }
        if(prefs.smart()){
            if(settleAt==0){settleAt=t;nextHealth=Math.min(nextHealth,Math.max(t,session.sampledAt+800));schedule(100);return;}
            if(session.sampledAt<settleAt){schedule(120);return;}
            int result=session.arrival();
            if(result==0&&prefs.retry()){depart(t);return;}
            if(result<=0){emergencyStop("Geçiş doğrulanamadı · "+phase());return;}
        }
        room=FarmLogic.nextRoom(room);
        if(room==0)tour++;
        moving=false;roomStarted=t;session.newRoom();
        if(prefs.smart())nextHealth=Math.max(t,session.sampledAt+800);
        setStatus("Varış · "+phase()+" · Tur "+tour);
        schedule(150);
    }
    private void tick(){
        if(!running)return;
        if(!safe()||!prefs.consent()){emergencyStop("Oyun ön planda değil");return;}
        long t=now();
        if(t-started>=prefs.maxMinutes()*60000L){emergencyStop("Süre doldu");return;}
        if(t>=nextGuard){
            nextGuard=t+2500;
            String reason=DeviceGuard.inspect(this,prefs);
            if(reason!=null){emergencyStop(reason);return;}
        }
        if(busy){
            if(requestAt>0&&t-requestAt>4500)emergencyStop("Ekran yanıt vermedi");
            else schedule(200);
            return;
        }
        boolean smart=prefs.smart();
        if(smart&&t>=nextHealth){sample();if(running&&busy)schedule(220);return;}
        if(moving){routeTick(t);return;}
        long elapsed=t-roomStarted,target=FarmLogic.roomMs(prefs.roomSeconds(room));
        if(prefs.routeEnabled()){
            if(smart?session.leave(elapsed,target):elapsed>=target){depart(t);return;}
            if(smart&&session.timeout(elapsed,target)){emergencyStop("Oda temizlenemedi · "+phase());return;}
        }
        if(smart&&(!session.enemies||session.sampledAt<roomStarted)){schedule(180);return;}
        if(t-lastAction<650){schedule(100);return;}
        int skill=FarmLogic.nextSkill(t,due,skillEnabled);
        if(skill!=FarmLogic.NO_SKILL){
            runGesture(Collections.singletonList(skills[skill]),65,()->{
                lastAction=now();due[skill]=lastAction+FarmLogic.cooldownMs(prefs.cd(skill));
            });
            return;
        }
        if(prefs.attackEnabled()&&t>=nextAttack){
            runGesture(Collections.singletonList(attackPoint),70,()->{lastAction=now();nextAttack=lastAction+700;});
            return;
        }
        if(!smart)setStatus(phase()+" · Tur "+tour+" · "+gestureCount+" işlem");
        schedule(180);
    }
    private void runGesture(List<Point> path,long duration,Runnable success){
        if(!safe()){emergencyStop("Oyun odağı kayboldu");return;}final int gen=generation;busy=true;
        boolean accepted=sendGesture(path,duration,()->{if(gen!=generation||!running)return;busy=false;gestureCount++;success.run();schedule(120);},()->{if(gen==generation)emergencyStop("Dokunma iptal edildi");});
        if(!accepted)emergencyStop("Dokunma reddedildi");
        else if(running&&busy){
            final int stepNumber=gestureCount;
            schedule(250);
            h.postDelayed(()->{
                if(running&&gen==generation&&gestureCount==stepNumber&&busy)emergencyStop("Hareket tamamlanamadı");
            },duration+3000);
        }
    }
}
