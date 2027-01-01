package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.view.MerchantView;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.persistence.PersistentDataType;
import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.*;
import static net.kyori.adventure.text.format.TextDecoration.ITALIC;

final class Finder implements Listener {
    static final int RANGE=128, USES=128, TICKS=60;
    private final Set<UUID> pending=new HashSet<>();
    private boolean warned;
    private static final String[] ARROWS={"↑","↑→","→","↓→","↓","↓←","←","↑←"};
    private final BowSmith plugin;
    private final NamespacedKey key,remaining;
    private final Set<UUID> cooling=new HashSet<>();

    Finder(BowSmith plugin){
        this.plugin=plugin;
        key=new NamespacedKey(plugin,"geode_finder");
        remaining=new NamespacedKey(plugin,"finder_scans");
    }
    boolean cooling(UUID id){return cooling.contains(id);}
    ItemStack item(){
        var stack=new ItemStack(Material.CLOCK);
        configure(stack);
        return stack;
    }
    private void configure(ItemStack stack){
        stack.editMeta(Damageable.class,m->{
            m.setMaxStackSize(1);
            m.setMaxDamage(USES);
            charges(m,Math.clamp(scans(m),1,USES));
            var cooldown=m.getUseCooldown();
            cooldown.setCooldownGroup(key);
            cooldown.setCooldownSeconds(TICKS/20f);
            m.setUseCooldown(cooldown);
            m.itemName(text("Geode Finder",LIGHT_PURPLE));
            m.setItemModel(null);
            m.setEnchantmentGlintOverride(true);
            Visuals.model(m,"geode_finder");
            m.getPersistentDataContainer().set(key,PersistentDataType.BYTE,(byte)3);
        });
        Details.hideWear(stack);
    }
    int scans(Damageable meta){
        return meta.getPersistentDataContainer().getOrDefault(remaining,PersistentDataType.INTEGER,USES);
    }
    void charges(Damageable meta,int left){
        meta.getPersistentDataContainer().set(remaining,PersistentDataType.INTEGER,left);
        meta.setDamage(USES-left);
        meta.lore(List.of(Details.line("Right-click to locate nearby crystals.",GRAY),Details.line("",GRAY),
            Details.attribute("◎ 128 Blocks · 3s Cooldown",AQUA),
            text("Durability: "+left+" / "+USES,left<=12?RED:GRAY).decoration(ITALIC,false)));
    }
    boolean isFinder(ItemStack stack){
        return stack!=null && (stack.getType()==Material.CLOCK || stack.getType()==Material.RECOVERY_COMPASS) && stack.hasItemMeta()
            && stack.getItemMeta().getPersistentDataContainer().has(key,PersistentDataType.BYTE);
    }
    private boolean current(ItemStack item){
        return item.getType()==Material.CLOCK && item.getItemMeta().hasUseCooldown()
            && item.getPersistentDataContainer().getOrDefault(key,PersistentDataType.BYTE,(byte)0)==3;
    }
    ItemStack migrate(ItemStack legacy){
        if(!isFinder(legacy) || legacy.getAmount()!=1 || current(legacy))return null;
        var updated=new ItemStack(Material.CLOCK);
        updated.setItemMeta(legacy.getItemMeta());
        configure(updated);
        return updated;
    }
    MerchantRecipe trade(){
        var offer=new MerchantRecipe(item(),0,3,true,10,.05f);
        offer.addIngredient(new ItemStack(Material.EMERALD,16));
        offer.addIngredient(new ItemStack(Material.COMPASS));
        return offer;
    }
    // Append on interaction so existing villagers qualify without rerolling their trades.
    @EventHandler(ignoreCancelled=true,priority=EventPriority.HIGH)
    public void interact(PlayerInteractEntityEvent e){
        if(!(e.getRightClicked() instanceof Villager v) || v.getProfession()!=Villager.Profession.FLETCHER
            || v.getVillagerLevel()<3 || !v.isAdult() || v.isTrading())return;
        ensureOffer(v);
    }
    boolean ensureOffer(Villager v){
        var offers=new ArrayList<>(v.getRecipes());
        for(int i=0;i<offers.size();i++){
            var old=offers.get(i);
            if(!isFinder(old.getResult()))continue;
            if(current(old.getResult()))return false;
            var updated=new MerchantRecipe(item(),old.getUses(),old.getMaxUses(),old.hasExperienceReward(),
                old.getVillagerExperience(),old.getPriceMultiplier(),old.getDemand(),old.getSpecialPrice(),old.shouldIgnoreDiscounts());
            updated.setIngredients(old.getIngredients());
            v.setRecipe(i,updated);
            return true;
        }
        offers.add(trade());
        v.setRecipes(offers);
        return true;
    }
    // Vanilla creates multiple trades per level. Wait for the whole batch to finish.
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void acquired(VillagerAcquireTradeEvent e){
        if(!(e.getEntity() instanceof Villager v) || v.getProfession()!=Villager.Profession.FLETCHER
            || !pending.add(v.getUniqueId()))return;
        Bukkit.getScheduler().runTask(plugin,()->{
            pending.remove(v.getUniqueId());
            if(!v.isValid() || v.getProfession()!=Villager.Profession.FLETCHER || v.getVillagerLevel()<3
                || !v.isAdult() || !ensureOffer(v))return;
            if(v.getTrader() instanceof Player p && p.getOpenInventory() instanceof MerchantView view
                && p.equals(view.getMerchant().getTrader()))refresh(view,p,v);
        });
    }
    private void refresh(MerchantView view,Player p,Villager v){
        try{
            try{
                MerchantView.class.getMethod("updateRecipes").invoke(view);
            }catch(NoSuchMethodException olderPaper){
                // Older Paper lacks MerchantView.updateRecipes. Resend the same window's offers.
                var player=p.getClass().getMethod("getHandle").invoke(p);
                var menu=player.getClass().getField("containerMenu").get(player);
                int window=menu.getClass().getField("containerId").getInt(menu);
                var villager=v.getClass().getMethod("getHandle").invoke(v);
                var offers=villager.getClass().getMethod("getOffers").invoke(villager);
                player.getClass().getMethod("sendMerchantOffers",int.class,offers.getClass(),
                    int.class,int.class,boolean.class,boolean.class)
                    .invoke(player,window,offers,v.getVillagerLevel(),v.getVillagerExperience(),true,true);
            }
        }catch(ReflectiveOperationException ex){
            if(!warned)plugin.getLogger().warning("Reopen the Fletcher to see the new trade. Live update failed: "+ex);
            warned=true;
        }
    }
    static String signal(Location from,Location target){
        double x=target.getX()-from.getX(), y=target.getY()-from.getY(), z=target.getZ()-from.getZ();
        double distance=Math.sqrt(x*x+y*y+z*z);
        if(distance<=5)return "Crystal nearby";
        double angle=Math.toDegrees(Math.atan2(-x,z))-from.getYaw();
        String arrow=Math.hypot(x,z)<3?"":ARROWS[Math.floorMod(Math.round(angle/45),8)]+" ";
        String height=y>5?"Above":y< -5?"Below":"Same level";
        return arrow+(distance<10?"<10":"~"+Math.round(distance/10)*10)+" Blocks · "+height;
    }
    @EventHandler(priority=EventPriority.HIGH)
    public void use(PlayerInteractEvent e){
        if(e.getHand()!=EquipmentSlot.HAND || e.useItemInHand()==Event.Result.DENY || !isFinder(e.getItem()))return;
        if(e.getAction()!=Action.RIGHT_CLICK_AIR && e.getAction()!=Action.RIGHT_CLICK_BLOCK)return;
        if(e.getClickedBlock()!=null && (e.getClickedBlock().getType().isInteractable()
            || e.useInteractedBlock()==Event.Result.DENY))return;
        e.setUseItemInHand(Event.Result.DENY);
        Player p=e.getPlayer();
        UUID uuid=p.getUniqueId();
        if(cooling.contains(uuid))return;
        if(p.getWorld().getEnvironment()!=World.Environment.NORMAL){
            p.sendActionBar(text("Overworld only",GRAY));
            return;
        }
        var inv=p.getInventory();
        var held=inv.getItemInMainHand();
        if(!isFinder(held))return;
        if(!current(held)){
            // A legacy stack can hold multiple finders. Never overwrite the extras.
            if(held.getAmount()>1){
                int free=inv.firstEmpty();
                if(free<0){p.sendActionBar(text("Inventory full",GRAY));return;}
                inv.setItem(free,held.asQuantity(held.getAmount()-1));
                held=held.asQuantity(1);
            }
            if(held.getType()==Material.CLOCK)configure(held);
            else held=migrate(held);
            inv.setItemInMainHand(held);
        }
        cooling.add(uuid);
        Bukkit.getScheduler().runTaskLater(plugin,()->cooling.remove(uuid),TICKS);
        p.setCooldown(held,TICKS);
        if(p.getGameMode()!=GameMode.CREATIVE){
            var meta=(Damageable)held.getItemMeta();
            if(scans(meta)<=1){
                inv.setItemInMainHand(null);
                Audio.local(p,"entity.item.break",.55,1);
            }else{
                charges(meta,scans(meta)-1);
                held.setItemMeta(meta);
                Details.hideWear(held);
                inv.setItemInMainHand(held);
            }
        }
        var from=p.getLocation();
        var core=plugin.geodes.nearest(from,RANGE,false);
        if(core==null){
            p.sendActionBar(text("No crystals nearby",GRAY));
            Audio.local(p,"block.note_block.hat",.3,.7);
            return;
        }
        plugin.milestones.grant(p,Milestones.Goal.SENSE);
        var target=core.getLocation().add(.5,.5,.5);
        p.sendActionBar(text(signal(from,target),LIGHT_PURPLE));
        Audio.local(p,"block.amethyst_block.hit",.55,.7+1.2*(1-from.distance(target)/RANGE));
    }
}
