package at.alois.bowsmith;

import java.lang.reflect.Proxy;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameRules;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.*;
import static org.junit.jupiter.api.Assertions.*;

class Release20Test {
    BowSmith plugin;
    ServerMock server;
    @BeforeEach void setup(){server=MockBukkit.mock();plugin=MockBukkit.load(BowSmith.class);}
    @AfterEach void close(){MockBukkit.unmock();}
    @Test void externalNeverOffers(){
        var c=plugin.getConfig();
        assertEquals(PackManager.Mode.AUTO,plugin.packs.mode);
        assertNotNull(plugin.packs.request);
        c.set("resource-pack.mode","external");
        c.set("resource-pack.url","");
        assertFalse(PackManager.fillUrl(c,"https://example.org/a.zip"));
        plugin.packs.refresh();
        assertNull(plugin.packs.request);
        var p=server.addPlayer();
        plugin.packs.send(p,true);
        assertEquals("The server manages BowSmith textures separately.",p.nextMessage());
        assertEquals(PackManager.Mode.AUTO,PackManager.Mode.parse(" optional "));
    }
    @Test void gems(){
        for(var gem:Gem.values())for(int q=0;q<4;q++){
            var stack=plugin.item(gem.id(q));
            var name=stack.getItemMeta().itemName();
            assertEquals(gem.title()+" "+Gem.QUALITY[q]+" "+"◆".repeat(q+1)+"◇".repeat(3-q),
                PlainTextComponentSerializer.plainText().serialize(name));
            assertEquals(Details.color(gem).value(),name.color().value());
            assertEquals(NamedTextColor.GRAY,name.children().getFirst().color());
            stack.setAmount(9);
            stack.editMeta(m->m.itemName(Component.text("Old")));
            var migrated=plugin.translated(stack);
            assertEquals(9,migrated.getAmount());
            assertEquals(name,migrated.getItemMeta().itemName());
        }
    }
    Advancement advancement(NamespacedKey key){
        return (Advancement)Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{Advancement.class},
            (obj,method,args)->switch(method.getName()){case "getKey","key"->key;default->null;});
    }
    @Test void chat(){
        var p=server.addPlayer();
        p.getWorld().setGameRule(GameRules.SHOW_ADVANCEMENT_MESSAGES,true);
        for(var g:Milestones.Goal.values()){
            var event=new PlayerAdvancementDoneEvent(p,advancement(g.key),null);
            plugin.milestones.completion(event);
            assertEquals("chat.type.advancement."+g.frame(),((TranslatableComponent)event.message()).key());
            var custom=Component.text("custom");
            event.message(custom);
            plugin.milestones.completion(event);
            assertEquals(custom,event.message());
        }
        var vanilla=new PlayerAdvancementDoneEvent(p,advancement(NamespacedKey.minecraft("story/root")),null);
        plugin.milestones.completion(vanilla);
        assertNull(vanilla.message());
        p.getWorld().setGameRule(GameRules.SHOW_ADVANCEMENT_MESSAGES,false);
        var disabled=new PlayerAdvancementDoneEvent(p,advancement(Milestones.Goal.ROOT.key),null);
        plugin.milestones.completion(disabled);
        assertNull(disabled.message());
    }
}
