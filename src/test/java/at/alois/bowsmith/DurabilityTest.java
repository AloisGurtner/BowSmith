package at.alois.bowsmith;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;
import static io.papermc.paper.datacomponent.DataComponentTypes.*;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

class DurabilityTest {
    @Test void wearStaysLastAndReverts(){
        MockBukkit.mock();
        try{
            var b=new ItemStack(Material.BOW);
            var sockets=new Sockets("SONIC,,RUBY:3,");
            var plain=PlainTextComponentSerializer.plainText();
            var vanilla=new ItemStack(Material.BOW);
            Details.refresh(vanilla,sockets);
            int max=Material.BOW.getMaxDurability();
            assertEquals("Durability: "+max+" / "+max,plain.serialize(vanilla.lore().getLast()));
            // MockBukkit clamps damage to the base material limit, so use a lower custom cap.
            b.editMeta(Damageable.class,m->m.setMaxDamage(300));
            b.setData(TOOLTIP_DISPLAY,io.papermc.paper.datacomponent.item.TooltipDisplay.tooltipDisplay().addHiddenComponents(DYED_COLOR).build());
            for(int damage:new int[]{0,91,299,0}){
                b.editMeta(Damageable.class,m->m.setDamage(damage));
                Details.refresh(b,sockets);
                assertEquals("Durability: "+(300-damage)+" / 300",plain.serialize(b.lore().getLast()));
                assertTrue(b.getData(TOOLTIP_DISPLAY).hiddenComponents().contains(DAMAGE));
                assertTrue(b.getData(TOOLTIP_DISPLAY).hiddenComponents().contains(MAX_DAMAGE));
                assertFalse(Details.refresh(b,sockets));
            }
            Details.refresh(b,new Sockets(""));
            assertTrue(b.lore()==null || b.lore().isEmpty());
            assertEquals(java.util.Set.of(DYED_COLOR),b.getData(TOOLTIP_DISPLAY).hiddenComponents());
        }finally{MockBukkit.unmock();}
    }
}
