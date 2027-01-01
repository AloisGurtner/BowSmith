package at.alois.bowsmith;

import java.util.*;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Template.*;

class ExpansionTest {
    @Test void lootTables(){
        for(String key:List.of("chests/abandoned_camp_common_chest","chests/abandoned_camp_secret_chest","barrels/abandoned_camp_barrel"))
            assertEquals(List.of(SIGNAL),Treasure.tables(key,false));
        for(String key:List.of("village_fletcher","village_plains_house","village_weaponsmith"))
            assertEquals(List.of(IRON),Treasure.tables("chests/village/"+key,false));
        assertTrue(Treasure.tables("gameplay/fishing/treasure",false).isEmpty());
        assertEquals(.5,HOOK.chance());
    }
    @Test void zonesShareDamageWindow(){
        var e=new Extras(null);
        UUID id=UUID.randomUUID();
        assertTrue(e.burnReady(id,1));
        assertFalse(e.burnReady(id,1));
        assertFalse(e.burnReady(id,20));
        assertTrue(e.burnReady(id,21));
        assertEquals(30,Extras.AFTERGLOW);
        for(int lv=1;lv<=5;lv++){
            assertEquals(lv*10+10,Extras.duration(lv));
            assertEquals(1+.5*lv,Extras.radius(lv));
        }
    }
    @Test void hookScalesWithForce(){
        for(int lv=1;lv<=5;lv++){
            assertEquals(0,Extras.pull(lv,0));
            assertEquals(.05*(lv+1),Extras.pull(lv,.5),1e-8);
            assertEquals(.1*(lv+1),Extras.pull(lv,1),1e-8);
        }
    }
    @Test void ironCharge(){
        var bow=new Sockets("IRON,,,");
        for(int lv=1;lv<=5;lv++){
            bow.attach(0,Template.threshold(lv),0);
            var s=new Stats(bow);
            assertEquals(0,Extras.guard(s,0,true));
            assertEquals(new double[]{0,.5,.7,.85,.95,1}[lv],Extras.guard(s,90,true),1e-8);
            assertEquals(new double[]{0,.08,.11,.13,.15,.16}[lv]*30/(20.+s.chargeTicks(IRON)),Extras.guard(s,30,false),1e-8);
            int n=new int[]{0,40,36,32,28,25}[lv];assertFalse(s.ready(IRON,n-1));assertTrue(s.ready(IRON,n));
        }
        var fast=new Stats(new Sockets("IRON,,JADE:3,"));
        assertTrue(fast.ready(IRON,30));assertEquals(.5,Extras.guard(fast,50,true));
    }
    @Test void releaseEndsDefense(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var bow=new ItemStack(Material.BOW);
            b.write(bow,new Sockets("IRON,,,"));
            var p=new PlayerMock(server,"Guard"){
                boolean using=true;
                @Override public boolean hasActiveItem(){return using;}
                @Override public ItemStack getActiveItem(){return bow;}
                @Override public int getActiveItemUsedTime(){return 60;}
            };
            assertEquals(.08,b.combat.extras.guard(p,false),1e-8);
            assertEquals(.5,b.combat.extras.guard(p,true));
            p.using=false;
            assertEquals(0,b.combat.extras.guard(p,false));
            assertEquals(0,b.combat.extras.guard(p,true));
        }finally{MockBukkit.unmock();}
    }

    @Test void fishingAddsOneTemplateAndKeepsBook(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            b.getConfig().set("treasure.hook.percent",100);
            b.treasure.refresh();
            var book=p.getWorld().dropItem(p.getLocation(),new ItemStack(Material.ENCHANTED_BOOK));
            var event=new org.bukkit.event.player.PlayerFishEvent(p,book,null,org.bukkit.inventory.EquipmentSlot.HAND,
                org.bukkit.event.player.PlayerFishEvent.State.CAUGHT_FISH);
            server.getPluginManager().callEvent(event);
            assertEquals(Material.ENCHANTED_BOOK,book.getItemStack().getType());
            assertEquals(1,p.getWorld().getEntitiesByClass(org.bukkit.entity.Item.class).stream()
                .filter(i->HOOK.id().equals(b.tag(i.getItemStack()))).count());
            b.admin.enabled.remove(Admin.Switch.FISHING);
            server.getPluginManager().callEvent(event);
            assertEquals(1,p.getWorld().getEntitiesByClass(org.bukkit.entity.Item.class).stream()
                .filter(i->HOOK.id().equals(b.tag(i.getItemStack()))).count());
        }finally{MockBukkit.unmock();}
    }
    @Test void ironDrawAndHourglass(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            var slots=new Sockets("IRON,HOUR,,");
            slots.attach(0,8000,0);slots.attach(1,8000,0);
            var stats=new Stats(slots);
            var bow=new ItemStack(Material.BOW);
            b.write(bow,slots);
            for(int used:new int[]{5,20,30,60,90}){
                var arrow=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Arrow.class);
                arrow.setVelocity(new org.bukkit.util.Vector(0,0,2));
                var event=new org.bukkit.event.entity.EntityShootBowEvent(p,bow,new ItemStack(Material.ARROW),
                    arrow,org.bukkit.inventory.EquipmentSlot.HAND,used<20?.2f:1f,true);
                var draw=Combat.Draw.reuse(null,slots.encode());
                draw.used=used;
                b.combat.drawing.put(p.getUniqueId(),draw);
                b.combat.shoot(event);
                var shot=b.combat.flight.get(arrow);
                double bonus=.16*Math.min(1,used/45.);
                assertEquals(bonus,Extras.guard(stats,used,false),1e-8);
                assertEquals(bonus+.40*Math.clamp((used-20)/25.,0,1),shot.bonus,1e-8);
                var mob=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Zombie.class);
                b.combat.extras.impact(shot,mob);
                arrow.remove(); // The simulated direct hit consumes the arrow before the next flight tick.
                assertTrue(b.combat.extras.lifting(shot,mob));
                server.getScheduler().performOneTick();
                assertEquals(.74,mob.getVelocity().getY(),1e-6);
            }
        }finally{MockBukkit.unmock();}
    }
    @Test void ironLaunchAfterKnockback(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            var arrow=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Arrow.class);
            for(int lv=1;lv<=5;lv++){
                var mob=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Zombie.class);
                var slots=new Sockets("IRON,,,");
                slots.attach(0,new int[]{0,0,500,2000,4500,8000}[lv],0);
                var stats=new Stats(slots,b.admin.tuning);
                var shot=new Shot(p,arrow,stats,0,false,false);
                b.combat.extras.impact(shot,mob);
                arrow.remove(); // The simulated direct hit consumes the arrow before the next flight tick.
                mob.setVelocity(new org.bukkit.util.Vector(.3,.4,0));
                server.getScheduler().performOneTick();
                assertEquals(.3,mob.getVelocity().getX(),1e-6);
                double speed=mob.getVelocity().getY();
                assertEquals(new double[]{0,.52,.59,.65,.70,.74}[lv],speed,1e-6);
                double height=0;
                for(double v=speed;v>0;v=(v-.08)*.98)height+=v;
                assertEquals(new double[]{0,1.84,2.30,2.74,3.12,3.46}[lv],height,.02);
            }
        }finally{MockBukkit.unmock();}
    }
    @Test void ironAndGustShareLaunch(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            var t=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Zombie.class);
            var arrow=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Arrow.class);
            var stats=new Stats(new Sockets("IRON,GUST,,"));
            var first=new Shot(p,arrow,stats,0,false,false);
            var second=new Shot(p,arrow,stats,0,false,false);
            var e=b.combat.extras;
            e.impact(first,t);
            assertTrue(e.lifting(first,t));
            e.impact(second,t);
            assertFalse(e.lifting(second,t));
        }finally{MockBukkit.unmock();}
    }
}
