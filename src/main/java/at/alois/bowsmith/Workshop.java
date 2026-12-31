package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerJoinEvent;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import static at.alois.bowsmith.Details.line;
import static net.kyori.adventure.text.format.NamedTextColor.*;

final class Workshop implements Listener {
    final BowSmith plugin;
    final Set<NamespacedKey> recipes = new HashSet<>();
    Workshop(BowSmith plugin) { this.plugin=plugin; }

    ItemStack stone(String id) {
        Gem g=Gem.parse(id);
        boolean white=id.equals("WHITE");
        var result=new ItemStack(white ? Material.WHITE_DYE : Material.valueOf(g.material));
        result.editMeta(m -> {
            m.getPersistentDataContainer().set(plugin.template,PersistentDataType.STRING,id);
            if(white) {
                m.itemName(line("Prism Gem",WHITE));
                m.lore(List.of(line("Combine with two matching gems at a crafting table.",GRAY)));
                Visuals.model(m,"prism_gem");
                return;
            }
            int q=Gem.tier(id);
            Visuals.model(m,Gem.QUALITY[q]+" "+g.title());
            m.itemName(line(Gem.QUALITY[q]+" "+g.title(),Details.color(g)));
            var lore=new ArrayList<net.kyori.adventure.text.Component>();
            lore.add(line("+"+g.plus(q)+"% "+g.bonus.label,GREEN));
            if(g==Gem.AQUAMARINE)lore.add(line("Up to +"+g.plus(q)/10+"% arrow damage at 60 blocks.",GRAY));
            if(g==Gem.JADE)lore.add(line("Shortens extra charge time only.",GRAY));
            if(q<3) {
                lore.add(line("−"+g.minus(q)+"% "+g.penalty.label,RED));
                lore.add(line("Craft • 2 matching gems + "+Gem.COST[q]+" × Prism Gem",GRAY));
            }
            lore.add(line("Place in a Crystal slot at the Fletching Table.",DARK_AQUA));
            m.lore(lore);
        });
        return result;
    }

    NamespacedKey key(Gem g,int tier) {
        return new NamespacedKey(plugin,g.name().toLowerCase(Locale.ROOT)+"_"+tier);
    }
    void install() {
        for(Gem g:Gem.values()) for(int tier=0;tier<3;tier++) {
            var key=key(g,tier);
            var recipe=new ShapelessRecipe(key,stone(g.id(tier+1)));
            for(int i=0;i<2;i++) recipe.addIngredient(new RecipeChoice.ExactChoice(List.of(stone(g.id(tier)))));
            for(int i=0;i<Gem.COST[tier];i++) recipe.addIngredient(new RecipeChoice.ExactChoice(List.of(stone("WHITE"))));
            if(Bukkit.addRecipe(recipe)) recipes.add(key);
        }
    }
    boolean own(Recipe recipe) { return recipe instanceof Keyed k && recipes.contains(k.getKey()); }
    void discover(Player p,ItemStack stack) {
        String id=plugin.tag(stack);
        if(id.isEmpty())return;
        plugin.milestones.obtained(p,id);
        Template type=Template.by(id);
        if(type!=null && !type.legendary()) {
            var k=Copies.key(plugin,type);
            if(recipes.contains(k) && !p.hasDiscoveredRecipe(k)) p.discoverRecipe(k);
        }
        Gem gem=Gem.parse(id);
        if(gem!=null && Gem.tier(id)<3) {
            var k=key(gem,Gem.tier(id));
            if(!p.hasDiscoveredRecipe(k)) p.discoverRecipe(k);
        }
    }
    @EventHandler public void join(PlayerJoinEvent e) {
        for(ItemStack item:e.getPlayer().getInventory()) discover(e.getPlayer(),item);
    }
    // Only actual player inventory slots count. Guide, trade, crafting and table
    // previews may carry the same metadata as real items.
    @EventHandler(priority=EventPriority.MONITOR)
    public void received(PlayerInventorySlotChangeEvent e) {
        var stack=e.getNewItemStack();
        if(stack==null || !stack.hasItemMeta())return;
        int slot=e.getSlot();
        var inv=e.getPlayer().getInventory();
        if(slot>=0 && slot<inv.getSize() && stack.isSimilar(inv.getItem(slot)))
            discover(e.getPlayer(),stack);
    }

    private boolean dye(ItemStack item) {
        return item!=null && item.getType().name().endsWith("_DYE") &&
            item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(plugin.template);
    }
    @EventHandler public void protect(org.bukkit.event.player.PlayerInteractEntityEvent e) {
        if(dye(e.getPlayer().getInventory().getItem(e.getHand()))) e.setCancelled(true);
    }
    @EventHandler public void protect(org.bukkit.event.player.PlayerInteractEvent e) {
        if(dye(e.getItem()) && e.getAction()==org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            e.setUseItemInHand(Event.Result.DENY);
            if(e.getClickedBlock()!=null && e.getClickedBlock().getType().name().contains("SIGN"))
                e.setUseInteractedBlock(Event.Result.DENY);
        }
    }
    @EventHandler public void protect(org.bukkit.event.block.BlockDispenseEvent e) {
        if(dye(e.getItem())) e.setCancelled(true);
    }
}
