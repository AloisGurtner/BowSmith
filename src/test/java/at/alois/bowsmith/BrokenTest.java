package at.alois.bowsmith;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;

class BrokenTest {
    BowSmith plugin;
    Player p;
    PlayerInventory inv;
    @BeforeEach void setup(){
        var server=MockBukkit.mock();
        plugin=MockBukkit.load(BowSmith.class);
        p=server.addPlayer();
        p.openInventory(server.createInventory(null,9));
        inv=p.getInventory();inv.clear();inv.setHeldItemSlot(0);
    }
    @AfterEach void close(){MockBukkit.unmock();}
    ItemStack bow(String raw){
        var b=new ItemStack(Material.BOW);
        b.editMeta(Damageable.class,m->m.setDamage(Material.BOW.getMaxDurability()-1));
        if(raw!=null){
            var slots=new Sockets(raw);
            slots.identify();
            if(slots.level(Template.REAPER)>0)slots.attach(0,6543.5,16000);
            plugin.write(b,slots);
        }
        return b;
    }
    void open(){
        var block=p.getWorld().getBlockAt(3,70,3);
        block.setType(Material.FLETCHING_TABLE);
        plugin.open(new PlayerInteractEvent(p,Action.RIGHT_CLICK_BLOCK,inv.getItemInMainHand(),block,BlockFace.UP,EquipmentSlot.HAND));
        assertEquals(27,p.getOpenInventory().getTopInventory().getSize());
    }
    void click(int raw){
        plugin.click(new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,raw,ClickType.LEFT,InventoryAction.PICKUP_ALL));
    }
    void take(int i){click(TableLayout.position(i));}
    @Test void menuModels(){
        open();var menu=p.getOpenInventory().getTopInventory();
        for(int i=0;i<27;i++){
            String key=switch(i){case 4->"empty_bow";case 8->"help";case 19,20->"empty_template";case 24,25->"empty_crystal";default->"background";};
            assertEquals(java.util.List.of("bowsmith:"+key),menu.getItem(i).getItemMeta().getCustomModelDataComponent().getStrings());
        }
    }
    @Test void onlyFinalDamageOnUpgradedBows(){
        for(String raw:new String[]{null,",,,"}){
            var item=bow(raw); inv.setItem(0,item);
            var e=new PlayerItemDamageEvent(p,item,1);
            plugin.wear(e);assertFalse(e.isCancelled());
        }
        var item=bow("A,,,");
        item.editMeta(Damageable.class,m->m.setDamage(Material.BOW.getMaxDurability()-2));
        inv.setItem(0,item);
        var e=new PlayerItemDamageEvent(p,item,1);
        plugin.wear(e);assertFalse(e.isCancelled());
        var blocked=new PlayerItemDamageEvent(p,item,2);
        blocked.setCancelled(true);Bukkit.getPluginManager().callEvent(blocked);
        assertEquals(Material.BOW,inv.getItem(0).getType());
    }
    @Test void offHand(){
        var b=bow(",,RUBY:3,");inv.setItemInOffHand(b);
        var e=new PlayerItemDamageEvent(p,b,1);
        Bukkit.getPluginManager().callEvent(e);
        assertTrue(e.isCancelled());
        assertTrue(plugin.broken(inv.getItemInOffHand()));
        assertNull(plugin.read(inv.getItemInOffHand()));
    }
    @Test void lastWithSpaceAndNoRepair(){
        var item=bow("A,,,");inv.setItem(0,item);
        Bukkit.getPluginManager().callEvent(new PlayerItemDamageEvent(p,item,1));
        var broken=inv.getItem(0);
        assertEquals(0,broken.getType().getMaxDurability());
        assertFalse(broken.getType()==Material.BOW);
        assertTrue(plugin.reserved(broken));
        assertNull(plugin.translated(broken));
        assertEquals(NamespacedKey.minecraft("stick"),broken.getItemMeta().getItemModel());
        open();
        take(0);
        assertTrue(inv.getItem(0)==null || inv.getItem(0).isEmpty());
        assertEquals("A",plugin.tag(inv.getItem(1)));
    }
    @Test void fullInventoryAndLastSlot(){
        var item=bow("REAPER,A,RUBY:3,RUBY:3");
        inv.setItem(0,item);
        for(int i=1;i<36;i++)inv.setItem(i,new ItemStack(Material.STONE,64));
        var e=new PlayerItemDamageEvent(p,item,1);
        Bukkit.getPluginManager().callEvent(e);
        assertTrue(e.isCancelled());
        var broken=inv.getItem(0);
        assertTrue(plugin.broken(broken));
        assertNull(plugin.read(broken));
        assertFalse(broken.getItemMeta() instanceof Damageable && broken.getType().getMaxDurability()>0);
        assertEquals(4,plugin.stored(broken).count());
        assertEquals(1,broken.getMaxStackSize());
        open();
        take(0);assertEquals(4,plugin.stored(inv.getItem(0)).count());
        inv.setItem(1,plugin.item("RUBY:3"));
        take(2);take(3);
        assertEquals(3,inv.getItem(1).getAmount());
        assertEquals(2,plugin.stored(inv.getItem(0)).count());
        p.setItemOnCursor(plugin.item("JADE:3"));take(2);
        assertEquals("JADE:3",plugin.tag(p.getItemOnCursor()));
        assertEquals(2,plugin.stored(inv.getItem(0)).count());
        p.setItemOnCursor(null);
        inv.setItem(2,null);take(1);
        assertEquals("A",plugin.tag(inv.getItem(2)));
        assertEquals(1,plugin.stored(inv.getItem(0)).count());
        take(0);
        assertFalse(plugin.broken(inv.getItem(0)));
        assertEquals("REAPER",plugin.tag(inv.getItem(0)));
        assertEquals(6543.5,plugin.xp(inv.getItem(0)));
        assertEquals(16000,plugin.souls(inv.getItem(0)));
        take(0);assertEquals(1,inv.getItem(0).getAmount());
    }
}
