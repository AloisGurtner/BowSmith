package at.alois.bowsmith;

import org.bukkit.*;
import org.bukkit.inventory.*;
import org.bukkit.event.inventory.*;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.bukkit.entity.Player;
import static org.junit.jupiter.api.Assertions.*;

class GuideTest {
    BowSmith plugin;
    Player p;
    ServerMock server;
    @BeforeEach void setup(){
        server=MockBukkit.mock();
        plugin=MockBukkit.load(BowSmith.class);
        p=server.addPlayer();
        p.openInventory(server.createInventory(null,9));
    }
    @AfterEach void close(){MockBukkit.unmock();}
    Inventory top(){return p.getOpenInventory().getTopInventory();}
    void click(int raw,ClickType type){
        var e=new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,raw,type,InventoryAction.PICKUP_ALL);
        plugin.click(e);
        assertTrue(e.isCancelled());
    }
    void click(int raw){click(raw,ClickType.LEFT);}
    void tick(){server.getScheduler().performOneTick();}
    @Test void allTopicsAndReturn(){
        var bow=new ItemStack(Material.BOW);
        var sockets=new Sockets("HOUR,,RUBY:1,");
        sockets.identify();sockets.attach(0,2500,0);
        plugin.write(bow,sockets);
        p.getInventory().setItemInMainHand(bow);
        plugin.openTable(p);
        var before=p.getInventory().getItemInMainHand().clone();
        click(8);tick();
        assertInstanceOf(Guide.class,top().getHolder());
        for(int i:new int[]{19,21,23,25,29,31,33}){
            click(i);assertEquals(Material.BOOK,top().getItem(49).getType());click(45);
        }
        click(21);click(9);
        click(38,ClickType.SHIFT_LEFT);
        click(19,ClickType.NUMBER_KEY);
        click(54,ClickType.SHIFT_LEFT);
        click(53);tick();
        assertEquals(27,top().getSize());
        assertEquals(before,top().getItem(4));
        assertEquals(before,p.getInventory().getItemInMainHand());
        assertEquals("HOUR",plugin.tag(top().getItem(19)));
        assertEquals("RUBY:1",plugin.tag(top().getItem(24)));
    }
    @Test void closedOrChanged(){
        p.getInventory().setItemInMainHand(new ItemStack(Material.BOW));
        plugin.openTable(p);
        click(8);p.closeInventory();tick();
        assertFalse(top()!=null && top().getHolder() instanceof Guide);
        plugin.openTable(p);click(8);tick();
        p.getInventory().setItemInMainHand(new ItemStack(Material.APPLE));
        click(45);tick();
        assertEquals(Material.APPLE,p.getInventory().getItemInMainHand().getType());
        assertEquals(Material.GRAY_STAINED_GLASS_PANE,top().getItem(4).getType());
    }
    @Test void templatesAndCopies(){
        var g=new Guide(plugin,()->{});
        Inventory inv=g.getInventory();
        g.click(21);
        int n=0,copies=0;
        for(int i=9;i<45;i++){
            var stack=inv.getItem(i);
            if(stack==null || stack.getType().isAir())continue;
            Template t=Template.by(plugin.tag(stack));
            assertNotNull(t);n++;
            g.click(i);
            assertEquals(Material.TARGET,inv.getItem(31).getType());
            assertFalse(inv.getItem(31).getItemMeta().lore().isEmpty());
            for(int lv=1;lv<=5;lv++){
                var level=inv.getItem(18+(lv-1)*2);
                assertEquals(t.id(),plugin.tag(level));
                assertEquals(Template.threshold(lv),plugin.xp(level));
            }
            assertEquals(t==Template.HOOK?Material.FISHING_ROD:Material.CHEST,inv.getItem(38).getType());
            if(!t.legendary()){
                copies++;g.click(42);
                assertEquals(Material.valueOf(t.ingredient),inv.getItem(21).getType());
                assertEquals(t.id(),plugin.tag(inv.getItem(12)));
                assertEquals(t.id(),plugin.tag(inv.getItem(25)));
                assertEquals(3,inv.all(Material.DIAMOND_BLOCK).size());assertEquals(4,inv.all(Material.DIAMOND).size());
                g.click(45);
            }
            g.click(45);
        }
        assertEquals(22,n);assertEquals(19,copies);
    }
    @Test void gemRecipes(){
        var g=new Guide(plugin,()->{});
        Inventory inv=g.getInventory();
        g.click(25);g.click(23);
        int index=0;
        for(var gem:Gem.values()){
            g.click(18+index+(index>=4?1:0));index++;
            for(int q=0;q<3;q++){
                g.click(28+q*2);
                assertEquals(gem.id(q),plugin.tag(inv.getItem(11)));
                assertEquals(gem.id(q),plugin.tag(inv.getItem(12)));
                assertEquals(Gem.COST[q],inv.all(Material.WHITE_DYE).size());
                assertEquals(gem.id(q+1),plugin.tag(inv.getItem(25)));
                g.click(45);
            }
            g.click(45);
        }
    }

    @Test void guideHidesTechnicalDetails(){
        var g=new Guide(plugin,()->{});
        var inv=g.getInventory();
        var template=inv.getItem(21);
        assertEquals(Material.BRICK,template.getType());
        assertEquals(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE.getKey(),template.getItemMeta().getItemModel());
        assertFalse(g.click(0));
        assertTrue(g.click(31));
        assertTrue(inv.getItem(25).hasItemFlag(ItemFlag.HIDE_ATTRIBUTES));
    }
    @Test void guideFeedbackOnlyOnNavigation(){
        plugin.openTable(p);click(8);tick();
        var listener=(org.mockbukkit.mockbukkit.entity.PlayerMock)p;
        int n=listener.getHeardSounds().size();
        assertEquals(1,n);
        assertTrue(listener.getHeardSounds().getLast().getSound().endsWith("ui.button.click"));
        assertEquals(1f,listener.getHeardSounds().getLast().getPitch());
        click(0);click(21,ClickType.SHIFT_LEFT);
        assertEquals(n,listener.getHeardSounds().size());
        click(21);
        assertEquals(n+1,listener.getHeardSounds().size());
        assertEquals(.15f,listener.getHeardSounds().getLast().getVolume());
        plugin.getConfig().set("settings.private-sounds",false);
        plugin.admin.reload();
        click(45);
        assertEquals(n+1,listener.getHeardSounds().size());
    }
}
