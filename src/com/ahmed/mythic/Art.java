package com.ahmed.mythic;
import com.ahmed.mythic.Raster.Img;
import java.util.Random;
import static com.ahmed.mythic.Raster.*;
/** All art is generated in code. Pure Java. */
public class Art {
  static int hash(int x,int y,int s){ int h=x*374761393+y*668265263+s*1274126177; h=(h^(h>>13))*1274126177; return (h^(h>>16)); }
  static float noise(int x,int y,int s){ return (hash(x,y,s)&1023)/1023f; }
  static int mul(int c,float f){ int r=Math.min(255,(int)(((c>>16)&255)*f)),g=Math.min(255,(int)(((c>>8)&255)*f)),b=Math.min(255,(int)((c&255)*f)); return 0xFF000000|(r<<16)|(g<<8)|b; }
  static int rgb(int r,int g,int b){ return 0xFF000000|(r<<16)|(g<<8)|b; }
  static final int EM=0xFE000000;

  /** 64x64 textures: 1 stone, 2 brick, 3 metal, 4 rune, 5 floor, 6 ceiling */
  public static int[][] textures(){
    int[][] t=new int[8][]; for(int k=1;k<=6;k++) t[k]=new int[4096];
    for(int y=0;y<64;y++) for(int x=0;x<64;x++){
      int i=y*64+x;
      // stone blocks
      { int row=y/16, off=(row%2)*16; int bx=(x+off)%32; boolean mortar=(y%16<2)||(bx<2); float n=noise(x,y,1)*0.25f+noise(x/4,y/4,2)*0.3f; float base=mortar?0.25f:0.55f+n; t[1][i]=rgb((int)(110*base),(int)(104*base),(int)(120*base)); }
      // brick
      { int row=y/8, off=(row%2)*8; int bx=(x+off)%16; boolean mortar=(y%8<1)||(bx<1); float n=noise(x,y,3)*0.3f+noise(x/2,y/2,4)*0.2f; float base=mortar?0.3f:0.6f+n; t[2][i]=rgb((int)(150*base),(int)(70*base),(int)(50*base)); }
      // metal panels
      { boolean edge=(x%32<2)||(y%32<2)||(x%32>29)||(y%32>29); float n=noise(x,y,5)*0.12f; float base=edge?0.3f:0.55f+n+(y%32)/200f; int c=rgb((int)(70*base),(int)(85*base),(int)(110*base));
        boolean rivet=((x%32==5||x%32==26)&&(y%32==5||y%32==26)); if(rivet) c=rgb(190,200,220);
        if(y>=28&&y<36){ float g=0.6f+0.4f*(float)Math.sin(x*0.3); c=EM|((int)(255*g)<<16)|((int)(140*g)<<8)|20; }
        t[3][i]=c; }
      // rune wall
      { float n=noise(x,y,6)*0.2f+noise(x/4,y/4,7)*0.25f; float base=0.3f+n; int c=rgb((int)(60*base),(int)(55*base),(int)(90*base));
        float dx=x-31.5f,dy=y-31.5f; float d=(float)Math.hypot(dx,dy);
        boolean ring=Math.abs(d-20)<1.6||Math.abs(d-11)<1.2; double ang=Math.atan2(dy,dx); boolean spoke=d>11&&d<20&&Math.abs(Math.sin(ang*3))<0.07; boolean dot=d<3;
        if(ring||spoke||dot) c=EM|0x6A30FF|0x0020D0FF&0x00FFFF|(0x70<<16); 
        if(ring||spoke||dot) c=EM|rgb(110,170,255)&0xFFFFFF;
        t[4][i]=c; }
      // floor
      { boolean g=(x%32<1)||(y%32<1); float n=noise(x,y,8)*0.2f+noise(x/8,y/8,9)*0.25f; float base=g?0.15f:0.32f+n; int c=rgb((int)(100*base),(int)(90*base),(int)(125*base));
        if(((x/32)+(y/32))%2==0) c=mul(c,0.8f); if((x%32==16&&y%32>12&&y%32<20)||(y%32==16&&x%32>12&&x%32<20)) c=rgb(130,70,190); t[5][i]=c; }
      // ceiling
      { boolean g=(x%32<2)||(y%32<2); float n=noise(x,y,10)*0.1f; int c=g?rgb(60,40,90):rgb((int)(18+30*n),(int)(14+30*n),(int)(30+40*n)); t[6][i]=c; }
    }
    return t;
  }

