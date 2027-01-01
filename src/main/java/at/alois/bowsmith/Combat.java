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
    final Extras extras=new Extras(this);
    static final class Draw {
        final String raw;
        final Stats stats;
        int used, lastSent, progress, seconds, voidSeconds;
        String spirits;
        Draw(String raw,Sockets slots,Admin admin){this.raw=raw;stats=new Stats(slots,admin==null?Tuning.DEFAULT:admin.tuning);}
        static Draw reuse(Draw previous,String raw){return reuse(previous,raw,null);}
        static Draw reuse(Draw previous,String raw,Admin admin){
            if(raw==null)return null;
            if(previous!=null && raw.equals(previous.raw))return previous;
            var slots=BowSmith.decode(raw);
            if(admin!=null)slots=admin.active(slots);
            return slots==null?null:new Draw(raw,slots,admin);
        }
        // Keep the action bar alive, but avoid rebuilding unchanged percentages and timers.
        boolean refresh(int now,int extra,int remaining,String text){
            return refresh(now,extra,remaining,0,text);
        }
        boolean refresh(int now,int extra,int remaining,int vortex,String text){
            int voidTime=(Math.max(0,vortex)+19)/20;
            int ticks=Math.max(Math.max(stats.activeCharge(HOUR),stats.activeCharge(IRON)),
                Math.max(stats.activeCharge(SONIC),stats.activeCharge(VOID)));
            int next=Math.clamp(extra,stats.lv(IRON)>0?-20:0,ticks), countdown=(Math.max(0,remaining)+19)/20;
            if(now-lastSent<20 && next==progress && seconds==countdown && voidSeconds==voidTime && text.equals(spirits))return false;
            lastSent=now;progress=next;seconds=countdown;voidSeconds=voidTime;spirits=text;
            return true;
        }
    }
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
    private static final Particle.DustOptions READY=new Particle.DustOptions(Color.fromRGB(0xFFD676),.45f);
    static Location readyPoint(Location eye,int side){
        // Camera-relative so a steep pitch never puts the cue back on the crosshair.
        return eye.clone().add(eye.getDirection().multiply(1.25)).add(Reaper.offset(eye,.30*side,-.14));
    }
    private static void readyCue(Player p){
        var eye=p.getEyeLocation();
        for(int side=-1;side<=1;side+=2)
            p.spawnParticle(Particle.DUST,readyPoint(eye,side),1,0,0,0,0,READY);
    }
    void clearBar(Player p){
        if(charging.remove(p.getUniqueId()))p.sendActionBar(net.kyori.adventure.text.Component.empty());
    }
    void close(){ staged.clear(); flight.shots.clear(); drawing.clear(); Bukkit.getOnlinePlayers().forEach(this::clearBar); }
    void tick(){
        int now=Bukkit.getCurrentTick();
        for(Player p:Bukkit.getOnlinePlayers()){
            UUID id=p.getUniqueId();
            var old=drawing.get(id);
            var draw=p.hasActiveItem()?Draw.reuse(old,plugin.bowData(p.getActiveItem()),plugin.admin):null;
            if(draw==null) { drawing.remove(id);clearBar(p);continue; }
            if(draw!=old)drawing.put(id,draw);
            var s=draw.stats;
            int used=draw.used=p.getActiveItemUsedTime();
            int full=20;
            int remaining=s.lv(SONIC)>0?cooldown.getOrDefault(id,0)-now:-1;
            int vortex=s.lv(VOID)>0?voidCooldown.getOrDefault(id,0)-now:-1;
            String spirits=s.lv(REAPER)>0?reaper.status(p,s.slots):"";
            if(draw.refresh(now,used-full,remaining,vortex,spirits)){
                var bar=Charge.display(s,used-full,remaining,vortex,spirits);
                if(bar!=null){charging.add(id);p.sendActionBar(bar);}else clearBar(p);
            }
            int extra=used-full;
            boolean shortReady=s.justReady(HOUR,extra,-1)||s.justReady(IRON,extra,-1);
            boolean longReady=s.justReady(SONIC,extra,remaining)||s.justReady(VOID,extra,vortex);
            Audio.draw(p,s,used-full,remaining,shortReady,longReady);
            if(shortReady || longReady)readyCue(p);
        }
        flight.tick();effects.tick();extras.tick(now);reaper.tick();
        if(now%100==0) {
            xp.clean(now);
            silentShot.values().removeIf(t->t<now);
            voidCooldown.values().removeIf(t->t<now);
            cooldown.values().removeIf(t->t<now);
            calm.values().removeIf(t->t.until<now);
        }
    }

    // Keep the original projectile identity until later listeners have had their say.
    private final Map<EntityShootBowEvent,UUID> staged=new IdentityHashMap<>();
    void stage(EntityShootBowEvent event,AbstractArrow arrow,Shot shot){
        staged.put(event,arrow.getUniqueId());
        flight.register(arrow,shot);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void shoot(EntityShootBowEvent e) {
        if(!(e.getEntity() instanceof Player p)||!(e.getProjectile() instanceof AbstractArrow a))return;
        String data=plugin.bowData(e.getBow());
        var sockets=plugin.admin.active(BowSmith.decode(data));
        if(sockets==null)return;
        var stats=new Stats(sockets,plugin.admin.tuning);
        var id=p.getUniqueId();
        clearBar(p);
        var last=drawing.remove(id);
        int used=p.getActiveItemUsedTime();
        if(used<=0 && last!=null && last.raw.equals(data)) used=last.used;
        double force=e.getForce();
        int extra=force>=.999 ? Math.max(0,used-20) : 0;
        int now=Bukkit.getCurrentTick();
        boolean sonic=stats.ready(SONIC,extra) && cooldown.getOrDefault(id,0)<=now;
        boolean vortex=stats.ready(VOID,extra) && voidCooldown.getOrDefault(id,0)<=now;
        var gold=stats.lv(GOLD)>0?Gilded.worn(p.getInventory().getArmorContents()):Gilded.NONE;
        double bonus=gold.bonus(stats.lv(GOLD))*stats.tuning.factor(GOLD)+stats.hourBonus(extra)+stats.ironBonus(used);
        Shot s=new Shot(p,a,stats,bonus,sonic,vortex);
        s.force=force;
        s.gold=gold.pieces()+gold.trims();
        double speed=stats.factor(SPEED);
        a.setVelocity(a.getVelocity().multiply(speed));
        a.setDamage(a.getDamage()/speed);
        if(stats.lv(PIERCE)>0) a.setPierceLevel(Ballistics.pierces(stats.lv(PIERCE)));
        stage(e,a,s);
        if(plugin.debug.contains(id)) p.sendMessage(String.format(Locale.US,"Draw %.0f%% (%d/%d ticks) | Speed %.2f | Charge %.2fs | Bonus %.1f%%",
            force*100,used,20,a.getVelocity().length(),extra/20.,bonus*100));
    }

    @EventHandler(priority=EventPriority.MONITOR)
    public void commit(EntityShootBowEvent e) {
        UUID original=staged.remove(e);
        if(original==null)return;
        if(e.isCancelled() || !original.equals(e.getProjectile().getUniqueId())){
            flight.shots.remove(original);
            return;
        }
        Shot s=flight.get(e.getProjectile());
        if(s==null || !(e.getEntity() instanceof Player p))return;
        if(s.quiet()){
            silentShot.put(s.owner,Bukkit.getCurrentTick()+2);
            Bukkit.getScheduler().runTask(plugin,()->{
                if(s.start.isWorldLoaded())for(var viewer:s.start.getWorld().getNearbyPlayers(s.start,32))
                    viewer.stopSound(Sound.ENTITY_ARROW_SHOOT,SoundCategory.PLAYERS);
            });
        }
        if(s.voidShot)voidCooldown.put(s.owner,Bukkit.getCurrentTick()+80);
        if(s.sonic) {
            cooldown.put(s.owner,Bukkit.getCurrentTick()+Ballistics.sonicCooldown(s.lv(SONIC)));

        }
        if(s.stats.slots.count()==4)plugin.milestones.equipped(p,s.stats.slots,false);
        Audio.release(p,s);
        if(e.getProjectile() instanceof AbstractArrow main)reaper.launch(p,main,s,e.getBow()==null?0:e.getBow().getEnchantmentLevel(org.bukkit.enchantments.Enchantment.POWER));
    }

    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void damage(EntityDamageByEntityEvent e) {
        Shot s=flight.get(e.getDamager());
        if(s==null)return;
        var t=e.getEntity();
        if(s.blocked(t) || (t instanceof Player victim && plugin.admin.protectedTarget(s.player(),victim))) {e.setCancelled(true);return;}
        if(!s.sonic && s.lv(PIERCE)>0 && t instanceof Player p && Effects.front(p,e.getDamager().getVelocity())) {
            e.setDamage(0);return;
        }
        double factor=s.multiplier(t.getY(),s.stats.windMax()>0?s.horizontal(t.getLocation()):0)*(s.siege==null?1:s.siege.damage(t.getUniqueId()));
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
        if(s==null)return;
        if(s.skeleton){
            if(e.getFinalDamage()>0 && s.hits.add(t.getUniqueId()))effects.apply(s,t,false);
            return;
        }
        if(s.player()==null)return;
        var p=s.player();
        if(direct!=null) {
            if(!s.hits.add(t.getUniqueId()))return;
            if(s.lv(PIERCE)>0 && ++s.passes<=Ballistics.pierces(s.lv(PIERCE)))
                s.retained*=s.retention(PIERCE,Ballistics.retain(Ballistics.keep(s.lv(PIERCE)),s.power()));
        }
        if(e.getFinalDamage()<=0)return;
        xp.hit(e,p,t,s.stats.slots);
        if(direct==null && effects.shards.contains(t.getUniqueId())) {
            effects.apply(s,t,true);
            if(t instanceof Mob && !p.hasLineOfSight(t))plugin.milestones.grant(p,Milestones.Goal.CORNER);
        }
        if(direct!=null) {
            extras.impact(s,t);
            Audio.hit(s,t.getLocation(),t.getY());
            effects.apply(s,t,false);
            if(s.quiet() && t instanceof Mob mob && !Experience.boss(t)) {
                double range=mob.getAttribute(org.bukkit.attribute.Attribute.FOLLOW_RANGE)==null?16:
                    mob.getAttribute(org.bukkit.attribute.Attribute.FOLLOW_RANGE).getValue();
                if(t.getWorld()==p.getWorld() && t.getLocation().distance(p.getLocation())>range*Math.max(0,1-(.05+.15*s.lv(SILENCE))*s.scale(SILENCE))) {
                    calm.put(mob.getUniqueId(),new Quiet(p.getUniqueId(),Bukkit.getCurrentTick()+60));
                    Bukkit.getScheduler().runTask(plugin,()->{if(p.equals(mob.getTarget()))mob.setTarget(null);});
                }
            }
        }
        if(plugin.debug.contains(p.getUniqueId())) p.sendMessage(String.format(Locale.US,"Hit • %.2f HP",e.getFinalDamage()));
    }

    @EventHandler(ignoreCancelled=true,priority=EventPriority.HIGH)
    public void defend(EntityDamageByEntityEvent e){
        if(e.getEntity() instanceof Player p && switch(e.getCause()){
            case ENTITY_ATTACK,ENTITY_SWEEP_ATTACK,PROJECTILE -> true;
            default -> false;
        }){
            double reduction=extras.guard(p,false);
            if(reduction>0)e.setDamage(e.getDamage()*(1-reduction));
        }
    }
    @EventHandler(ignoreCancelled=true)
    public void knock(io.papermc.paper.event.entity.EntityKnockbackEvent e) {
        if(e instanceof com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent hit) {
            Shot s=flight.get(hit.getHitBy());
            if(s!=null && s.stats.percent(PUSH)!=0)e.setKnockback(e.getKnockback().multiply(s.stats.factor(PUSH)));
        }
        if(e.getEntity() instanceof Player p){
            double reduction=extras.guard(p,true);
            if(reduction>0)e.setKnockback(e.getKnockback().multiply(1-reduction));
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
            if((s!=null && plugin.admin.allowed(SILENCE) && s.level(SILENCE)>0)||silentShot.getOrDefault(p.getUniqueId(),-1)>=Bukkit.getCurrentTick())
                e.setCancelled(true);
        }
    }
    @EventHandler public void quit(PlayerQuitEvent e){charging.remove(e.getPlayer().getUniqueId());drawing.remove(e.getPlayer().getUniqueId());plugin.debug.remove(e.getPlayer().getUniqueId());}
}
