package at.alois.bowsmith;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FortuneTest {
    @Test void allDiamondOreRolls(){
        for(int level=1;level<=3;level++){
            int bound=level+2;
            int[] counts=new int[5];
            for(int i=0;i<bound;i++){
                int roll=i;
                var rng=new Random(){
                    @Override public int nextInt(int n){assertEquals(bound,n);return roll;}
                };
                counts[Rules.gemCount(level,false,rng)]++;
            }
            assertArrayEquals(new int[]{0,2,1,level>=2?1:0,level==3?1:0},counts);
        }
    }
    @Test void silkAndPlainTools(){
        assertEquals(1,Rules.gemCount(0,false,null));
        assertEquals(1,Rules.gemCount(0,true,null));
        assertEquals(1,Rules.gemCount(3,true,null));
    }
    @Test void markedCoresGiveGemsOnly(){
        var server=org.mockbukkit.mockbukkit.MockBukkit.mock();
        try {
            var plugin=org.mockbukkit.mockbukkit.MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.setGameMode(org.bukkit.GameMode.SURVIVAL);
            var type=org.bukkit.persistence.PersistentDataType.STRING;
            int x=4;
            p.getWorld().loadChunk(0,0);
            for(var id:new String[]{"WHITE","RUBY:0"})for(boolean silk:new boolean[]{false,true}){
                var block=p.getWorld().getBlockAt(x,48,8);
                var key=new org.bukkit.NamespacedKey(plugin,"node_"+(x++)+"_48_8");
                block.setType(id.equals("WHITE")?org.bukkit.Material.PLAYER_HEAD:org.bukkit.Material.PLAYER_WALL_HEAD);
                var skull=(org.bukkit.block.Skull)block.getState();
                skull.getPersistentDataContainer().set(Crystals.MARKER,type,id);
                skull.update(true,false);
                var data=block.getChunk().getPersistentDataContainer();
                data.set(key,type,id);
                var tool=new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND_PICKAXE);
                tool.addEnchantment(silk?org.bukkit.enchantments.Enchantment.SILK_TOUCH:org.bukkit.enchantments.Enchantment.FORTUNE,silk?1:3);
                p.getInventory().setItemInMainHand(tool);
                var event=new org.bukkit.event.block.BlockBreakEvent(block,p);
                assertEquals(id,plugin.geodes.node(block),id+" silk="+silk);
                plugin.geodes.mine(event);
                assertFalse(event.isDropItems());
                block.setType(org.bukkit.Material.AIR);
                p.getInventory().setItemInMainHand(null);
                server.getScheduler().performOneTick();
                assertFalse(data.has(key));
                var drops=p.getWorld().getEntitiesByClass(org.bukkit.entity.Item.class);
                assertEquals(1,drops.size());
                var drop=drops.iterator().next();
                var stack=drop.getItemStack();
                assertTrue(stack.isSimilar(plugin.item(id)));
                assertTrue(stack.getAmount()>=1 && stack.getAmount()<=(silk?1:4));
                drop.remove();
            }
        }finally{org.mockbukkit.mockbukkit.MockBukkit.unmock();}
    }
}