  /** soldier sprite 48x80. type 0 grunt, 1 heavy, 2 runner. frame 0/1 walk, 2 shoot, 3 dead */
  public static Img soldier(int type,int frame){
    Img im=new Img(48,80);
    int armor= type==0?rgb(58,62,78): type==1?rgb(70,48,52):rgb(44,40,56);
    int armorL=mul(armor,1.5f), dark=mul(armor,0.55f);
    int trim=rgb(255,40,30);
    if(frame==3){ // lying body
      rect(im,4,62,40,12,armorL,dark); rect(im,28,60,14,14,dark,armor); disc(im,44,66,6,armor); rect(im,0,70,16,6,dark,dark); glow(im,43,66,8,0xFF2020,90);
      return im; }
    float sw=(frame==0)?3:(frame==1?-3:0);
    float bw= type==1?1.25f:(type==2?0.85f:1f);
    float cx=24;
    // legs
    rect(im,cx-10*bw,50,8*bw,28,armor,dark); rect(im,cx+2*bw,50,8*bw,28,armor,dark);
    rect(im,cx-11*bw+sw,72,10*bw,8,dark,dark); rect(im,cx+1*bw-sw,72,10*bw,8,dark,dark);
    rect(im,cx-10*bw,56,8*bw,5,armorL,armor); rect(im,cx+2*bw,56,8*bw,5,armorL,armor);
    // torso
    poly(im,new float[]{cx-13*bw,cx+13*bw,cx+10*bw,cx-10*bw},new float[]{24,24,52,52},armorL,dark);
    rect(im,cx-8*bw,32,16*bw,12,mul(armor,0.8f),dark);
    rect(im,cx-1,26,2,24,trim&0x00FFFFFF|0x90000000,trim&0x00FFFFFF|0x50000000);
    // belt + glowing core
    rect(im,cx-10*bw,46,20*bw,4,dark,dark); glow(im,cx,38,7,trim&0xFFFFFF,170); disc(im,cx,38,2,0xFFFFE0C0);
    // red glowing insignia on chest (signature)
    glow(im,cx,33,9,0xFF1010,200);
    poly(im,new float[]{cx,cx+5,cx,cx-5},new float[]{28,34,40,34},0xFFFF2A20,0xFFFF6040);
    disc(im,cx,34,1.5f,0xFFFFFFFF);
    // shoulder pads
    poly(im,new float[]{cx-20*bw,cx-10*bw,cx-10*bw,cx-22*bw},new float[]{22,22,31,30},armorL,armor);
    poly(im,new float[]{cx+20*bw,cx+10*bw,cx+10*bw,cx+22*bw},new float[]{22,22,31,30},armorL,armor);
    rect(im,cx-21*bw,23,10*bw,2.5f,0xFFFF2A20,0xFFFF2A20); rect(im,cx+11*bw,23,10*bw,2.5f,0xFFFF2A20,0xFFFF2A20); glow(im,cx-16*bw,24,6,0xFF1010,160); glow(im,cx+16*bw,24,6,0xFF1010,160);
    // arms + rifle pointing at viewer
    rect(im,cx-17*bw,28,6*bw,18,armor,dark); rect(im,cx+11*bw,28,6*bw,18,armor,dark);
    rect(im,cx-6,36,12,9,rgb(25,25,32),rgb(12,12,16)); rect(im,cx-3,40,6,10,rgb(40,40,50),rgb(20,20,26));
    disc(im,cx,42,2.5f,0xFF050508);
    if(frame==2){ glow(im,cx,42,14,0xFFA040,255); disc(im,cx,42,4,0xFFFFE0A0); }
    // helmet + red visor (signature)
    float hx=cx, hy=14;
    poly(im,new float[]{hx-9,hx+9,hx+10,hx+7,hx-7,hx-10},new float[]{2,2,12,22,22,12},armorL,dark);
    rect(im,hx-9,0,18,3,dark,dark);
    rect(im,hx-7,10,14,4,0xFF1A0000,0xFF1A0000);
    glow(im,hx,12,10,0xFF1010,frame==2?255:200);
    rect(im,hx-6,11,12,2.5f,0xFFFF2020,0xFFFF6040); disc(im,hx,12,1.6f,0xFFFFFFFF);
    return im;
  }

  public static Img orb(int rgb,int core){ Img im=new Img(32,32); glow(im,16,16,15,rgb,255); disc(im,16,16,5,0xFF000000|core); return im; }
  public static Img pickup(){ Img im=new Img(32,32); glow(im,16,16,15,0x30FF70,230); disc(im,16,16,6,0xFFB0FFC8); rect(im,14,9,4,14,0xFFFFFFFF,0xFFFFFFFF); rect(im,9,14,14,4,0xFFFFFFFF,0xFFFFFFFF); return im; }

