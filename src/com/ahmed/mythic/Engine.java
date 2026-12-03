package com.ahmed.mythic;
import com.ahmed.mythic.Raster.Img;
import java.util.*;

/** Software raycaster FPS core. Pure Java (no Android deps) so it can be tested on desktop. */
public class Engine {
  public final int W,H; public int[] px; float[] zb; final float vs, planeLen=0.8f;
  public static final int MW=32;
  public int[][] map=new int[MW][MW];
  int[][] tex=Art.textures();
  Img[][] sold=new Img[3][4]; Img orbRed,orbBlue,pick; Img[] wpn=new Img[3];
  static final int FOG=0x140A24;
  Random rnd=new Random();

  public static class En { float x,y,hp,maxhp,t,cool,flash,deadT,r=0.3f,spd,dmg,sdir=1,strT; int type; boolean dead; }
  public static class Pr { float x,y,vx,vy,life,dmg; }
  public static class Fx { float x,y,z,vx,vy,vz,life,max,size; int col; }
  public static class Bolt { float[] wx=new float[5],wy=new float[5],wz=new float[5]; int n; float life; int col; }
  public static class Pk { float x,y,t; }

  public float posX=16,posY=12.5f,ang=(float)(Math.PI/2); public float hp=100,hurt,hitMark,shake;
  public int weapon=2,score=0,wave=0,kills=0; public boolean over; public float waveBanner;
  public float fireCd,flash,kick,bob,bobT; int toSpawn; float spawnT;
  public List<En> es=new ArrayList<>(); List<Pr> prs=new ArrayList<>(); List<Fx> fx=new ArrayList<>(); List<Bolt> bolts=new ArrayList<>(); List<Pk> pks=new ArrayList<>();
  int[][] flow=new int[MW][MW]; float flowT;

  public Engine(int w,int h){
    W=w;H=h;px=new int[W*H];zb=new float[W]; vs=W/(2*planeLen);
    for(int t=0;t<3;t++) for(int f=0;f<4;f++) sold[t][f]=Art.soldier(t,f);
    orbRed=Art.orb(0xFF2010,0xFFE0C0); orbBlue=Art.orb(0x40A0FF,0xFFFFFF); pick=Art.pickup();
    for(int i=0;i<3;i++) wpn[i]=Art.weapon(i);
    buildMap(); reset();
  }
  void rectWall(int x1,int y1,int x2,int y2,int t){ for(int y=y1;y<=y2;y++) for(int x=x1;x<=x2;x++) map[y][x]=t; }
  void buildMap(){
    for(int[] r:map) Arrays.fill(r,0);
    rectWall(0,0,MW-1,0,1); rectWall(0,MW-1,MW-1,MW-1,1); rectWall(0,0,0,MW-1,1); rectWall(MW-1,0,MW-1,MW-1,1);
    for(int c=0;c<4;c++){ boolean mx=(c&1)==1,my=(c&2)==2;
      for(int i=0;i<=8;i++){ if(i==4||i==5) continue; int x=mx?MW-1-i:i, y=my?MW-1-8:8; map[y][x]=2; int yy=my?MW-1-i:i, xx=mx?MW-1-8:8; map[yy][xx]=2; }
      int[][] cover={{3,2},{5,6},{2,6},{6,3}}; for(int[] cv:cover){ int x=mx?MW-1-cv[0]:cv[0], y=my?MW-1-cv[1]:cv[1]; map[y][x]=3; }
    }
    int[][] pil={{14,4},{17,4},{14,27},{17,27},{4,14},{4,17},{27,14},{27,17}}; for(int[] p:pil) map[p[1]][p[0]]=3;
    int[][] pil2={{12,12},{19,12},{12,19},{19,19}}; for(int[] p:pil2) map[p[1]][p[0]]=2;
    rectWall(15,15,16,16,4);
    map[9][14]=3;map[9][17]=3;map[22][14]=3;map[22][17]=3;
    map[12][9]=4; map[19][22]=4;
  }
  public void reset(){ es.clear();prs.clear();fx.clear();bolts.clear();pks.clear(); posX=16;posY=12.5f;ang=(float)(Math.PI/2); hp=100;score=0;kills=0;wave=0;over=false;fireCd=0; nextWave(); }
  void nextWave(){ wave++; toSpawn=3+wave*2; spawnT=1.5f; waveBanner=2.5f; hp=Math.min(100,hp+20); }

