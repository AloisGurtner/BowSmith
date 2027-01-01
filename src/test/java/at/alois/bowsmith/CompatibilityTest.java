package at.alois.bowsmith;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.*;
import static org.junit.jupiter.api.Assertions.*;

class CompatibilityTest {
    ServerMock server;
    BowSmith b;
    Player p;
    @BeforeEach void init(){
        server=MockBukkit.mock();
        b=MockBukkit.load(BowSmith.class);
        p=server.addPlayer();
        p.openInventory(server.createInventory(null,9));
    }
    @AfterEach void close(){MockBukkit.unmock();}

    @Test void sightsStayClear(){
        for(int yaw=-180;yaw<=180;yaw+=15)for(int pitch=-90;pitch<=90;pitch+=5){
            var eye=new Location(null,30,70,-12,yaw,pitch);
            var first=Combat.readyPoint(eye,-1).subtract(eye).toVector();
            var second=Combat.readyPoint(eye,1).subtract(eye).toVector();
            assertEquals(.6,first.distance(second),1e-8);
            for(var delta:new org.bukkit.util.Vector[]{first,second}){
                assertEquals(1.25,eye.getDirection().dot(delta),1e-8);
                assertTrue(delta.angle(eye.getDirection())>.24);
            }
        }
    }
    @Test void otherPluginDeniesFinder(){
        var item=b.finder.item();
        p.getInventory().setItemInMainHand(item.clone());
        var use=new PlayerInteractEvent(p,Action.RIGHT_CLICK_AIR,item,null,org.bukkit.block.BlockFace.SELF,EquipmentSlot.HAND);
        use.setUseItemInHand(Event.Result.DENY);
        b.finder.use(use);
        assertFalse(b.finder.cooling(p.getUniqueId()));
        assertEquals(item,p.getInventory().getItemInMainHand());
    }
    @Test void cancelledOrReplacedArrowsDoNotCommit(){
        var other=MockBukkit.createMockPlugin();
        var replacement=p.getWorld().spawn(p.getLocation(),Arrow.class);
        server.getPluginManager().registerEvents(new Listener(){
            @EventHandler(priority=EventPriority.HIGHEST)
            public void change(EntityShootBowEvent e){
                if(e.getForce()==1f)e.setCancelled(true);else e.setProjectile(replacement);
            }
        },other);
        var bow=new ItemStack(Material.BOW);
        var sockets=new Sockets("SONIC,SILENCE,,");
        b.write(bow,sockets);
        for(float force:new float[]{1f,.75f}){
            var arrow=p.getWorld().spawn(p.getLocation(),Arrow.class);
            arrow.setVelocity(new org.bukkit.util.Vector(0,0,3));
            var event=new EntityShootBowEvent(p,bow,new ItemStack(Material.ARROW),arrow,EquipmentSlot.HAND,force,true);
            var draw=Combat.Draw.reuse(null,b.bowData(bow));draw.used=100;
            b.combat.drawing.put(p.getUniqueId(),draw);
            server.getPluginManager().callEvent(event);
            if(force==1f)assertTrue(event.isCancelled());else assertSame(replacement,event.getProjectile());
            assertTrue(b.combat.flight.shots.isEmpty());
            assertTrue(b.combat.cooldown.isEmpty());
            assertTrue(b.combat.silentShot.isEmpty());
        }
    }
}
