package at.alois.bowsmith;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Template.*;

class TemplateTest {
    @Test void catalog(){
        var ids=new HashSet<String>();
        var recipes=new HashSet<String>();
        var ranks=new HashSet<Integer>();
        for(var t:values()){
            assertTrue(ids.add(t.id()));
            if(!t.legendary()){
                assertTrue(ranks.add(t.target));
                assertTrue(recipes.add(t.ingredient));
                assertTrue(t.target>=20 && t.target<=65);
            } else assertEquals("",t.ingredient);
        }
        assertEquals(19,ids.size());assertEquals(16,recipes.size());
        assertEquals(30,SONIC.target);assertEquals(32,REAPER.target);assertEquals(35,VOID.target);
        for(var t:values())assertEquals(t.target/100.,1-Math.pow(1-t.chance(),t.rolls),1e-10);
    }
    @Test void noDoubleLegendary(){
        var s=new Sockets("");
        assertTrue(s.add("VOID"));assertFalse(s.add("REAPER"));assertFalse(s.place(1,"SONIC"));
        assertTrue(s.place(1,"A"));
        assertThrows(IllegalArgumentException.class,()->new Sockets("VOID,SONIC,,"));
    }
    @Test void xpAndSoulsTravel(){
        var s=new Sockets("REAPER,B,ONYX:1,RUBY:3");
        s.attach(0,4567.25,5);s.attach(1,8000,0);
        var copy=new Sockets(s.encode());
        assertEquals(4567.25,copy.xp[0]);assertEquals(5,copy.souls);
        assertEquals(4,copy.level(REAPER));assertEquals(5,copy.level(FROST));
        assertEquals(s.token[0],copy.token[0]);
        copy.clear(0);assertEquals(0,copy.souls);assertEquals(0,copy.xp[0]);
        assertEquals(5,copy.level(FROST));
        assertEquals(1,level(0));
    }
    @Test void levelBoundaries(){
        for(int i=2;i<=5;i++){
            assertEquals(i-1,level(threshold(i)-.01));assertEquals(i,level(threshold(i)));
        }
        assertEquals(8000,threshold(5));
    }
    @Test void legacy(){
        var s=new Sockets("A,C,REDSTONE,");
        assertTrue(s.identify());assertFalse(s.identify());
        assertEquals(1,s.level(SEEK));assertEquals(1,s.level(CURSE));
        assertEquals(0,s.level(GOLD));assertEquals("REDSTONE",s.get(2));
    }
    @Test void xpSources(){
        assertEquals(0,Progress.source("SPAWNER_EGG"));assertEquals(.25,Progress.source("SPAWNER"));
        assertEquals(1,Progress.source("TRIAL_SPAWNER"));assertEquals(0,Progress.source("BREEDING"));
        var w=Progress.rate("WARDEN",false);
        assertEquals(60,w.kill()+500*w.damage());assertEquals(50,Progress.rate("WITHER",false).threshold());
        var z=Progress.rate("ZOMBIE",false);assertEquals(13,20*z.damage()+z.kill());
    }
    @Test void antiFarm(){
        var progress=new Progress();var player=UUID.randomUUID();var world=UUID.randomUUID();
        for(int i=0;i<101;i++)assertEquals(Math.min(1,20.0/(i+1)),
            progress.farm(player,new Progress.Kill(world,1,1,2,3),true));
        assertEquals(1,progress.farm(player,new Progress.Kill(world,2,18,2,3),false));
        assertEquals(1,progress.farm(UUID.randomUUID(),new Progress.Kill(world,2,1,2,3),false));
        assertEquals(1,progress.farm(player,new Progress.Kill(world,6001,1,2,3),false));
    }
    @Test void caps(){
        assertEquals(.30,Ballistics.hour(5,1000,40),1e-8);
        assertEquals(.36,Ballistics.gold(5,4),1e-8);
        assertEquals(.45,Ballistics.heavy(5,1000),1e-8);
        assertEquals(0,Ballistics.heavy(5,-30));
        assertEquals(40,Ballistics.liftTicks(5,1.5));
        assertEquals(0,Ballistics.phase(0));assertEquals(3,Ballistics.phase(5));
        assertEquals(.614125,Ballistics.phaseLoss(3,1),1e-8);
        assertEquals(5,Ballistics.minPhase("IRON_BARS"));
        assertTrue(Ballistics.minPhase("NETHER_BRICK_FENCE")>5);
        assertEquals(1,Ballistics.minPhase("OAK_LEAVES"));
    }
}