  boolean solid(float x,float y){ int ix=(int)Math.floor(x),iy=(int)Math.floor(y); if(ix<0||iy<0||ix>=MW||iy>=MW) return true; return map[iy][ix]>0; }
  boolean fits(float x,float y,float r){ return !solid(x-r,y-r)&&!solid(x+r,y-r)&&!solid(x-r,y+r)&&!solid(x+r,y+r); }
  float castDist(float x,float y,float dx,float dy){
    int mx=(int)Math.floor(x),my=(int)Math.floor(y); float ddx=Math.abs(1/(dx==0?1e-6f:dx)),ddy=Math.abs(1/(dy==0?1e-6f:dy));
    int sx=dx<0?-1:1,sy=dy<0?-1:1; float sdx=dx<0?(x-mx)*ddx:(mx+1-x)*ddx, sdy=dy<0?(y-my)*ddy:(my+1-y)*ddy; float d=0;
    for(int i=0;i<80;i++){ if(sdx<sdy){ d=sdx; sdx+=ddx; mx+=sx; } else { d=sdy; sdy+=ddy; my+=sy; } if(mx<0||my<0||mx>=MW||my>=MW||map[my][mx]>0) return d; }
    return 99;
  }
  boolean los(float x1,float y1,float x2,float y2){ float dx=x2-x1,dy=y2-y1; float d=(float)Math.hypot(dx,dy); if(d<0.01f) return true; return castDist(x1,y1,dx/d,dy/d)>=d; }

  void computeFlow(){
    for(int[] r:flow) Arrays.fill(r,9999); int sx=(int)posX,sy=(int)posY; if(sx<0||sy<0||sx>=MW||sy>=MW) return; ArrayDeque<int[]> q=new ArrayDeque<>(); flow[sy][sx]=0; q.add(new int[]{sx,sy});
    int[] ddx={1,-1,0,0},ddy={0,0,1,-1};
    while(!q.isEmpty()){ int[] c=q.poll(); for(int k=0;k<4;k++){ int nx=c[0]+ddx[k],ny=c[1]+ddy[k]; if(nx<0||ny<0||nx>=MW||ny>=MW||map[ny][nx]>0||flow[ny][nx]<9999) continue; flow[ny][nx]=flow[c[1]][c[0]]+1; q.add(new int[]{nx,ny}); } }
  }

  void spawnEnemy(){
    for(int tries=0;tries<60;tries++){ float x=1.5f+rnd.nextInt(MW-3),y=1.5f+rnd.nextInt(MW-3); if(!fits(x,y,0.4f)) continue; float d=(float)Math.hypot(x-posX,y-posY); if(d<9) continue; if(tries<40&&los(x,y,posX,posY)) continue;
      En e=new En(); e.x=x;e.y=y; boolean boss=(wave%5==0&&toSpawn==1); int r=rnd.nextInt(10);
      if(boss){ e.type=1; e.maxhp=e.hp=400+wave*40; e.spd=1.1f; e.dmg=22; e.r=0.42f; }
      else if(r<2&&wave>1){ e.type=2; e.maxhp=e.hp=45+wave*4; e.spd=3.2f; e.dmg=14; }
      else if(r<4&&wave>2){ e.type=1; e.maxhp=e.hp=130+wave*10; e.spd=1.3f; e.dmg=20; e.r=0.36f; }
      else { e.type=0; e.maxhp=e.hp=55+wave*5; e.spd=1.7f+Math.min(1,wave*0.05f); e.dmg=10; }
      e.cool=1+rnd.nextFloat()*1.5f; es.add(e); return; }
  }
  void particles(float x,float y,float z,int col,int n,float sp,float size){
    for(int i=0;i<n;i++){ Fx f=new Fx(); f.x=x;f.y=y;f.z=z; double a=rnd.nextDouble()*6.283; float s=(0.2f+rnd.nextFloat())*sp; f.vx=(float)Math.cos(a)*s;f.vy=(float)Math.sin(a)*s;f.vz=(rnd.nextFloat()-0.3f)*sp; f.max=f.life=0.3f+rnd.nextFloat()*0.4f; f.size=size*(0.6f+rnd.nextFloat()); f.col=col; fx.add(f);} }

