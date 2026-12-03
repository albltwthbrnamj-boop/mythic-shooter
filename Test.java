package com.ahmed.mythic;
import com.ahmed.mythic.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
public class Test { public static void main(String[] a) throws Exception {
  Engine e=new Engine(560,252);
  for(int w=0;w<3;w++){ e.weapon=w; 
    for(int i=0;i<150;i++){ e.update(0.033f,i<60?1:0,0,i%40<20?0.03f:-0.03f,i%5==0); }
    e.fire(); e.es.clear(); for(int k=0;k<3;k++){ Engine.En q=new Engine.En(); q.type=k; q.hp=q.maxhp=100; q.x=e.posX+(float)Math.cos(e.ang)*(2.5f+k)+(k-1)*0.8f*-(float)Math.sin(e.ang); q.y=e.posY+(float)Math.sin(e.ang)*(2.5f+k)+(k-1)*0.8f*(float)Math.cos(e.ang); e.es.add(q);} e.render(); BufferedImage im=new BufferedImage(e.W,e.H,1); im.setRGB(0,0,e.W,e.H,e.px,0,e.W); ImageIO.write(im,"png",new File("/tmp/t"+w+".png")); }
  System.out.println("enemies "+e.es.size()+" wave "+e.wave+" hp "+e.hp+" pos "+e.posX+","+e.posY);
}}