  /** first-person weapons 256x200, muzzle near (92,52), grip bottom-right */
  public static Img weapon(int w){
    Img im=new Img(256,200); float mx=96,my=56,bx=232,by=196;
    // hands/arm behind
    slab(im,200,200,170,130,60,34,rgb(30,32,40),rgb(52,56,70));
    if(w==0){ // Zeus: thunder coil rifle
      slab(im,mx,my,bx,by,12,44,rgb(190,205,225),rgb(70,84,110));
      slab(im,mx+8,my+6,mx+90,my+78,10,16,rgb(30,40,70),rgb(30,40,70));
      for(int i=0;i<4;i++){ float t=0.12f+i*0.12f; float cx=mx+(bx-mx)*t,cy=my+(by-my)*t; slab(im,cx-14,cy+12,cx+12,cy-14,6,6,rgb(120,200,255),rgb(40,120,220)); glow(im,cx,cy,16,0x60C0FF,120);} 
      slab(im,mx+30,my+22,mx+150,my+120,5,5,0xFF7FE0FF,0xFFFFFFFF);
      disc(im,mx+4,my+2,6,0xFFCFF4FF); glow(im,mx,my,22,0x40B0FF,200);
      glow(im,mx+110,my+80,18,0x80E0FF,230); disc(im,mx+110,my+80,5,0xFFFFFFFF);
      for(int i=0;i<3;i++){ float a=(float)(i*2.1+0.4); line(im,mx,my,mx+(float)Math.cos(a)*26,my+(float)Math.sin(a)*26,2,0xFFBFF0FF); }
    } else if(w==1){ // Dragon Fang: fire cannon
      slab(im,mx+4,my+4,bx,by,30,50,rgb(44,22,24),rgb(18,10,14));
      slab(im,mx,my,mx+70,my+60,34,38,rgb(110,40,30),rgb(60,22,22));
      poly(im,new float[]{mx-10,mx+30,mx+6},new float[]{my-20,my+10,my+30},rgb(230,200,170),rgb(120,60,40));
      poly(im,new float[]{mx+30,mx+56,mx+38},new float[]{my-30,my+8,my+30},rgb(230,200,170),rgb(120,60,40));
      poly(im,new float[]{mx-24,mx+14,mx-8},new float[]{my+6,my+30,my+40},rgb(230,200,170),rgb(120,60,40));
      for(int i=0;i<5;i++){ float t=0.2f+i*0.14f; float cx=mx+(bx-mx)*t,cy=my+(by-my)*t; slab(im,cx-10,cy+9,cx+8,cy-10,4,4,0xFFFF9020,0xFFFF4010); glow(im,cx,cy,14,0xFF5010,150);} 
      glow(im,mx+34,my+30,26,0xFF6010,230); disc(im,mx+34,my+30,7,0xFFFFE070);
      slab(im,mx+60,my+60,bx-40,by-40,6,10,0xFF8A2010,0xFFFF6A20);
    } else { // Excalibur: golden light rifle with blade muzzle
      slab(im,mx,my,bx,by,16,40,rgb(250,240,200),rgb(180,140,60));
      poly(im,new float[]{mx-34,mx+8,mx+4},new float[]{my-30,my-2,my+10},rgb(255,255,255),rgb(120,180,255));
      slab(im,mx+8,my+8,mx+80,my+80,6,8,rgb(255,230,120),rgb(210,160,40));
      slab(im,mx+50,my+14,mx+130,my+76,12,22,rgb(60,90,170),rgb(30,50,120));
      slab(im,mx+14,my+10,mx+160,my+126,4,4,0xFFFFF0A0,0xFFFFFFFF);
      glow(im,mx+80,my+60,20,0x80C0FF,230); disc(im,mx+80,my+60,6,0xFFFFFFFF);
      glow(im,mx-6,my-6,24,0xFFD040,190);
      for(int i=0;i<4;i++){ float t=0.18f+i*0.16f; float cx=mx+(bx-mx)*t,cy=my+(by-my)*t; disc(im,cx,cy,3.5f,0xFFFFE070); glow(im,cx,cy,10,0xFFD040,150);} 
    }
    // gloved hand on grip
    rect(im,168,150,44,36,rgb(34,36,44),rgb(18,18,24)); slab(im,150,150,128,118,18,14,rgb(40,42,52),rgb(22,22,28));
    return im;
  }
}
