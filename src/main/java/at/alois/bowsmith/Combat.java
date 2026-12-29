package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.inventory.ItemStack;
import static at.alois.bowsmith.Gem.Stat.*;
import static at.alois.bowsmith.Template.*;

final class Combat implements Listener {
    final BowSmith plugin;
    final Flight flight=new Flight(this);
    final Experience xp;
    final Reaper reaper;
    final Effects effects;
    record Draw(int used) {}
    final Map<UUID,Draw> drawing=new HashMap<>();
    final Map<UUID,Integer> cooldown=new HashMap<>(),voidCooldown=new HashMap<>(),silentShot=new HashMap<>();
    record Quiet(UUID shooter,int until) {}
    final Map<UUID,Quiet> calm=new HashMap<>();
    Combat(BowSmith plugin){
        this.plugin=plugin;
        xp=new Experience(plugin);
        reaper=new Reaper(this);
        effects=new Effects(plugin,this);
        for(Listener listener:List.of(xp,effects,flight)) Bukkit.getPluginManager().registerEvents(listener,plugin);
        Bukkit.getScheduler().runTaskTimer(plugin,this::tick,1L,1L);
    }
    final Set<UUID> charging=new HashSet<>();
    void clearBar(Player p){
        if(charging.remove(p.getUniqueId()))p.sendActionBar(net.kyori.adventure.text.Component.empty());
    }
    void close(){ flight.shots.clear(); Bukkit.getOnlinePlayers().forEach(this::clearBar); }
    void tick(){
        int now=Bukkit.getCurrentTick();
        for(Player p:Bukkit.getOnlinePlayers()){
            UUID id=p.getUniqueId();
            var sockets=p.hasActiveItem()?plugin.read(p.getActiveItem()):null;
            if(sockets==null) { drawing.remove(id);clearBar(p);continue; }
            var s=new Stats(sockets);
            int used=p.getActiveItemUsedTime();
            drawing.put(id,new Draw(used));
            int full=20;
            int remaining=(s.lv(VOID)>0?voidCooldown:cooldown).getOrDefault(id,0)-now;
            var bar=Charge.display(s,used-full,remaining,s.lv(REAPER)>0?reaper.status(p,sockets):"");
            if(bar!=null){charging.add(id);p.sendActionBar(bar);}else clearBar(p);
            boolean shortReady=used==full+s.chargeTicks(HOUR) && s.lv(HOUR)>0;
            boolean longReady=(used==full+s.chargeTicks(SONIC) || (remaining==0 && now>0 && used>full+s.chargeTicks(SONIC))) && (s.lv(VOID)>0 || s.lv(SONIC)>0) && remaining<=0;
            Audio.draw(p,s,used-full,remaining,shortReady,longReady);
            if(shortReady || longReady) {
                p.spawnParticle(Particle.WAX_ON,p.getEyeLocation().add(p.getEyeLocation().getDirection()),8,.1,.1,.1,.02);
            }
        }
        flight.tick();effects.tick();reaper.tick();
        if(now%100==0) {
            xp.clean(now);
            silentShot.values().removeIf(t->t<now);
            voidCooldown.values().removeIf(t->t<now);
            cooldown.values().removeIf(t->t<now);
            calm.values().removeIf(t->t.until<now);
        }
    }

    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void shoot(EntityShootBowEvent e) {
        if(!(e.getEntity() instanceof Player p)||!(e.getProjectile() instanceof AbstractArrow a))return;
        var sockets=plugin.read(e.getBow());
        if(sockets==null)return;
        var stats=new Stats(sockets);
        var id=p.getUniqueId();
        clearBar(p);
        var last=drawing.remove(id);
        int used=p.getActiveItemUsedTime();
        if(used<=0 && last!=null) used=last.used();
        double force=e.getForce();
        int extra=force>=.999 ? Math.max(0,used-20) : 0;
        int now=Bukkit.getCurrentTick();
        boolean sonic=stats.ready(SONIC,extra) && cooldown.getOrDefault(id,0)<=now;
        boolean vortex=stats.ready(VOID,extra) && voidCooldown.getOrDefault(id,0)<=now;
        int gold=0;
        for(ItemStack item:p.getInventory().getArmorContents())
            if(item!=null && item.getType().name().startsWith("GOLDEN_"))gold++;
        double bonus=Ballistics.gold(stats.lv(GOLD),gold)+stats.hourBonus(extra);
        Shot s=new Shot(p,a,stats,bonus,sonic,vortex);
        s.force=force;
        if(stats.lv(GOLD)>0)s.gold=gold;
        flight.aim(p,a,s);
        double speed=stats.factor(SPEED);
        a.setVelocity(a.getVelocity().multiply(speed));
        a.setDamage(a.getDamage()/speed);
        if(stats.lv(PIERCE)>0) a.setPierceLevel(Ballistics.pierces(stats.lv(PIERCE)));
        flight.register(a,s);
        if(s.quiet()) {
            silentShot.put(id,now+2);
            Bukkit.getScheduler().runTask(plugin,()->{
                if(!e.isCancelled()) for(var viewer:s.start.getWorld().getNearbyPlayers(s.start,32))
                    viewer.stopSound(Sound.ENTITY_ARROW_SHOOT,SoundCategory.PLAYERS);
            });
        }
        if(plugin.debug.contains(id)) p.sendMessage(String.format(Locale.US,"Draw %.0f%% (%d/%d ticks) | Speed %.2f | Charge %.2fs | Bonus %.1f%%",
            force*100,used,20,a.getVelocity().length(),extra/20.,bonus*100));
    }

    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void commit(EntityShootBowEvent e) {
        Shot s=flight.get(e.getProjectile());
        if(s==null || !(e.getEntity() instanceof Player p))return;
        if(s.voidShot)voidCooldown.put(s.owner,Bukkit.getCurrentTick()+80);
        if(s.sonic) {
            cooldown.put(s.owner,Bukkit.getCurrentTick()+Ballistics.sonicCooldown(s.lv(SONIC)));

        }
        Audio.release(p,s);
        if(e.getProjectile() instanceof AbstractArrow main)reaper.launch(p,main,s);
    }

    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void damage(EntityDamageByEntityEvent e) {
        Shot s=flight.get(e.getDamager());
        if(s==null)return;
        var t=e.getEntity();
        if(s.hits.contains(t.getUniqueId())) {e.setCancelled(true);return;}
        if(!s.sonic && s.lv(PIERCE)>0 && t instanceof Player p && Effects.front(p,e.getDamager().getVelocity())) {
            e.setDamage(0);return;
        }
        double factor=s.multiplier(t.getY())*(t.getUniqueId().equals(s.halfShield)?.5:1);
        if(s.lv(HEAVY)>0 && plugin.debug.contains(s.owner) && s.player()!=null)
            s.player().sendMessage(String.format(Locale.US,"Heavy Impact • %.1f blocks down • +%.1f%%",
                Math.max(0,s.peakY-t.getY()),100*Ballistics.heavy(s.lv(HEAVY),s.peakY-t.getY())));
        if(factor!=1)e.setDamage(e.getDamage()*factor);
        var block=EntityDamageEvent.DamageModifier.BLOCKING;
        if(s.sonic && e.isApplicable(block) && e.getDamage(block)<0)e.setDamage(block,0);
        var armor=EntityDamageEvent.DamageModifier.ARMOR;
        if(s.stats.percent(ARMOR)>0 && e.isApplicable(armor) && e.getDamage(armor)<0)
            e.setDamage(armor,s.stats.armor(e.getDamage(armor)));
    }

    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void hit(EntityDamageByEntityEvent e) {
        LivingEntity t=e.getEntity() instanceof EnderDragonPart part?part.getParent():
            e.getEntity() instanceof LivingEntity living?living:null;
        if(t==null)return;
        Shot direct=flight.get(e.getDamager());
        Shot s=direct==null?effects.secondary.get(t.getUniqueId()):direct;
        if(s==null || s.player()==null)return;
        var p=s.player();
        if(direct!=null) {
            if(!s.hits.add(t.getUniqueId()))return;
            if(s.lv(PIERCE)>0 && ++s.passes<=Ballistics.pierces(s.lv(PIERCE)))
                s.retained*=Ballistics.retain(Ballistics.keep(s.lv(PIERCE)),s.power());
        }
        if(e.getFinalDamage()<=0)return;
        xp.hit(e,p,t,s.stats.slots);
        if(direct==null && effects.shards.contains(t.getUniqueId())) effects.apply(s,t,true);
        if(direct!=null) {
            Audio.hit(s,t.getLocation(),t.getY());
            effects.apply(s,t,false);
            if(s.quiet() && t instanceof Mob mob && !Experience.boss(t)) {
                double range=mob.getAttribute(org.bukkit.attribute.Attribute.FOLLOW_RANGE)==null?16:
                    mob.getAttribute(org.bukkit.attribute.Attribute.FOLLOW_RANGE).getValue();
                if(t.getWorld()==p.getWorld() && t.getLocation().distance(p.getLocation())>range*(.95-.15*s.lv(SILENCE))) {
                    calm.put(mob.getUniqueId(),new Quiet(p.getUniqueId(),Bukkit.getCurrentTick()+60));
                    Bukkit.getScheduler().runTask(plugin,()->{if(p.equals(mob.getTarget()))mob.setTarget(null);});
                }
            }
        }
        if(plugin.debug.contains(p.getUniqueId())) p.sendMessage(String.format(Locale.US,"Hit • %.2f HP",e.getFinalDamage()));
    }