  void damage(En e,float d,int col){
    e.hp-=d; e.flash=0.08f; hitMark=0.15f; particles(e.x,e.y,0.45f,col,4,1.5f,0.05f);
    if(e.hp<=0&&!e.dead){ e.dead=true; e.deadT=0; kills++; score+=e.type==1?(e.maxhp>300?300:60):e.type==2?30:20; particles(e.x,e.y,0.4f,0xFF3020,18,2.5f,0.07f); particles(e.x,e.y,0.4f,0xFFA040,8,2f,0.05f);
      if(rnd.nextInt(5)==0){ Pk k=new Pk(); k.x=e.x;k.y=e.y; pks.add(k); } }
  }
  /** returns nearest enemy hit by ray, sets hit distance in rayD[0] */
  float[] rayD=new float[1];
  En rayEnemy(float x,float y,float dx,float dy){
    float wd=castDist(x,y,dx,dy); En best=null; float bd=wd;
    for(En e:es){ if(e.dead) continue; float rx=e.x-x,ry=e.y-y; float al=rx*dx+ry*dy; if(al<0.1f||al>bd) continue; float pp=Math.abs(rx*dy-ry*dx); if(pp<e.r){ best=e; bd=al; } }
    rayD[0]=bd; return best;
  }

  public void fire(){
    float dx=(float)Math.cos(ang),dy=(float)Math.sin(ang);
    if(weapon==0){ fireCd=0.40f; flash=0.12f; kick=1f; shake=Math.max(shake,0.5f);
      En t=rayEnemy(posX,posY,dx,dy); Bolt b=new Bolt(); b.life=0.2f; b.col=0x70C8FF; float tx,ty; if(t!=null){tx=t.x;ty=t.y;} else { tx=posX+dx*rayD[0]; ty=posY+dy*rayD[0]; }
      b.n=1; b.wx[0]=tx;b.wy[0]=ty;b.wz[0]=0.45f; bolts.add(b);
      if(t!=null){ En cur=t; HashSet<En> done=new HashSet<>(); for(int c=0;c<3&&cur!=null;c++){ done.add(cur); damage(cur,34-c*6,0xA0E4FF); En nx=null; float nb=1e9f; for(En e:es){ if(e.dead||done.contains(e)) continue; float d=(float)Math.hypot(e.x-cur.x,e.y-cur.y); if(d<4&&d<nb&&los(cur.x,cur.y,e.x,e.y)){nb=d;nx=e;} } if(nx!=null){ Bolt b2=new Bolt(); b2.life=0.2f; b2.col=0x70C8FF; b2.n=2; b2.wx[0]=cur.x;b2.wy[0]=cur.y;b2.wz[0]=0.45f;b2.wx[1]=nx.x;b2.wy[1]=nx.y;b2.wz[1]=0.45f; bolts.add(b2);} cur=nx; } }
      else particles(tx,ty,0.4f,0x80D0FF,6,1.5f,0.04f);
    } else if(weapon==1){ fireCd=0.75f; flash=0.15f; kick=1.6f; shake=Math.max(shake,1.2f);
      for(int i=0;i<7;i++){ float a=ang+(rnd.nextFloat()-0.5f)*0.22f; float ddx=(float)Math.cos(a),ddy=(float)Math.sin(a); En t=rayEnemy(posX,posY,ddx,ddy); float d=rayD[0]; if(t!=null) damage(t,14,0xFFA040);
        for(int k=0;k<4;k++){ Fx f=new Fx(); f.x=posX+ddx*0.5f; f.y=posY+ddy*0.5f; f.z=0.35f; float sp=Math.min(d,9)/0.18f*(0.7f+k*0.1f); f.vx=ddx*sp*0.5f; f.vy=ddy*sp*0.5f; f.vz=0; f.max=f.life=Math.min(0.35f,d/(sp*0.5f+0.1f))+0.08f; f.size=0.09f; f.col=k%2==0?0xFF5010:0xFFB030; fx.add(f);} 
        if(t==null) particles(posX+ddx*d,posY+ddy*d,0.4f,0xFF6020,3,1,0.05f); }
    } else { fireCd=0.095f; flash=0.07f; kick=0.5f; shake=Math.max(shake,0.35f);
      float a=ang+(rnd.nextFloat()-0.5f)*0.03f; float ddx=(float)Math.cos(a),ddy=(float)Math.sin(a); En t=rayEnemy(posX,posY,ddx,ddy); float d=rayD[0];
      if(t!=null) damage(t,12,0xFFE070); else particles(posX+ddx*d,posY+ddy*d,0.4f,0xFFE070,3,1,0.04f);
      Fx f=new Fx(); f.x=posX+ddx*0.6f;f.y=posY+ddy*0.6f;f.z=0.36f; f.vx=ddx*30;f.vy=ddy*30; f.max=f.life=Math.min(0.2f,d/30f); f.size=0.06f; f.col=0xFFF0A0; fx.add(f); }
  }

