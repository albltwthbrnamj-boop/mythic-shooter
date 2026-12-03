package com.ahmed.mythic;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import java.util.*;

public class GameView extends View {
  static class E { float x,y,vx,vy,hp,maxhp,r,spd,t,flash; int type; boolean dead; }
  static class B { float x,y,vx,vy,life,dmg; int kind; boolean dead; boolean enemy; HashSet<E> hit=new HashSet<>(); }
  static class P { float x,y,vx,vy,life,max,size; int color; }
  static class L { float[] xs=new float[10], ys=new float[10]; int n; float life; int color; }
  static class Pick { float x,y,t; }

  Random rnd = new Random();
  boolean paused; long last;
  int W,H; float u; // unit scale
  Bitmap bg;
  Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  Path path = new Path();
  List<E> es = new ArrayList<>(); List<B> bs = new ArrayList<>(); List<P> ps = new ArrayList<>();
  List<L> ls = new ArrayList<>(); List<Pick> picks = new ArrayList<>();
  float px,py,hp=100,aimX=1,aimY=0,fireCd,shake,hurt,time;
  int weapon=1, wave=0, score=0, best=0, toSpawn=0; float spawnT, waveBanner;
  boolean over, started;
  SharedPreferences sp;
  // touch
  int movePid=-1, aimPid=-1; float mox,moy,mx,my, aox,aoy,ax,ay; boolean firing;
  RectF[] wbtn = new RectF[3];
  String[] wname = {"صاعقة زيوس","ناب التنين","إكسكاليبر"};
  int[] wcol = {0xFF7FD6FF,0xFFFF6A1A,0xFFFFD34D};

  public GameView(Context c){ super(c); sp=c.getSharedPreferences("m",0); best=sp.getInt("best",0); setKeepScreenOn(true); }

