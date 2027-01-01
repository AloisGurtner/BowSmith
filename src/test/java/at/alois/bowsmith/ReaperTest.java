package at.alois.bowsmith;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;

class ReaperTest {
    @Test void spiritPowerAndSoulBonus(){
        double[] expected={0,.20,.21,.22,.23,.25};
        for(int i=1;i<=5;i++){
            assertEquals(expected[i],Reaper.damage(i,2500),1e-8);
            assertEquals(expected[i]+.02,Reaper.damage(i,10000),1e-8);
        }
        assertEquals(2,Reaper.arrowBase(2,0));
        assertEquals(3,Reaper.arrowBase(2,1));
        assertEquals(4.5,Reaper.arrowBase(2,4));
        assertEquals(4.5,Math.ceil(2.85*Reaper.arrowBase(2,5))*1.2*Reaper.damage(5,2500),1e-8);
    }
    @Test void series(){
        long[] times=new long[5];
        for(int i=0;i<6;i++)assertEquals(5-i,Reaper.fire(times,5,5,i*1000));
        assertEquals(0,Reaper.ready(times,5,7999));
        assertEquals(1,Reaper.ready(times,5,8000));
        assertEquals(3,Reaper.ready(times,5,10000));
        assertEquals(5,Reaper.ready(times,5,12000));
        assertEquals(1,Reaper.fire(new long[5],1,1,1));
    }
    @Test void collection(){
        for(int i=0;i<5;i++){
            int n=Reaper.GATES[i];
            assertEquals(i+1,Reaper.capacity(n));
            if(n>0)assertEquals(i,Reaper.capacity(n-1));
        }
        var s=new Sockets("REAPER,B,,");
        s.attach(0,8000,80000);
        assertEquals(80000,new Sockets(s.encode()).souls);
        assertEquals(.25,Reaper.damage(1,80000),1e-8);
        assertEquals(.20,Reaper.damage(1,0),1e-8);
    }
    @Test void budget(){
        double[] state=new double[4];
        for(int i=0;i<30;i++)assertEquals(1,Budget.debit(state,Budget.SOUL,1,1000));
        assertEquals(0,Budget.debit(state,Budget.SOUL,1,10999));
        assertEquals(1,Budget.debit(state,Budget.SOUL,1,11000));
        assertEquals(390,Budget.debit(state,Budget.XP,8000,1000));
        assertEquals(130,Budget.debit(state,Budget.XP,8000,61000),1e-8);
    }
    @Test void farm(){
        for(int hp:new int[]{20,1})for(int rpm:new int[]{5,10,20,30,60,120})for(double source:new double[]{1,.25}){
            double[] state=new double[4];
            double xp=0;
            int souls=0,xptime=0,soultime=0;
            for(int i=0;i<100000 && (souls<2500 || xptime==0);i++){
                long ms=1000L+i*60000L/rpm;
                double weight=Math.min(source,Progress.penalty(Math.min(i,5*rpm-1)));
                xp+=Budget.debit(state,Budget.XP,(3+.5*hp)*weight,ms);
                if(xptime==0 && xp>=8000)xptime=(int)((ms-1000)/1000);
                if(souls<2500)souls+=Budget.debit(state,Budget.SOUL,1,ms);
                if(souls==2500 && soultime==0)soultime=(int)((ms-1000)/1000);
                if(souls==2500 && xptime!=0){
                    System.out.println("Farm "+hp+" "+rpm+" "+source+" level="+xptime+" souls="+soultime);
                    break;
                }
            }
            assertTrue(xptime>0 && souls>=2500);
            assertTrue(soultime>=24700 && soultime<30000);
            if(rpm==10 && hp==20 && source==1)assertEquals(615*6,xptime);
            if(rpm>=20 && hp==20 && source==1)assertTrue(xptime>=3500 && xptime<3700);
            if(rpm==10 && hp==20 && source==.25)assertEquals(2461*6,xptime);
        }
    }
    @Test void vortexLeavesOtherArrowsAlone(){
        var server=MockBukkit.mock();
        try {
            var plugin=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            var world=p.getWorld();
            var at=p.getEyeLocation();
            world.getChunkAt(at).load();
            var trigger=world.spawn(at,Arrow.class);
            var passing=world.spawn(at,Arrow.class);
            var stats=new Stats(new Sockets("VOID,,,"));
            var shot=new Shot(p,trigger,stats,0,false,true);
            var flight=plugin.combat.flight;
            flight.register(trigger,shot);
            var event=new org.bukkit.event.entity.ProjectileHitEvent(trigger,at.getBlock());
            flight.collision(event);
            assertTrue(shot.finished);
            assertFalse(trigger.isValid());
            assertTrue(passing.isValid());
            var hit=new org.bukkit.event.entity.ProjectileHitEvent(passing,at.getBlock());
            flight.collision(hit);
            assertFalse(hit.isCancelled());
            plugin.combat.effects.tick();
            assertTrue(passing.isValid());
        } finally { MockBukkit.unmock(); }
    }
    @Test void volley(){
        var server=MockBukkit.mock();
        try {
            var plugin=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            p.setSneaking(false);
            var sockets=new Sockets("REAPER,RICO,,");
            sockets.attach(0,8000,2500);
            var arrow=p.getWorld().spawn(p.getEyeLocation(),Arrow.class);
            arrow.setVelocity(new Vector(0,0,3));
            var parent=new Shot(p,arrow,new Stats(sockets),0,false,false);
            parent.force=.95;
            plugin.combat.reaper.launch(p,arrow,parent,(player,i,n)->player.getEyeLocation());
            assertTrue(plugin.combat.flight.shots.isEmpty());
            parent.force=1;
            arrow.setDamage(2);
            plugin.combat.reaper.launch(p,arrow,parent,5,(player,i,n)->player.getEyeLocation().add(i*.1,0,0));
            assertEquals(5,plugin.combat.flight.shots.size());
            for(var spirit:plugin.combat.flight.shots.values()){
                assertEquals(15,spirit.base,1e-6);assertTrue(spirit.spirit);assertEquals(1,spirit.lv(Template.RICO));
                assertEquals(.25,spirit.multiplier(spirit.peakY),1e-8);
            }
            plugin.combat.reaper.launch(p,arrow,parent,(player,i,n)->player.getEyeLocation().add(i*.1,0,0));
            assertEquals(9,plugin.combat.flight.shots.size());
            assertEquals(2500,sockets.souls);
        }finally{MockBukkit.unmock();}
    }
}
