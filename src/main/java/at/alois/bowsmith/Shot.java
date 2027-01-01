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
    final Set<UUID> lifted=new HashSet<>();
    boolean spirit,phased;
    final Seeker seeker;
    final boolean skeleton;
    int gold;
    final Audio.Volley audio;
    VolleyImpulse impulses;
    double peakY,retained=1,force=1;
    Siege.Volley siege;
    boolean finished;
    final Set<UUID> hits=new HashSet<>();
    Shot(LivingEntity p,AbstractArrow a,Stats stats,double bonus,boolean sonic,boolean vortex) {
        this(p,a,stats,bonus,sonic,vortex,new Audio.Volley());
    }
    Shot(LivingEntity p,AbstractArrow a,Stats stats,double bonus,boolean sonic,boolean vortex,Audio.Volley audio) {
        this.audio=audio;skeleton=p instanceof Skeleton;
        seeker=!skeleton && stats.lv(SEEK)>0?new Seeker():null;
        this.stats=stats;owner=p.getUniqueId();start=a.getLocation();peakY=start.getY();base=a.getDamage()*a.getVelocity().length();
        if(stats.lv(SIEGE)>0 && !sonic)siege=new Siege.Volley();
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
        return direct(stats,bonus,peakY-y,distance,sonic,retained,spirit);
    }
    static double direct(Stats stats,double bonus,double fall,double distance,boolean sonic,double retained,boolean spirit){
        double amp=stats.damage()+stats.windBonus(distance)+bonus+Ballistics.heavy(stats.lv(HEAVY),fall)*stats.tuning.factor(HEAVY);
        if(sonic)amp*=1+(Ballistics.sonic(stats.lv(SONIC))-1)*stats.tuning.factor(SONIC);
        return retained*amp*(spirit?Reaper.damage(stats.lv(REAPER),stats.slots.souls)*stats.tuning.factor(REAPER):1);
    }
    double fragmentMultiplier(double y){
        // Keep legacy damage at 40%. Full spirits can scatter full-strength splinters.
        if(!spirit || stats.tuning.spirits==40)return multiplier(y);
        double main=direct(stats,bonus,peakY-y,0,sonic,retained,false);
        double inherited=multiplier(y);
        int pct=stats.tuning.spirits;
        return pct<40?inherited*pct/40.:inherited+(main-inherited)*(pct-40)/60.;
    }
    double scale(Template t){return stats.tuning.factor(t);}
    double effectPower(){return power()*(spirit?stats.tuning.spirits*.01:1);}
    double retention(Template t,double base){return Math.min(1,base*scale(t));}
    boolean spent(){
        return sonic && hits.size()>Ballistics.pierces(lv(PIERCE));
    }
    boolean blocked(Entity target){
        var id=target instanceof EnderDragonPart part?part.getParent().getUniqueId():target.getUniqueId();
        return spent() || hits.contains(id);
    }
    boolean quiet(){return lv(SILENCE)>0;}
}
