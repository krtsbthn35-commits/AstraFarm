package tr.astrafarm.app;

import java.util.Locale;

/** Stateful decisions consume fresh observations only. Timestamps are monotonic milliseconds. */
final class Session {
    int emptyFrames, lastXp=-1, pending=-1, gain, matches;
    long pendingAt, baselineAt, acceptedAt, lastEnemy, sampledAt;
    boolean enemies;
    int hp=-1;
    int[] terrain;
    int maxMotion=-1;
    boolean retried;
    String observe(long time, Vision v,int threshold){
        if(!v.hud)return "HUD kayıp · bağlantıyı ve ölçeği kontrol et";
        if(v.menu)return "Karakter veya çanta açık";
        if(v.hp==0)return "Can görünmüyor · olası ölüm";
        if(v.hp<threshold)return "Düşük can · %"+v.hp;
        sampledAt=time;hp=v.hp;enemies=v.enemies;
        if(enemies){lastEnemy=time;emptyFrames=0;}else emptyFrames++;
        terrain=v.terrain;
        accept(time,v.xp);
        return null;
    }
    void accept(long time,int xp){
        if(xp<0||xp>999){pending=-1;matches=0;return;}
        if(pending<0||xp<pending||xp-pending>5||time-pendingAt>6500){
            pending=xp;matches=1;pendingAt=time;return;
        }
        pending=xp;pendingAt=time;matches++;
        if(matches<2)return;
        if(lastXp<0){
            lastXp=xp;baselineAt=acceptedAt=time;return;
        }
        int delta=xp-lastXp;
        if(lastXp>=950&&xp<=50)delta+=1000;
        // Refuse an implausible jump, or a loss (death, stale frame, etc.).
        if(delta<0||delta>Math.min(60,5+(time-acceptedAt)/1000))return;
        gain+=delta;lastXp=xp;acceptedAt=time;
    }
    String xpLine(long time){
        if(lastXp<0||time-acceptedAt>12000)return "EXP okunuyor";
        String v=String.format(Locale.ROOT,"EXP %.1f%%",lastXp/10.);
        if(acceptedAt-baselineAt<60000)return v+" · hız ölçülüyor";
        return v+String.format(Locale.ROOT," · +%.1f puan/sa",gain*360000./(acceptedAt-baselineAt));
    }
    boolean leave(long elapsed,long target){
        return emptyFrames>=3&&elapsed>=Math.min(target,9000);
    }
    boolean timeout(long elapsed,long target){
        return elapsed>=target+20000;
    }
    void newRoom(){emptyFrames=0;lastEnemy=0;retried=false;maxMotion=-1;}
    void movement(int[] start){maxMotion=Math.max(maxMotion,Vision.motion(start,terrain));}
    int arrival(){
        if(maxMotion>=25)return 1;
        if(maxMotion<0||retried)return -1;
        retried=true;maxMotion=-1;return 0;
    }
    static String device(boolean online,int battery,int minimum,int tenths,int maxC,int thermal){
        if(!online)return "Ağ bağlantısı kesildi";
        if(battery>=0&&battery<=minimum)return "Pil düşük · %"+battery;
        if(thermal>=3||tenths>=maxC*10)return "Cihaz ısındı · soğumasını bekle";
        return null;
    }
}
