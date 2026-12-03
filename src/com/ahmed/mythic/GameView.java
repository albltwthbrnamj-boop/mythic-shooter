package com.ahmed.mythic;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

public class GameView extends View {
  Engine en; Bitmap bmp; boolean paused; long last; int W,H; float u;
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG), bp=new Paint(Paint.FILTER_BITMAP_FLAG);
  SharedPreferences sp; int best; boolean started; long overAt;
  int movePid=-1, lookPid=-1, firePid=-1; float mox,moy,mx,my, lx,ly; float turnAcc; 
  RectF[] wb=new RectF[3]; float fcx,fcy,fr;
  String[] wname={"صاعقة زيوس","ناب التنين","إكسكاليبر"}; int[] wcol={0xFF7FD6FF,0xFFFF6A1A,0xFFFFD34D};
  Shader vig; Path mm=new Path();

  public GameView(Context c){ super(c); sp=c.getSharedPreferences("mfps",0); best=sp.getInt("best",0); }

  @Override protected void onSizeChanged(int w,int h,int ow,int oh){
    W=w;H=h;u=h/360f; int rh=240; int rw=Math.max(320,Math.min(620,(int)(rh*(float)w/h))); en=new Engine(rw,rh); bmp=Bitmap.createBitmap(rw,rh,Bitmap.Config.ARGB_8888);
    float s=54*u; for(int i=0;i<3;i++){ float x=W-(3-i)*(s+8*u)-4*u; wb[i]=new RectF(x,10*u,x+s,10*u+s); }
    fr=40*u; fcx=W-80*u; fcy=H-100*u;
    vig=new RadialGradient(W/2f,H/2f,Math.max(W,H)*0.65f,0x00FF0000,0xFFFF0000,Shader.TileMode.CLAMP);
  }

  @Override protected void onDraw(Canvas c){
    if(en==null) return;
    long now=System.nanoTime(); float dt=last==0?0.016f:Math.min(0.05f,(now-last)/1e9f); last=now;
    if(!paused){
      float fwd=0,str=0; if(movePid>=0){ float dx=mx-mox,dy=my-moy; float m=50*u; fwd=Math.max(-1,Math.min(1,-dy/m)); str=Math.max(-1,Math.min(1,dx/m)); }
      float turn=turnAcc; turnAcc=0;
      if(started) en.update(dt,fwd,str,turn,firePid>=0 && !en.over); else en.update(0,0,0,0,false);
      if(started&&en.over&&overAt==0){ overAt=now; if(en.score>best){ best=en.score; sp.edit().putInt("best",best).apply(); } }
    }
    en.render(); bmp.setPixels(en.px,0,en.W,0,0,en.W,en.H);
    c.drawBitmap(bmp,null,new Rect(0,0,W,H),bp);
    hud(c);
    if(!paused) postInvalidateOnAnimation();
  }

  void hud(Canvas c){
    p.setStyle(Paint.Style.FILL);
    if(en.hurt>0){ p.setShader(vig); p.setAlpha((int)(200*Math.min(1,en.hurt/0.3f))); c.drawRect(0,0,W,H,p); p.setShader(null); p.setAlpha(255); }
    if(en.hp<30&&!en.over){ p.setShader(vig); p.setAlpha((int)(70+40*Math.sin(en.bobT*0.7+System.nanoTime()/2e8))); c.drawRect(0,0,W,H,p); p.setShader(null); p.setAlpha(255); }
    // crosshair
    float cx=W/2f,cy=H/2f; p.setColor(en.hitMark>0?0xFFFF3030:0xFFFFFFFF); p.setStrokeWidth(2*u); p.setStyle(Paint.Style.STROKE);
    float g=en.hitMark>0?4*u:7*u; c.drawLine(cx-g-8*u,cy,cx-g,cy,p);c.drawLine(cx+g,cy,cx+g+8*u,cy,p);c.drawLine(cx,cy-g-8*u,cx,cy-g,p);c.drawLine(cx,cy+g,cx,cy+g+8*u,p);
    if(en.hitMark>0){ c.drawLine(cx-12*u,cy-12*u,cx-6*u,cy-6*u,p);c.drawLine(cx+12*u,cy-12*u,cx+6*u,cy-6*u,p);c.drawLine(cx-12*u,cy+12*u,cx-6*u,cy+6*u,p);c.drawLine(cx+12*u,cy+12*u,cx+6*u,cy+6*u,p); }
    p.setStyle(Paint.Style.FILL);
    // hp bar
    p.setColor(0x99000000); c.drawRoundRect(new RectF(12*u,12*u,182*u,30*u),9*u,9*u,p);
    p.setShader(new LinearGradient(12*u,0,182*u,0,0xFFFF2020,0xFFFFA040,Shader.TileMode.CLAMP)); c.drawRoundRect(new RectF(14*u,14*u,14*u+166*u*Math.max(0,en.hp)/100f,28*u),7*u,7*u,p); p.setShader(null);
    p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.LEFT); p.setTextSize(14*u); p.setFakeBoldText(true);
    c.drawText("النقاط "+en.score+"  |  الموجة "+en.wave+"  |  إسقاط "+en.kills,14*u,48*u,p);
    // minimap
    float ms=2.2f*u; float ox=14*u, oy=58*u; p.setColor(0x88000000); c.drawRect(ox-2*u,oy-2*u,ox+Engine.MW*ms+2*u,oy+Engine.MW*ms+2*u,p);
    p.setColor(0xAA8A80B0); for(int y=0;y<Engine.MW;y++) for(int x=0;x<Engine.MW;x++) if(en.map[y][x]>0) c.drawRect(ox+x*ms,oy+y*ms,ox+(x+1)*ms,oy+(y+1)*ms,p);
    p.setColor(0xFFFF3030); for(Engine.En e:en.es) if(!e.dead) c.drawCircle(ox+e.x*ms,oy+e.y*ms,1.6f*u,p);
    p.setColor(0xFF40FFFF); float pxm=ox+en.posX*ms,pym=oy+en.posY*ms; mm.reset(); float a=en.ang; mm.moveTo(pxm+(float)Math.cos(a)*4*u,pym+(float)Math.sin(a)*4*u); mm.lineTo(pxm+(float)Math.cos(a+2.5)*3*u,pym+(float)Math.sin(a+2.5)*3*u); mm.lineTo(pxm+(float)Math.cos(a-2.5)*3*u,pym+(float)Math.sin(a-2.5)*3*u); mm.close(); c.drawPath(mm,p);
    // weapon buttons
    for(int i=0;i<3;i++){ RectF r=wb[i]; p.setColor(i==en.weapon?0xCC000000:0x66000000); c.drawRoundRect(r,10*u,10*u,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(i==en.weapon?4*u:2*u); p.setColor(wcol[i]); c.drawRoundRect(r,10*u,10*u,p); p.setStyle(Paint.Style.FILL);
      p.setShader(new RadialGradient(r.centerX(),r.centerY()-4*u,16*u,(i==en.weapon?0xE0:0x70)<<24|(wcol[i]&0xFFFFFF),wcol[i]&0xFFFFFF,Shader.TileMode.CLAMP)); c.drawCircle(r.centerX(),r.centerY()-4*u,16*u,p); p.setShader(null);
      p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(9*u); c.drawText(wname[i],r.centerX(),r.bottom-5*u,p); }
    // fire button
    p.setColor(firePid>=0?0xAAFF4020:0x66FF4020); c.drawCircle(fcx,fcy,fr,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3*u); p.setColor(0xFFFFB090); c.drawCircle(fcx,fcy,fr,p); p.setStyle(Paint.Style.FILL);
    p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(15*u); c.drawText("نار",fcx,fcy+5*u,p);
    // move stick
    if(movePid>=0){ p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3*u); p.setColor(0x88FFFFFF); c.drawCircle(mox,moy,50*u,p); p.setStyle(Paint.Style.FILL); float dx=mx-mox,dy=my-moy,d=(float)Math.hypot(dx,dy); if(d>50*u){dx=dx/d*50*u;dy=dy/d*50*u;} p.setColor(0xAAFFFFFF); c.drawCircle(mox+dx,moy+dy,22*u,p); }
    p.setTextAlign(Paint.Align.CENTER);
    if(!started){ p.setColor(0xCC000000); c.drawRect(0,0,W,H,p); p.setColor(0xFFFFD34D); p.setTextSize(36*u); c.drawText("ملك الأساطير: FPS",W/2f,H/2f-44*u,p); p.setColor(Color.WHITE); p.setTextSize(14*u);
      c.drawText("يسار: حرّك  |  اسحب يمين الشاشة: لف وصوّب  |  زر نار: اضرب  |  فوق: بدّل السلاح",W/2f,H/2f-6*u,p); c.drawText("اقضِ على الجنود ذوي العيون الحمراء قبل ما يقضوا عليك",W/2f,H/2f+16*u,p); p.setTextSize(20*u); c.drawText("المس الشاشة للبدء  -  أعلى نتيجة: "+best,W/2f,H/2f+52*u,p); }
    else if(en.over){ p.setColor(0xCC000000); c.drawRect(0,0,W,H,p); p.setColor(0xFFFF4040); p.setTextSize(38*u); c.drawText("انتهت اللعبة",W/2f,H/2f-30*u,p); p.setColor(Color.WHITE); p.setTextSize(20*u); c.drawText("النقاط "+en.score+"  -  الموجة "+en.wave+"  -  أعلى نتيجة "+best,W/2f,H/2f+8*u,p); c.drawText("المس الشاشة للعب من جديد",W/2f,H/2f+42*u,p); }
    else if(en.waveBanner>0){ p.setColor(Color.argb((int)(255*Math.min(1,en.waveBanner)),255,211,77)); p.setTextSize(30*u); c.drawText((en.wave%5==0?"زعيم! ":"")+"الموجة "+en.wave,W/2f,H/2f-90*u,p); }
    p.setFakeBoldText(false);
  }

  @Override public boolean onTouchEvent(MotionEvent ev){
    int a=ev.getActionMasked(),i=ev.getActionIndex(),id=ev.getPointerId(i);
    if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){
      float x=ev.getX(i),y=ev.getY(i);
      if(!started){ started=true; return true; }
      if(en.over){ if(System.nanoTime()-overAt>800_000_000L){ en.reset(); overAt=0; } return true; }
      for(int k=0;k<3;k++) if(wb[k].contains(x,y)){ en.weapon=k; return true; }
      if(Math.hypot(x-fcx,y-fcy)<fr*1.3f){ if(firePid<0){ firePid=id; lx=x; } }
      else if(x<W*0.45f){ if(movePid<0){ movePid=id; mox=mx=x; moy=my=y; } }
      else if(lookPid<0){ lookPid=id; lx=x; ly=y; }
    } else if(a==MotionEvent.ACTION_MOVE){
      for(int k=0;k<ev.getPointerCount();k++){ int pid=ev.getPointerId(k); float x=ev.getX(k),y=ev.getY(k);
        if(pid==movePid){ mx=x; my=y; }
        else if(pid==lookPid){ turnAcc+=(x-lx)*0.005f; lx=x; ly=y; }
        else if(pid==firePid){ turnAcc+=(x-lx)*0.005f; lx=x; } }
    } else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP||a==MotionEvent.ACTION_CANCEL){
      if(a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_UP){ movePid=-1; lookPid=-1; firePid=-1; }
      else { if(id==movePid) movePid=-1; if(id==lookPid) lookPid=-1; if(id==firePid) firePid=-1; }
    }
    return true;
  }
}
