package cn.huangzhenyang.dayedge;

import android.content.*;
import android.provider.Settings;

public class Boot extends BroadcastReceiver {
    static boolean enabled(Context c) {
        return c.getSharedPreferences("edge",0).getBoolean("on",false);
    }
    public void onReceive(Context c, Intent intent) {
        if (enabled(c) && Settings.canDrawOverlays(c)) {
            try { c.startForegroundService(new Intent(c,Edge.class)); }
            catch (IllegalStateException | SecurityException e) {
                android.util.Log.w("DayEdge","System prevented start",e);
            }
        }
    }
}
