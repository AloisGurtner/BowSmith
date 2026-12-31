package at.alois.bowsmith;

import java.util.ArrayList;
import java.util.Comparator;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

// The physical arrow owns direct hits. Only sweep segments it has already travelled.
final class SonicWave {
    static final double MARGIN=.625, GRAZE=.80;
    // The client fixes the billboard half-width at 1.5. Offset two copies in the
    // plane across the shot so the outside edges span up to 3.75 blocks.
    static Vector offset(Vector direction,int tick){
        if(direction.lengthSquared()<1e-8)return new Vector(.375,0,0);
        var axis=direction.clone().normalize();
        var reference=Math.abs(axis.getY())>.95?new Vector(1,0,0):new Vector(0,1,0);
        var side=axis.getCrossProduct(reference).normalize();
        return side.rotateAroundAxis(axis,(tick&3)*Math.PI/4).multiply(.375);
    }
    static void visual(Location centre,Vector direction,int tick){
        var delta=offset(direction,tick);
        var world=centre.getWorld();
        world.spawnParticle(org.bukkit.Particle.SONIC_BOOM,centre.clone().add(delta),1,0,0,0,0);
        world.spawnParticle(org.bukkit.Particle.SONIC_BOOM,centre.clone().subtract(delta),1,0,0,0,0);
    }
    private record Contact(LivingEntity target, Vector point, double distance){}
    static Vector contact(Vector from,Vector to,BoundingBox target){
        var direction=to.clone().subtract(from);
        double length=direction.length();
        if(length<.0001 || length>16)return null;
        direction.multiply(1/length);
        // No forward extension. A direct hit in the next tick must get first refusal.
        var centre=target.getCenter();
        double along=centre.clone().subtract(from).dot(direction);
        if(along<0 || along>length)return null;
        var point=from.clone().add(direction.multiply(along));
        return Effects.closest(target,point).distanceSquared(point)<=MARGIN*MARGIN ? point:null;
    }
    static double base(double damage,double speed){
        return Math.ceil(damage*speed)*GRAZE;
    }
    static boolean sweep(Combat combat,AbstractArrow arrow,Shot shot,Location end){
        Location start=shot.waveStart;
        shot.waveStart=end.clone();
        if(shot.spent() || start==null || start.getWorld()!=end.getWorld() || shot.finished)return false;
        double length2=start.distanceSquared(end);
        if(length2<1e-8 || length2>256)return false;
        var owner=shot.player();
        if(owner==null || owner.getWorld()!=end.getWorld())return false;
        var from=start.toVector();
        var to=end.toVector();
        var area=BoundingBox.of(from,to).expand(MARGIN+.001);
        var contacts=new ArrayList<Contact>();
        for(var entity:end.getWorld().getNearbyEntities(area)){
            if(!(entity instanceof LivingEntity target) || shot.hits.contains(target.getUniqueId())
                || !combat.effects.eligible(owner,target))continue;
            var point=contact(from,to,target.getBoundingBox());
            if(point!=null)contacts.add(new Contact(target,point,from.distanceSquared(point)));
        }
        contacts.sort(Comparator.comparingDouble(Contact::distance));
        for(var c:contacts){
            var target=c.target;
            if(shot.finished || !arrow.isValid())break;
            if(!target.isValid() || shot.hits.contains(target.getUniqueId()))continue;
            var at=c.point.toLocation(end.getWorld());
            if(!combat.effects.clear(at,Effects.closest(target.getBoundingBox(),c.point)))continue;
            // Keep the arrow as direct source. Combat.damage applies Sonic exactly once,
            // Combat.hit commits the same UUID, XP and pierce budget as a physical hit.
            var source=DamageSource.builder(DamageType.ARROW).withDirectEntity(arrow)
                .withCausingEntity(owner).build();
            target.damage(base(arrow.getDamage(),arrow.getVelocity().length()),source);
            if(!shot.hits.contains(target.getUniqueId()))continue;
            visual(at,arrow.getVelocity(),arrow.getTicksLived());
            if(!shot.spent())continue;
            arrow.remove();
            combat.effects.finish(shot,at,target.getUniqueId());
            return true;
        }
        return false;
    }
}
