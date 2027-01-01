package at.alois.bowsmith;

import java.util.List;
import java.util.Locale;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.inventory.meta.ItemMeta;

final class Visuals {
    private Visuals() {}

    // Only the resource pack's translation inserts the bitmap argument.
    static Component title() {
        var image=Component.text("\uE000\uE001",NamedTextColor.WHITE)
                .font(Key.key("bowsmith","table"));
        return Component.translatable().key("menu.bowsmith.table")
                .fallback("Fletching Table").arguments(image).build();
    }

    static Component panel(String name){
        var image=Component.text("\uE000\uE002\uE003",NamedTextColor.WHITE)
            .font(Key.key("bowsmith","table"));
        return Component.translatable().key("menu.bowsmith.panel").fallback(name)
            .arguments(image,Details.line(name,NamedTextColor.DARK_GRAY)).build();
    }
    static void highlight(org.bukkit.inventory.ItemStack item,boolean active){
        item.editMeta(m->m.setEnchantmentGlintOverride(active));
    }
    static void model(ItemMeta meta,String name) {
        var data=meta.getCustomModelDataComponent();
        data.setStrings(List.of("bowsmith:"+name.toLowerCase(Locale.ROOT).replace(' ','_')));
        meta.setCustomModelDataComponent(data);
    }
}
