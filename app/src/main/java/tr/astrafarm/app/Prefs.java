package tr.astrafarm.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.List;

final class Prefs {
    static final String GAME = "com.mark2.mobileclient";
    static final int SKILLS = 4;
    static final int[] DEFAULT_CD = {12, 15, 20, 25};
    static final String[] ROUTES = {"A → B", "B → C", "C → A"};
    final SharedPreferences p;
    Prefs(Context c) { p = c.getSharedPreferences("astra_farm_settings", Context.MODE_PRIVATE); }
    int cd(int i) { return p.getInt("cd"+i, DEFAULT_CD[i]); }
    boolean skillEnabled(int i) { return p.getBoolean("enabled"+i, i < 3); }
    boolean routeEnabled() { return p.getBoolean("route", false); }
    boolean attackEnabled() { return p.getBoolean("attack", false); }
    boolean smart() { return p.getBoolean("smart", true); }
    int minBattery() { return p.getInt("battery", 15); }
    int maxTemp() { return p.getInt("temp", 42); }
    boolean retry() { return p.getBoolean("retry", false); }
    int hpLimit() { return p.getInt("hpLimit", 22); }
    int roomSeconds(int i) { return p.getInt("room"+i, 35); }
    int maxMinutes() { return p.getInt("minutes", 5); }
    boolean consent() { return p.getBoolean("consent", false); }
    void consent(boolean value) { p.edit().putBoolean("consent", value).apply(); }
    Point point(String key) {
        if (!p.contains(key+"x") || !p.contains(key+"y")) return null;
        Point a = new Point(p.getFloat(key+"x", -1), p.getFloat(key+"y", -1));
        return a.valid()? a : null;
    }
    void putPoint(String key, Point pt) { if(pt.valid()) p.edit().putFloat(key+"x",pt.x).putFloat(key+"y",pt.y).apply(); }
    void removePoint(String key) { p.edit().remove(key+"x").remove(key+"y").apply(); }
    List<RouteStep> route(int i) {
        List<RouteStep> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p.getString("routeData"+i, "[]"));
            if(a.length()>120) return new ArrayList<>();
            for(int j=0; j<a.length(); j++) {
                JSONArray row=a.getJSONArray(j), path=row.getJSONArray(2);
                if(path.length()>900) return new ArrayList<>();
                List<Point> pts=new ArrayList<>();
                for(int k=0;k<path.length();k++){
                    JSONArray pair=path.getJSONArray(k);
                    pts.add(new Point((float)pair.getDouble(0),(float)pair.getDouble(1)));
                }
                RouteStep step = new RouteStep(pts,row.getLong(0),row.getLong(1));
                if(!step.valid()) return new ArrayList<>();
                out.add(step);
            }
        } catch(JSONException e) { return new ArrayList<>(); }
        return out;
    }
    long routeTail(int i) { return p.getLong("tail"+i,1000L); }
    boolean putRoute(int i, List<RouteStep> steps, long finalDelay) {
        if(steps.isEmpty() || steps.size()>120) return false;
        JSONArray a=new JSONArray();
        try {
            for(RouteStep s:steps) {
                if(!s.valid()) return false;
                JSONArray row=new JSONArray(), path=new JSONArray();
                row.put(s.durationMs).put(s.delayMs);
                for(Point point:s.path) path.put(new JSONArray().put((double)point.x).put((double)point.y));
                row.put(path); a.put(row);
            }
            p.edit().putString("routeData"+i,a.toString()).putLong("tail"+i,Math.max(300,Math.min(60000,finalDelay))).apply(); return true;
        } catch(JSONException e) { return false; }
    }
    int[] routeSizes() { return new int[]{route(0).size(),route(1).size(),route(2).size()}; }
    void clearCalibration() {
        SharedPreferences.Editor e=p.edit();
        for(int i=0;i<SKILLS;i++) e.remove("skill"+i+"x").remove("skill"+i+"y");
        for(String key:new String[]{"attack","hpLeft","hpRight"}) e.remove(key+"x").remove(key+"y");
        for(int i=0;i<3;i++) e.remove("routeData"+i).remove("tail"+i);
        e.remove("calWidth").remove("calHeight").apply();
    }
    boolean bindDisplay(int w,int h) {
        int ow=p.getInt("calWidth",0),oh=p.getInt("calHeight",0);
        if(ow!=0&&(ow!=w||oh!=h)) return false;
        p.edit().putInt("calWidth",w).putInt("calHeight",h).apply(); return true;
    }
    boolean displayMatches(int w,int h){return p.getInt("calWidth",0)==w&&p.getInt("calHeight",0)==h;}
}
