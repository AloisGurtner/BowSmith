package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.entity.Player;

final class Copies implements Listener {
    final BowSmith plugin;
    Copies(BowSmith p){plugin=p;}
    static NamespacedKey key(BowSmith p,Template t){return new NamespacedKey(p,"copy_"+t.key());}
    static boolean own(Recipe recipe) {
        return recipe instanceof Keyed k && k.getKey().getNamespace().equals("bowsmith") &&
            k.getKey().getKey().startsWith("copy_");
    }
    void install(){
        for(Template t:Template.values()) if(!t.legendary()){
            var key=key(plugin,t);
            var recipe=new ShapedRecipe(key,plugin.item(t.id()));
            recipe.shape("DTD","DSD","BBB");
            recipe.setIngredient('D',Material.DIAMOND);
            recipe.setIngredient('B',Material.DIAMOND_BLOCK);
            recipe.setIngredient('T',BowSmith.BASE);
            recipe.setIngredient('S',Material.valueOf(t.ingredient));
            if(Bukkit.addRecipe(recipe)) plugin.workshop.recipes.add(key);
        }
    }
    static Material ingredient(Template t,int i){return i==1?BowSmith.BASE:i==4?Material.valueOf(t.ingredient):i>=6?Material.DIAMOND_BLOCK:Material.DIAMOND;}
    Template validate(Recipe recipe,ItemStack[] grid) {
        if(grid.length!=9 || !own(recipe)) return null;
        var t=Template.by(plugin.tag(grid[1]));
        if(t==null || t.legendary() || !key(plugin,t).equals(((Keyed)recipe).getKey())) return null;
        for(int i=0;i<9;i++) if(i!=1) {
            var it=grid[i];
            if(it==null || it.getAmount()<1 || it.getType()!=ingredient(t,i)
                || plugin.reserved(it)) return null;
            if(it.getType()==Material.FISHING_ROD && !it.isSimilar(new ItemStack(Material.FISHING_ROD)))return null;
            if(it.getItemMeta() instanceof CrossbowMeta cross && cross.hasChargedProjectiles()) return null;
        }
        return t;
    }
    @EventHandler(priority=EventPriority.HIGHEST)
    public void preview(PrepareItemCraftEvent e){
        if(!own(e.getRecipe())) return;
        var t=validate(e.getRecipe(),e.getInventory().getMatrix());
        if(t==null) e.getInventory().setResult(null);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void take(CraftItemEvent e){
        if(!own(e.getRecipe())) return;
        e.setCancelled(true);
        var grid=e.getInventory().getMatrix();
        var type=validate(e.getRecipe(),grid);
        if(type==null || !(e.getWhoClicked() instanceof Player p) || !e.getCursor().getType().isAir()
            || !p.isOnline() || !p.getOpenInventory().getTopInventory().equals(e.getView().getTopInventory())
            || p.getGameMode()==GameMode.SPECTATOR || !(e.isLeftClick()||e.isRightClick())) return;
        int free=p.getInventory().firstEmpty();
        if(free<0){p.sendMessage("Free one inventory slot for the copy.");return;}
        var copy=plugin.item(type.id());
        for(int i=0;i<9;i++) if(i!=1) grid[i]=grid[i].getAmount()==1?null:grid[i].asQuantity(grid[i].getAmount()-1);
        e.getInventory().setMatrix(grid);
        p.getInventory().setItem(free,copy);
        plugin.milestones.grant(p,Milestones.Goal.COPY);
        Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline())p.updateInventory();});
    }
}
