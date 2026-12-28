package cn.huangzhenyang.dayedge;

import android.graphics.*;

final class Symbol {
    static void draw(Canvas c, Day day, float x, float y, float radius) {
        c.save();
        c.translate(x,y);
        c.scale(radius/10,radius/10);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(day.color);
        if(day==Day.MORNING) {
            Path leaf=new Path();
            leaf.moveTo(-6,6);
            leaf.cubicTo(-11,-5,-1,-7,8,-9);
            leaf.cubicTo(8,1,5,10,-6,6);
            c.drawPath(leaf,p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xff193b40);
            Path vein=new Path();
            vein.moveTo(-7,7);
            vein.quadTo(-3,1,5,-6);
            vein.moveTo(-2,1);
            vein.lineTo(-2,-3);
            vein.moveTo(0,-1);
            vein.lineTo(4,-1);
            c.drawPath(vein,p);
            p.setColor(0xff92efd2);
            c.drawLine(-8,9,-5,5,p);
        } else if(day==Day.AFTERNOON) {
            p.setColor(0xff81d9ad);
            for(int i=0;i<2;i++) {
                Path leaf=new Path();
                leaf.moveTo(0,0);
                leaf.quadTo(0,8,9,8);
                leaf.quadTo(9,0,0,0);
                c.drawPath(leaf,p);
                c.rotate(180);
            }
            Path petal=new Path();
            petal.moveTo(0,0);
            petal.cubicTo(-8,-7,-1,-12,2,-9);
            petal.cubicTo(5,-6,2,-2,0,0);
            for(int layer=0;layer<2;layer++) {
                for(int i=0;i<7;i++) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(layer==0 ? 0xffe0ede7 : 0xfffffff8);
                    c.drawPath(petal,p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(.65f);
                    p.setColor(0xff9fbfb6);
                    c.drawPath(petal,p);
                    c.rotate(360f/7);
                }
                c.rotate(180f/7);
                c.scale(.61f,.61f);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xffffca68);
            c.drawCircle(0,0,5,p);
        } else {
            Path moon=new Path(), cut=new Path();
            moon.addCircle(-.5f,.5f,9.5f,Path.Direction.CW);
            cut.addCircle(4,-3.8f,8.5f,Path.Direction.CW);
            moon.op(cut,Path.Op.DIFFERENCE);
            c.drawPath(moon,p);
            p.setColor(0xffffedab);
            Path star=new Path();
            star.moveTo(5,-10);
            star.quadTo(5.5f,-5.5f,10,-5);
            star.quadTo(5.5f,-4.5f,5,0);
            star.quadTo(4.5f,-4.5f,0,-5);
            star.quadTo(4.5f,-5.5f,5,-10);
            c.drawPath(star,p);
        }
        c.restore();
    }
}
