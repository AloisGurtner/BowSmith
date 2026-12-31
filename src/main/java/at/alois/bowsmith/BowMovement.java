package at.alois.bowsmith;

import io.papermc.paper.datacomponent.item.UseEffects;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.*;
import java.util.*;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import static io.papermc.paper.datacomponent.DataComponentTypes.USE_EFFECTS;

/** The client slows input while the bow is in use. Leave player speed and FOV alone. */
final class BowMovement implements Listener {
    private final BowSmith plugin;
    private final NamespacedKey original;

    BowMovement(BowSmith plugin) {
        this.plugin=plugin;
        original=new NamespacedKey(plugin,"original_use_speed");
    }

    boolean apply(ItemStack bow, Sockets sockets) {
        int percent=new Stats(sockets).percent(Gem.Stat.MOVE);
        var saved=bow.getItemMeta().getPersistentDataContainer().get(original,PersistentDataType.FLOAT);
        if(percent==0 && saved==null) return false;
        UseEffects current=bow.getData(USE_EFFECTS);
        float base=saved!=null?saved:(current==null?-1f:current.speedMultiplier());
        float speed=Rules.speed(base,percent);
        if(percent!=0 && saved!=null && current!=null && current.speedMultiplier()==speed) return false;
        if(percent==0) bow.editMeta(m->m.getPersistentDataContainer().remove(original));
        else if(saved==null) bow.editMeta(m->m.getPersistentDataContainer().set(original,PersistentDataType.FLOAT,base));
        if(percent==0 && base<0) bow.resetData(USE_EFFECTS);
        else bow.setData(USE_EFFECTS, UseEffects.useEffects().speedMultiplier(speed)
            .canSprint(current!=null && current.canSprint())
            .interactVibrations(current==null || current.interactVibrations()).build());
        return true;
    }

    void update(Player p,int slot) {
        var inv=p.getInventory();
        if(slot<0 || slot>=inv.getSize()) return;
        var held=inv.getItem(slot);
        if(held==null) return;
        var translated=plugin.translated(held);
        if(translated!=null) { inv.setItem(slot,translated); return; }
        var sockets=plugin.read(held);
        if(sockets==null) return;
        var copy=held.clone();
        boolean changed=apply(copy,sockets);
        if(sockets.identify()) {plugin.write(copy,sockets);changed=true;}
        if(Details.refresh(copy,sockets) || changed) inv.setItem(slot,copy);
    }
    void migrate(Player p) {
        for(int i=0;i<p.getInventory().getSize();i++) update(p,i);
    }
    @EventHandler public void join(PlayerJoinEvent e) { migrate(e.getPlayer()); }
    final Map<UUID,BitSet> pending=new HashMap<>();
    @EventHandler public void quit(PlayerQuitEvent e){pending.remove(e.getPlayer().getUniqueId());}
    @EventHandler public void change(PlayerInventorySlotChangeEvent e) {
        if(!e.getNewItemStack().hasItemMeta()) return;
        int slot=e.getSlot();
        Player p=e.getPlayer();
        if(slot<0 || slot>=p.getInventory().getSize())return;
        Material type=e.getNewItemStack().getType();
        if(type!=Material.BOW && type!=Material.DISC_FRAGMENT_5 && type!=Material.CLOCK && type!=Material.RECOVERY_COMPASS && type!=BowSmith.BASE &&
           type!=Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE && !type.name().endsWith("_DYE"))return;
        var id=p.getUniqueId();
        var existing=pending.get(id);
        if(existing!=null){existing.set(slot);return;}
        var batch=new BitSet();
        batch.set(slot);
        pending.put(id,batch);
        Bukkit.getScheduler().runTask(plugin,()->{
            if(pending.get(id)!=batch)return;
            pending.remove(id);
            if(p.isOnline())batch.stream().forEach(i->update(p,i));
        });
    }
}
