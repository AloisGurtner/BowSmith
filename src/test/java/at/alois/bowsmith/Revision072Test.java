package at.alois.bowsmith;

import java.nio.file.*;
import java.util.*;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;

class Revision072Test {
    @Test void progress(){
        var s=new Sockets("HOUR,REAPER,,");
        s.attach(0,499.9,0);
        s.attach(1,8000,2500);
        var plain=PlainTextComponentSerializer.plainText();
        assertEquals("✦ Hourglass I  ·  499/500 XP",plain.serialize(Details.lines(s).get(0)));
        assertEquals("✦ Soul Reaper V  ·  MAX",plain.serialize(Details.lines(s).get(1)));
        s.xp[0]=500;
        s.clear(1);
        assertEquals("✦ Hourglass II  ·  500/2000 XP",plain.serialize(Details.lines(s).getFirst()));
        assertFalse(plain.serialize(Details.lines(new Sockets(",,JADE:0,")).getFirst()).contains("XP"));
    }
    @Test void spawnRadius(){
        var eye=new org.bukkit.Location(null,0,66,0,47,-68);
        for(int i=0;i<5;i++){
            var point=Reaper.point(i,5);
            assertEquals(point.x()==0 && point.y()==0?0:.215,Reaper.launchOffset(eye,i,5).length(),1e-6);
        }
    }
    @Test void wrongToolBreaksWithoutDrops(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            p.setGameMode(org.bukkit.GameMode.SURVIVAL);
            var block=p.getWorld().getBlockAt(4,48,8);
            block.setType(Material.PLAYER_HEAD);
            var skull=(org.bukkit.block.Skull)block.getState();
            skull.getPersistentDataContainer().set(Crystals.MARKER,org.bukkit.persistence.PersistentDataType.STRING,"WHITE");
            skull.update(true,false);
            var tag=new org.bukkit.NamespacedKey(b,"node_4_48_8");
            block.getChunk().getPersistentDataContainer().set(tag,org.bukkit.persistence.PersistentDataType.STRING,"WHITE");
            var tool=new org.bukkit.inventory.ItemStack(Material.STONE_PICKAXE);
            p.getInventory().setItemInMainHand(tool);
            var hit=new org.bukkit.event.block.BlockDamageEvent(p,block,BlockFace.NORTH,tool,false);
            b.mining.start(hit);
            assertFalse(hit.isCancelled());
            assertEquals("WHITE",b.geodes.node(block));
            var event=new org.bukkit.event.block.BlockBreakEvent(block,p);
            server.getPluginManager().callEvent(event);
            assertFalse(event.isCancelled());
            assertFalse(event.isDropItems());
            block.setType(Material.AIR);
            server.getScheduler().performOneTick();
            assertFalse(block.getChunk().getPersistentDataContainer().has(tag));
            block.setType(Material.MUSHROOM_STEM);
            var ordinary=new org.bukkit.event.block.BlockDamageEvent(p,block,BlockFace.NORTH,tool,false);
            b.mining.start(ordinary);
            assertFalse(ordinary.isCancelled());
        } finally {MockBukkit.unmock();}
    }
    @Test void bareHandAndProtectedNodes(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            p.setGameMode(org.bukkit.GameMode.SURVIVAL);
            var block=p.getWorld().getBlockAt(4,48,8);
            block.setType(Material.PLAYER_WALL_HEAD);
            var skull=(org.bukkit.block.Skull)block.getState();
            skull.getPersistentDataContainer().set(Crystals.MARKER,org.bukkit.persistence.PersistentDataType.STRING,"RUBY:0");
            skull.update(true,false);
            var tag=new org.bukkit.NamespacedKey(b,"node_4_48_8");
            var data=block.getChunk().getPersistentDataContainer();
            data.set(tag,org.bukkit.persistence.PersistentDataType.STRING,"RUBY:0");
            var hit=new org.bukkit.event.block.BlockDamageEvent(p,block,BlockFace.NORTH,p.getInventory().getItemInMainHand(),false);
            b.mining.start(hit);
            assertFalse(hit.isCancelled());
            for(boolean protect:new boolean[]{true,false}){
                var event=new org.bukkit.event.block.BlockBreakEvent(block,p);
                server.getPluginManager().callEvent(event);
                assertFalse(event.isCancelled());
                assertFalse(event.isDropItems());
                if(protect)event.setCancelled(true);
                else block.setType(Material.AIR);
                server.getScheduler().performOneTick();
                assertEquals(protect,data.has(tag));
                assertTrue(p.getWorld().getEntitiesByClass(org.bukkit.entity.Item.class).isEmpty());
            }
            assertEquals(Material.AIR,block.getType());
        } finally {MockBukkit.unmock();}
    }
    @Test void spreadKeepsSpeedAndMainAim(){
        var rng=new Random(4711);
        for(var velocity:List.of(new Vector(0,0,3),new Vector(0,3,0),new Vector(.1,-2,.1),new Vector(3,0,0))){
            var initial=velocity.clone();
            for(int n=1;n<=5;n++)for(int i=0;i<n;i++)for(int j=0;j<20;j++){
                var q=Reaper.point(i,n);
                var path=Reaper.spread(velocity,q,0,rng.nextDouble(),rng.nextDouble());
                double a=Math.toDegrees(velocity.angle(path));
                assertEquals(initial,velocity);
                assertEquals(initial.length(),path.length(),1e-8);
                if(q.x()==0 && q.y()==0)assertTrue(a>=.324 && a<.576);
                else assertTrue(a>=1.049 && a<1.601);
            }
        }
    }
    @Test void uniqueSkins(){
        assertEquals(9,new HashSet<>(Crystals.SKINS.values()).size());
        assertFalse(Crystals.valid(null));
        assertFalse(Crystals.valid("RUBY:1"));
    }
    @Test void crystalPack() throws Exception {
        assertFalse(Files.exists(Path.of("pack/assets/minecraft/blockstates/mushroom_stem.json")));
        var names=List.of("blood","storm","pulse","zephyr","feather","fracture","wind","echo","prism");
        for(int i=0;i<names.size();i++){
            String name=Crystals.SKINS.get(i==8?"WHITE":Gem.values()[i].id(0));
            assertEquals(names.get(i),name);
            assertEquals(-1L,Files.mismatch(Path.of("art/heads/"+name+".png"),
                Path.of("pack/assets/bowsmith/textures/crystal/"+name+".png")));
        }
    }
    @Test void requiresBothMarkers(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var w=server.addSimpleWorld("cores");
            var block=w.getBlockAt(4,48,8);
            var tag=new org.bukkit.NamespacedKey(b,"node_4_48_8");
            var data=block.getChunk().getPersistentDataContainer();
            var string=org.bukkit.persistence.PersistentDataType.STRING;
            for(var mat:List.of(Material.PLAYER_HEAD,Material.PLAYER_WALL_HEAD)){
                block.setType(mat);
                data.set(tag,string,"WHITE");
                assertNull(b.geodes.node(block));
                var skull=(org.bukkit.block.Skull)block.getState();
                skull.getPersistentDataContainer().set(Crystals.MARKER,string,"WHITE");
                skull.update(true,false);
                assertEquals("WHITE",b.geodes.node(block));
                data.set(tag,string,"RUBY:0");
                assertNull(b.geodes.node(block));
                data.remove(tag);
                assertNull(b.geodes.node(block));
                block.setType(Material.AIR);
            }
        }finally{MockBukkit.unmock();}
    }
    @Test void oldMarkedGlassAndAmethyst(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var w=server.addSimpleWorld("crystals");
            var block=w.getBlockAt(4,48,8);
            block.setType(Material.WHITE_STAINED_GLASS);
            assertNull(b.geodes.node(block));
            var tag=new org.bukkit.NamespacedKey(b,"node_4_48_8");
            block.getChunk().getPersistentDataContainer().set(tag,org.bukkit.persistence.PersistentDataType.STRING,"WHITE");
            assertEquals("WHITE",b.geodes.node(block));
            block.setType(Material.RED_STAINED_GLASS);
            assertNull(b.geodes.node(block));
            block.setType(Material.AMETHYST_BLOCK);
            assertEquals("WHITE",b.geodes.node(block));
            block.setType(Material.MUSHROOM_STEM);
            assertEquals("WHITE",b.geodes.node(block));
            block.getChunk().getPersistentDataContainer().remove(tag);
            assertNull(b.geodes.node(block));
        } finally {MockBukkit.unmock();}
    }
    @Test void gain(){
        assertEquals(.9f,Audio.gain(.6),1e-5);
        assertEquals(5.25f,Audio.gain(3.5),1e-5);
    }
}
