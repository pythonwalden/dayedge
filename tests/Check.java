package cn.huangzhenyang.dayedge;

class Check {
    public static void main(String[] args) {
        int active=0;
        for(int m=0;m<1440;m++) {
            Day d=Day.current(m);
            int start=-1, span=0;
            if(m>=8*60 && m<11*60+30) {start=480; span=210;}
            if(m>=13*60 && m<17*60+20) {start=780; span=260;}
            if(m>=19*60) {start=1140; span=300;}
            if(start<0) {
                if(d!=null || Day.next(m).start!=(m<480?480:m<780?780:1140))
                    throw new AssertionError(m);
            } else {
                active++;
                if(d==null || d.start!=start || d.end!=start+span ||
                    Math.abs(d.fraction(m)-(m-start)/(double)span)>1e-6) throw new AssertionError(m);
            }
        }
        if(active!=770 || !"24:00".equals(Day.clock(1440)) || !"00:00".equals(Day.clock(0)))
            throw new AssertionError();
        System.out.println("PASS: 1440 minutes, 770 active, 670 hidden, midnight rollover");
    }
}
