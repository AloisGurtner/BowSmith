package at.alois.bowsmith;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.inventory.EquipmentSlotGroup;
import com.google.common.collect.ImmutableMultimap;
import org.bukkit.inventory.ItemStack;
import static org.junit.jupiter.api.Assertions.*;

class SurvivalKitTest {
    @Test void kit(){
        var server=MockBukkit.mock();
        try{
            var p=server.addPlayer();
            var inv=p.getInventory();
            inv.setHelmet(new ItemStack(Material.IRON_HELMET));
            // The mock server lacks the material modifier registry. Supply one armor entry.
            var modifier=new AttributeModifier(NamespacedKey.minecraft("armor.boots"),3,
                AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.FEET);
            var boots=SurvivalKit.boots(ImmutableMultimap.of(Attribute.ARMOR,modifier));
            var meta=boots.getItemMeta();
            assertTrue(meta.getAttributeModifiers(Attribute.ARMOR).contains(modifier));
            var speed=meta.getAttributeModifiers(Attribute.MOVEMENT_SPEED).iterator().next();
            assertEquals(.6,speed.getAmount());
            assertEquals(EquipmentSlotGroup.FEET,speed.getSlotGroup());
            SurvivalKit.give(p,boots);
            assertEquals(Material.IRON_HELMET,inv.getHelmet().getType());
            assertEquals(Material.ELYTRA,inv.getChestplate().getType());
            assertTrue(inv.contains(Material.NETHERITE_HELMET));
            assertTrue(inv.contains(Material.FIREWORK_ROCKET,128));
            assertEquals(Material.NETHERITE_BOOTS,inv.getBoots().getType());
            assertTrue(inv.getBoots().getItemMeta().hasAttributeModifiers());
            assertEquals(Material.SHIELD,inv.getItemInOffHand().getType());
            var before=inv.getContents();
            SurvivalKit.give(p,boots.clone());
            assertArrayEquals(before,inv.getContents());
        }finally{MockBukkit.unmock();}
    }
    @Test void rules(){
        var server=MockBukkit.mock();
        try{
            MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            p.setOp(true);
            p.addAttachment(server.getPluginManager().getPlugin("BowSmith"),"minecraft.command.gamerule",true);
            var w=p.getWorld();
            w.setGameRule(GameRules.KEEP_INVENTORY,false);
            w.setGameRule(GameRules.PLAYERS_SLEEPING_PERCENTAGE,60);
            assertTrue(p.performCommand("bow rules"));
            assertEquals(true,w.getGameRuleValue(GameRules.KEEP_INVENTORY));
            assertEquals(0,w.getGameRuleValue(GameRules.PLAYERS_SLEEPING_PERCENTAGE));
        } finally {MockBukkit.unmock();}
    }
}