  public void update(float dt,float fwd,float strafe,float turn,boolean firing){
    if(over){ updFx(dt); return; }
    ang+=turn; float sa=(float)Math.sin(ang),ca=(float)Math.cos(ang);
    float mv=3.4f*dt; float vx=(ca*fwd-sa*strafe)*mv, vy=(sa*fwd+ca*strafe)*mv; if(fits(posX+vx,posY,0.22f)) posX+=vx; if(fits(posX,posY+vy,0.22f)) posY+=vy;
    float spd=(float)Math.hypot(fwd,strafe); if(spd>0.1f){ bobT+=dt*9*spd; bob=(float)Math.sin(bobT)*spd; } else bob*=0.9f;
    fireCd-=dt; if(firing&&fireCd<=0) fire(); flash-=dt; kick=Math.max(0,kick-dt*6); hurt-=dt; hitMark-=dt; waveBanner-=dt; shake=Math.max(0,shake-dt*6);
    if(toSpawn>0){ spawnT-=dt; if(spawnT<=0){ spawnEnemy(); toSpawn--; spawnT=Math.max(0.6f,2.2f-wave*0.1f); } } else if(es.isEmpty()) nextWave();
    flowT-=dt; if(flowT<=0){ computeFlow(); flowT=0.3f; }
    for(En e:es){ if(e.dead){ e.deadT+=dt; continue; }
      e.t+=dt; e.flash-=dt; e.cool-=dt; float dx=posX-e.x,dy=posY-e.y; float d=(float)Math.hypot(dx,dy); boolean see=d<14&&los(e.x,e.y,posX,posY);
      float mx=0,my=0; float range=e.type==2?0.9f:(e.type==1?6:5.5f);
      if(see&&d<range+3&&e.type!=2){ e.strT-=dt; if(e.strT<=0){ e.sdir=rnd.nextBoolean()?1:-1; e.strT=0.8f+rnd.nextFloat(); } float nx=-dy/d,ny=dx/d; mx=nx*e.sdir*0.8f+(d>range?dx/d*0.6f:(d<range-2?-dx/d*0.6f:0)); my=ny*e.sdir*0.8f+(d>range?dy/d*0.6f:(d<range-2?-dy/d*0.6f:0)); }
      else if(see&&d<1.0f){ mx=0;my=0; }
      else { int cx=(int)e.x,cy=(int)e.y; int bv=flow[Math.max(0,Math.min(MW-1,cy))][Math.max(0,Math.min(MW-1,cx))]; float bx=posX,by=posY; if(!see||d>2){ int[] ddx={1,-1,0,0,1,1,-1,-1},ddy={0,0,1,-1,1,-1,1,-1}; for(int k=0;k<8;k++){ int nx=cx+ddx[k],ny=cy+ddy[k]; if(nx<0||ny<0||nx>=MW||ny>=MW) continue; if(k>=4&&(map[cy][nx]>0||map[ny][cx]>0)) continue; if(flow[ny][nx]<bv){ bv=flow[ny][nx]; bx=nx+0.5f; by=ny+0.5f; } } }
        float ax=bx-e.x,ay=by-e.y; float al=(float)Math.hypot(ax,ay); if(al>0.01f){mx=ax/al;my=ay/al;} }
      float s=e.spd*dt; if(fits(e.x+mx*s,e.y,e.r)) e.x+=mx*s; if(fits(e.x,e.y+my*s,e.r)) e.y+=my*s;
      for(En o:es){ if(o==e||o.dead) continue; float ox=e.x-o.x,oy=e.y-o.y; float od=(float)Math.hypot(ox,oy); if(od<0.55f&&od>0.001f){ float px2=ox/od*dt*1.5f,py2=oy/od*dt*1.5f; if(fits(e.x+px2,e.y,e.r)) e.x+=px2; if(fits(e.x,e.y+py2,e.r)) e.y+=py2; } }
      if(e.type==2){ if(d<0.8f){ hurtPlayer(e.dmg*dt*1.5f); } }
      else if(see&&e.cool<=0&&d<12){ e.cool=(e.type==1?1.9f:1.5f)+rnd.nextFloat()*0.8f; Pr p=new Pr(); p.x=e.x;p.y=e.y; float lead=(rnd.nextFloat()-0.5f)*0.35f; float ax=dx/d-dy/d*lead,ay=dy/d+dx/d*lead; float al=(float)Math.hypot(ax,ay); p.vx=ax/al*6.5f;p.vy=ay/al*6.5f; p.life=4; p.dmg=e.dmg; prs.add(p); e.t+=0; e.strT=Math.min(e.strT,0.2f); e.flash=0; shootAnim.put(e,0.25f); }
    }
    for(Pr p:prs){ p.x+=p.vx*dt;p.y+=p.vy*dt;p.life-=dt; if(solid(p.x,p.y)){ p.life=0; particles(p.x-p.vx*dt,p.y-p.vy*dt,0.4f,0xFF5030,3,1,0.04f);} else if(Math.hypot(p.x-posX,p.y-posY)<0.3f){ p.life=0; hurtPlayer(p.dmg); } }
    for(int i=prs.size()-1;i>=0;i--) if(prs.get(i).life<=0) prs.remove(i);
    for(Pk k:pks){ k.t+=dt; if(Math.hypot(k.x-posX,k.y-posY)<0.7f){ hp=Math.min(100,hp+25); k.t=-999; } }
    for(int i=pks.size()-1;i>=0;i--) if(pks.get(i).t<-100) pks.remove(i);
    for(Iterator<Map.Entry<En,Float>> it=shootAnim.entrySet().iterator();it.hasNext();){ Map.Entry<En,Float> m=it.next(); m.setValue(m.getValue()-dt); if(m.getValue()<=0) it.remove(); }
    for(int i=es.size()-1;i>=0;i--) if(es.get(i).dead&&es.get(i).deadT>6) es.remove(i);
    updFx(dt);
    // alive count for wave end ignores dead bodies
    if(toSpawn==0){ boolean alive=false; for(En e:es) if(!e.dead){alive=true;break;} if(!alive&&!over) nextWaveSoon(); }
  }
  public int muzX,muzY; float wc=0; void nextWaveSoon(){ wc+=0.016f; if(wc>2.5f){ wc=0; nextWave(); } }
  Map<En,Float> shootAnim=new HashMap<>();
  void hurtPlayer(float d){ hp-=d; hurt=0.3f; shake=Math.max(shake,1.5f); if(hp<=0){ hp=0; over=true; } }
  void updFx(float dt){
    for(Fx f:fx){ f.x+=f.vx*dt;f.y+=f.vy*dt;f.z+=f.vz*dt;f.vz-=0.8f*dt;f.life-=dt; }
    for(int i=fx.size()-1;i>=0;i--) if(fx.get(i).life<=0) fx.remove(i);
    for(Bolt b:bolts) b.life-=dt; for(int i=bolts.size()-1;i>=0;i--) if(bolts.get(i).life<=0) bolts.remove(i);
  }

