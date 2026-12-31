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
            assertEquals(1.25+.25*lv,Extras.radius(lv));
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
            assertEquals(new double[]{0,.08,.11,.13,.15,.16}[lv]/2,Extras.guard(s,30,false),1e-8);
            assertFalse(s.ready(IRON,39));assertTrue(s.ready(IRON,40));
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
            first.iron=second.iron=true;
            var e=b.combat.extras;
            e.impact(first,t);
            assertTrue(e.lifting(first,t));
            e.impact(second,t);
            assertFalse(e.lifting(second,t));
        }finally{MockBukkit.unmock();}
    }
}
