package at.alois.bowsmith;

import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import static at.alois.bowsmith.Template.SEEK;

/** One short steering window per arrow. Vanilla still handles movement and collisions. */
final class Seeker {
    private static final Particle.DustOptions CUE=new Particle.DustOptions(Color.fromRGB(0xB9A5E8),.4f);
    static boolean showCue(boolean spirit,double distanceSquared){
        return !spirit && distanceSquared>=16;
    }
    private UUID target;
    private int ticks;
    private double spent;

    static double range(int level){return 1+level*.5;}
    static double angle(Vector heading,Vector direction){
        return Math.atan2(heading.getCrossProduct(direction).length(),heading.dot(direction));
    }

    // Test the next flight segment as well as the current position. A fast arrow
    // can travel farther than the entire level I detection radius in one tick.
    static Vector aim(Vector from,Vector velocity,BoundingBox box,double radius,double limit,Predicate<Vector> visible){
        var center=box.getCenter();
        var delta=center.clone().subtract(from);
        double along=delta.dot(velocity);
        if(along<=0 || box.contains(from))return null;
        var near=from.clone().add(velocity.clone().multiply(Math.min(1,along/velocity.lengthSquared())));
        var surface=Effects.closest(box,near);
        if(surface.distanceSquared(near)>radius*radius)return null;
        // Don't pull a clean shot toward another part of the same body.
        var hit=box.rayTrace(from,velocity,velocity.length());
        if(hit!=null && visible.test(hit.getHitPosition()))return velocity.clone();
        var inset=surface.clone().multiply(.8).add(center.clone().multiply(.2));
        for(var point:new Vector[]{center,inset,center.clone().setY(box.getMinY()+box.getHeight()*.85),
                center.clone().setY(box.getMinY()+box.getHeight()*.2)}){
            var dir=point.clone().subtract(from);
            if(dir.dot(velocity)>0 && angle(velocity,dir)<=limit && visible.test(point))return dir;
        }
        return null;
    }

    static Vector steer(Vector velocity,Vector dir,double budget,int left){
        double angle=angle(velocity,dir);
        if(angle<1e-7)return velocity.clone();
        int steps=Math.clamp((int)Math.ceil(dir.length()/velocity.length()),1,left);
        double turn=Math.min(budget,angle/steps);
        var axis=velocity.getCrossProduct(dir).normalize();
        return velocity.clone().rotateAroundAxis(axis,turn);
    }

    void tick(Effects effects,AbstractArrow arrow,Shot shot){
        if(ticks>=3 || arrow.isOnGround() || arrow.getTicksLived()>100)return;
        var owner=shot.player();
        if(owner==null || owner.getWorld()!=arrow.getWorld())return;
        var v=arrow.getVelocity();
        if(v.lengthSquared()<.001 || v.lengthSquared()>256)return;
        var at=arrow.getLocation();
        var from=at.toVector();
        int level=shot.lv(SEEK);
        double scale=shot.scale(SEEK)*(shot.spirit?shot.stats.tuning.spirits*.01:1);
        double radius=range(level)*scale;
        double budget=Math.toRadians(Ballistics.aim(level)*Math.min(3,scale*Math.min(1.2,shot.power())))-spent;
        if(budget<1e-6){ticks=3;return;}
        var area=BoundingBox.of(from,from.clone().add(v)).expand(radius+.001);
        Vector best=null;
        UUID selected=null;
        double smallest=Double.POSITIVE_INFINITY;
        for(var e:at.getWorld().getNearbyEntities(area)){
            if(!(e instanceof LivingEntity mob) || !(mob instanceof Enemy || mob instanceof Player))continue;
            var id=mob.getUniqueId();
            if((target!=null && !target.equals(id)) || shot.hits.contains(id) || !effects.eligible(owner,mob))continue;
            var dir=aim(from,v,mob.getBoundingBox(),radius,budget,p->effects.clear(at,p));
            if(dir==null)continue;
            double angle=angle(v,dir);
            if(angle<smallest){smallest=angle;selected=id;best=dir;}
        }
        if(target!=null)ticks++;
        if(best==null || smallest<1e-6)return;
        if(target==null){target=selected;ticks=1;}
        var next=steer(v,best,budget,4-ticks);
        spent+=angle(v,next);
        arrow.setVelocity(next);
        if(ticks==1 && !shot.quiet()){
            Audio.seek(owner,shot);
            if(showCue(shot.spirit,owner.getEyeLocation().distanceSquared(at)))
                at.getWorld().spawnParticle(Particle.DUST,at,1,0,0,0,0,CUE);
        }
    }
}
