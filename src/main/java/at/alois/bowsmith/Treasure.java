package at.alois.bowsmith;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.*;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.nio.file.Files;
import org.bukkit.event.*;
import org.bukkit.event.world.LootGenerateEvent;
import io.papermc.paper.event.block.VaultChangeStateEvent;
import static at.alois.bowsmith.Template.*;

final class Treasure implements Listener {
    final BowSmith plugin;
    private final double[] rates=new double[Template.values().length];
    Treasure(BowSmith plugin){this.plugin=plugin;refresh();}
    void refresh(){
        for(var t:values())rates[t.ordinal()]=compute(t);
    }
    void migrate(){
        var file=new File(plugin.getDataFolder(),"config.yml");
        if(!file.isFile())return;
        try{
            var cfg=new YamlConfiguration();
            cfg.load(file);
            boolean changed=false;
            for(var t:values()){
                String k="treasure."+t.key();
                // Only replace old stock rates once. A manual override always wins afterwards.
                double previous=cfg.getDouble(k+".percent",-1);
                boolean stock=previous==t.oldPercent || (t.legendary() && previous==t.oldPercent/2);
                if(!cfg.contains(k+".target") && !cfg.contains(k+".rolls") && stock)
                    cfg.set(k+".percent",null);
                if(!cfg.contains(k+".target")){cfg.set(k+".target",t.target);changed=true;}
                if(!cfg.contains(k+".rolls")){cfg.set(k+".rolls",t.rolls);changed=true;}
                if(cfg.contains(k+".containers")){
                    cfg.set(k+".containers",null);
                    changed=true;
                }
            }
            if(changed){
                var backup=Files.createTempFile(file.getParentFile().toPath(),"config-before-054-", ".yml.bak");
                Files.copy(file.toPath(),backup,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                cfg.save(file);
                plugin.reloadConfig();
                plugin.getLogger().info("Migrated chest rates. Old config saved in "+backup.getFileName());
            }
        }catch(Exception ex){plugin.getLogger().warning("Could not migrate chest rates: "+ex.getMessage());}
        refresh();
    }
    double percent(Template t){return rates[t.ordinal()];}
    private double compute(Template t){
        var cfg=plugin.getConfig();
        String key="treasure."+t.key();
        double direct=cfg.getDouble(key+".percent",Double.NaN);
        if(Double.isFinite(direct))return Math.clamp(direct,0,100);
        double target=cfg.getDouble(key+".target",t.target);
        int rolls=cfg.getInt(key+".rolls",t.rolls);
        return 100*Template.perChest(Double.isFinite(target)?target:t.target,rolls);
    }
    boolean roll(Template t){
        return plugin.admin.on(Admin.Switch.LOOT) && plugin.admin.allowed(t) && ThreadLocalRandom.current().nextDouble(100)<percent(t);
    }
    void debug(Location loc,String message){
        if(plugin.debug.isEmpty())return;
        for(var id:plugin.debug){
            Player p=Bukkit.getPlayer(id);
            if(p!=null && p.getWorld()==loc.getWorld() && p.getLocation().distanceSquared(loc)<4096)
                p.sendMessage("Loot • "+message);
        }
    }
    void add(LootGenerateEvent e,Template t){
        boolean win=roll(t);
        if(win) {
            var items=e.getLoot();
            // The vanilla shuffle discards excess stacks. Make space by merging like stacks first.
            if(items.size()>=27) compact(items);
            items.add(plugin.item(t.id()));
        }
        debug(e.getLootContext().getLocation(),e.getLootTable().getKey()+" → "+t.name+" "+String.format(Locale.ROOT,"%.2f",percent(t))+"% "+(win?"added":"miss"));
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void fish(org.bukkit.event.player.PlayerFishEvent e){
        if(e.getState()!=org.bukkit.event.player.PlayerFishEvent.State.CAUGHT_FISH
            || !(e.getCaught() instanceof org.bukkit.entity.Item caught)
            || caught.getItemStack().getType()!=Material.ENCHANTED_BOOK
            || !plugin.admin.on(Admin.Switch.FISHING) || !plugin.admin.allowed(HOOK)
            || ThreadLocalRandom.current().nextDouble(100)>=percent(HOOK))return;
        Player p=e.getPlayer();
        p.getWorld().dropItem(p.getLocation(),plugin.item(HOOK.id())).setPickupDelay(0);
    }
    static void compact(List<org.bukkit.inventory.ItemStack> items){
        for(int i=0;i<items.size();i++){
            var stack=items.get(i);
            if(stack==null || stack.isEmpty())continue;
            for(int j=items.size()-1;j>i && stack.getAmount()<stack.getMaxStackSize();j--){
                var other=items.get(j);
                if(other==null || !stack.isSimilar(other))continue;
                int n=Math.min(stack.getMaxStackSize()-stack.getAmount(),other.getAmount());
                stack.setAmount(stack.getAmount()+n);
                if(n==other.getAmount())items.remove(j);
                else other.setAmount(other.getAmount()-n);
            }
        }
    }
    boolean ship(Location loc){
        for(var frame:loc.getWorld().getNearbyEntitiesByType(ItemFrame.class,loc,5))
            if(frame.getItem().getType()==Material.ELYTRA) return true;
        int count=0;
        for(int x=-5;x<=5;x++) for(int z=-5;z<=5;z++) for(int y=-2;y<=3;y++){
            var at=loc.clone().add(x,y,z);
            if(at.getWorld().isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4) &&
               at.getBlock().getType()==Material.OBSIDIAN && ++count>=2) return true;
        }
        return false;
    }
    static List<Template> tables(String key,boolean ship){
        if(key.startsWith("chests/village/village_"))return List.of(IRON);
        if(key.startsWith("chests/trial_chambers/"))return List.of(GUST);
        return switch(key){
            case "chests/abandoned_camp_common_chest","chests/abandoned_camp_secret_chest",
                 "barrels/abandoned_camp_barrel" -> List.of(SIGNAL);
            case "chests/underwater_ruin_big","chests/underwater_ruin_small" -> List.of(TIDAL);
            case "chests/shipwreck_treasure","chests/shipwreck_map","chests/shipwreck_supply" -> List.of(SHATTER);
            case "chests/desert_pyramid" -> List.of(HOUR);
            case "chests/jungle_temple" -> List.of(CURSE);
            case "chests/igloo_chest" -> List.of(FROST);
            case "chests/pillager_outpost" -> List.of(PIERCE);
            case "chests/woodland_mansion" -> List.of(SIEGE);
            case "chests/abandoned_mineshaft" -> List.of(RICO);
            case "chests/ancient_city","chests/ancient_city_ice_box" -> List.of(SILENCE,SONIC);
            case "chests/stronghold_library","chests/stronghold_corridor","chests/stronghold_crossing" -> List.of(SEEK);
            case "chests/ruined_portal" -> List.of(PHASE);
            case "chests/nether_bridge" -> List.of(HARVEST,REAPER);
            case "chests/bastion_bridge","chests/bastion_other","chests/bastion_treasure","chests/bastion_hoglin_stable" -> List.of(GOLD);
            case "chests/end_city_treasure" -> List.of(ship?HEAVY:LEV,VOID);
            default -> List.of();
        };
    }
    @EventHandler(ignoreCancelled=true,priority=EventPriority.HIGHEST)
    public void loot(LootGenerateEvent e){
        var k=e.getLootTable().getKey();
        var loc=e.getLootContext().getLocation();
        if(!k.getNamespace().equals("minecraft")){ debug(loc,k+" • custom table");return; }
        // Vault rewards are handled by the state change, never roll twice.
        if(k.getKey().startsWith("chests/trial_chambers/reward") && loc.getBlock().getType()==Material.VAULT)return;
        var entries=tables(k.getKey(),k.getKey().equals("chests/end_city_treasure") && ship(loc));
        if(entries.isEmpty())debug(loc,k+" • no matching template");
        for(var t:entries)add(e,t);
    }
    @EventHandler(ignoreCancelled=true,priority=EventPriority.MONITOR)
    public void unlock(VaultChangeStateEvent e){
        if(!e.getNewState().name().equals("UNLOCKING"))return;
        boolean win=roll(GUST);
        debug(e.getBlock().getLocation(),"Vault → Gust "+String.format(Locale.ROOT,"%.2f",percent(GUST))+"% "+(win?"added":"miss"));
        if(!win)return;
        var loc=e.getBlock().getLocation().add(.5,1.2,.5);
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!e.isCancelled()) loc.getWorld().dropItemNaturally(loc,plugin.item(GUST.id()));
        });
    }
}
