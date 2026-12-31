package at.alois.bowsmith;
import org.bukkit.*;
import org.bukkit.entity.*;
import java.util.*;
import static at.alois.bowsmith.Template.*;

final class Shot {
    final Stats stats;
    final UUID owner;
    final Location start;
    Location waveStart;
    final int born;
    final double base,bonus;
    final boolean sonic,voidShot;
    int passes,bounces,walls;
    boolean iron;
    final Set<UUID> lifted=new HashSet<>();
    boolean spirit,corrected,phased;
    final boolean skeleton;
    int gold;
    final Audio.Volley audio;
    VolleyImpulse impulses;
    double peakY,retained=1,force=1;
    UUID halfShield;
    boolean finished;
    final Set<UUID> hits=new HashSet<>();
    Shot(LivingEntity p,AbstractArrow a,Stats stats,double bonus,boolean sonic,boolean vortex) {
        this(p,a,stats,bonus,sonic,vortex,new Audio.Volley());
    }
    Shot(LivingEntity p,AbstractArrow a,Stats stats,double bonus,boolean sonic,boolean vortex,Audio.Volley audio) {
        this.audio=audio;skeleton=p instanceof Skeleton;
        this.stats=stats;owner=p.getUniqueId();start=a.getLocation();peakY=start.getY();base=a.getDamage()*a.getVelocity().length();
        this.bonus=bonus;this.sonic=sonic;voidShot=vortex;born=Bukkit.getCurrentTick();
    }
    int lv(Template t){return stats.lv(t);}
    double power(){return stats.power();}
    Player player(){return Bukkit.getPlayer(owner);}
    double multiplier(double y){
        return multiplier(y,0);
    }
    double horizontal(Location target){
        return Math.hypot(target.getX()-start.getX(),target.getZ()-start.getZ());
    }
    double multiplier(double y,double distance){
        double amp=stats.damage()+stats.windBonus(distance)+bonus+Ballistics.heavy(lv(HEAVY),peakY-y);
        if(sonic) amp*=Ballistics.sonic(lv(SONIC));
        return retained*amp*(spirit?Reaper.damage(stats.slots.souls):1);
    }
    double effectPower(){return power()*(spirit?.4:1);}
    boolean spent(){
        return sonic && hits.size()>Ballistics.pierces(lv(PIERCE));
    }
    boolean blocked(Entity target){
        var id=target instanceof EnderDragonPart part?part.getParent().getUniqueId():target.getUniqueId();
        return spent() || hits.contains(id);
    }
    boolean quiet(){return lv(SILENCE)>0;}
}