    @EventHandler(ignoreCancelled=true)
    public void knock(io.papermc.paper.event.entity.EntityKnockbackEvent e) {
        if(e instanceof com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent hit) {
            Shot s=flight.get(hit.getHitBy());
            if(s!=null && s.stats.percent(PUSH)!=0)e.setKnockback(e.getKnockback().multiply(s.stats.factor(PUSH)));
        }
    }
    @EventHandler(ignoreCancelled=true) public void target(EntityTargetLivingEntityEvent e){
        var quiet=calm.get(e.getEntity().getUniqueId());
        if(quiet!=null && e.getTarget() instanceof Player player && quiet.shooter.equals(player.getUniqueId()) && quiet.until>Bukkit.getCurrentTick())
            e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled=true) public void vibration(GenericGameEvent e) {
        if(e.isAsynchronous() || e.getEntity()==null)return;
        var event=e.getEvent();
        if(event!=GameEvent.PROJECTILE_LAND && event!=GameEvent.PROJECTILE_SHOOT &&
            event!=GameEvent.ITEM_INTERACT_START && event!=GameEvent.ITEM_INTERACT_FINISH)return;
        var shot=flight.get(e.getEntity());
        if(shot!=null && shot.quiet()) e.setCancelled(true);
        if(e.getEntity() instanceof Player p) {
            var s=plugin.read(p.hasActiveItem()?p.getActiveItem():p.getInventory().getItemInMainHand());
            if((s!=null && s.level(SILENCE)>0)||silentShot.getOrDefault(p.getUniqueId(),-1)>=Bukkit.getCurrentTick())
                e.setCancelled(true);
        }
    }
    @EventHandler public void quit(PlayerQuitEvent e){charging.remove(e.getPlayer().getUniqueId());drawing.remove(e.getPlayer().getUniqueId());plugin.debug.remove(e.getPlayer().getUniqueId());}
}
