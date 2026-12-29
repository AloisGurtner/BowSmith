package at.alois.bowsmith;

import java.util.*;
import com.google.common.collect.Multimap;
import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import static org.bukkit.Material.*;
import static org.bukkit.enchantments.Enchantment.*;
import net.kyori.adventure.text.Component;

final class SurvivalKit {
    static ItemStack gear(Material type) {
        var item=new ItemStack(type);
        item.addEnchantment(UNBREAKING,3);
        item.addEnchantment(MENDING,1);
        return item;
    }
    static ItemStack armor(Material type){
        var item=gear(type);
        item.addEnchantment(PROTECTION,4);
        if(type==NETHERITE_HELMET)item.addEnchantment(RESPIRATION,3);
        return item;
    }
    static ItemStack boots(Multimap<Attribute,AttributeModifier> defaults){
        var item=armor(NETHERITE_BOOTS);
        item.addEnchantment(FEATHER_FALLING,4);
        item.addEnchantment(DEPTH_STRIDER,3);
        item.editMeta(m->{
            m.itemName(Component.text("Speed Boots"));
            m.setAttributeModifiers(defaults);
            m.addAttributeModifier(Attribute.MOVEMENT_SPEED,new AttributeModifier(
                new NamespacedKey("bowsmith","speed_boots"),.6,AttributeModifier.Operation.ADD_SCALAR,EquipmentSlotGroup.FEET));
        });
        return item;
    }
    static void give(Player p){
        give(p,boots(NETHERITE_BOOTS.getDefaultAttributeModifiers(EquipmentSlot.FEET)));
    }
    static void give(Player p,ItemStack speedBoots){
        var inv=p.getInventory();
        var bag=new ArrayList<ItemStack>();
        var sword=gear(NETHERITE_SWORD);
        sword.addEnchantment(SHARPNESS,5);
        sword.addEnchantment(LOOTING,3);
        bag.add(sword);
        for(var type:List.of(NETHERITE_PICKAXE,NETHERITE_AXE,NETHERITE_SHOVEL)){
            var tool=gear(type);
            tool.addEnchantment(EFFICIENCY,5);
            if(type==NETHERITE_PICKAXE)tool.addEnchantment(FORTUNE,3);
            bag.add(tool);
        }
        Collections.addAll(bag,gear(BOW),new ItemStack(FIREWORK_ROCKET,64),
            new ItemStack(GOLDEN_CARROT,64),new ItemStack(WATER_BUCKET),new ItemStack(ENDER_PEARL,16),
            new ItemStack(ARROW,64),new ItemStack(TORCH,64),new ItemStack(OAK_PLANKS,64),
            new ItemStack(WHITE_BED),new ItemStack(FLETCHING_TABLE),armor(NETHERITE_CHESTPLATE),
            new ItemStack(FIREWORK_ROCKET,64),new ItemStack(GOLDEN_APPLE,16));
        var wear=new EnumMap<EquipmentSlot,ItemStack>(EquipmentSlot.class);
        wear.put(EquipmentSlot.HEAD,armor(NETHERITE_HELMET));
        wear.put(EquipmentSlot.CHEST,gear(ELYTRA));
        wear.put(EquipmentSlot.LEGS,armor(NETHERITE_LEGGINGS));
        wear.put(EquipmentSlot.FEET,speedBoots);
        wear.put(EquipmentSlot.OFF_HAND,gear(SHIELD));
        wear.entrySet().removeIf(e->{
            var old=inv.getItem(e.getKey());
            if(old==null || old.isEmpty())return false;
            bag.add(e.getValue());
            return true;
        });
        var free=new ArrayList<Integer>();
        for(int i=0;i<36;i++)if(inv.getItem(i)==null || inv.getItem(i).isEmpty())free.add(i);
        if(free.size()<bag.size()){
            p.sendMessage("Free "+(bag.size()-free.size())+" more inventory slots for the survival kit.");
            return;
        }
        for(int i=0;i<bag.size();i++)inv.setItem(free.get(i),bag.get(i));
        wear.forEach(inv::setItem);
        p.sendMessage("Survival kit ready. Existing equipment kept. Use /bow rules for keep inventory and one-player sleep.");
    }
}
