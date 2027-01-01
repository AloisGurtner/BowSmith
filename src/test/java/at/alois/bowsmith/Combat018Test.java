package at.alois.bowsmith;

import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.*;
import org.bukkit.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.trim.*;
import org.bukkit.entity.*;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Template.*;

class Combat018Test {
    @Test void individualChargeTimes(){
        var s=new Sockets("SONIC,,,");
        assertTrue(s.place(1,"VOID",true));s.attach(1,0,0);
        s.attach(0,8000,0);
        var stats=new Stats(s);
        assertTrue(stats.justReady(SONIC,50,-1));
        assertFalse(stats.justReady(VOID,50,-1));
        assertTrue(stats.justReady(VOID,60,-1));
        assertFalse(stats.justReady(SONIC,50,7));
        assertTrue(stats.justReady(SONIC,57,0));
        for(int i=1;i<=5;i++){
            int time=new int[]{0,60,58,56,53,50}[i];
            assertEquals(time,Ballistics.charge(VOID,i));
            assertEquals(time,Ballistics.charge(SONIC,i));
            assertEquals(1.5+.5*i,100*Ballistics.trim(i,1),1e-8);
        }
        assertEquals(.225,Ballistics.heavy(5,8),1e-8);
        assertEquals(.45,Ballistics.heavy(5,16),1e-8);
    }
    ItemStack trimmed(Material mat,TrimMaterial trim){
        var it=new ItemStack(mat);
        it.editMeta(ArmorMeta.class,m->m.setTrim(new ArmorTrim(trim,TrimPattern.COAST)));
        return it;
    }
    @Test void fourTrimsAndNoDoubleDip(){
        MockBukkit.mock();
        try{
            var gear=new ItemStack[]{trimmed(Material.NETHERITE_HELMET,TrimMaterial.GOLD),
                trimmed(Material.NETHERITE_CHESTPLATE,TrimMaterial.GOLD),trimmed(Material.NETHERITE_LEGGINGS,TrimMaterial.GOLD),
                trimmed(Material.NETHERITE_BOOTS,TrimMaterial.GOLD)};
            assertEquals(.16,Gilded.worn(gear).bonus(5),1e-8);
            gear[0]=trimmed(Material.GOLDEN_HELMET,TrimMaterial.GOLD);
            assertEquals(.22,Gilded.worn(gear).bonus(5),1e-8);
            gear[1]=trimmed(Material.NETHERITE_CHESTPLATE,TrimMaterial.IRON);
            assertEquals(new Gilded(1,2),Gilded.worn(gear));
        }finally{MockBukkit.unmock();}
    }
    @Test void wornAtRelease(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            var slots=new Sockets("GOLD,,,");slots.attach(0,8000,0);
            var bow=new ItemStack(Material.BOW);b.write(bow,slots);
            p.getInventory().setHelmet(trimmed(Material.NETHERITE_HELMET,TrimMaterial.GOLD));
            p.getInventory().setBoots(trimmed(Material.GOLDEN_BOOTS,TrimMaterial.GOLD));
            var a=p.getWorld().spawn(p.getLocation(),Arrow.class);
            a.setVelocity(new org.bukkit.util.Vector(0,0,3));
            b.combat.shoot(new org.bukkit.event.entity.EntityShootBowEvent(p,bow,
                new ItemStack(Material.ARROW),a,EquipmentSlot.HAND,1f,true));
            p.getInventory().setHelmet(null);p.getInventory().setBoots(null);
            var shot=b.combat.flight.get(a);
            assertEquals(.14,shot.bonus,1e-8);
            assertEquals(2,shot.gold);
        }finally{MockBukkit.unmock();}
    }
    @Test void frostAndFlame(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            var z=new org.mockbukkit.mockbukkit.entity.ZombieMock(server,java.util.UUID.randomUUID()){
                double total;
                @Override public void damage(double amount,org.bukkit.damage.DamageSource src){
                    assertEquals(org.bukkit.damage.DamageType.FREEZE,src.getDamageType());
                    assertEquals(p,src.getDirectEntity());assertEquals(p,src.getCausingEntity());total+=amount;
                }
            };
            z.setLocation(p.getLocation());server.registerEntity(z);
            var slots=new Sockets("B,,,");slots.attach(0,8000,0);
            var a=p.getWorld().spawn(p.getLocation(),Arrow.class);
            var shot=new Shot(p,a,new Stats(slots),0,false,false);
            z.setFireTicks(200);
            var effects=b.combat.effects;
            effects.apply(shot,z,false);
            assertEquals(20,z.getPotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS).getDuration());
            effects.apply(shot,z,false);
            server.getScheduler().performTicks(61);
            assertEquals(3,z.total);
        }finally{MockBukkit.unmock();}
    }
}
