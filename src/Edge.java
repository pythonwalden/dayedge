package cn.huangzhenyang.dayedge;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;

public class Edge extends Service {
    private WindowManager windows;
    private Rail rail;
    private Notification notification;
    private final BroadcastReceiver changes = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { refresh(); }
    };
    public IBinder onBind(Intent i) { return null; }

    public void onCreate() {
        super.onCreate();
        windows = getSystemService(WindowManager.class);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("edge","时间条",NotificationManager.IMPORTANCE_LOW));
        notification = new Notification.Builder(this,"edge")
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle("时隙 · 右侧时间条已开启")
            .setContentText("休息时自动隐藏，轻触打开设置")
            .setShowWhen(false).setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE))
            .build();
        startForeground(1,notification);
        IntentFilter f = new IntentFilter();
        for (String action : new String[]{Intent.ACTION_TIME_TICK, Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_SCREEN_OFF, Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT}) f.addAction(action);
        registerReceiver(changes,f);
        refresh();
    }
    public int onStartCommand(Intent i, int flags, int id) {
        startForeground(1,notification);
        refresh();
        return START_STICKY;
    }
    private void hide() {
        if (rail != null) windows.removeViewImmediate(rail);
        rail = null;
    }
    private void refresh() {
        if (!Boot.enabled(this) || !Settings.canDrawOverlays(this)) {
            hide();
            stopSelf();
            return;
        }
        int m = Day.now();
        Day d = Day.current(m);
        if (d == null || !getSystemService(PowerManager.class).isInteractive()
                || getSystemService(KeyguardManager.class).isKeyguardLocked()) {
            hide();
            return;
        }
        if (rail == null) {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                Math.round(63*dm.density), Math.round(Math.min(490*dm.density,dm.heightPixels*.54f)),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
            p.alpha = .8f;
            if (Build.VERSION.SDK_INT >= 30) p.setFitInsetsTypes(0);
            if (Build.VERSION.SDK_INT >= 31)
                p.alpha = Math.min(p.alpha,getSystemService(android.hardware.input.InputManager.class)
                    .getMaximumObscuringOpacityForTouch());
            Rail view = new Rail(this);
            try { windows.addView(view,p); rail = view; }
            catch (WindowManager.BadTokenException | SecurityException e) {
                android.util.Log.w("DayEdge","Overlay unavailable",e);
                stopSelf();
                return;
            }
        }
        rail.day = d;
        rail.progress = d.fraction(m);
        rail.invalidate();
    }
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        hide();
        refresh();
    }
    public void onDestroy() {
        unregisterReceiver(changes);
        hide();
        super.onDestroy();
    }
    static class Rail extends View {
        final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        Day day;
        float progress;
        Rail(Context c) { super(c); }
        protected void onDraw(Canvas c) {
            float u=getResources().getDisplayMetrics().density;
            c.scale(u,u);
            float w=getWidth()/u, h=getHeight()/u, y=h-15-(h-30)*progress;
            int dark=0xff211e35;
            ink.setColor(0xdfffffff);
            c.drawRoundRect(w-11,9,w,h-9,5,5,ink);
            ink.setColor(dark);
            c.drawRoundRect(w-10,10,w,h-10,5,5,ink);
            ink.setColor(day.color);
            c.drawRoundRect(w-9,y-4,w-1,h-11,4,4,ink);
            ink.setColor(0xafffffff);
            for(int i=1;i<4;i++)
                c.drawCircle(w-5,15+(h-30)*i/4,1.35f,ink);
            ink.setColor(dark);
            c.drawRoundRect(0,y-11,w-6,y+11,11,11,ink);
            c.drawCircle(w-15,y,14.5f,ink);
            ink.setColor(Color.WHITE);
            ink.setTypeface(Typeface.DEFAULT_BOLD);
            ink.setTextSize(12);
            ink.setTextAlign(Paint.Align.CENTER);
            c.drawText((int)(progress*100)+"%",18,y+4,ink);
            Symbol.draw(c,day,w-15,y,10);
        }
    }
}
