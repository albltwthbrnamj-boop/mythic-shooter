package com.ahmed.mythic;
public class Sim { public static void main(String[] a){ Engine e=new Engine(520,240); java.util.Random r=new java.util.Random(3); long t0=System.nanoTime(); int frames=0;
  for(int i=0;i<30000&&!e.over;i++){ e.weapon=(i/400)%3; // aim at nearest alive enemy
    Engine.En best=null; float bd=1e9f; for(Engine.En q:e.es){ if(q.dead) continue; float d=(q.x-e.posX)*(q.x-e.posX)+(q.y-e.posY)*(q.y-e.posY); if(d<bd){bd=d;best=q;} }
    float turn=0; if(best!=null){ float want=(float)Math.atan2(best.y-e.posY,best.x-e.posX); float df=want-e.ang; while(df>Math.PI)df-=2*Math.PI; while(df<-Math.PI)df+=2*Math.PI; turn=Math.max(-0.1f,Math.min(0.1f,df)); }
    e.update(0.033f,r.nextFloat()-0.3f,(float)Math.sin(i*0.05),turn,best!=null); if(i%10==0){ e.render(); frames++; } }
  System.out.println("over="+e.over+" wave="+e.wave+" kills="+e.kills+" hp="+e.hp+" score="+e.score+" renderms/frame="+((System.nanoTime()-t0)/1e6/Math.max(1,frames))); } }
