package at.alois.bowsmith;

import java.util.*;
import org.bukkit.inventory.ItemStack;

// Keep minecraft:bow as the item model for unmodified clients and older packs.
final class BowTrims {
    private static final String MARK="bowsmith:trims";
    static boolean sync(ItemStack item,Sockets slots){
        var meta=item.getItemMeta();
        var data=meta.getCustomModelDataComponent();
        var old=data.getStrings();
        boolean own=old.size()==5 && MARK.equals(old.getFirst());
        if(!own && (meta.hasCustomModelDataComponent() || meta.hasItemModel()))return false;
        if(slots.count()==0){
            if(!own)return false;
            if(data.getFloats().isEmpty() && data.getColors().isEmpty() && data.getFlags().isEmpty())
                meta.setCustomModelDataComponent(null);
            else {data.setStrings(List.of());meta.setCustomModelDataComponent(data);}
        }else{
            List<String> names=new ArrayList<>(5);
            names.add(MARK);
            for(int i=0;i<2;i++){
                var t=Template.by(slots.get(i));
                names.add(t==null?"none":t.key());
            }
            for(int i=2;i<4;i++){
                var gem=Gem.parse(slots.get(i));
                names.add(gem==null?"none":gem.name().toLowerCase(Locale.ROOT));
            }
            if(names.equals(old))return false;
            data.setStrings(names);
            meta.setCustomModelDataComponent(data);
        }
        item.setItemMeta(meta);
        return true;
    }
}
