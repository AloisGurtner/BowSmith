package at.alois.bowsmith;

import org.bukkit.*;
import org.bukkit.damage.*;
import org.bukkit.entity.*;
import org.bukkit.event.entity.*;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;

class SonicWaveTest {
    @Test void visualWidthIsIndependentOfAim(){
        for(var direction:new Vector[]{new Vector(0,1,0),new Vector(3,1,-1),new Vector(0,0,-1)})
            for(int i=0;i<4;i++){
                var offset=SonicWave.offset(direction,i);
                assertEquals(0,offset.dot(direction),1e-8);
                assertEquals(3.75,3+2*offset.length(),1e-8);
            }
    }
    @Test void narrowMarginAcrossEntireBody(){
        var box=new BoundingBox(1.2,0,-.3,1.8,1.8,.3);
        for(double y:new double[]{.05,.9,1.78}){
            assertNotNull(SonicWave.contact(new Vector(0,y,.924),new Vector(3,y,.924),box));
            assertNull(SonicWave.contact(new Vector(0,y,.926),new Vector(3,y,.926),box));
        }
        assertNull(SonicWave.contact(new Vector(0,2.3,.8),new Vector(3,2.3,.8),box));
        assertNull(SonicWave.contact(new Vector(0,1,0),new Vector(1,1,0),box));
        assertNull(SonicWave.contact(new Vector(),new Vector(),box));
        assertNull(SonicWave.contact(new Vector(),new Vector(25,1,0),box));
    }
    @Test void directAndGrazeShareDamageAndHitLedger(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.setGameMode(GameMode.CREATIVE);
            var world=p.getWorld();
            for(int level=1;level<=5;level++)for(boolean graze:new boolean[]{false,true}){
                var sockets=new Sockets("SONIC,,,");
                sockets.attach(0,Template.threshold(level),0);
                var arrow=world.spawn(p.getLocation(),Arrow.class);
                arrow.setVelocity(new Vector(3,0,0));
                var target=world.spawn(p.getLocation(),Zombie.class);
                var s=new Shot(p,arrow,new Stats(sockets),0,true,false);
                b.combat.flight.register(arrow,s);
                var source=DamageSource.builder(DamageType.ARROW).withDirectEntity(arrow).withCausingEntity(p).build();
                var event=new EntityDamageByEntityEvent(arrow,target,EntityDamageEvent.DamageCause.PROJECTILE,source,
                    graze?SonicWave.base(2,3):6);
                b.combat.damage(event);
                assertEquals((graze?4.8:6)*Ballistics.sonic(level),event.getDamage(),1e-8);
                b.combat.hit(event);
                var repeat=new EntityDamageByEntityEvent(arrow,target,EntityDamageEvent.DamageCause.PROJECTILE,source,6);
                b.combat.damage(repeat);
                assertTrue(repeat.isCancelled());
                assertEquals(1,s.hits.size());
                var behind=world.spawn(p.getLocation(),Zombie.class);
                assertTrue(s.blocked(behind));
            }
        }finally{MockBukkit.unmock();}
    }
    @Test void piercingKeepsItsOwnLimitAcrossRedirects(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            var slots=new Sockets("SONIC,D,,");
            var a=p.getWorld().spawn(p.getLocation(),Arrow.class);
            var s=new Shot(p,a,new Stats(slots),0,true,false);
            var target=p.getWorld().spawn(p.getLocation(),Zombie.class);
            s.hits.add(target.getUniqueId());
            b.combat.flight.register(a,s);
            assertTrue(s.blocked(target));
            assertFalse(s.spent());
            assertFalse(s.blocked(p));
            s.hits.add(p.getUniqueId());
            assertTrue(s.spent());
        }finally{MockBukkit.unmock();}
    }
    @Test void oldRemnantKeepsAllUpgrades(){
        MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var s=new Sockets("SONIC,HOUR,RUBY:3,JADE:1");s.identify();
            var old=b.remnant(s).withType(org.bukkit.Material.DISC_FRAGMENT_5);
            old.editMeta(m->m.setItemModel(NamespacedKey.minecraft("bow")));
            var migrated=b.translated(old);
            assertEquals(BowSmith.BASE,migrated.getType());
            assertEquals(s.encode(),b.stored(migrated).encode());
            assertEquals("bowsmith:broken_bow",migrated.getItemMeta().getCustomModelDataComponent().getStrings().getFirst());
            assertNull(b.translated(migrated));
            assertNull(b.translated(new org.bukkit.inventory.ItemStack(Material.STICK)));
        }finally{MockBukkit.unmock();}
    }
}
