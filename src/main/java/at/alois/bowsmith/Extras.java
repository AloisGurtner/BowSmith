package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.*;
import static at.alois.bowsmith.Template.*;

final class Extras {
    private final Combat combat;
    private static final int[] DEF={0,8,11,13,15,16}, BRACE={0,50,70,85,95,100};
    private static final double[] LIFT={0,.520,.590,.650,.700,.740};
    private record Zone(Shot shot,Location at,double radius,int end){}
    private final List<Zone> zones=new ArrayList<>();
    private final Map<UUID,Integer> burn=new HashMap<>(),lift=new HashMap<>();
    static final int AFTERGLOW=30, AFTERBURN=20;
    // One exposure per victim, shared across overlapping zones.
    static final class Exposure {
        Shot shot;
        int last,end;
        boolean hit;
        boolean expired(int now){return now-last>AFTERBURN || (last==end-1 && now>=end);}
    }
    private final Map<UUID,Exposure> exposures=new HashMap<>();
    Extras(Combat combat){this.combat=combat;}
    static int defense(int lv){return DEF[lv];}
    static int brace(int lv){return BRACE[lv];}
    static double pull(int lv,double force){return lv==0?0:(1+lv)*.1*Math.clamp(force,0,1);}
    static double radius(int lv){return 1+.5*lv;}
    static double fireDamage(int lv,boolean first){
        return lv>0?(5+lv)*(first?35:20)/100.0:0;
    }
    static int duration(int lv){return 10+10*lv;}
    static double guard(Stats stats,int ticks,boolean knock){
        int lv=stats.lv(IRON);
        return knock?brace(lv)*.01*Math.clamp(ticks/20.,0,1):stats.ironBonus(ticks);
    }
    double guard(Player p,boolean knock){
        if(!p.hasActiveItem())return 0;
        var plugin=combat.plugin;
        var slots=plugin.admin.active(plugin.read(p.getActiveItem()));
        return slots==null || slots.level(IRON)==0?0:guard(new Stats(slots),p.getActiveItemUsedTime(),knock);
    }
    boolean lifting(Shot s,LivingEntity t){
        return s.lifted.contains(t.getUniqueId());
    }
    void impact(Shot s,LivingEntity t){
        if(s.lv(IRON)==0 && s.lv(HOOK)==0)return;
        var p=s.player();
        if(!combat.effects.eligible(p,t) || Experience.boss(t) || p.getWorld()!=t.getWorld())return;
        UUID id=t.getUniqueId();
        int now=Bukkit.getCurrentTick();
        if(s.lv(IRON)>0 && lift.getOrDefault(id,0)<=now){
            lift.put(id,now+80);
            s.lifted.add(id);
        }
        double y=lifting(s,t)?LIFT[s.lv(IRON)]*s.scale(IRON):0;
        double amount=pull(s.lv(HOOK),s.force)*s.effectPower()*s.scale(HOOK);
        if(amount==0 && y==0)return;
        // Apply after vanilla arrow knockback, without adding two launch velocities.
        Bukkit.getScheduler().runTask(combat.plugin,()->{
            if(!p.isOnline() || !combat.effects.eligible(p,t) || p.getWorld()!=t.getWorld())return;
            var v=t.getVelocity();
            var delta=p.getLocation().subtract(t.getLocation()).toVector().setY(0);
            if(amount>0 && delta.lengthSquared()>1){
                double strength=s.impulses==null?amount:s.impulses.take(id,amount);
                if(strength>0){
                    var dir=delta.normalize();
                    v.add(dir.clone().multiply(strength-Math.min(0,v.dot(dir))));
                }
            }
            if(y>0)v.setY(Math.max(y,v.getY()));
            t.setVelocity(v);
        });
    }
    void ignite(Shot s,Location at){
        if(s.player()==null || (s.spirit && s.stats.tuning.spirits<100))return;
        int lv=s.lv(SIGNAL);
        zones.add(new Zone(s,at.clone(),radius(lv),Bukkit.getCurrentTick()+duration(lv)));
    }
    boolean burnReady(UUID id,int now){
        if(burn.getOrDefault(id,0)>now)return false;
        burn.put(id,now+20);
        return true;
    }
    void contact(Shot shot,Player shooter,LivingEntity t,int now,int end){
        var id=t.getUniqueId();
        if(t.isInWater() || t.hasPotionEffect(PotionEffectType.FIRE_RESISTANCE)){
            exposures.remove(id);return;
        }
        var state=exposures.get(id);
        if(state==null || state.expired(now)){
            state=new Exposure();
            exposures.put(id,state);
        }else if(state.last==now && state.shot!=null)return;
        state.shot=shot;state.last=now;state.end=end;
        pulse(state,shooter,t,now);
    }
    void pulse(Exposure state,Player shooter,LivingEntity t,int now){
        var shot=state.shot;
        // Wait out the arrow's invulnerability window before spending the zone pulse.
        if(t.isInWater() || t.hasPotionEffect(PotionEffectType.FIRE_RESISTANCE)
                || t.getNoDamageTicks()>t.getMaximumNoDamageTicks()/2
                || !burnReady(t.getUniqueId(),now))return;
        var id=t.getUniqueId();
        var previous=combat.effects.secondary.put(id,shot);
        try{
            var source=org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.ON_FIRE)
                .withDirectEntity(shooter).withCausingEntity(shooter).build();
            double before=t.getHealth()+t.getAbsorptionAmount();
            t.damage(fireDamage(shot.lv(SIGNAL),!state.hit)*shot.scale(SIGNAL),source);
            if(t.getHealth()+t.getAbsorptionAmount()>=before)return;
            state.hit=true;
            // Show accepted hits without adding a full vanilla burn cycle.
            if(!t.isDead() && t.getFireTicks()<=0)
                t.setFireTicks(12);
        }finally{
            if(previous==null)combat.effects.secondary.remove(id);
            else combat.effects.secondary.put(id,previous);
        }
    }
    void tick(int now){
        if(now%100==0){
            burn.values().removeIf(x->x<=now);
            lift.values().removeIf(x->x<=now);
        }
        for(var it=zones.iterator();it.hasNext();){
            var z=it.next();
            var a=z.at;
            var p=z.shot.player();
            if(now>=z.end || p==null || !a.isWorldLoaded() || a.getWorld()!=p.getWorld() || !a.isChunkLoaded()){
                it.remove();continue;
            }
            var w=a.getWorld();
            double r=z.radius;
            if(now%4==0){
                for(int i=0;i<16;i++){
                    double angle=Math.PI*i/8+now*.04;
                    w.spawnParticle(Particle.FLAME,a.getX()+r*Math.cos(angle),a.getY()+.08,a.getZ()+r*Math.sin(angle),1,0,.03,0,0);
                }
                w.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE,a,1,.1,.1,.1,.015);
            }
            for(var t:w.getNearbyLivingEntities(a,r)){
                var point=Effects.closest(t.getBoundingBox(),a.toVector());
                if(point.distanceSquared(a.toVector())>r*r || !combat.effects.eligible(p,t) || !combat.effects.clear(a,point))continue;
                var glow=t.getPotionEffect(PotionEffectType.GLOWING);
                if(glow==null || (!glow.isInfinite() && glow.getDuration()<=AFTERGLOW && glow.getAmplifier()==0))
                    t.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING,AFTERGLOW+1,0,false,false,true));
                contact(z.shot,p,t,now,z.end);
            }
        }
        for(var it=exposures.entrySet().iterator();it.hasNext();){
            var entry=it.next();
            var state=entry.getValue();
            if(state.last==now)continue;
            if(state.expired(now)){it.remove();continue;}
            var owner=state.shot.player();
            if(owner==null || !(Bukkit.getEntity(entry.getKey()) instanceof LivingEntity t)
                    || owner.getWorld()!=t.getWorld() || state.shot.start.getWorld()!=t.getWorld()
                    || !combat.effects.eligible(owner,t) || t.isInWater()
                    || t.hasPotionEffect(PotionEffectType.FIRE_RESISTANCE)){
                it.remove();continue;
            }
            pulse(state,owner,t,now);
        }
    }
}
