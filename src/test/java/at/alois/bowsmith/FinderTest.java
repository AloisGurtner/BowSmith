package at.alois.bowsmith;

import org.bukkit.*;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;

class FinderTest {
    @Test void bearings(){
        var p=new Location(null,0,64,0);
        assertEquals("↑  Same level  •  ~30 blocks",Finder.signal(p,p.clone().add(0,0,31)));
        assertTrue(Finder.signal(p,p.clone().add(-32,0,0)).startsWith("→"));
        assertTrue(Finder.signal(p,p.clone().add(32,0,0)).startsWith("←"));
        p.setYaw(-90);
        assertTrue(Finder.signal(p,p.clone().add(32,0,0)).startsWith("↑"));
        assertTrue(Finder.signal(p,p.clone().add(0,-30,0)).startsWith("Below"));
        assertTrue(Finder.signal(p,p.clone().add(0,30,0)).startsWith("Above"));
        assertEquals("Crystal nearby",Finder.signal(p,p.clone().add(0,0,4)));
    }
    @Test void scan(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var w=server.addSimpleWorld("find");
            var p=new Location(w,0.5,50.5,0.5);
            var block=w.getBlockAt(8,50,5);
            var c=block.getChunk();
            w.loadChunk(0,0);
            block.setType(Material.PLAYER_HEAD);
            var skull=(org.bukkit.block.Skull)block.getState();
            skull.getPersistentDataContainer().set(Crystals.MARKER,PersistentDataType.STRING,"RUBY:0");
            skull.update(true,false);
            var tags=c.getPersistentDataContainer();
            tags.set(new NamespacedKey(b,"node_8_50_5"),PersistentDataType.STRING,"RUBY:0");
            int loaded=w.getLoadedChunks().length;
            assertEquals(block,b.geodes.nearest(p,128,false));
            assertNull(b.geodes.nearest(p,8,false));
            assertNull(b.geodes.nearestWhite(p));
            block.setType(Material.AIR);
            assertNull(b.geodes.nearest(p,128,false));
            assertEquals(loaded,w.getLoadedChunks().length);
        }finally{MockBukkit.unmock();}
    }
    @Test void offer(){
        var server=MockBukkit.mock();
        try{
            var finder=MockBukkit.load(BowSmith.class).finder;
            var recipe=finder.trade();
            assertTrue(finder.isFinder(recipe.getResult()));
            assertFalse(finder.isFinder(new ItemStack(Material.RECOVERY_COMPASS)));
            assertEquals(16,recipe.getIngredients().get(0).getAmount());
            assertEquals(Material.COMPASS,recipe.getIngredients().get(1).getType());
            assertEquals(3,recipe.getMaxUses());
        }finally{MockBukkit.unmock();}
    }
    @Test void existingFletcher(){
        var server=MockBukkit.mock();
        try{
            var finder=MockBukkit.load(BowSmith.class).finder;
            var player=server.addPlayer();
            player.openInventory(server.createInventory(null,9));
            var v=player.getWorld().spawn(player.getLocation(),Villager.class);
            v.setProfession(Villager.Profession.FLETCHER);
            v.setVillagerLevel(2);
            var click=new PlayerInteractEntityEvent(player,v,EquipmentSlot.HAND);
            int before=v.getRecipes().size();
            finder.interact(click);
            assertEquals(before,v.getRecipes().size());
            v.setVillagerLevel(3);
            finder.interact(click);
            finder.interact(click);
            assertEquals(before+1,v.getRecipes().size());
            assertTrue(finder.isFinder(v.getRecipes().getLast().getResult()));
        }finally{MockBukkit.unmock();}
    }
    @Test void mainHandCooldown(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var player=server.addPlayer();
            player.openInventory(server.createInventory(null,9));
            player.setGameMode(GameMode.SURVIVAL);
            var item=b.finder.item();
            var meta=(org.bukkit.inventory.meta.Damageable)item.getItemMeta();
            assertEquals(128,meta.getMaxDamage());
            assertEquals(1,meta.getMaxStackSize());
            assertEquals("bowsmith:geode_finder",meta.getUseCooldown().getCooldownGroup().toString());
            player.getInventory().setItemInMainHand(item);
            var hit=new org.bukkit.event.player.PlayerInteractEvent(player,
                org.bukkit.event.block.Action.RIGHT_CLICK_AIR,item,null,org.bukkit.block.BlockFace.SELF,EquipmentSlot.HAND);
            b.finder.use(hit);
            assertTrue(b.finder.cooling(player.getUniqueId()));
            assertEquals(60,player.getCooldown(item));
            server.getScheduler().performTicks(59);
            b.finder.use(hit);
            assertTrue(b.finder.cooling(player.getUniqueId()));
            assertEquals(127,b.finder.scans((org.bukkit.inventory.meta.Damageable)player.getInventory().getItemInMainHand().getItemMeta()));
            server.getScheduler().performOneTick();
            assertFalse(b.finder.cooling(player.getUniqueId()));
            b.finder.charges(meta,1);
            assertEquals(127,meta.getDamage());
            item.setItemMeta(meta);
            player.getInventory().setItemInMainHand(item);
            b.finder.use(hit);
            assertTrue(player.getInventory().getItemInMainHand().getType().isAir());
        }finally{MockBukkit.unmock();}
    }
    @Test void tradeBatchAddsFinderWithoutAnotherClick(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var w=server.addSimpleWorld("trade");
            var v=w.spawn(new Location(w,0,65,0),Villager.class);
            v.setProfession(Villager.Profession.FLETCHER);
            v.setVillagerLevel(2);
            var event=new org.bukkit.event.entity.VillagerAcquireTradeEvent(v,new MerchantRecipe(new ItemStack(Material.ARROW),5));
            server.getPluginManager().callEvent(event);
            v.setVillagerLevel(3);
            server.getPluginManager().callEvent(event);
            server.getScheduler().performOneTick();
            assertEquals(1,v.getRecipes().stream().filter(r->b.finder.isFinder(r.getResult())).count());
        }finally{MockBukkit.unmock();}
    }
}
