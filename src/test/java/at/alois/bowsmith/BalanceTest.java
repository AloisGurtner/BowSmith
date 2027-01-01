package at.alois.bowsmith;

import java.util.ArrayList;
import org.bukkit.*;
import org.bukkit.damage.*;
import org.bukkit.entity.*;
import org.bukkit.event.entity.*;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Template.*;

class BalanceTest {
    @Test void chargeAndCaps(){
        assertEquals(1.54,Ballistics.sonic(5),1e-8);
        assertEquals(26,Ballistics.aim(5),1e-8);
        assertEquals(.36,Ballistics.gust(5,true)/Ballistics.gust(5,false),1e-8);
        assertEquals(70,Ballistics.frost(5));
        assertEquals(0,Charge.percent(-1,40));
        assertEquals(100,Charge.percent(60,40));
        var s=new Sockets("HOUR,VOID,,");
        s.attach(0,8000,0);
        var plain=PlainTextComponentSerializer.plainText();
        String bar=plain.serialize(Charge.display(new Stats(s),40,0));
        assertTrue(bar.contains("+40.0%") && bar.contains("66%"));
        assertTrue(plain.serialize(Charge.display(new Stats(s),60,0)).contains("Ready"));
        assertTrue(plain.serialize(Charge.display(new Stats(new Sockets("SONIC,,,")),60,120)).contains("6s"));
        assertTrue(plain.serialize(Charge.display(new Stats(new Sockets("REAPER,,,")),60,0)).contains("1 spirit arrow"));
        assertNull(Charge.display(new Stats(new Sockets("GUST,,,")),60,0));
    }
    @Test void frostSelfHit(){
        for(int lv=1;lv<=5;lv++){
            assertEquals((5+lv)/10.,Ballistics.frostPulse(lv));
            assertEquals(10+4*(lv-1),Ballistics.aim(lv),1e-8);
            assertEquals(Math.sqrt(.16*(.5+.5*lv)),Ballistics.gust(lv,false),1e-8);
            assertEquals(Ballistics.gust(lv,false)*.72/2,Ballistics.gust(lv,true),1e-8);
        }
        var server=MockBukkit.mock();
        try {
            var plugin=MockBukkit.load(BowSmith.class);
            var p=new org.mockbukkit.mockbukkit.entity.PlayerMock(server,"FrostArcher"){
                double received;
                @Override public void damage(double amount,DamageSource source){assertEquals(DamageType.FREEZE,source.getDamageType());received+=amount;}
            };
            server.addPlayer(p);
            p.openInventory(server.createInventory(null,9));
            p.setGameMode(GameMode.SURVIVAL);
            var arrow=p.getWorld().spawn(p.getLocation(),Arrow.class);
            var sockets=new Sockets("B,,,");
            sockets.attach(0,8000,0);
            var shot=new Shot(p,arrow,new Stats(sockets),0,false,false);
            var effects=plugin.combat.effects;
            assertFalse(effects.eligible(p,p));
            effects.frostDamage(shot,p,5);
            assertEquals(1.0,p.received);
            p.getInventory().setBoots(new ItemStack(Material.LEATHER_BOOTS));
            effects.frostDamage(shot,p,5);
            assertEquals(1.0,p.received);
            p.getInventory().setBoots(null);
            p.setGameMode(GameMode.CREATIVE);
            effects.frostDamage(shot,p,5);
            assertEquals(1.0,p.received);
        } finally {MockBukkit.unmock();}
    }
    @Test void zombieKill(){
        var server=MockBukkit.mock();
        try {
            var plugin=MockBukkit.load(BowSmith.class);
            // MockBukkit does not implement Paper heal. Record its requested amount.
            var p=new org.mockbukkit.mockbukkit.entity.PlayerMock(server,"Archer"){
                double healing;
                @Override public void heal(double amount,EntityRegainHealthEvent.RegainReason reason){healing+=amount;}
            };
            server.addPlayer(p);
            p.openInventory(server.createInventory(null,9));
            p.setGameMode(GameMode.CREATIVE);
            p.setHealth(10);
            var s=new Sockets("REAPER,HARVEST,,");
            s.identify();
            var bow=new ItemStack(Material.BOW);
            plugin.write(bow,s);
            p.getInventory().setItem(0,bow);
            var zombie=p.getWorld().spawn(p.getLocation(),Zombie.class);
            var arrow=p.getWorld().spawn(p.getLocation(),Arrow.class);
            var src=DamageSource.builder(DamageType.ARROW).withDirectEntity(arrow).withCausingEntity(p).build();
            var hit=new EntityDamageByEntityEvent(arrow,zombie,EntityDamageEvent.DamageCause.PROJECTILE,src,25);
            var xp=plugin.combat.xp;
            xp.hit(hit,p,zombie,s);
            xp.death(new EntityDeathEvent(zombie,src,new ArrayList<>()));
            var result=plugin.read(p.getInventory().getItem(0));
            assertEquals(1,result.souls);
            assertEquals(0,result.xp[0]);
            assertEquals(1,p.healing);
            xp.death(new EntityDeathEvent(zombie,src,new ArrayList<>()));
            assertEquals(1,plugin.read(p.getInventory().getItem(0)).souls);
            assertEquals(1,p.healing);
            var heavy=new Sockets("HEAVY,,,");
            heavy.attach(0,8000,0);
            arrow.setVelocity(new org.bukkit.util.Vector(0,1,0));
            var shot=new Shot(p,arrow,new Stats(heavy),0,false,false);
            shot.peakY=shot.start.getY()+15;
            assertEquals(1.421875,shot.multiplier(shot.start.getY()),1e-8);
            var legacy=new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE,2);
            legacy.editMeta(meta->{
                var data=meta.getPersistentDataContainer();
                data.set(plugin.template,org.bukkit.persistence.PersistentDataType.STRING,"REAPER");
                data.set(plugin.xpKey,org.bukkit.persistence.PersistentDataType.DOUBLE,2050.0);
                data.set(plugin.soulsKey,org.bukkit.persistence.PersistentDataType.INTEGER,3);
            });
            var migrated=plugin.translated(legacy);
            assertEquals(2,migrated.getAmount());
            assertEquals(2050,plugin.xp(migrated));
            assertEquals(3,plugin.souls(migrated));
            assertEquals(BowSmith.BASE,migrated.getType());
            assertEquals(NamespacedKey.minecraft("netherite_upgrade_smithing_template"),migrated.getItemMeta().getItemModel());
            assertNull(plugin.translated(migrated));
        } finally {MockBukkit.unmock();}
    }
}
