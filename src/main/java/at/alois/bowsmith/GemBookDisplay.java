package at.alois.bowsmith;

import java.util.*;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

/** Optional Mojang-mapped 26.x adapter. Reuse server display IDs, never change the recipe registry. */
final class GemBookDisplay {
    private static Class<?> mc(String name)throws ClassNotFoundException{
        return Class.forName("net.minecraft."+name);
    }
    static void send(Player p,List<NamespacedKey> keys,int changed,int ready)throws ReflectiveOperationException{
        var server=Bukkit.getServer();
        var minecraft=server.getClass().getMethod("getServer").invoke(server);
        var manager=minecraft.getClass().getMethod("getRecipeManager").invoke(minecraft);
        Object delta=packet(manager,keys,changed,ready);
        if(delta==null)return;
        var handle=p.getClass().getMethod("getHandle").invoke(p);
        var connection=handle.getClass().getField("connection").get(handle);
        connection.getClass().getMethod("send",mc("network.protocol.Packet")).invoke(connection,delta);
    }
    static Object packet(Object manager,List<NamespacedKey> keys,int changed,int ready)throws ReflectiveOperationException{
        var resource=mc("resources.ResourceKey");
        var identifier=mc("resources.Identifier");
        var registry=mc("core.registries.Registries").getField("RECIPE").get(null);
        var parse=identifier.getMethod("parse",String.class);
        var create=resource.getMethod("create",resource,identifier);
        var list=manager.getClass().getMethod("listDisplaysForRecipe",resource,Consumer.class);
        var display=mc("world.item.crafting.display.RecipeDisplayEntry");
        var constructor=display.getConstructor(mc("world.item.crafting.display.RecipeDisplayId"),
            mc("world.item.crafting.display.RecipeDisplay"),OptionalInt.class,
            mc("world.item.crafting.RecipeBookCategory"),Optional.class);
        var packet=mc("network.protocol.game.ClientboundRecipeBookAddPacket");
        var entry=mc("network.protocol.game.ClientboundRecipeBookAddPacket$Entry")
            .getConstructor(display,boolean.class,boolean.class);
        var updates=new ArrayList<Object>();
        for(int i=0;i<keys.size();i++){
            if((changed & (1<<i))==0)continue;
            var key=create.invoke(null,registry,parse.invoke(null,keys.get(i).toString()));
            var displays=new ArrayList<Object>();
            list.invoke(manager,key,(Consumer<Object>)displays::add);
            for(Object original:displays){
                // No placement requirements means canCraft() returns false, while the
                // original display and ingredients remain visible in the unfiltered book.
                Object card=(ready & (1<<i))!=0?original:constructor.newInstance(
                    display.getMethod("id").invoke(original),display.getMethod("display").invoke(original),
                    display.getMethod("group").invoke(original),display.getMethod("category").invoke(original),Optional.empty());
                updates.add(entry.newInstance(card,false,false));
            }
        }
        return updates.isEmpty()?null:packet.getConstructor(List.class,boolean.class).newInstance(updates,false);
    }
}
