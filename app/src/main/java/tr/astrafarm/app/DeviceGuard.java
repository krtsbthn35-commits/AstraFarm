package tr.astrafarm.app;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.BatteryManager;
import android.os.PowerManager;

final class DeviceGuard {
    static String inspect(Context context,Prefs prefs){
        try{
            ConnectivityManager cm=context.getSystemService(ConnectivityManager.class);
            PowerManager pm=context.getSystemService(PowerManager.class);
            Intent i=context.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int level=-1,temp=-1;
            if(i!=null){
                int raw=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
                int scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,100);
                if(raw>=0&&scale>0)level=raw*100/scale;
                temp=i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);
            }
            return Session.device(cm.getActiveNetwork()!=null,level,prefs.minBattery(),temp,prefs.maxTemp(),pm.getCurrentThermalStatus());
        }catch(RuntimeException e){return "Cihaz durumu alınamadı";}
    }
}
