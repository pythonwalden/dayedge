package cn.huangzhenyang.dayedge;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class Main extends Activity {
    static final int BG=0xfff5f5fa, INK=0xff26233c, MUTED=0xff67647e;
    TextView title, time, detail, button, hint;
    Sky sky;
    boolean requesting;
    final BroadcastReceiver clock = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { render(); }
    };
    int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    GradientDrawable card(int color,int radius) {
        GradientDrawable box=new GradientDrawable();
        box.setColor(color);
        box.setCornerRadius(dp(radius));
        return box;
    }
    LinearLayout stack(LinearLayout parent, int color, int padding, int margin) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));
        l.setBackground(card(color,22));
        if(parent!=null) {
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
            p.topMargin=dp(margin);
            parent.addView(l,p);
        }
        return l;
    }
    TextView line(LinearLayout l,String s,int size,int color,int gap) {
        TextView t=new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(0,dp(gap),0,0);
        l.addView(t);
        return t;
    }
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requesting=b!=null && b.getBoolean("requesting");
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());
            return i.consumeSystemWindowInsets();
        });
        LinearLayout body=stack(null,BG,20,0);
        scroll.addView(body,new FrameLayout.LayoutParams(
            Math.min(dp(520),getResources().getDisplayMetrics().widthPixels),-2,Gravity.CENTER_HORIZONTAL));
        setContentView(scroll);
        line(body,"时隙",29,INK,6).setTypeface(Typeface.DEFAULT_BOLD);
        line(body,"每日可用时间  ·  12 小时 50 分钟",14,MUTED,3);
        LinearLayout hero=stack(body,0xff25223f,22,22);
        sky=new Sky();
        hero.setBackground(sky);
        title=line(hero,"",15,-1,0);
        time=line(hero,"",38,-1,10);
        time.setTypeface(Typeface.create("sans-serif-medium",0));
        detail=line(hero,"",14,0xffdedaf4,5);
        LinearLayout list=stack(body,Color.WHITE,18,16);
        for(Day d:Day.values()) {
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            list.addView(row,-1,dp(51));
            View stripe=new View(this) {
                protected void onDraw(Canvas c) {
                    Symbol.draw(c,d,getWidth()/2f,getHeight()/2f,dp(10));
                }
            };
            stripe.setBackground(card(INK,18));
            row.addView(stripe,dp(32),dp(32));
            line(row,"   "+d.label,16,INK,0).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
            line(row,Day.clock(d.start)+"  –  "+Day.clock(d.end),16,MUTED,0);
        }
        button=line(body,"",16,-1,0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(54));
        lp.topMargin=dp(22);
        button.setLayoutParams(lp);
        button.setGravity(Gravity.CENTER);
        button.setOnClickListener(v->{
            if(Boot.enabled(this) && Settings.canDrawOverlays(this)) {
                enable(false);
            } else if(Settings.canDrawOverlays(this)) {
                enable(true);
            } else {
                requesting=true;
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
            }
        });
        hint=line(body,"",14,MUTED,14);
        hint.setLineSpacing(dp(4),1);
        line(body,"若清理后台后消失，请在系统设置中允许「时隙」自启动，并将省电策略设为「无限制」。",13,MUTED,12);
    }
    protected void onSaveInstanceState(Bundle b) {
        b.putBoolean("requesting",requesting);
        super.onSaveInstanceState(b);
    }
    void enable(boolean on) {
        getSharedPreferences("edge",0).edit().putBoolean("on",on).apply();
        Intent i=new Intent(this,Edge.class);
        if(on) startForegroundService(i); else stopService(i);
        render();
    }
    protected void onResume() {
        super.onResume();
        IntentFilter f=new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(clock,f);
        enable(Settings.canDrawOverlays(this) && (requesting || Boot.enabled(this)));
        requesting=false;
    }
    protected void onStop() {
        super.onStop();
        if(!requesting && !isChangingConfigurations()) finish();
    }
    protected void onPause() {
        unregisterReceiver(clock);
        super.onPause();
    }
    void render() {
        int m=Day.now();
        Day d=Day.current(m);
        Day next=Day.next(m);
        sky.tint=d==null ? 0xffccc7e7 : d.color;
        sky.invalidateSelf();
        title.setTextColor(sky.tint);
        title.setText(d==null ? "休息中" : d.label+"   /   剩余时间");
        time.setText(Day.clock(d==null ? next.start : d.end-m));
        detail.setText(d==null ? "下一时段  ·  "+next.label : "已用 "+(int)(d.fraction(m)*100)+"%    ·    "+Day.clock(d.end)+" 结束");
        boolean on=Boot.enabled(this) && Settings.canDrawOverlays(this);
        button.setBackground(card(on ? 0xffe4dff7 : 0xff5e4998,17));
        button.setTextColor(on ? 0xff49387e : Color.WHITE);
        button.setText(on ? "关闭右侧时间条" : "开启右侧时间条");
        hint.setText(on ? "右侧图标随时间向上移动，百分比表示本时段已用时间。休息时隐藏，下一段从 0% 开始。"
            : "开启后将在屏幕右侧显示已用时间，并随开机启动。若系统弹出列表，请选择「时隙」并允许悬浮窗。");
    }
    class Sky extends GradientDrawable {
        int tint;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Sky() {
            super(Orientation.TL_BR,new int[]{0xff201e35,0xff403962});
            setCornerRadius(dp(22));
        }
        public void draw(Canvas c) {
            super.draw(c);
            float x=getBounds().right-dp(61), y=getBounds().centerY(), r=dp(24);
            paint.setColor(tint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setAlpha(60);
            c.drawCircle(x,y,r*1.68f,paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);
            Day current=Day.current(Day.now());
            if(current==null) c.drawCircle(x,y,r,paint);
            else Symbol.draw(c,current,x,y,r);
            c.drawCircle(x-r*1.36f,y-r,dp(3),paint);
            c.drawCircle(x+r,y+r*1.35f,dp(2),paint);
        }
    }
}
