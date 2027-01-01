package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;

import org.bukkit.potion.*;

import static at.alois.bowsmith.Template.*;

final class Experience implements Listener {
    final BowSmith plugin;
    final Budget budget;
    final Progress progress=new Progress();
    record Credit(UUID player,Sockets bow,UUID direct,boolean xp,int tick){}
    record Boss(UUID entity,UUID player){}
    record Share(double hp,Sockets bow,int tick){}
    final Map<UUID,Credit> last=new HashMap<>();
    final Map<Boss,Share> shares=new HashMap<>();
    final Map<UUID,Integer> harvest=new HashMap<>();
    Experience(BowSmith plugin){this.plugin=plugin;budget=new Budget(plugin);}
    static boolean boss(Entity t){return t instanceof Warden || t instanceof Wither || t instanceof EnderDragon;}
    static boolean hostile(LivingEntity t){return t instanceof Enemy || boss(t);}
    static Progress.Rate rate(LivingEntity t) {
        return Progress.rate(t instanceof Slime s && s.getSize()==1?"SLIME_SMALL":t.getType().name(),!hostile(t));
    }
    private double pay(Player p,int type,double amount){
        if(type==Budget.XP && !plugin.admin.on(Admin.Switch.XP))return 0;
        return plugin.admin.on(Admin.Switch.FARM)?budget.pay(p,type,amount):amount;
    }
    double weight(LivingEntity t,Player p,boolean kill) {
        var loc=t.getLocation();
        var reason=t.getEntitySpawnReason();
        double source=Progress.source(reason==null?"DEFAULT":reason.name());
        if(source==0) return 0;
        if(!plugin.admin.on(Admin.Switch.FARM))return source;
        return Math.min(source,progress.farm(p.getUniqueId(),new Progress.Kill(t.getWorld().getUID(),
            Bukkit.getCurrentTick(),loc.getX(),loc.getY(),loc.getZ()),kill));
    }
    void hit(EntityDamageEvent e,Player p,LivingEntity t,Sockets s) {
        if(t instanceof ArmorStand || t.equals(p))return;
        boolean xpTarget=(t instanceof Mob || boss(t)) && !(t instanceof Villager)
            && !(t instanceof Tameable pet && pet.isTamed());
        double hp=Math.min(t.getHealth(),e.getFinalDamage());
        var direct=e.getDamageSource().getDirectEntity();
        if(direct==null && e instanceof EntityDamageByEntityEvent by) direct=by.getDamager();
        double w=xpTarget && p.getGameMode()==GameMode.SURVIVAL?weight(t,p,false):0;
        if(hp>0 && direct!=null)
            last.put(t.getUniqueId(),new Credit(p.getUniqueId(),s,direct.getUniqueId(),w>0,Bukkit.getCurrentTick()));
        if(hp<=0 || w<=0) return;
        if(boss(t)){
            Boss key=new Boss(t.getUniqueId(),p.getUniqueId());
            var prev=shares.get(key);
            double prior=prev==null?0:prev.hp;
            if(t instanceof Warden) hp=Math.max(0,Math.min(hp,500-prior));
            shares.put(key,new Share(prior+hp,prev!=null && prior>=rate(t).threshold()?prev.bow:s,Bukkit.getCurrentTick()));
        }
        double gain=hp*rate(t).damage()*w;
        plugin.reward(p,s,boss(t)?gain:pay(p,Budget.XP,gain),0);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void death(EntityDeathEvent e) {
        LivingEntity t=e.getEntity();
        var id=t.getUniqueId();
        var c=last.remove(id);
        var rate=rate(t);
        if(boss(t)) {
            shares.entrySet().removeIf(entry->{
                if(!entry.getKey().entity.equals(id)) return false;
                var p=Bukkit.getPlayer(entry.getKey().player);
                if(p!=null && entry.getValue().hp>=rate.threshold())
                    plugin.reward(p,entry.getValue().bow,rate.kill()*weight(t,p,true),0);
                return true;
            });
        }
        if(c==null || Bukkit.getCurrentTick()!=c.tick) return;
        var direct=e.getDamageSource().getDirectEntity();
        if(direct==null || !direct.getUniqueId().equals(c.direct)) return;
        var p=Bukkit.getPlayer(c.player);
        if(p==null) return;
        double bonus=boss(t)||!c.xp?0:pay(p,Budget.XP,rate.kill()*weight(t,p,true));
        boolean soul=c.bow.level(REAPER)>0 && pay(p,Budget.SOUL,1)>0;
        if(soul || bonus>0) plugin.reward(p,c.bow,bonus,soul?1:0);
        if(soul) p.getWorld().spawnParticle(Particle.SOUL,p.getLocation().add(0,1,0),5,.3,.35,.3,.02);
        int lv=c.bow.level(HARVEST);
        if(!hostile(t) || lv==0 || p.isDead() || p.getWorld()!=t.getWorld() ||
           Bukkit.getCurrentTick()<harvest.getOrDefault(c.player,0)) return;
        harvest.put(c.player,Bukkit.getCurrentTick()+40);
        double before=p.getHealth();
        p.heal((.5+.5*lv)*new Stats(c.bow).power()*plugin.admin.tuning.factor(HARVEST));
        var start=t.getLocation().add(0,1,0);
        if(p.getHealth()>before && c.bow.level(SILENCE)==0)plugin.audio.heal(p,start.clone());
        if(start.distanceSquared(p.getLocation())<4096) {
            var step=p.getEyeLocation().subtract(start).toVector().multiply(.1);
            for(int i=0;i<10;i++) p.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME,start.add(step),1,0,0,0,0);
        }
    }
    void clean(int now){
        last.values().removeIf(c->now-c.tick>20);
        harvest.values().removeIf(v->now>=v);
        progress.history.values().removeIf(d->d.isEmpty() || now-d.getLast().tick()>=6000);
        shares.entrySet().removeIf(entry->{
            var t=Bukkit.getEntity(entry.getKey().entity);
            return t==null ? now-entry.getValue().tick>72000 : t.isDead();
        });
    }
}
