package at.alois.bowsmith;

import java.util.Map;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.inventory.*;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.*;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import static org.junit.jupiter.api.Assertions.*;

class StabilityTest {
    ServerMock server;
    BowSmith b;
    PlayerMock p;
    PlayerInventory inv;
    @BeforeEach void setup(){
        server=MockBukkit.mock();
        b=MockBukkit.load(BowSmith.class);
        p=server.addPlayer();
        p.openInventory(server.createInventory(null,9));
        inv=p.getInventory();inv.clear();inv.setHeldItemSlot(0);
    }
    @AfterEach void close(){MockBukkit.unmock();}
    ItemStack bow(Sockets s){
        var item=new ItemStack(Material.BOW);
        s.identify();b.write(item,s);
        return item;
    }
    @Test void clonedIdentitiesCannotMultiplyProgress(){
        var s=new Sockets("REAPER,HOUR,,");
        var first=bow(s);
        inv.setItem(0,first);inv.setItem(1,first.clone());
        b.reward(p,s,12,1);
        b.reward(p,s,Double.NaN,1);
        var a=b.read(inv.getItem(0));var c=b.read(inv.getItem(1));
        assertEquals(1,a.souls+c.souls);
        for(int i=0;i<2;i++)assertEquals(12,a.xp[i]+c.xp[i]);
    }
    @Test void swappedSlotsKeepProgressButDifferentEffectCannotClaimIt(){
        var s=new Sockets("HOUR,TIDAL,,");s.identify();
        var other=new Sockets("GUST,,,");other.token[0]=s.token[0];
        inv.setItem(0,bow(other));
        var moved=new Sockets(",HOUR,,");moved.token[1]=s.token[0];
        inv.setItem(1,bow(moved));
        inv.setItem(2,b.remnant(s));
        b.reward(p,s,15,0);
        assertEquals(0,b.read(inv.getItem(0)).xp[0]);
        assertEquals(15,b.read(inv.getItem(1)).xp[1]);
        assertArrayEquals(new double[]{0,15},b.stored(inv.getItem(2)).xp);
    }
    @Test void staleShiftClickCannotInsertAfterReopen(){
        inv.setItem(0,new ItemStack(Material.BOW));inv.setItem(9,b.item("HOUR"));
        b.openTable(p);
        var click=new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,27,
            ClickType.SHIFT_LEFT,InventoryAction.MOVE_TO_OTHER_INVENTORY);
        p.closeInventory();b.openTable(p);
        assertEquals(9,click.getSlot());
        b.click(click);
        assertTrue(click.isCancelled());
        assertNull(b.read(inv.getItem(0)));
        assertEquals("HOUR",b.tag(inv.getItem(9)));
    }
    @Test void fastShiftCloseDoesNotDuplicateStack(){
        inv.setItem(0,new ItemStack(Material.BOW));inv.setItem(9,b.item("HOUR").asQuantity(2));
        b.openTable(p);
        var click=new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,27,
            ClickType.SHIFT_LEFT,InventoryAction.MOVE_TO_OTHER_INVENTORY);
        assertEquals(9,click.getSlot());
        b.click(click);
        p.closeInventory();
        server.getScheduler().performOneTick();
        assertEquals("HOUR",b.read(inv.getItem(0)).get(0));
        assertEquals(1,inv.getItem(9).getAmount());
        assertEquals("HOUR",b.tag(inv.getItem(9)));
        assertEquals(2,java.util.Arrays.stream(inv.getContents()).filter(i->i!=null&&!i.getType().isAir()).count());
    }
    @Test void disconnectBeforeDeferredDrag(){
        inv.setItem(0,new ItemStack(Material.BOW));b.openTable(p);
        var item=b.item("HOUR");
        p.setItemOnCursor(item);
        var drag=new InventoryDragEvent(p.getOpenInventory(),null,item,false,Map.of(19,item));
        b.drag(drag);
        assertTrue(drag.isCancelled());
        p.disconnect();
        server.getScheduler().performOneTick();
        assertNull(b.read(inv.getItem(0)));
        assertFalse(b.movement.pending.containsKey(p.getUniqueId()));
    }
    @Test void anvilGrindstoneAndHopper(){
        var upgraded=bow(new Sockets("TIDAL,,,"));
        assertFalse(b.protectedInput(upgraded,new ItemStack(Material.ENCHANTED_BOOK),true));
        assertTrue(b.protectedInput(upgraded,null,false));
        var hopper=server.createInventory(null,InventoryType.HOPPER);
        for(var item:new ItemStack[]{b.finder.item(),upgraded,b.item("HOUR"),b.item("RUBY:0"),b.remnant(new Sockets("HOUR,,,"))}){
            assertTrue(b.protectedInput(null,item,true));
            assertTrue(b.protectedInput(item,null,false));
            hopper.setItem(0,item.clone());
            assertEquals(item,hopper.getItem(0));
        }
        assertFalse(b.reserved(new ItemStack(Material.RECOVERY_COMPASS)));
    }
    @Test void automaticTemplateCopyIsBlocked(){
        var recipe=new ShapedRecipe(Copies.key(b,Template.HOUR),b.item("HOUR"));
        var event=new CrafterCraftEvent(p.getWorld().getBlockAt(0,80,0),recipe,recipe.getResult());
        b.autoCraft(event);
        assertTrue(event.isCancelled());
    }
    @Test void repeatedSlotChangesShareOneBatch(){
        var item=b.item("HOUR");
        var event=new PlayerInventorySlotChangeEvent(p,54,new ItemStack(Material.AIR),item);
        for(int i=0;i<100;i++)b.movement.change(event);
        var batch=b.movement.pending.get(p.getUniqueId());
        assertNotNull(batch);assertEquals(1,batch.cardinality());
        inv.setItem(event.getSlot(),new ItemStack(Material.STONE));
        server.getScheduler().performOneTick();
        assertEquals(Material.STONE,inv.getItem(event.getSlot()).getType());
        assertFalse(b.movement.pending.containsKey(p.getUniqueId()));
    }

    @Test void queuedDragCannotFollowAnotherBow(){
        inv.setItem(0,new ItemStack(Material.BOW));
        inv.setItem(9,new ItemStack(Material.BOW));
        b.openTable(p);
        var item=b.item("HOUR");
        p.setItemOnCursor(item);
        var drag=new InventoryDragEvent(p.getOpenInventory(),null,item,false,Map.of(19,item));
        b.drag(drag);
        assertTrue(drag.isCancelled());
        p.setItemOnCursor(null);
        b.click(new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,27,
            ClickType.LEFT,InventoryAction.PICKUP_ALL));
        p.setItemOnCursor(item);
        server.getScheduler().performOneTick();
        assertNull(b.read(inv.getItem(9)));
        assertNull(b.read(inv.getItem(0)));
        assertEquals(item,p.getItemOnCursor());
    }
    @Test void tableCannotBeUsedByAnotherViewer(){
        inv.setItem(0,new ItemStack(Material.BOW));
        b.openTable(p);
        var other=server.addPlayer();
        other.getInventory().setItem(0,new ItemStack(Material.BOW));
        other.getInventory().setItem(9,b.item("HOUR"));
        other.openInventory(p.getOpenInventory().getTopInventory());
        var click=new InventoryClickEvent(other.getOpenInventory(),InventoryType.SlotType.CONTAINER,27,
            ClickType.SHIFT_LEFT,InventoryAction.MOVE_TO_OTHER_INVENTORY);
        b.click(click);
        assertTrue(click.isCancelled());
        assertNull(b.read(other.getInventory().getItem(0)));
        assertEquals("HOUR",b.tag(other.getInventory().getItem(9)));
    }
    @Test void repeatedInsertRemoveConservesStacks(){
        var testBow=new ItemStack(Material.BOW);
        testBow.editMeta(m->m.setUnbreakable(true)); // MockBukkit does not implement resetData for durability.
        inv.setItem(0,testBow);
        inv.setItem(9,b.item("RUBY:3").asQuantity(64));
        b.openTable(p);
        for(int i=0;i<100;i++){
            int raw=i%2==0?27:24;
            b.click(new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,raw,
                ClickType.SHIFT_LEFT,InventoryAction.MOVE_TO_OTHER_INVENTORY));
            assertEquals(i%2==0?63:64,inv.getItem(9).getAmount());
            assertEquals(i%2==0?1:0,b.read(inv.getItem(0))==null?0:b.read(inv.getItem(0)).count());
        }
    }
}
