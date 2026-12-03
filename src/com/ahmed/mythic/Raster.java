package com.ahmed.mythic;
import java.util.Arrays;
/** Tiny software rasteriser for generating sprites/textures in code. Pure Java. */
public class Raster {
  public static class Img { public int w,h; public int[] p; public Img(int w,int h){this.w=w;this.h=h;p=new int[w*h];} }
  public static int argb(int a,int r,int g,int b){ return (a<<24)|(r<<16)|(g<<8)|b; }
  public static int lerp(int c1,int c2,float t){
    int a=(int)(((c1>>>24)&255)*(1-t)+((c2>>>24)&255)*t), r=(int)(((c1>>16)&255)*(1-t)+((c2>>16)&255)*t),
        g=(int)(((c1>>8)&255)*(1-t)+((c2>>8)&255)*t), b=(int)((c1&255)*(1-t)+(c2&255)*t);
    return argb(a,r,g,b);
  }
  public static void blend(Img im,int x,int y,int c){
    if(x<0||y<0||x>=im.w||y>=im.h) return; int a=c>>>24; if(a==0) return; int i=y*im.w+x;
    if(a==255){ im.p[i]=c; return; }
    int d=im.p[i]; int da=d>>>24; int oa=a+da*(255-a)/255; if(oa==0) return;
    int r=(((c>>16)&255)*a+((d>>16)&255)*da*(255-a)/255)/oa, g=(((c>>8)&255)*a+((d>>8)&255)*da*(255-a)/255)/oa, b=((c&255)*a+(d&255)*da*(255-a)/255)/oa;
    im.p[i]=argb(oa,Math.min(255,r),Math.min(255,g),Math.min(255,b));
  }
  public static void poly(Img im,float[] xs,float[] ys,int c1,int c2){
    int n=xs.length; float miny=1e9f,maxy=-1e9f; for(float y:ys){miny=Math.min(miny,y);maxy=Math.max(maxy,y);} 
    float[] cr=new float[n];
    for(int y=Math.max(0,(int)miny);y<=Math.min(im.h-1,(int)maxy);y++){
      float yy=y+0.5f; int k=0;
      for(int i=0;i<n;i++){ int j=(i+1)%n; float y1=ys[i],y2=ys[j]; if((y1<=yy&&y2>yy)||(y2<=yy&&y1>yy)){ cr[k++]=xs[i]+(yy-y1)/(y2-y1)*(xs[j]-xs[i]); } }
      Arrays.sort(cr,0,k); int col=lerp(c1,c2,(yy-miny)/Math.max(1,maxy-miny));
      for(int i=0;i+1<k;i+=2) for(int x=(int)Math.floor(cr[i]+0.5f);x<(int)Math.floor(cr[i+1]+0.5f);x++) blend(im,x,y,col);
    }
  }
  public static void rect(Img im,float x,float y,float w,float h,int c1,int c2){ poly(im,new float[]{x,x+w,x+w,x},new float[]{y,y,y+h,y+h},c1,c2); }
  public static void line(Img im,float x1,float y1,float x2,float y2,float w,int c){
    float dx=x2-x1,dy=y2-y1; float l=(float)Math.hypot(dx,dy); if(l<0.01f) return; float nx=-dy/l*w/2,ny=dx/l*w/2;
    poly(im,new float[]{x1+nx,x2+nx,x2-nx,x1-nx},new float[]{y1+ny,y2+ny,y2-ny,y1-ny},c,c);
  }
  /** slab along axis with different widths at both ends */
  public static void slab(Img im,float x1,float y1,float x2,float y2,float w1,float w2,int c1,int c2){
    float dx=x2-x1,dy=y2-y1; float l=(float)Math.hypot(dx,dy); float nx=-dy/l,ny=dx/l;
    poly(im,new float[]{x1+nx*w1/2,x2+nx*w2/2,x2-nx*w2/2,x1-nx*w1/2},new float[]{y1+ny*w1/2,y2+ny*w2/2,y2-ny*w2/2,y1-ny*w1/2},c1,c2);
  }
  public static void disc(Img im,float cx,float cy,float r,int c){
    for(int y=(int)(cy-r);y<=cy+r;y++) for(int x=(int)(cx-r);x<=cx+r;x++){ float d=(float)Math.hypot(x+0.5f-cx,y+0.5f-cy); if(d<=r) blend(im,x,y,c);} }
  public static void glow(Img im,float cx,float cy,float r,int rgb,int maxA){
    for(int y=(int)(cy-r);y<=cy+r;y++) for(int x=(int)(cx-r);x<=cx+r;x++){ float d=(float)Math.hypot(x+0.5f-cx,y+0.5f-cy)/r; if(d<1){ float f=(1-d); f*=f; blend(im,x,y,((int)(maxA*f)<<24)|(rgb&0xFFFFFF)); } } }
}
