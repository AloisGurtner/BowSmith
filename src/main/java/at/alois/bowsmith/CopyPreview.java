package at.alois.bowsmith;

import java.util.*;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Cosmetic only. Paper's ordinary ingredient display sends the material alone.
 * Use the 26.x ghost recipe with item components, falling back to text on other runtimes.
 */
final class CopyPreview {
    private static Class<?> mc(String name)throws ClassNotFoundException{
        return Class.forName("net.minecraft."+name);
    }
    private static Object slot(ItemStack item)throws ReflectiveOperationException{
        Object stack=Class.forName("org.bukkit.craftbukkit.inventory.CraftItemStack")
                .getMethod("asNMSCopy",ItemStack.class).invoke(null,item);
        var template=mc("world.item.ItemStackTemplate");
        var value=template.getMethod("fromNonEmptyStack",mc("world.item.ItemStack")).invoke(null,stack);
        return mc("world.item.crafting.display.SlotDisplay$ItemStackSlotDisplay").getConstructor(template).newInstance(value);
    }
    static boolean send(Player p,ItemStack effect,Material special){
        try {
            var handle=p.getClass().getMethod("getHandle").invoke(p);
            var menu=handle.getClass().getField("containerMenu").get(handle);
            int id=menu.getClass().getField("containerId").getInt(menu);
            var connection=handle.getClass().getField("connection").get(handle);
            Object b=slot(new ItemStack(Material.DIAMOND_BLOCK)),d=slot(new ItemStack(Material.DIAMOND)),t=slot(effect),s=slot(new ItemStack(special));
            var slot=mc("world.item.crafting.display.SlotDisplay");
            Object recipe=mc("world.item.crafting.display.ShapedCraftingRecipeDisplay")
                .getConstructor(int.class,int.class,List.class,slot,slot)
                .newInstance(3,3,List.of(d,t,d,d,s,d,b,b,b),t,slot(new ItemStack(Material.CRAFTING_TABLE)));
            Object packet=mc("network.protocol.game.ClientboundPlaceGhostRecipePacket")
                .getConstructor(int.class,mc("world.item.crafting.display.RecipeDisplay")).newInstance(id,recipe);
            connection.getClass().getMethod("send",mc("network.protocol.Packet")).invoke(connection,packet);
            return true;
        }catch(ReflectiveOperationException|LinkageError|RuntimeException unavailable){
            return false;
        }
    }
}
