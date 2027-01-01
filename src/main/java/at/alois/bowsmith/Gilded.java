package at.alois.bowsmith;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.trim.TrimMaterial;

record Gilded(int pieces,int trims) {
    static final Gilded NONE=new Gilded(0,0);
    static Gilded worn(ItemStack[] armor){
        int pieces=0,trims=0;
        for(var item:armor){
            if(item==null || item.getType().isAir())continue;
            switch(item.getType()){
                case GOLDEN_BOOTS,GOLDEN_LEGGINGS,GOLDEN_CHESTPLATE,GOLDEN_HELMET -> pieces++;
                default -> {
                    if(item.getItemMeta() instanceof ArmorMeta meta && meta.hasTrim()
                            && TrimMaterial.GOLD.equals(meta.getTrim().getMaterial()))trims++;
                }
            }
        }
        return new Gilded(pieces,trims);
    }
    double bonus(int level){return Ballistics.gold(level,pieces)+Ballistics.trim(level,trims);}
}
