package local.home.happwifi;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Scalable night landscape. The window lights follow the service state. */
final class Horizon extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean lit;

    Horizon(Context c) { super(c); }
    void light(boolean value) {
        if (lit != value) { lit = value; invalidate(); }
    }
    void shape(Canvas c,int color,float... xy) {
        path.reset();
        path.moveTo(xy[0], xy[1]);
        for(int i=2;i<xy.length;i+=2) path.lineTo(xy[i],xy[i+1]);
        path.close(); p.setColor(color); c.drawPath(path,p);
    }
    void pine(Canvas c,float x,float y,float h,int color) {
        for(int i=0;i<3;i++){
            float r=h*(.12f+.04f*i), v=y-h+h*i*.24f;
            shape(c,color,x,v,x-r,v+h*.52f,x+r,v+h*.52f);
        }
    }
    @Override protected void onDraw(Canvas c) {
        c.scale(getWidth()/340f,getHeight()/172f);
        p.setShader(new LinearGradient(0,0,320,170,0xff15283b,lit?0xff12646b:0xff334967,Shader.TileMode.CLAMP));
        c.drawRect(0,0,340,172,p);p.setShader(null);
        p.setColor(0xa6c8fff9);
        for(int j=0;j<20;j++) c.drawCircle(186+(j*73)%151,8+(j*41)%69,j%4==0?1:.55f,p);
        p.setColor(0x1de1fffd);c.drawCircle(282,48,30,p);
        p.setColor(0xffc7fff2);c.drawCircle(282,48,17,p);
        shape(c,0xff345b70,0,146,110,113,156,130,228,70,260,99,309,62,340,87,340,172,0,172);
        shape(c,0xff22425b,0,130,52,124,111,135,174,103,214,124,307,80,340,100,340,172,0,172);
        for(int i=0;i<16;i++) pine(c,140+i*14,139-i,14+i*7%25,0xff19394b);
        shape(c,0xff132f40,0,147,65,136,135,152,214,125,287,125,340,103,340,172,0,172);
        int warm=lit?0xffffd795:0xff9ec2ce;
        shape(c,0xff75939e,212,105,234,84,256,105,256,134,212,134);
        shape(c,0xff375667,256,105,291,105,291,134,256,134);
        shape(c,0xff0c2032,206,107,234,79,270,79,298,107,254,107,234,88,214,107);
        p.setColor(warm);c.drawRect(221,111,229,125,p);c.drawRect(263,111,283,125,p);
        p.setColor(0xff162738);c.drawRect(272,111,274,125,p);c.drawRect(236,111,246,134,p);
        pine(c,192,145,56,0xff0c2534);pine(c,307,147,72,0xff0c2534);
        shape(c,0xff0b1f2c,0,155,100,160,197,135,269,133,340,140,340,172,0,172);
        shape(c,0xff274250,237,134,246,134,265,151,247,172,209,172,251,151);
        pine(c,328,163,66,0xff0b1f2c);pine(c,159,165,41,0xff0b1f2c);
        p.setShader(new LinearGradient(0,0,225,0,0xff15283b,0x0015283b,Shader.TileMode.CLAMP));
        c.drawRect(0,0,225,172,p);p.setShader(null);
    }
}
