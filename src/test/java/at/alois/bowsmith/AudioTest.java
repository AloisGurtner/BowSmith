package at.alois.bowsmith;

import java.util.*;
import org.bukkit.Location;
import org.bukkit.entity.Arrow;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.*;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Template.*;

class AudioTest {
    @Test void drawBehindCameraEvenWhenLookingUp(){
        for(int pitch:new int[]{-90,-70,0,45,90})for(int yaw:new int[]{0,93,180,-110}){
            var eye=new Location(null,30,70,-12,yaw,pitch);
            for(int n=1;n<=5;n++){
                var points=new HashSet<Location>();
                for(int i=0;i<n;i++){
                    var at=Reaper.hover(eye,i,n,23);
                    assertTrue(points.add(at));
                    var tip=at.toVector().add(at.getDirection().multiply(.36));
                    assertTrue(tip.subtract(eye.toVector()).dot(eye.getDirection())<-.35);
                }
            }
        }
    }
    @Test void hourglassPace(){
        for(int total:new int[]{20,40,48}){
            int ticks=0;
            for(int j=0;j<total;j++)if(Audio.tickIndex(j,total)>=0)assertEquals(ticks++,Audio.tickIndex(j,total));
            assertEquals(7,ticks);
            assertEquals(-1,Audio.tickIndex(total,total));
        }
    }
    @Test void heavyStages(){
        int tier=0;
        for(int d:new int[]{4,8,12,16}){
            assertEquals(tier,Audio.weight(d-.01));
            assertEquals(++tier,Audio.weight(d));
        }
    }
    @Test void independentVolleys(){
        var v=new Audio.Volley();
        assertTrue(v.allow("shatter"));
        for(int i=0;i<5;i++)assertFalse(v.allow("shatter"));
        assertTrue(v.allow("bounce1"));
        assertTrue(v.allow("bounce2"));
        assertTrue(new Audio.Volley().allow("shatter"));
    }
    @Test void configRefresh() throws Exception {
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var prior=b.treasure.percent(SONIC);
            b.getConfig().set("treasure.sonic.percent",87);
            assertEquals(prior,b.treasure.percent(SONIC));
            b.saveConfig();
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            p.setOp(true);
            assertTrue(p.performCommand("bowsmith reload"));
            assertEquals(87,b.treasure.percent(SONIC));
        } finally {MockBukkit.unmock();}
    }
    @Test void privateFeedback(){
        var server=MockBukkit.mock();
        try{
            var p=server.addPlayer();
            var other=server.addPlayer();
            Audio.bow(p,true);
            Audio.socket(p,true,true);
            Audio.socket(p,false,false);
            for(int i=2;i<=5;i++)Audio.level(p,i);
            var sounds=p.getHeardSounds();
            assertEquals(8,sounds.size());
            assertEquals(2,sounds.get(2).getPitch());
            assertEquals(1.4f,sounds.get(3).getPitch());
            assertTrue(sounds.get(7).getSound().endsWith("ui.toast.challenge_complete"));
            assertTrue(other.getHeardSounds().isEmpty());
        } finally {MockBukkit.unmock();}
    }
    @Test void quietAllowsPrivateReadyOnly(){
        var server=MockBukkit.mock();
        try{
            var p=server.addPlayer();
            var stats=new Stats(new Sockets("SILENCE,SONIC,,"));
            var arrow=p.getWorld().spawn(p.getLocation(),Arrow.class);
            var shot=new Shot(p,arrow,stats,0,true,false);
            assertFalse(Audio.allow(shot,"impact"));
            Audio.draw(p,stats,0,0,false,false);
            Audio.release(p,shot);
            assertTrue(p.getHeardSounds().isEmpty());
            Audio.draw(p,stats,60,0,false,true);
            assertEquals(1,p.getHeardSounds().size());
            assertEquals(2,p.getHeardSounds().getFirst().getPitch());
        } finally {MockBukkit.unmock();}
    }
    @Test void seekerOnlyOnCorrection(){
        var server=MockBukkit.mock();
        try{
            var p=server.addPlayer();
            var arrow=p.getWorld().spawn(p.getLocation(),Arrow.class);
            var shot=new Shot(p,arrow,new Stats(new Sockets("A,,,")),0,false,false);
            Audio.release(p,shot);
            assertTrue(p.getHeardSounds().isEmpty());
            Audio.seek(p,shot);
            Audio.seek(p,shot);
            assertTrue(p.getHeardSounds().getFirst().getSound().endsWith("ui.button.click"));
            assertEquals(1.8f,p.getHeardSounds().getFirst().getPitch());
            assertEquals(1,p.getHeardSounds().size());
        } finally {MockBukkit.unmock();}
    }
}