  // ---------------- rendering ----------------
  static int shade(int c,int f){ int r=(((c>>16)&255)*f+((FOG>>16)&255)*(256-f))>>8,g=(((c>>8)&255)*f+((FOG>>8)&255)*(256-f))>>8,b=((c&255)*f+(FOG&255)*(256-f))>>8; return 0xFF000000|(r<<16)|(g<<8)|b; }
  static int add(int d,int c,int a){ int r=Math.min(255,((d>>16)&255)+((c>>16)&255)*a/255),g=Math.min(255,((d>>8)&255)+((c>>8)&255)*a/255),b=Math.min(255,(d&255)+(c&255)*a/255); return 0xFF000000|(r<<16)|(g<<8)|b; }

  public void render(){
    float dirX=(float)Math.cos(ang),dirY=(float)Math.sin(ang); float plX=-dirY*planeLen,plY=dirX*planeLen;
    int hz=H/2; float ox=0,oy=0; if(shake>0){ oy=(rnd.nextFloat()-0.5f)*shake*2; }
    int horizon=hz+(int)oy;
    // floor & ceiling
    float rx0=dirX-plX,ry0=dirY-plY,rx1=dirX+plX,ry1=dirY+plY;
    for(int y=hz+1;y<H;y++){
      float rd=0.5f*vs/(y-hz); int f=(int)Math.max(20,Math.min(256,256/(1+rd*0.32f)));
      float fx0=posX+rd*rx0,fy0=posY+rd*ry0,sx=rd*(rx1-rx0)/W,sy=rd*(ry1-ry0)/W; int[] ft=tex[5],ct=tex[6];
      int ri=y*W,ci=(H-1-y)*W;
      for(int x=0;x<W;x++){ float fxx=fx0+sx*x,fyy=fy0+sy*x; int tx=(int)(fxx*64)&63,ty=(int)(fyy*64)&63; px[ri+x]=shade(ft[ty*64+tx],f); px[ci+x]=shade(ct[ty*64+tx],f); }
    }
    for(int x=0;x<W;x++){ px[hz*W+x]=FOG|0xFF000000; }
    // walls
    for(int x=0;x<W;x++){
      float cx=2f*x/W-1; float rdx=dirX+plX*cx,rdy=dirY+plY*cx; int mx=(int)Math.floor(posX),my=(int)Math.floor(posY);
      float ddx=Math.abs(1/(rdx==0?1e-6f:rdx)),ddy=Math.abs(1/(rdy==0?1e-6f:rdy)); int stx=rdx<0?-1:1,sty=rdy<0?-1:1;
      float sdx=rdx<0?(posX-mx)*ddx:(mx+1-posX)*ddx,sdy=rdy<0?(posY-my)*ddy:(my+1-posY)*ddy; int side=0,hit=0;
      for(int i=0;i<80&&hit==0;i++){ if(sdx<sdy){sdx+=ddx;mx+=stx;side=0;} else {sdy+=ddy;my+=sty;side=1;} if(mx<0||my<0||mx>=MW||my>=MW){hit=1;break;} hit=map[my][mx]; }
      float perp=side==0?sdx-ddx:sdy-ddy; if(perp<0.05f) perp=0.05f; zb[x]=perp;
      int lh=(int)(vs/perp); int ds=-lh/2+horizon, de=lh/2+horizon; int ds2=Math.max(0,ds),de2=Math.min(H-1,de);
      float wx=side==0?posY+perp*rdy:posX+perp*rdx; wx-=Math.floor(wx); int tx=(int)(wx*64); if(side==0&&rdx>0) tx=63-tx; if(side==1&&rdy<0) tx=63-tx;
      int[] t=tex[Math.max(1,Math.min(4,hit))]; float step=64f/lh; float tp=(ds2-ds)*step; int f=(int)Math.max(24,Math.min(256,256/(1+perp*0.32f))); if(side==1) f=f*200/256;
      for(int y=ds2;y<=de2;y++){ int ty=(int)tp&63; tp+=step; int c=t[ty*64+tx]; px[y*W+x]= ((c>>>24)==0xFE)? (0xFF000000|c&0xFFFFFF) : shade(c|0xFF000000,f); }
    }
    // sprites
    List<Object[]> sp=new ArrayList<>();
    for(En e:es) sp.add(new Object[]{e,(e.x-posX)*(e.x-posX)+(e.y-posY)*(e.y-posY)});
    for(Pr p:prs) sp.add(new Object[]{p,(p.x-posX)*(p.x-posX)+(p.y-posY)*(p.y-posY)});
    for(Pk k:pks) sp.add(new Object[]{k,(k.x-posX)*(k.x-posX)+(k.y-posY)*(k.y-posY)});
    for(Fx f:fx) sp.add(new Object[]{f,(f.x-posX)*(f.x-posX)+(f.y-posY)*(f.y-posY)});
    Collections.sort(sp,(a,b)->Float.compare((Float)b[1],(Float)a[1]));
    for(Object[] o:sp){ Object s=o[0];
      if(s instanceof En){ En e=(En)s; int fr; float wh=0.95f; float zo=0; if(e.dead){ fr=3; wh=0.35f; } else if(shootAnim.containsKey(e)) fr=2; else fr=((int)(e.t*4))%2; if(e.type==1) wh=1.1f; if(e.dead) wh=0.4f;
        sprite(sold[e.type][fr],e.x,e.y,wh,zo,e.flash>0?1:0,e.dead?0.5f:1); }
      else if(s instanceof Pr){ Pr p=(Pr)s; sprite(orbRed,p.x,p.y,0.3f,0.35f,0,1); }
      else if(s instanceof Pk){ Pk k=(Pk)s; sprite(pick,k.x,k.y,0.3f,0.25f+0.05f*(float)Math.sin(k.t*5),0,1); }
      else { Fx f=(Fx)s; particleSprite(f); } }
    // lightning
    for(Bolt b:bolts) drawBolt(b);
    // viewmodel
    drawWeapon();
    // muzzle flash glow
    if(flash>0){ int col=weapon==0?0x60C0FF:weapon==1?0xFF7020:0xFFE080; float fa=Math.min(1,flash/0.08f); addGlow(muzX,muzY,(int)(H*0.3f),col,(int)(230*fa)); for(int i=0;i<W*H;i+=3){ px[i]=add(px[i],col,(int)(28*fa)); } }
  }
  void addGlow(int cx,int cy,int r,int rgb,int amax){
    for(int y=Math.max(0,cy-r);y<Math.min(H,cy+r);y++) for(int x=Math.max(0,cx-r);x<Math.min(W,cx+r);x++){ float d=(float)Math.hypot(x-cx,y-cy)/r; if(d<1){ float f=(1-d)*(1-d); int i=y*W+x; px[i]=add(px[i],rgb,(int)(amax*f)); } }
  }
  void sprite(Img im,float wx,float wy,float wh,float zo,int tint,float dim){
    float sx=wx-posX,sy=wy-posY; float dirX=(float)Math.cos(ang),dirY=(float)Math.sin(ang),plX=-dirY*planeLen,plY=dirX*planeLen;
    float inv=1f/(plX*dirY-dirX*plY); float tX=inv*(dirY*sx-dirX*sy),tY=inv*(-plY*sx+plX*sy); if(tY<0.2f) return;
    int scx=(int)(W/2*(1+tX/tY)); int sh=(int)(vs/tY*wh); int sw=(int)(sh*im.w/(float)im.h); if(sh<1||sw<1) return;
    int bottom=H/2+(int)(0.5f*vs/tY)-(int)(zo*vs/tY); int top=bottom-sh; int f=(int)Math.max(30,Math.min(256,256/(1+tY*0.3f)*dim));
    for(int x=Math.max(0,scx-sw/2);x<Math.min(W,scx+sw/2);x++){ if(tY>=zb[x]) continue; int tx=(x-(scx-sw/2))*im.w/sw; 
      for(int y=Math.max(0,top);y<Math.min(H,bottom);y++){ int ty=(y-top)*im.h/sh; int c=im.p[ty*im.w+tx]; int a=c>>>24; if(a==0) continue; 
        int rc; if(wh<0.9f&&false) rc=c; rc=shade(c|0xFF000000,f); if(tint>0) rc=add(rc,0xFFFFFF,150);
        int i=y*W+x; if(a==255) px[i]=rc; else { int d=px[i]; int r=(((rc>>16)&255)*a+((d>>16)&255)*(255-a))/255,g=(((rc>>8)&255)*a+((d>>8)&255)*(255-a))/255,b=((rc&255)*a+(d&255)*(255-a))/255; px[i]=0xFF000000|(r<<16)|(g<<8)|b; if(a>60&&(c&0xFF0000)>0xA00000&&(c&0xFF00)<0x4000) px[i]=add(px[i],c,a); } } }
  }
  float[] proj(float wx,float wy,float wz){
    float sx=wx-posX,sy=wy-posY; float dirX=(float)Math.cos(ang),dirY=(float)Math.sin(ang),plX=-dirY*planeLen,plY=dirX*planeLen;
    float inv=1f/(plX*dirY-dirX*plY); float tX=inv*(dirY*sx-dirX*sy),tY=inv*(-plY*sx+plX*sy); if(tY<0.15f) return null;
    return new float[]{W/2*(1+tX/tY), H/2+(0.5f-wz)*vs/tY, tY};
  }
  void particleSprite(Fx f){ float[] p=proj(f.x,f.y,f.z); if(p==null) return; if(p[2]<0.5f) return; int sz=Math.max(1,Math.min(5,(int)(f.size*vs/p[2]))); int cx=(int)p[0],cy=(int)p[1]; if(cx<0||cx>=W||p[2]>=zb[cx]) return; float a=Math.max(0,f.life/f.max);
    for(int y=cy-sz;y<=cy+sz;y++) for(int x=cx-sz;x<=cx+sz;x++){ if(x<0||y<0||x>=W||y>=H) continue; int i=y*W+x; px[i]=add(px[i],f.col,(int)(255*a)); } }
  void drawBolt(Bolt b){ float[] pts=new float[0]; // from muzzle to targets
    float mxs=muzX,mys=muzY; float lx=mxs,ly=mys; for(int k=0;k<b.n;k++){ float sxw=b.wx[k],syw=b.wy[k]; float[] p=proj(sxw,syw,b.wz[k]); if(k>0){ float[] q=proj(b.wx[k-1],b.wy[k-1],b.wz[k-1]); if(q!=null){lx=q[0];ly=q[1];} else continue; } if(p==null) continue; zap(lx,ly,p[0],p[1],b.col,b.life/0.2f); lx=p[0];ly=p[1]; } }
  void zap(float x1,float y1,float x2,float y2,int col,float a){
    float dx=x2-x1,dy=y2-y1; float l=(float)Math.hypot(dx,dy); if(l<2) return; int segs=Math.max(4,(int)(l/12)); float nx=-dy/l,ny=dx/l; float px0=x1,py0=y1;
    for(int i=1;i<=segs;i++){ float t=i/(float)segs; float off=(i==segs)?0:(rnd.nextFloat()-0.5f)*22; float qx=x1+dx*t+nx*off,qy=y1+dy*t+ny*off; thick(px0,py0,qx,qy,col,a); px0=qx;py0=qy; }
  }
  void thick(float x1,float y1,float x2,float y2,int col,float a){
    int n=(int)Math.max(Math.abs(x2-x1),Math.abs(y2-y1))+1; for(int i=0;i<=n;i++){ float t=i/(float)n; int x=(int)(x1+(x2-x1)*t),y=(int)(y1+(y2-y1)*t);
      for(int dy=-2;dy<=2;dy++) for(int dx=-2;dx<=2;dx++){ int xx=x+dx,yy=y+dy; if(xx<0||yy<0||xx>=W||yy>=H) continue; int d=Math.abs(dx)+Math.abs(dy); int i2=yy*W+xx; px[i2]=add(px[i2],d<=0?0xFFFFFF:col,(int)((d<=0?255:d<=1?200:90)*a)); } }
  }
  void drawWeapon(){
    Img im=wpn[weapon]; float sc=H*0.0066f; int dw=(int)(im.w*sc),dh=(int)(im.h*sc);
    int x0=W-dw+(int)(bob*6)+(int)(W*0.03f)-(int)(kick*H*0.02f), y0=H-dh+(int)(Math.abs(bob)*5)+(int)(kick*H*0.04f)+(int)(H*0.05f); muzX=x0+(int)(96*sc); muzY=y0+(int)(56*sc);
    for(int y=0;y<dh;y++){ int yy=y0+y; if(yy<0||yy>=H) continue; int sy=(int)(y/sc); if(sy>=im.h) break;
      for(int x=0;x<dw;x++){ int xx=x0+x; if(xx<0||xx>=W) continue; int sxp=(int)(x/sc); if(sxp>=im.w) break; int c=im.p[sy*im.w+sxp]; int a=c>>>24; if(a==0) continue; int i=yy*W+xx;
        if(a>=250) px[i]=0xFF000000|c; else { int d=px[i]; int r=(((c>>16)&255)*a+((d>>16)&255)*(255-a))/255,g=(((c>>8)&255)*a+((d>>8)&255)*(255-a))/255,b=((c&255)*a+(d&255)*(255-a))/255; px[i]=0xFF000000|(r<<16)|(g<<8)|b; } } }
    // remember muzzle screen pos
  }
}
