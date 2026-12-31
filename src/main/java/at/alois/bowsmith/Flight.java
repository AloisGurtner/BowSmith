package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.util.Vector;
import static at.alois.bowsmith.Template.*;

final class Flight implements Listener {
    final Combat combat;
    final Map<UUID,Shot> shots=new HashMap<>();
    Flight(Combat c){combat=c;}
    Shot get(Entity a){return shots.get(a.getUniqueId());}
    void register(AbstractArrow a,Shot s){
        shots.put(a.getUniqueId(),s);
        if(s.sonic)s.waveStart=a.getLocation();
        if(s.quiet()) a.setSilent(true);
    }
    void aim(Player p,AbstractArrow arrow,Shot s){
        if(s.lv(SEEK)==0)return;
        var velocity=arrow.getVelocity();
        if(velocity.lengthSquared()<.001)return;
        var heading=velocity.clone().normalize();
        double limit=Math.toRadians(Ballistics.aim(s.lv(SEEK))*Math.min(1.2,s.power()));
        double best=limit;
        Vector selected=null;
        for(var t:p.getWorld().getNearbyLivingEntities(s.start,96)) {
            if(!(t instanceof Enemy || t instanceof Player)) continue;
            var dir=t.getBoundingBox().getCenter().subtract(s.start.toVector());
            if(dir.lengthSquared()<.1 || dir.lengthSquared()>96*96) continue;
            double angle=heading.angle(dir);
            if(angle<best && combat.effects.eligible(p,t) && p.hasLineOfSight(t)){best=angle;selected=dir.normalize();}
        }
        if(selected!=null){
            s.corrected=best>1e-6;
            arrow.setVelocity(selected.clone().multiply(velocity.length()));
            var point=s.start.clone();
            for(int i=0;i<5;i++)p.getWorld().spawnParticle(Particle.END_ROD,point.add(selected.clone().multiply(.35)),1,.03,.03,.03,0);
        }
    }
    static boolean trail(int active,int tick,int entity){
        return active<=48 || ((tick^entity)&1)==0;
    }
    void tick(){
        if(shots.isEmpty())return;
        int active=shots.size();
        int now=Bukkit.getCurrentTick();
        // Damage callbacks may modify shots. Process the wave outside the map iterator.
        List<AbstractArrow> waves=new ArrayList<>();
        shots.entrySet().removeIf(entry->{
            var s=entry.getValue();
            if(!(Bukkit.getEntity(entry.getKey()) instanceof AbstractArrow a) || !a.isValid())return true;
            if(s.finished || now-s.born>400 || a.isInBlock()){
                if(s.spirit)a.remove();
                return true;
            }
            if(s.spirit && trail(active,now,a.getEntityId()) && !s.quiet())a.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME,a.getLocation(),1,0,0,0,0);
            s.peakY=Math.max(s.peakY,a.getY());
            if(s.sonic && !s.spent())waves.add(a);
            if(!a.isInWater() && a.hasGravity() && a.getTicksLived()>0 &&
                (s.stats.lift()!=0 || s.stats.drag()!=1)) {
                var v=a.getVelocity();
                v.setY(v.getY()+.05).multiply(s.stats.drag());
                a.setVelocity(v.setY(v.getY()-.05+s.stats.lift()));
            }
            return false;
        });
        for(var arrow:waves){
            var shot=get(arrow);
            if(shot==null || !arrow.isValid() || shot.finished)continue;
            var end=arrow.getLocation();
            if(!SonicWave.sweep(combat,arrow,shot,end))
                SonicWave.visual(end,arrow.getVelocity(),arrow.getTicksLived());
        }
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void collision(ProjectileHitEvent e){
        if(!(e.getEntity() instanceof AbstractArrow a))return;
        Shot s=get(a);
        if(s==null || s.finished)return;
        if(e.getHitEntity()!=null) {
            Entity t=e.getHitEntity();
            if(s.blocked(t) || (t instanceof Player victim && combat.plugin.admin.protectedTarget(s.player(),victim))) {e.setCancelled(true);return;}
            if(s.sonic)s.waveStart=a.getLocation();
            if(t instanceof Player p && Effects.front(p,a.getVelocity())){
                if(s.sonic) a.setPierceLevel(Math.max(1,a.getPierceLevel()));
                else combat.effects.block(s,p);
            }
            if(a.getPierceLevel()==0 || s.passes>=Ballistics.pierces(s.lv(PIERCE))){
                var pos=t.getLocation().add(0,t.getHeight()*.5,0);
                Bukkit.getScheduler().runTask(combat.plugin,()->{
                    if(e.isCancelled()) return;
                    if(a.isValid() && (s.voidShot || (a.getPierceLevel()>0 && s.hits.contains(t.getUniqueId())))) a.remove();
                    combat.effects.finish(s,pos,t.getUniqueId());
                });
            }
            return;
        }
        var block=e.getHitBlock();
        if(block==null) return;
        Vector v=a.getVelocity();
        var face=e.getHitBlockFace();
        var at=a.getLocation();
        if(v.lengthSquared()>.001) {
            // Start just upstream so a hit exactly on the surface is still traceable.
            var from=at.clone().subtract(v.clone().normalize().multiply(.1));
            var trace=block.rayTrace(from,v,v.length()+1,FluidCollisionMode.NEVER);
            if(trace!=null) at=trace.getHitPosition().toLocation(a.getWorld());
        }
        if(s.sonic && SonicWave.sweep(combat,a,s,at)){e.setCancelled(true);return;}
        Vector normal=face==null?new Vector(0,1,0):face.getDirection();
        var outside=at.clone().add(normal.clone().multiply(.07));
        if(v.lengthSquared()>.001) {
            if(pass(e,a,s,block,at,v))return;
            int level=s.lv(RICO);
            if(face!=null && s.bounces<Ballistics.pierces(level)) {
                double keep=Ballistics.retain(Ballistics.bounce(level),s.power());
                var reflected=v.clone().subtract(normal.clone().multiply(2*v.dot(normal))).multiply(keep);
                if(reflected.lengthSquared()>.04) {
                    s.bounces++;
                    s.retained*=keep;
                    redirect(e,a,s,outside,reflected,keep);
                    at.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,outside,7,.1,.1,.1,.03);
                    Audio.bounce(s,outside);
                    return;
                }
            }
        }
        Audio.heavy(s,outside,at.getY());
        combat.effects.finish(s,outside,null);
        if(s.voidShot||s.spirit)a.remove();
    }

    private boolean pass(ProjectileHitEvent e,AbstractArrow a,Shot s,Block first,Location hit,Vector v){
        int lv=s.lv(PHASE);
        boolean voidWall=s.voidShot && e.getHitBlockFace()!=null && e.getHitBlockFace().getModY()==0;
        int unrestricted=s.sonic?1+s.lv(SONIC):voidWall?Math.max(Ballistics.phase(lv),Ballistics.phase(s.lv(VOID))):0;
        World world=hit.getWorld();
        var exit=WallPath.trace(first.getX(),first.getY(),first.getZ(),hit.toVector(),v,lv,unrestricted,s.walls,
            (x,y,z)->{
                if(y<world.getMinHeight() || y>=world.getMaxHeight() || !world.isChunkLoaded(x>>4,z>>4))return null;
                if(x==first.getX() && y==first.getY() && z==first.getZ())return first.getType().name();
                Block b=world.getBlockAt(x,y,z);
                return b.isPassable()?"":b.getType().name();
            });
        if(exit==null)return false;
        Location point=exit.position().toLocation(world);
        if(!redirect(e,a,s,point,v,1))return false;
        s.walls+=exit.cost();
        if(unrestricted==0){s.phased=true;Audio.phase(s,hit,point);}
        if(unrestricted==0)s.retained*=Ballistics.phaseLoss(exit.cost(),s.power());
        if(s.sonic)SonicWave.visual(point,v,org.bukkit.Bukkit.getCurrentTick());
        else world.spawnParticle(Particle.PORTAL,point,10,.12,.12,.12,.12);
        return true;
    }
    private boolean redirect(ProjectileHitEvent event,AbstractArrow old,Shot s,Location where,Vector velocity,double speed){
        // Paper can still embed an arrow after a cancelled block collision.
        // Transfer the one live projectile, keeping its potion, weapon and pickup metadata.
        var next=(AbstractArrow)old.copy();
        next.setShooter(old.getShooter(),false);
        next.setHasLeftShooter(true);
        next.setDamage(old.getDamage()/speed);
        next.setPierceLevel(Math.max(0,Ballistics.pierces(s.lv(PIERCE))-s.passes));
        next.setVelocity(velocity);
        if(next.spawnAt(where.setDirection(velocity))) {
            event.setCancelled(true);
            shots.remove(old.getUniqueId());
            old.remove();
            register(next,s);
            return true;
        }
        return false;
    }
}