  @Override protected void onSizeChanged(int w,int h,int ow,int oh){
    W=w;H=h;u=h/360f; for(int i=0;i<3;i++){ float s=54*u; wbtn[i]=new RectF(W-(3-i)*(s+8*u)-4*u, 10*u, W-(3-i)*(s+8*u)-4*u+s, 10*u+s); }
    makeBg(); reset();
  }
  void makeBg(){
    bg=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888); Canvas c=new Canvas(bg); Paint q=new Paint(Paint.ANTI_ALIAS_FLAG);
    q.setShader(new RadialGradient(W/2f,H/2f,Math.max(W,H)*0.7f,0xFF2A2236,0xFF07050B,Shader.TileMode.CLAMP)); c.drawRect(0,0,W,H,q); q.setShader(null);
    Random r=new Random(7); float t=48*u;
    for(float y=0;y<H;y+=t) for(float x=0;x<W;x+=t){
      int sh=r.nextInt(14); q.setStyle(Paint.Style.FILL); q.setColor(Color.argb(60,60+sh*3,50+sh*2,70+sh*3)); c.drawRect(x+2,y+2,x+t-2,y+t-2,q);
      q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(1.5f); q.setColor(0x55000000); c.drawRect(x,y,x+t,y+t,q);
      if(r.nextInt(6)==0){ q.setColor(0x66000000); c.drawLine(x+r.nextInt((int)t),y,x+r.nextInt((int)t),y+t,q); }
    }
    // rune circle
    q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(3*u); q.setColor(0x33B07CFF);
    c.drawCircle(W/2f,H/2f,110*u,q); c.drawCircle(W/2f,H/2f,86*u,q);
    for(int i=0;i<12;i++){ double a=i*Math.PI/6; c.drawLine(W/2f+(float)Math.cos(a)*86*u,H/2f+(float)Math.sin(a)*86*u,W/2f+(float)Math.cos(a)*110*u,H/2f+(float)Math.sin(a)*110*u,q);}    
    q.setShader(new RadialGradient(W/2f,H/2f,Math.max(W,H)*0.75f,0x00000000,0xDD000000,Shader.TileMode.CLAMP)); q.setStyle(Paint.Style.FILL); c.drawRect(0,0,W,H,q);
  }
  void reset(){ es.clear();bs.clear();ps.clear();ls.clear();picks.clear(); px=W/2f;py=H/2f;hp=100;score=0;wave=0;toSpawn=0;over=false;fireCd=0;weapon=1; nextWave(); }
  void nextWave(){ wave++; toSpawn=4+wave*3; spawnT=1.2f; waveBanner=2.2f; if(hp<100) hp=Math.min(100,hp+15); }

  void spawn(){
    E e=new E(); int side=rnd.nextInt(4);
    if(side==0){e.x=-20*u;e.y=rnd.nextFloat()*H;} else if(side==1){e.x=W+20*u;e.y=rnd.nextFloat()*H;} else if(side==2){e.y=-20*u;e.x=rnd.nextFloat()*W;} else {e.y=H+20*u;e.x=rnd.nextFloat()*W;}
    boolean boss = (wave%5==0 && toSpawn==1);
    if(boss){ e.type=2; e.r=36*u; e.maxhp=e.hp=500+wave*60; e.spd=38*u; }
    else if(rnd.nextInt(4)==0 && wave>1){ e.type=1; e.r=19*u; e.maxhp=e.hp=70+wave*8; e.spd=45*u; }
    else { e.type=0; e.r=12*u; e.maxhp=e.hp=22+wave*3; e.spd=(70+wave*3+rnd.nextInt(20))*u; }
    es.add(e);
  }
  void burst(float x,float y,int col,int n,float sp0,float size){
    for(int i=0;i<n;i++){ P a=new P(); a.x=x;a.y=y; double ang=rnd.nextDouble()*6.283; float s=(0.3f+rnd.nextFloat())*sp0*u; a.vx=(float)Math.cos(ang)*s;a.vy=(float)Math.sin(ang)*s; a.max=a.life=0.3f+rnd.nextFloat()*0.5f; a.size=size*u*(0.5f+rnd.nextFloat()); a.color=col; ps.add(a);} }

  void fire(){
    float d=(float)Math.hypot(aimX,aimY); if(d<0.01f) return; float dx=aimX/d, dy=aimY/d;
    if(weapon==0){ // Zeus bolt: chain lightning
      fireCd=0.38f; E cur=null; float best=1e9f;
      for(E e:es){ float ex=e.x-px,ey=e.y-py; float dist=(float)Math.hypot(ex,ey); if(dist<260*u && (ex*dx+ey*dy)/Math.max(dist,1)>0.55f && dist<best){best=dist;cur=e;} }
      L l=mkBolt(px+dx*18*u,py+dy*18*u, cur!=null?cur.x:px+dx*200*u, cur!=null?cur.y:py+dy*200*u); l.color=wcol[0]; ls.add(l);
      HashSet<E> done=new HashSet<>(); int chain=0;
      while(cur!=null && chain<4){ done.add(cur); dmg(cur,28-chain*3,0xFF9FE4FF); chain++; E nx=null; float nb=1e9f; for(E e:es){ if(done.contains(e)||e.dead) continue; float dist=(float)Math.hypot(e.x-cur.x,e.y-cur.y); if(dist<110*u&&dist<nb){nb=dist;nx=e;} }
        if(nx!=null){ L l2=mkBolt(cur.x,cur.y,nx.x,nx.y); l2.color=wcol[0]; ls.add(l2);} cur=nx; }
      shake=Math.max(shake,2*u);
    } else if(weapon==1){ // Dragon fang: fireballs
      fireCd=0.42f; for(int i=-1;i<=1;i++){ B b=new B(); double a=Math.atan2(dy,dx)+i*0.2; b.x=px+dx*16*u;b.y=py+dy*16*u; b.vx=(float)Math.cos(a)*300*u;b.vy=(float)Math.sin(a)*300*u; b.life=0.9f;b.dmg=17;b.kind=1; bs.add(b);} shake=Math.max(shake,1.5f*u);
    } else { // Excalibur: piercing light
      fireCd=0.16f; B b=new B(); b.x=px+dx*16*u;b.y=py+dy*16*u; b.vx=dx*520*u;b.vy=dy*520*u; b.life=0.8f;b.dmg=13;b.kind=2; bs.add(b);
    }
  }
  L mkBolt(float x1,float y1,float x2,float y2){ L l=new L(); l.n=8; l.life=0.18f; float nx=-(y2-y1),ny=x2-x1; float len=(float)Math.hypot(nx,ny); if(len<1)len=1; nx/=len;ny/=len;
    for(int i=0;i<8;i++){ float t=i/7f; float off=(i==0||i==7)?0:(rnd.nextFloat()-0.5f)*26*u; l.xs[i]=x1+(x2-x1)*t+nx*off; l.ys[i]=y1+(y2-y1)*t+ny*off; } return l; }
  void dmg(E e,float d,int col){ e.hp-=d; e.flash=0.1f; burst(e.x,e.y,col,5,90,3); if(e.hp<=0&&!e.dead){ e.dead=true; score+=e.type==2?200:e.type==1?25:10; burst(e.x,e.y,0xFFFF3B3B,e.type==2?60:16,160,4); burst(e.x,e.y,0xFFFFB347,8,120,3); shake=Math.max(shake,e.type==2?10*u:3*u); if(rnd.nextInt(e.type==2?1:9)==0){Pick k=new Pick();k.x=e.x;k.y=e.y;picks.add(k);} } }

  void update(float dt){
    time+=dt;
    if(!started||over) { updateFx(dt); return; }
    float sp0=130*u;
    if(movePid>=0){ float dx=mx-mox,dy=my-moy; float d=(float)Math.hypot(dx,dy); float m=Math.min(d,50*u)/(50*u); if(d>1){ px+=dx/d*m*sp0*dt; py+=dy/d*m*sp0*dt; } }
    px=Math.max(14*u,Math.min(W-14*u,px)); py=Math.max(14*u,Math.min(H-14*u,py));
    if(aimPid>=0){ float dx=ax-aox,dy=ay-aoy; if(Math.hypot(dx,dy)>8*u){aimX=dx;aimY=dy; firing=true;} else firing=false; } else firing=false;
    fireCd-=dt; if(firing&&fireCd<=0) fire();
    if(toSpawn>0){ spawnT-=dt; if(spawnT<=0){ spawn(); toSpawn--; spawnT=Math.max(0.35f,1.1f-wave*0.04f); } }
    else if(es.isEmpty()) nextWave();
    waveBanner-=dt; hurt-=dt; 
    for(E e:es){ float dx=px-e.x,dy=py-e.y; float d=(float)Math.max(1,Math.hypot(dx,dy)); e.x+=dx/d*e.spd*dt; e.y+=dy/d*e.spd*dt; e.t+=dt; e.flash-=dt;
      if(d<e.r+12*u){ hp-=(e.type==2?30:e.type==1?14:8)*dt*2.2f; hurt=0.15f; shake=Math.max(shake,2*u); if(hp<=0){ over=true; if(score>best){best=score; sp.edit().putInt("best",best).apply();} burst(px,py,0xFF7FD6FF,50,200,4);} } }
    for(B b:bs){ b.x+=b.vx*dt;b.y+=b.vy*dt;b.life-=dt; if(b.life<=0||b.x<-50||b.y<-50||b.x>W+50||b.y>H+50) b.dead=true;
      P t=new P(); t.x=b.x;t.y=b.y; t.vx=0;t.vy=0; t.max=t.life=0.25f; t.size=(b.kind==1?7:4)*u; t.color=b.kind==1?0xFFFF8A2A:0xFFFFE680; ps.add(t);
      for(E e:es){ if(e.dead) continue; float d=(float)Math.hypot(e.x-b.x,e.y-b.y); if(d<e.r+5*u){
          if(b.kind==1){ b.dead=true; burst(b.x,b.y,0xFFFF7A1A,14,140,5); for(E o:es){ if(!o.dead && Math.hypot(o.x-b.x,o.y-b.y)<40*u) dmg(o,b.dmg,0xFFFFB347);} break; }
          else if(!b.hit.contains(e)){ b.hit.add(e); dmg(e,b.dmg,0xFFFFE680); } } } }
    for(Pick k:picks){ k.t+=dt; if(Math.hypot(k.x-px,k.y-py)<22*u){ hp=Math.min(100,hp+20); k.t=-999; burst(px,py,0xFF55FF88,14,100,3);} }
    for(int i=es.size()-1;i>=0;i--) if(es.get(i).dead) es.remove(i);
    for(int i=bs.size()-1;i>=0;i--) if(bs.get(i).dead) bs.remove(i);
    for(int i=picks.size()-1;i>=0;i--) if(picks.get(i).t<-100) picks.remove(i);
    updateFx(dt);
  }
  void updateFx(float dt){
    for(P a:ps){ a.x+=a.vx*dt;a.y+=a.vy*dt;a.life-=dt; }
    for(int i=ps.size()-1;i>=0;i--) if(ps.get(i).life<=0) ps.remove(i);
    for(L l:ls) l.life-=dt; for(int i=ls.size()-1;i>=0;i--) if(ls.get(i).life<=0) ls.remove(i);
    shake=Math.max(0,shake-dt*30*u);
  }

  void glow(Canvas c,float x,float y,float r,int col,int alpha){
    p.setStyle(Paint.Style.FILL); int c0=(col&0xFFFFFF)|(alpha<<24); p.setShader(new RadialGradient(x,y,r,c0,col&0xFFFFFF,Shader.TileMode.CLAMP)); c.drawCircle(x,y,r,p); p.setShader(null);
  }

  @Override protected void onDraw(Canvas c){
    long now=System.nanoTime(); float dt=last==0?0.016f:Math.min(0.05f,(now-last)/1e9f); last=now;
    if(!paused) update(dt);
    c.save(); if(shake>0) c.translate((rnd.nextFloat()-0.5f)*shake,(rnd.nextFloat()-0.5f)*shake);
    c.drawBitmap(bg,0,0,null);
    // pickups
    for(Pick k:picks){ glow(c,k.x,k.y,18*u,0xFF55FF88,200); p.setColor(0xFFCFFFE0); c.drawCircle(k.x,k.y,5*u+(float)Math.sin(k.t*6)*u,p); }
    // enemies
    for(E e:es) drawEnemy(c,e);
    // player
    drawPlayer(c);
    // bullets
    for(B b:bs){ if(b.kind==1){ glow(c,b.x,b.y,16*u,0xFFFF5A00,230); p.setColor(0xFFFFE08A); c.drawCircle(b.x,b.y,5*u,p);} else { glow(c,b.x,b.y,13*u,0xFFFFD34D,230); p.setColor(0xFFFFFFFF); c.save(); c.rotate((float)Math.toDegrees(Math.atan2(b.vy,b.vx)),b.x,b.y); c.drawOval(new RectF(b.x-16*u,b.y-2.5f*u,b.x+10*u,b.y+2.5f*u),p); c.restore(); } }
    // particles
    for(P a:ps){ float f=a.life/a.max; p.setColor(a.color); p.setAlpha((int)(255*f)); c.drawCircle(a.x,a.y,a.size*(0.4f+f),p); p.setAlpha(255); }
    // lightning
    p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
    for(L l:ls){ path.reset(); path.moveTo(l.xs[0],l.ys[0]); for(int i=1;i<l.n;i++) path.lineTo(l.xs[i],l.ys[i]); float f=l.life/0.18f;
      p.setColor(l.color); p.setAlpha((int)(120*f)); p.setStrokeWidth(12*u); c.drawPath(path,p); p.setAlpha((int)(255*f)); p.setStrokeWidth(5*u); c.drawPath(path,p); p.setColor(Color.WHITE); p.setStrokeWidth(2*u); c.drawPath(path,p); }
    p.setAlpha(255); p.setStyle(Paint.Style.FILL);
    c.restore();
    if(hurt>0){ p.setColor(Color.argb((int)(90*Math.min(1,hurt/0.15f)),255,0,0)); c.drawRect(0,0,W,H,p); }
    drawHud(c);
    if(!paused) postInvalidateOnAnimation();
  }
  void drawEnemy(Canvas c,E e){
    glow(c,e.x,e.y,e.r*2.2f,e.type==2?0xFFB000FF:0xFFFF2020,110);
    p.setStyle(Paint.Style.FILL);
    int body=e.flash>0?0xFFFFFFFF:(e.type==2?0xFF3A0F55:e.type==1?0xFF4A1010:0xFF2B0F1C);
    p.setShader(e.flash>0?null:new RadialGradient(e.x-e.r*0.3f,e.y-e.r*0.3f,e.r*1.3f,e.type==2?0xFF8A3AC0:0xFF8A2A2A,body,Shader.TileMode.CLAMP)); p.setColor(body);
    // spiky body
    int sp0=e.type==2?12:8; path.reset(); for(int i=0;i<sp0*2;i++){ double a=i*Math.PI/sp0+e.t*(e.type==2?1:2); float rr=(i%2==0?1.35f:0.95f)*e.r; float x=e.x+(float)Math.cos(a)*rr,y=e.y+(float)Math.sin(a)*rr; if(i==0)path.moveTo(x,y);else path.lineTo(x,y);} path.close(); c.drawPath(path,p); p.setShader(null);
    float ang=(float)Math.atan2(py-e.y,px-e.x); float ex=(float)Math.cos(ang)*e.r*0.3f,ey=(float)Math.sin(ang)*e.r*0.3f;
    p.setColor(0xFFFFE000); float er=e.r*0.2f; c.drawCircle(e.x+ex-e.r*0.28f,e.y+ey-e.r*0.15f,er,p); c.drawCircle(e.x+ex+e.r*0.28f,e.y+ey-e.r*0.15f,er,p);
    p.setColor(0xFF000000); c.drawCircle(e.x+ex*1.8f-e.r*0.28f,e.y+ey*1.8f-e.r*0.15f,er*0.45f,p); c.drawCircle(e.x+ex*1.8f+e.r*0.28f,e.y+ey*1.8f-e.r*0.15f,er*0.45f,p);
    if(e.type==2||e.hp<e.maxhp){ float w=e.r*2; p.setColor(0x88000000); c.drawRect(e.x-w/2,e.y-e.r*1.7f,e.x+w/2,e.y-e.r*1.7f+4*u,p); p.setColor(e.type==2?0xFFC050FF:0xFFFF4040); c.drawRect(e.x-w/2,e.y-e.r*1.7f,e.x-w/2+w*Math.max(0,e.hp/e.maxhp),e.y-e.r*1.7f+4*u,p); }
  }
  void drawPlayer(Canvas c){
    float ang=(float)Math.atan2(aimY,aimX); int col=wcol[weapon];
    glow(c,px,py,34*u,col,150);
    c.save(); c.rotate((float)Math.toDegrees(ang),px,py);
    // weapon
    if(weapon==0){ p.setColor(0xFF6B5B4B); c.drawRect(px+6*u,py-2*u,px+22*u,py+2*u,p); p.setShader(new LinearGradient(px+20*u,0,px+34*u,0,0xFFDDEEFF,0xFF6FA8D0,Shader.TileMode.CLAMP)); c.drawRoundRect(new RectF(px+20*u,py-8*u,px+34*u,py+8*u),3*u,3*u,p); p.setShader(null); glow(c,px+27*u,py,12*u,0xFF7FD6FF,200); }
    else if(weapon==1){ p.setColor(0xFF3A1208); path.reset(); path.moveTo(px+4*u,py-5*u); path.lineTo(px+30*u,py-2*u); path.lineTo(px+36*u,py); path.lineTo(px+30*u,py+2*u); path.lineTo(px+4*u,py+5*u); path.close(); c.drawPath(path,p); p.setColor(0xFFFF6A1A); c.drawCircle(px+24*u,py,3*u,p); glow(c,px+34*u,py,10*u,0xFFFF5A00,200); }
    else { p.setColor(0xFFFFF2B0); path.reset(); path.moveTo(px+8*u,py-2.5f*u); path.lineTo(px+38*u,py-1*u); path.lineTo(px+44*u,py); path.lineTo(px+38*u,py+1*u); path.lineTo(px+8*u,py+2.5f*u); path.close(); c.drawPath(path,p); p.setColor(0xFFC8962A); c.drawRect(px+6*u,py-7*u,px+10*u,py+7*u,p); glow(c,px+28*u,py,16*u,0xFFFFD34D,120); }
    c.restore();
    // body: armored hero
    p.setShader(new RadialGradient(px-4*u,py-4*u,16*u,0xFFE8F0FF,0xFF3A4A70,Shader.TileMode.CLAMP)); c.drawCircle(px,py,12*u,p); p.setShader(null);
    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2*u); p.setColor(col); c.drawCircle(px,py,12*u,p); p.setStyle(Paint.Style.FILL);
    p.setColor(0xFF10151F); c.save(); c.rotate((float)Math.toDegrees(ang),px,py); c.drawRect(px+1*u,py-3*u,px+9*u,py+3*u,p); c.restore();
  }
  void stick(Canvas c,float x,float y,float sx,float sy,int col){
    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3*u); p.setColor(col); p.setAlpha(110); c.drawCircle(x,y,50*u,p); p.setStyle(Paint.Style.FILL);
    float dx=sx-x,dy=sy-y; float d=(float)Math.hypot(dx,dy); if(d>50*u){dx=dx/d*50*u;dy=dy/d*50*u;}
    p.setColor(col); p.setAlpha(170); c.drawCircle(x+dx,y+dy,22*u,p); p.setAlpha(255);
  }
  void drawHud(Canvas c){
    p.setStyle(Paint.Style.FILL);
    if(movePid>=0) stick(c,mox,moy,mx,my,0xFFFFFFFF);
    if(aimPid>=0) stick(c,aox,aoy,ax,ay,wcol[weapon]);
    // hp bar
    p.setColor(0x99000000); c.drawRoundRect(new RectF(12*u,12*u,172*u,28*u),8*u,8*u,p);
    p.setShader(new LinearGradient(12*u,0,172*u,0,0xFFFF3030,0xFFFF9A40,Shader.TileMode.CLAMP)); c.drawRoundRect(new RectF(14*u,14*u,14*u+156*u*Math.max(0,hp)/100f,26*u),6*u,6*u,p); p.setShader(null);
    p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.LEFT); p.setTextSize(15*u); p.setFakeBoldText(true);
    c.drawText("النقاط "+score+"   الموجة "+wave,14*u,48*u,p);
    // weapon buttons
    for(int i=0;i<3;i++){ RectF r=wbtn[i]; p.setColor(i==weapon?0xCC000000:0x66000000); c.drawRoundRect(r,10*u,10*u,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(i==weapon?4*u:2*u); p.setColor(wcol[i]); c.drawRoundRect(r,10*u,10*u,p); p.setStyle(Paint.Style.FILL);
      glow(c,r.centerX(),r.centerY()-4*u,16*u,wcol[i],i==weapon?230:120); p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(9*u); c.drawText(wname[i],r.centerX(),r.bottom-5*u,p); }
    p.setTextAlign(Paint.Align.CENTER);
    if(!started){ p.setColor(0xCC000000); c.drawRect(0,0,W,H,p); p.setColor(0xFFFFD34D); p.setTextSize(40*u); c.drawText("ملك الأساطير",W/2f,H/2f-40*u,p); p.setColor(Color.WHITE); p.setTextSize(15*u); c.drawText("يسار الشاشة: حرّك   |   يمين الشاشة: صوّب واضرب   |   فوق: بدّل السلاح",W/2f,H/2f,p); p.setTextSize(20*u); c.drawText("المس الشاشة للبدء   -   أعلى نتيجة: "+best,W/2f,H/2f+40*u,p); }
    else if(over){ p.setColor(0xCC000000); c.drawRect(0,0,W,H,p); p.setColor(0xFFFF4040); p.setTextSize(40*u); c.drawText("انتهت اللعبة",W/2f,H/2f-30*u,p); p.setColor(Color.WHITE); p.setTextSize(20*u); c.drawText("النقاط "+score+"   -   أعلى نتيجة "+best,W/2f,H/2f+8*u,p); c.drawText("المس الشاشة للعب من جديد",W/2f,H/2f+40*u,p); }
    else if(waveBanner>0){ p.setColor(Color.argb((int)(255*Math.min(1,waveBanner)),255,211,77)); p.setTextSize(30*u); c.drawText((wave%5==0?"زعيم! ":"")+"الموجة "+wave,W/2f,H/2f-90*u,p); }
    p.setFakeBoldText(false);
  }

  @Override public boolean onTouchEvent(MotionEvent ev){
    int a=ev.getActionMasked(); int i=ev.getActionIndex(); int id=ev.getPointerId(i);
    if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){
      float x=ev.getX(i),y=ev.getY(i);
      if(!started||over){ if(over&&started){ reset(); } started=true; if(!over) {} return true; }
      for(int k=0;k<3;k++) if(wbtn[k].contains(x,y)){ weapon=k; return true; }
      if(x<W/2f){ if(movePid<0){movePid=id;mox=mx=x;moy=my=y;} } else { if(aimPid<0){aimPid=id;aox=ax=x;aoy=ay=y;} }
    } else if(a==MotionEvent.ACTION_MOVE){
      for(int k=0;k<ev.getPointerCount();k++){ int pid=ev.getPointerId(k); if(pid==movePid){mx=ev.getX(k);my=ev.getY(k);} if(pid==aimPid){ax=ev.getX(k);ay=ev.getY(k);} }
    } else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP||a==MotionEvent.ACTION_CANCEL){
      if(id==movePid) movePid=-1; if(id==aimPid) aimPid=-1; if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){movePid=-1;aimPid=-1;}
    }
    return true;
  }
}
