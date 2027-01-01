package at.alois.bowsmith;

import com.destroystokyo.paper.event.player.PlayerRecipeBookClickEvent;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;

/** Client-only availability. Actual crafting always uses the registered ExactChoices. */
final class GemBook implements Listener {
    private final BowSmith plugin;
    private final List<NamespacedKey> keys=new ArrayList<>();
    private final List<ItemStack> ingredients=new ArrayList<>();
    private final ItemStack prism;
    private final Map<UUID,State> sent=new HashMap<>();
    private final Set<UUID> pending=new HashSet<>();
    private boolean unsupported;

    GemBook(BowSmith plugin){
        this.plugin=plugin;
        prism=plugin.item("WHITE");
        for(var g:Gem.values())for(int q=0;q<3;q++){
            keys.add(plugin.workshop.key(g,q));
            ingredients.add(plugin.item(g.id(q)));
        }
    }

    record State(int known,int ready){
        int changed(State previous){
            return known & (~previous.known | (ready ^ previous.ready));
        }
    }
    int available(ItemStack[] storage,ItemStack[] matrix){
        int white=0;
        int[] counts=new int[keys.size()];
        for(var items:List.of(storage,matrix))for(var it:items){
            if(!dye(it))continue;
            if(it.isSimilar(prism)){white+=it.getAmount();continue;}
            String id=plugin.tag(it);
            Gem gem=Gem.parse(id);
            if(gem==null || Gem.tier(id)>=3)continue;
            int index=gem.ordinal()*3+Gem.tier(id);
            if(it.isSimilar(ingredients.get(index)))counts[index]+=it.getAmount();
        }
        int mask=0;
        for(int i=0;i<counts.length;i++)
            if(counts[i]>=2 && white>=Gem.COST[i%3] && matrix.length>=2+Gem.COST[i%3])mask|=1<<i;
        return mask;
    }
    private static boolean dye(ItemStack it){
        return it!=null && it.getAmount()>0 && it.getType().name().endsWith("_DYE");
    }
    private void queue(HumanEntity human){
        if(unsupported || !(human instanceof Player player) || !pending.add(player.getUniqueId()))return;
        // Bukkit callbacks run before the pickup / shift-click transaction has settled.
        Bukkit.getScheduler().runTask(plugin,()->{
            pending.remove(player.getUniqueId());
            if(!unsupported && player.isOnline() && player.getOpenInventory().getTopInventory() instanceof CraftingInventory grid)
                refresh(player,grid);
        });
    }
    private void refresh(Player player,CraftingInventory grid){
        int known=0;
        for(int i=0;i<keys.size();i++)if(player.hasDiscoveredRecipe(keys.get(i)))known|=1<<i;
        UUID id=player.getUniqueId();
        if(known==0){sent.remove(id);return;}
        var current=new State(known,known & available(player.getInventory().getStorageContents(),grid.getMatrix()));
        int changes=current.changed(sent.getOrDefault(id,new State(0,0)));
        try{
            if(changes!=0)GemBookDisplay.send(player,keys,changes,current.ready);
            sent.put(id,current);
        }catch(ReflectiveOperationException|LinkageError|RuntimeException ex){
            unsupported=true;
            plugin.getLogger().warning("Gem recipe display unavailable. Vanilla availability estimates remain active. "+ex);
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void open(InventoryOpenEvent e){
        if(e.getInventory() instanceof CraftingInventory){
            sent.remove(e.getPlayer().getUniqueId());
            queue(e.getPlayer());
        }
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void close(InventoryCloseEvent e){
        if(e.getInventory() instanceof CraftingInventory)queue(e.getPlayer());
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void click(InventoryClickEvent e){
        if(e.getInventory() instanceof CraftingInventory)queue(e.getWhoClicked());
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void drag(InventoryDragEvent e){
        if(e.getInventory() instanceof CraftingInventory)queue(e.getWhoClicked());
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void place(PlayerRecipeBookClickEvent e){
        if(e.getPlayer().getOpenInventory().getTopInventory() instanceof CraftingInventory)queue(e.getPlayer());
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void slot(PlayerInventorySlotChangeEvent e){
        if(dye(e.getOldItemStack()) || dye(e.getNewItemStack()))queue(e.getPlayer());
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void discover(PlayerRecipeDiscoverEvent e){
        if(keys.contains(e.getRecipe()))queue(e.getPlayer());
    }
    @EventHandler public void quit(PlayerQuitEvent e){sent.remove(e.getPlayer().getUniqueId());}
}
