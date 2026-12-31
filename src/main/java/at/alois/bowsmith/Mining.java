package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.player.*;

final class Mining implements Listener {
    private final Geodes geodes;
    private final NamespacedKey key;
    private record Dig(Block block,Material tool) {}
    private final Map<UUID,Dig> active=new HashMap<>();

    Mining(BowSmith plugin,Geodes geodes) {
        this.geodes=geodes;
        key=new NamespacedKey(plugin,"crystal_mining");
        Bukkit.getScheduler().runTaskTimer(plugin,this::check,1,1);
    }
    private void stop(Player p) {
        if(active.remove(p.getUniqueId())==null) return;
        var attr=p.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if(attr!=null && attr.getModifier(key)!=null) attr.removeModifier(key);
    }
    void close() {
        for(Player p:Bukkit.getOnlinePlayers()) stop(p);
        active.clear();
    }
    private void check() {
        if(active.isEmpty())return;
        for(UUID id:List.copyOf(active.keySet())) {
            Player p=Bukkit.getPlayer(id);
            if(p==null) {active.remove(id);continue;}
            Dig d=active.get(id);
            if(d==null) continue;
            if(p.isDead() || p.getGameMode()!=GameMode.SURVIVAL ||
                p.getInventory().getItemInMainHand().getType()!=d.tool() ||
                !d.block().equals(p.getTargetBlockExact(7)) || geodes.node(d.block())==null)
                stop(p);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void start(BlockDamageEvent e) {
        Player p=e.getPlayer();
        stop(p);
        if(p.getGameMode()==GameMode.CREATIVE || geodes.node(e.getBlock())==null) return;
        var tool=p.getInventory().getItemInMainHand().getType();
        int ticks=Rules.miningTicks(tool.name());
        // Unsupported tools use the normal break animation and destroy the node.
        if(ticks==0 || p.getGameMode()!=GameMode.SURVIVAL)return;
        var attr=p.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if(attr==null) {e.setCancelled(true);return;}
        e.setInstaBreak(false);
        // New and legacy nodes have different hardness. Normalize the actual
        // progress per tick before installing the temporary speed modifier.
        double speed=e.getBlock().getBreakSpeed(p);
        if(speed<=0 || !Double.isFinite(speed)){e.setCancelled(true);return;}
        var modifier=new AttributeModifier(key,Math.min(1,1.0/(ticks*speed))-1,AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        attr.addTransientModifier(modifier);
        active.put(p.getUniqueId(),new Dig(e.getBlock(),tool));
    }
    @EventHandler(priority=EventPriority.LOWEST)
    public void finish(BlockBreakEvent e) {
        Player p=e.getPlayer();
        Dig d=active.get(p.getUniqueId());
        stop(p);
        if(p.getGameMode()==GameMode.CREATIVE || geodes.node(e.getBlock())==null) return;
        // A tool swap must not grant a gem after a quick bare-hand break.
        if(p.getGameMode()!=GameMode.SURVIVAL || d==null || !d.block().equals(e.getBlock()) ||
            p.getInventory().getItemInMainHand().getType()!=d.tool()) e.setDropItems(false);
    }
    @EventHandler public void abort(BlockDamageAbortEvent e) {stop(e.getPlayer());}
    @EventHandler public void quit(PlayerQuitEvent e) {stop(e.getPlayer());}
    @EventHandler public void change(PlayerItemHeldEvent e) {stop(e.getPlayer());}
    @EventHandler public void swap(PlayerSwapHandItemsEvent e) {stop(e.getPlayer());}
    @EventHandler public void changeWorld(PlayerChangedWorldEvent e) {stop(e.getPlayer());}
}
