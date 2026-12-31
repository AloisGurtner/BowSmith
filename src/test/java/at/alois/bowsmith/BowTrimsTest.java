package at.alois.bowsmith;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BowTrimsTest {
    @BeforeEach void start(){MockBukkit.mock();}
    @AfterEach void stop(){MockBukkit.unmock();}
    @Test void allEffectsAndGems(){
        var item=new ItemStack(Material.BOW);
        for(var t:Template.values())for(var gem:Gem.values()){
            var slots=new Sockets(t.id()+",,"+gem.id(0)+",");
            BowTrims.sync(item,slots);
            assertEquals(List.of("bowsmith:trims",t.key(),"none",gem.name().toLowerCase(java.util.Locale.ROOT),"none"),
                item.getItemMeta().getCustomModelDataComponent().getStrings());
            assertFalse(item.getItemMeta().hasItemModel());
            assertFalse(BowTrims.sync(item,slots));
        }
    }
    @Test void independentAndReversible(){
        var item=new ItemStack(Material.BOW);
        var slots=new Sockets("SIGNAL,VOID,RUBY:3,JADE:0");
        Details.refresh(item,slots);
        assertEquals(List.of("bowsmith:trims","signal_fire","void_walker","ruby","jade"),
            item.getItemMeta().getCustomModelDataComponent().getStrings());
        assertFalse(BowTrims.sync(item,new Sockets("SIGNAL,VOID,RUBY:0,JADE:3")));
        assertTrue(BowTrims.sync(item,new Sockets("")));
        assertFalse(item.getItemMeta().hasCustomModelDataComponent());
    }
    @Test void respectOtherPack(){
        var item=new ItemStack(Material.BOW);
        item.editMeta(m->Visuals.model(m,"other"));
        var copy=item.clone();
        assertFalse(BowTrims.sync(item,new Sockets("SONIC,,,")));
        assertEquals(copy,item);
    }
}
