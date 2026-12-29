package at.alois.bowsmith;
import org.bukkit.*;
import org.bukkit.entity.*;
import java.util.*;
import static at.alois.bowsmith.Template.*;

final class Shot {
    final Stats stats;
    final UUID owner;
    final Location start;
    final int born;
    final double base,bonus;
    final boolean sonic,voidShot;
    int passes,bounces,walls;
    boolean spirit,corrected;
    int gold;
    Audio.Volley audio=new Audio.Volley();
    double peakY,retained=1,force=1;
    UUID halfShield;
    boolean finished;
    final Set<UUID> hits=new HashSet<>();
    Shot(Player p,AbstractArrow a,Stats stats,double bonus,boolean sonic,boolean vortex) {
        this.stats=stats;owner=p.getUniqueId();start=a.getLocation();peakY=start.getY();base=a.getDamage()*a.getVelocity().length();
        this.bonus=bonus;this.sonic=sonic;voidShot=vortex;born=Bukkit.getCurrentTick();
    }
    int lv(Template t){return stats.lv(t);}
    double power(){return stats.power();}
    Player player(){return Bukkit.getPlayer(owner);}
    double multiplier(double y){
        double amp=stats.damage()+bonus+Ballistics.heavy(lv(HEAVY),peakY-y);
        if(sonic) amp*=Ballistics.sonic(lv(SONIC));
        return retained*amp*(spirit?Reaper.damage(stats.slots.souls):1);
    }
    double effectPower(){return power()*(spirit?.4:1);}
    boolean quiet(){return lv(SILENCE)>0;}
}
