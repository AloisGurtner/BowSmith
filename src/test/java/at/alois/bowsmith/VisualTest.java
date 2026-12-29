package at.alois.bowsmith;

import java.util.*;
import java.nio.file.*;
import com.google.gson.JsonParser;
import org.bukkit.inventory.ItemStack;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class VisualTest {
    BowSmith plugin;
    @BeforeEach void init(){MockBukkit.mock();plugin=MockBukkit.load(BowSmith.class);}
    @AfterEach void close(){MockBukkit.unmock();}

    String model(ItemStack item){
        var strings=item.getItemMeta().getCustomModelDataComponent().getStrings();
        assertEquals(1,strings.size());
        return strings.getFirst();
    }

    @Test void allItemSelectorsMatchPack() throws Exception {
        List<ItemStack> all=new ArrayList<>();
        for(Template t:Template.values())all.add(plugin.item(t.id()));
        for(Gem gem:Gem.values())for(int q=0;q<4;q++)all.add(plugin.item(gem.id(q)));
        all.add(plugin.item("WHITE"));
        var seen=new HashSet<String>();
        for(var item:all){
            String key=model(item);
            assertTrue(seen.add(key));
            assertNull(plugin.translated(item));
            var meta=item.getItemMeta();
            String base=meta.hasItemModel()?meta.getItemModel().getKey():item.getType().name().toLowerCase(Locale.ROOT);
            var json=JsonParser.parseString(Files.readString(Path.of("pack/assets/minecraft/items/"+base+".json"))).getAsJsonObject().getAsJsonObject("model");
            var list=json.getAsJsonArray("cases");
            boolean found=false;
            for(var c:list)if(key.equals(c.getAsJsonObject().get("when").getAsString()))found=true;
            assertTrue(found,key);
            assertTrue(Files.exists(Path.of("pack/assets/bowsmith/textures/item/"+key.substring(9)+".png")));
        }
        assertEquals(52,seen.size());
    }

    @Test void upgradePreviousGemStacks(){
        for(String id:List.of("RUBY:3","WHITE","JADE:0")){
            var old=plugin.item(id).asQuantity(7);
            old.editMeta(m->{
                m.setCustomModelDataComponent(null);
                if(!id.equals("JADE:0"))m.setEnchantmentGlintOverride(true);
            });
            var after=plugin.translated(old);
            assertEquals(7,after.getAmount());
            assertEquals(id,plugin.tag(after));
            assertTrue(after.isSimilar(plugin.item(id)),id);
            assertNull(plugin.translated(after));
        }
    }

    @Test void migrateLevelAndSouls(){
        var old=plugin.templateItem("REAPER",3500.25,2001);
        old.editMeta(m->m.setCustomModelDataComponent(null));
        var after=plugin.translated(old);
        assertEquals("bowsmith:soul_reaper",model(after));
        assertEquals(3500.25,plugin.xp(after));assertEquals(2001,plugin.souls(after));
    }
}
