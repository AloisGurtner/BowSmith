package at.alois.bowsmith;

import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.Material;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.*;
import static org.junit.jupiter.api.Assertions.*;

class Revision091Test {
    BowSmith b;
    ServerMock server;
    PlayerMock p;
    @BeforeEach void setup(){
        server=MockBukkit.mock();
        b=MockBukkit.load(BowSmith.class);
        p=server.addPlayer();
        p.openInventory(server.createInventory(null,9));
    }
    @AfterEach void close(){MockBukkit.unmock();}
    @Test void guideDoesNotDiscover(){
        var guide=new Guide(b,()->{});
        p.openInventory(guide.getInventory());
        guide.click(21);
        var key=Copies.key(b,Template.TIDAL);
        assertFalse(p.hasDiscoveredRecipe(key));
        var event=new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,9,ClickType.LEFT,InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
        assertFalse(p.hasDiscoveredRecipe(key));
        var view=guide.getInventory();
        assertTrue(view.getItem(13)==null || view.getItem(13).getType().isAir());
        assertEquals(5,view.all(BowSmith.BASE).values().stream().filter(it->b.tag(it).equals(Template.TIDAL.id())).count());
        var item=b.item(Template.TIDAL.id());
        p.getInventory().setItem(9,item);
        server.getPluginManager().callEvent(new PlayerInventorySlotChangeEvent(p,54,new ItemStack(Material.AIR),item));
        assertTrue(p.hasDiscoveredRecipe(key));
        assertFalse(p.hasDiscoveredRecipe(Copies.key(b,Template.SHATTER)));
    }
    @Test void packModesAndHash()throws Exception{
        var c=b.getConfig();
        assertNotNull(b.packs.request);
        assertFalse(b.packs.request.required());assertTrue(b.packs.request.packs().getFirst().uri().toString().contains("/downloads/BowSmith-0.19.0-Resources.zip"));
        c.set("resource-pack.url","https://example.org/bow.zip");
        b.packs.refresh();
        var request=b.packs.request;
        assertFalse(request.required());
        assertFalse(request.replace());
        assertEquals(PackManager.ID,request.packs().getFirst().id());
        assertEquals(java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/pack.sha1")).trim(),request.packs().getFirst().hash());
        c.set("resource-pack.mode","REQUIRED");
        b.packs.refresh();assertTrue(b.packs.request.required());
        c.set("resource-pack.mode","DISABLED");
        b.packs.refresh();assertNull(b.packs.request);
        c.set("resource-pack.mode","OPTIONAL");
        c.set("resource-pack.url","file:///tmp/test.zip");
        b.packs.refresh();assertNull(b.packs.request);
        c.set("resource-pack.url","https://example.org/bow.zip");
        c.set("resource-pack.sha1","broken");
        b.packs.refresh();assertNull(b.packs.request);
    }
    @Test void publicPackOnly(){
        b.getConfig().set("resource-pack.mode","DISABLED");b.packs.refresh();
        p.setOp(false);
        assertTrue(p.performCommand("bow pack"));
        assertTrue(p.nextMessage().contains("inactive"));
        assertTrue(p.performCommand("bow finder"));
        assertFalse(p.getInventory().contains(Material.RECOVERY_COMPASS));
        assertTrue(p.nextMessage().contains("/bow pack"));
    }
}
