package at.alois.bowsmith;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;

class GemBookTest {
    BowSmith plugin;
    GemBook book;
    @BeforeEach void init(){
        MockBukkit.mock();
        plugin=MockBukkit.load(BowSmith.class);
        book=new GemBook(plugin);
    }
    @AfterEach void close(){MockBukkit.unmock();}
    @Test void wholeUpgradeChainWithoutClosing(){
        for(var gem:Gem.values()){
            var inv=new ItemStack[]{plugin.item(gem.id(0)).asQuantity(8),plugin.item("WHITE").asQuantity(19)};
            var grid=new ItemStack[9];
            int known=0;
            var old=new GemBook.State(0,0);
            for(int q=0;q<3;q++){
                int bit=1<<(gem.ordinal()*3+q);
                known|=bit;
                int ready=book.available(inv,grid);
                assertEquals(bit,ready);
                var state=new GemBook.State(known,ready);
                assertEquals(bit | old.ready(),state.changed(old));
                assertEquals(0,state.changed(state));
                int crafts=inv[0].getAmount()/2;
                inv[0]=plugin.item(gem.id(q+1)).asQuantity(crafts);
                int left=inv[1].getAmount()-crafts*Gem.COST[q];
                inv[1]=left==0?null:plugin.item("WHITE").asQuantity(left);
                old=state;
            }
            assertEquals(0,book.available(inv,grid));
            assertEquals(old.ready(),new GemBook.State(known,0).changed(old));
        }
    }
    @Test void splitStacksAndNoDyeSubstitutions(){
        var inv=new ItemStack[]{plugin.item("RUBY:0"),plugin.item("RUBY:1"),new ItemStack(Material.RED_DYE,64),new ItemStack(Material.WHITE_DYE,64)};
        var grid=new ItemStack[9];
        grid[0]=plugin.item("WHITE").asQuantity(4);
        assertEquals(0,book.available(inv,grid));
        grid[1]=plugin.item("RUBY:1");
        assertEquals(2,book.available(inv,grid));
        grid[2]=plugin.item("RUBY:0");
        assertEquals(3,book.available(inv,grid));
        grid[0].setAmount(3);
        assertEquals(1,book.available(inv,grid));
        grid[0]=null;
        assertEquals(0,book.available(inv,grid));
    }
    @Test void undiscoveredCardsNeverSent(){
        assertEquals(0,new GemBook.State(0,7).changed(new GemBook.State(0,0)));
        assertEquals(1,new GemBook.State(1,0).changed(new GemBook.State(0,0)));
    }
    @Test void stockUrlUpgradeKeepsCustomSettings(){
        var config=new org.bukkit.configuration.file.YamlConfiguration();
        var url=plugin.getConfig().getString("resource-pack.url");
        config.set("resource-pack.url","https://raw.githubusercontent.com/AloisGurtner/BowSmith/a0883390ad83a2a0f7b02d90f63ec374540c88a9/downloads/BowSmith-0.17.0-Resources.zip");
        config.set("resource-pack.mode","DISABLED");
        config.set("resource-pack.sha1","auto");
        assertTrue(PackManager.fillUrl(config,url));
        assertEquals("DISABLED",config.getString("resource-pack.mode"));
        assertTrue(url.endsWith("0.19.0-Resources.zip"));
    }
}
