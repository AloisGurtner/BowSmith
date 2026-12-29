package at.alois.bowsmith;

import com.destroystokyo.paper.event.player.PlayerRecipeBookClickEvent;
import org.bukkit.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.CrossbowMeta;
import java.util.*;
import java.util.function.Predicate;

/** Stage the nine cells before changing either inventory. Never substitute another effect. */
final class CopyBook implements Listener {
    private final BowSmith plugin;
    private final Map<NamespacedKey,Template> copies=new HashMap<>();
    CopyBook(BowSmith plugin){
        this.plugin=plugin;
        for(var t:Template.values())if(!t.legendary())copies.put(Copies.key(plugin,t),t);
    }

    record Plan(ItemStack[] storage,ItemStack[] matrix,boolean ready){}
    static boolean empty(ItemStack item){return item==null || item.isEmpty();}
    static ItemStack[] cloneItems(ItemStack[] items){
        return Arrays.stream(items).map(s->empty(s)?null:s.clone()).toArray(ItemStack[]::new);
    }
    static ItemStack take(ItemStack[] pool,Predicate<ItemStack> accepts){
        for(int i=0;i<pool.length;i++){
            var stack=pool[i];
            if(empty(stack)||!accepts.test(stack))continue;
            var one=stack.asQuantity(1);
            if(stack.getAmount()==1)pool[i]=null;
            else stack.setAmount(stack.getAmount()-1);
            return one;
        }
        return null;
    }
    static boolean store(ItemStack[] storage,ItemStack stack){
        if(empty(stack))return true;
        int left=stack.getAmount();
        for(var current:storage)if(!empty(current)&&current.isSimilar(stack)){
            int add=Math.min(left,Math.max(0,current.getMaxStackSize()-current.getAmount()));
            current.setAmount(current.getAmount()+add);
            left-=add;
            if(left==0)return true;
        }
        for(int i=0;i<storage.length;i++)if(empty(storage[i])){
            storage[i]=stack.asQuantity(left);
            return true;
        }
        return false;
    }
    Plan plan(Template t,ItemStack[] storage,ItemStack[] matrix){
        if(t.legendary()||matrix.length!=9)return null;
        var pool=cloneItems(Arrays.copyOf(matrix,9+storage.length));
        System.arraycopy(cloneItems(storage),0,pool,9,storage.length);
        var next=new ItemStack[9];
        for(int slot=0;slot<9;slot++){
            if(slot==1){
                next[1]=take(pool,s->s.getType()==BowSmith.BASE&&plugin.tag(s).equals(t.id()));
            }else{
                var material=slot==4?Material.valueOf(t.ingredient):Material.DIAMOND_BLOCK;
                var plain=new ItemStack(material);
                next[slot]=take(pool,s->s.isSimilar(plain)
                        && !(s.getItemMeta() instanceof CrossbowMeta c && c.hasChargedProjectiles()));
            }
            if(next[slot]==null){
                var returned=cloneItems(storage);
                for(var item:matrix)if(!store(returned,item))return null;
                return new Plan(returned,new ItemStack[9],false);
            }
        }
        var returned=Arrays.copyOfRange(pool,9,pool.length);
        for(int i=0;i<9;i++)if(!store(returned,pool[i]))return null;
        return new Plan(returned,next,true);
    }
    private void vanilla(PlayerRecipeBookClickEvent event){
        var player=event.getPlayer();
        if(player.getGameMode()==GameMode.SPECTATOR ||
            !(player.getOpenInventory().getTopInventory() instanceof CraftingInventory table))return;
        var matrix=table.getMatrix();
        var cells=VanillaBook.layout(Bukkit.getRecipe(event.getRecipe()),matrix.length);
        if(cells==null)return;
        var inventory=player.getInventory();
        var storage=inventory.getStorageContents();
        if(!VanillaBook.conflicts(plugin,cells,storage) && !VanillaBook.conflicts(plugin,cells,matrix))return;
        event.setCancelled(true);
        var plan=VanillaBook.place(plugin,cells,storage,matrix,event.isMakeAll());
        if(plan==null || !plan.ready()){
            player.sendActionBar(Details.line(plan==null?"Make room for the crafting grid.":
                "Use ordinary ingredients. Gems and templates are protected.",
                net.kyori.adventure.text.format.NamedTextColor.YELLOW));
            return;
        }
        for(int i=0;i<storage.length;i++)if(!Objects.equals(storage[i],plan.storage[i]))
            inventory.setItem(i,plan.storage[i]);
        table.setMatrix(plan.matrix);
        player.updateInventory();
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void choose(PlayerRecipeBookClickEvent event){
        Template type=copies.get(event.getRecipe());
        if(type==null){
            if(event.getRecipe().getNamespace().equals("minecraft")) vanilla(event);
            return;
        }
        event.setCancelled(true);
        var player=event.getPlayer();
        if(player.getGameMode()==GameMode.SPECTATOR || player.getOpenInventory().getType()!=InventoryType.WORKBENCH
            || !(player.getOpenInventory().getTopInventory() instanceof CraftingInventory table))return;
        var inventory=player.getInventory();
        var storage=inventory.getStorageContents();
        var matrix=table.getMatrix();
        var plan=plan(type,storage,matrix);
        if(plan==null){player.sendActionBar(Details.line("Make room for the crafting grid.",net.kyori.adventure.text.format.NamedTextColor.YELLOW));return;}
        if(plan.ready() || Arrays.stream(matrix).anyMatch(s->!empty(s))){
            for(int i=0;i<storage.length;i++)if(!Objects.equals(storage[i],plan.storage[i]))
                inventory.setItem(i,plan.storage[i]);
            table.setMatrix(plan.matrix);
            player.updateInventory();
        }
        if(!plan.ready() && !CopyPreview.send(player,plugin.item(type.id()),Material.valueOf(type.ingredient))){
            player.sendActionBar(Details.line(type.name+" + "+type.ingredient.toLowerCase(Locale.ROOT).replace('_',' ')+" + 7 diamond blocks",
                net.kyori.adventure.text.format.NamedTextColor.YELLOW));
        }
    }
}
