package cn.huangzhenyang.dayedge;

import java.time.LocalTime;

enum Day {
    MORNING("上午", 480, 690, 0xff50cbb4),
    AFTERNOON("下午", 780, 1040, 0xffffae69),
    NIGHT("晚上", 1140, 1440, 0xffbda4f5);

    final String label;
    final int start, end, color;
    Day(String label, int start, int end, int color) {
        this.label = label;
        this.start = start;
        this.end = end;
        this.color = color;
    }
    static int now() { return LocalTime.now().toSecondOfDay()/60; }
    static Day current(int minute) {
        for (Day d : values()) if (minute >= d.start && minute < d.end) return d;
        return null;
    }
    static Day next(int minute) {
        for (Day d : values()) if (minute < d.start) return d;
        return MORNING;
    }
    float fraction(int minute) {
        return Math.max(0f, Math.min(1f, (minute-start)/(float)(end-start)));
    }
    static String clock(int m) { return String.format(java.util.Locale.ROOT,"%02d:%02d",m/60,m%60); }
}
