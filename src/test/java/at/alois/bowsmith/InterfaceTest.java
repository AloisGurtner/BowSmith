package at.alois.bowsmith;

import java.util.*;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import static org.junit.jupiter.api.Assertions.*;

class InterfaceTest {
    BowSmith b;
    final PlainTextComponentSerializer plain=PlainTextComponentSerializer.plainText();
    @BeforeEach void init(){MockBukkit.mock();b=MockBukkit.load(BowSmith.class);}
    @AfterEach void end(){MockBukkit.unmock();}
    @Test void allCards(){
        for(var t:Template.values())for(int lv=1;lv<=5;lv++){
            var stack=b.templateItem(t.id(),Template.threshold(lv),2500);
            assertEquals(t.name+" "+Template.ROMAN[lv],plain.serialize(stack.getItemMeta().itemName()));
            assertNull(b.translated(stack));
            assertTrue(t.description(lv).split("[|]").length<=2);
            assertTrue(t.attributes(lv,2500).size()<=2);
            for(String value:t.attributes(lv,2500))assertTrue("◎➶⌛✧❄❤↔◷☠".contains(value.substring(0,1)));
            assertEquals(lv<5,plain.serialize(stack.lore().getLast()).contains(" XP"));
        }
        assertEquals("➶ 5 × 26% Damage",Template.REAPER.attributes(5,5000).getFirst());
        assertEquals("➶ +54% Damage",Template.SONIC.attributes(5,0).getFirst());
    }
    @Test void gemGrades(){
        for(var g:Gem.values())for(int q=0;q<4;q++){
            var it=b.item(g.id(q));
            assertEquals(q==3?1:2,it.lore().size());
            assertTrue(plain.serialize(it.getItemMeta().itemName()).endsWith("◆".repeat(q+1)+"◇".repeat(3-q)));
            assertNull(b.translated(it));
        }
    }
    @Test void inventoryPresentation(){
        var s=new Sockets("REAPER,A,RUBY:3,AMETHYST:3");
        s.attach(0,8000,2503);s.attach(1,2840,0);
        var bow=new ItemStack(Material.BOW);
        b.write(bow,s);
        var lore=bow.lore().stream().map(plain::serialize).toList();
        assertEquals("Soul Reaper V",lore.getFirst());
        assertTrue(lore.get(1).contains("2,503 Souls"));
        assertTrue(lore.get(2).contains("2,840/4,500 XP"));
        assertTrue(lore.getLast().startsWith("Durability:"));
        assertTrue(lore.contains("+10% Damage"));
        var broken=b.remnant(s);
        assertTrue(broken.lore().stream().map(plain::serialize).noneMatch(l->l.contains("%")||l.contains("Discarded")));
        assertEquals(2503,b.stored(broken).souls);
        assertNull(b.translated(broken));
    }
    @Test void tabsAndFallbacks(){
        assertEquals("Fletching Guide",((TranslatableComponent)Visuals.panel("Fletching Guide")).fallback());
        var guide=new Guide(b,()->{});
        var inv=guide.getInventory();
        for(int i=1;i<=7;i++){
            assertTrue(guide.click(i));
            for(int j=1;j<=7;j++)assertEquals(i==j,inv.getItem(j).getItemMeta().getEnchantmentGlintOverride());
            assertTrue(guide.click(45));
            assertTrue(guide.exit(45));
        }
    }
}
