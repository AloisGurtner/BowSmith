package at.alois.bowsmith;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Load016Test {
    @Test void ringsCoverEveryChunkExactlyOnce(){
        var visited=new HashSet<String>();
        for(int r=0;r<=8;r++)for(int i=0;i<Math.max(1,8*r);i++){
            int x=Geodes.ringX(r,i),z=Geodes.ringZ(r,i);
            assertEquals(r,Math.max(Math.abs(x),Math.abs(z)));
            assertTrue(visited.add(x+","+z));
        }
        assertEquals(289,visited.size());
    }

    // One target at the centre of a randomly chosen block within 48 horizontal blocks.
    static int scan(boolean ring,double x,double z,double tx,double tz){
        int visited=0;
        double limit=128*128;
        for(int k=0;k<289;k++){
            int r=(int)Math.floor((Math.sqrt(k)+1)/2);
            int i=r==0?0:k-(2*r-1)*(2*r-1);
            int cx=ring?Geodes.ringX(r,i):k/17-8,cz=ring?Geodes.ringZ(r,i):k%17-8;
            if(Geodes.minimumSquared(x,z,cx,cz)>limit)continue;
            visited++;
            if(cx==(int)Math.floor(tx/16)&&cz==(int)Math.floor(tz/16)){
                limit=(tx-x)*(tx-x)+(tz-z)*(tz-z);
            }
        }
        assertEquals((tx-x)*(tx-x)+(tz-z)*(tz-z),limit,1e-8);
        return visited;
    }
    @Test void simulatedBursts(){
        for(int n:new int[]{10,25,50,100}){
            int peak=0,frames=0,particles=0,trails=0;
            for(int tick=0;tick<600;tick++){
                int current=0;
                for(int p=0;p<n;p++){
                    if(Reaper.previewFrame(tick,p))current+=5*4;
                    if(Effects.vortexFrame(n,tick,p))particles+=4;
                    for(int j=0;j<5;j++)if(Flight.trail(6*n,tick,6*p+j))trails++;
                }
                frames+=current;
                peak=Math.max(peak,current);
            }
            assertEquals(n*20*200,frames);
            assertEquals(n*4*(n<=16?600:n<=48?300:200),particles);
            assertEquals(n*5*300,trails);
            assertTrue(peak<=20*((n+2)/3));
            var random=new Random(1600);
            int old=0,now=0;
            for(int j=0;j<n*10;j++){
                double x=random.nextDouble()*16,z=random.nextDouble()*16;
                double theta=random.nextDouble()*2*Math.PI,radius=random.nextDouble()*47;
                double tx=Math.floor(x+radius*Math.cos(theta))+.5,tz=Math.floor(z+radius*Math.sin(theta))+.5;
                old+=scan(false,x,z,tx,tz);
                now+=scan(true,x,z,tx,tz);
            }
            assertTrue(now<old);
            System.out.printf(Locale.ROOT,"LOAD16 n=%d preview=%d->%d vortex=%d->%d trails=%d chunks=%d->%d%n",
                n,n*20,peak,n*600*4,particles,trails,old,now);
        }
    }
}
