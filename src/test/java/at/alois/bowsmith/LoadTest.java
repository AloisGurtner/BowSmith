package at.alois.bowsmith;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoadTest {
    @Test void twentyArchersWithUnchangedBows(){
        int builds=0,frames=0;
        for(int p=0;p<20;p++){
            Sockets sockets=new Sockets("REAPER,HOUR,JADE:3,RUBY:3");
            sockets.identify();
            String data=sockets.encode();
            Combat.Draw draw=null;
            for(int i=1;i<=200;i++){
                var next=Combat.Draw.reuse(draw,new String(data));
                if(next!=draw)builds++;
                draw=next;
                if(draw.refresh(i,i-20,0,"◆◆◆◆◆"))frames++;
            }
        }
        assertEquals(20,builds);
        assertTrue(frames<1200);
        System.out.println("4000 draw ticks: "+builds+" decodes, "+frames+" refreshes");
    }
    @Test void cacheInvalidatesOnProgressSwapCorruptionAndRelease(){
        var s=new Sockets("SONIC,HOUR,,");
        s.identify();
        var draw=Combat.Draw.reuse(null,s.encode());
        assertTrue(draw.refresh(100,111,40,""));
        assertFalse(draw.refresh(101,112,39,""));
        assertTrue(draw.refresh(102,113,20,""));
        assertTrue(draw.refresh(103,114,0,""));
        assertTrue(draw.refresh(104,115,0,"◆"));
        assertTrue(draw.refresh(124,135,0,"◆"));
        s.xp[1]=8000;
        assertEquals(5,Combat.Draw.reuse(draw,s.encode()).stats.lv(Template.HOUR));
        assertNull(Combat.Draw.reuse(draw,"invalid"));
        assertNull(Combat.Draw.reuse(draw,null));
    }
    @Test void fullVolleysPreserveEveryOtherTrailFrame(){
        int total=0;
        for(int i=0;i<100;i++)for(int t=0;t<20;t++){
            assertTrue(Flight.trail(48,t,i));
            if(Flight.trail(120,t,i))total++;
            assertNotEquals(Flight.trail(120,t,i),Flight.trail(120,t+1,i));
        }
        assertEquals(1000,total);
    }
    @Test void distanceBoundMatchesExhaustiveReference(){
        Random r=new Random(97);
        for(int trial=0;trial<10000;trial++){
            double x=r.nextDouble()*512-256,z=r.nextDouble()*512-256;
            int cx=r.nextInt(32)-16,cz=r.nextInt(32)-16;
            double min=Double.POSITIVE_INFINITY;
            for(int i=0;i<16;i++)for(int j=0;j<16;j++){
                double dx=cx*16+i+.5-x,dz=cz*16+j+.5-z;
                min=Math.min(min,dx*dx+dz*dz);
            }
            assertEquals(min,Geodes.minimumSquared(x,z,cx,cz));
        }
        int visited=0;
        for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)
            if(Geodes.minimumSquared(0,0,x,z)<=128*128)visited++;
        assertTrue(visited<289);
        System.out.println("128 block scan at origin, no target: "+visited+"/289 chunk checks");
    }
    @Test void nodeKeysRespectWorldAndChunkBounds(){
        assertEquals(new Geodes.Position(0,-64,15),Geodes.position("node_0_-64_15",-64,320));
        for(String key:new String[]{"node_0_320_1","node_0_-65_1","node_0_0_-1","node_16_0_1","node_a_0_1","node_0_0_1_","node_0_99999999999_1"})
            assertNull(Geodes.position(key,-64,320));
    }
}
