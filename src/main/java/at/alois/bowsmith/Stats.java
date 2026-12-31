package at.alois.bowsmith;
import static at.alois.bowsmith.Gem.Stat.*;
import java.util.*;

final class Stats {
    static final Map<String,String> NAMES = new HashMap<>();
    static {for(var t:Template.values()) NAMES.put(t.id(),t.name);}
    final Sockets slots;
    private static final int STAT_COUNT=Gem.Stat.values().length;
    private final int[] modifiers = new int[STAT_COUNT];
    Stats(Sockets slots) {
        this.slots=slots;
        for(int i=2;i<4;i++) {
            String id=slots.get(i);
            Gem gem=Gem.parse(id);
            if(gem==null) continue;
            int q=Gem.tier(id);
            modifiers[gem.bonus.ordinal()]+=gem.plus(q);
            modifiers[gem.penalty.ordinal()]-=gem.minus(q);
        }
    }
    int percent(Gem.Stat stat) { return modifiers[stat.ordinal()]; }
    double factor(Gem.Stat stat) { return 1+percent(stat)/100.0; }
    int lv(Template t){return slots.level(t);}
    double power(){return factor(EFFECT);}
    double damage(){return factor(DAMAGE);}
    double armor(double reduction) { return reduction*(1-percent(ARMOR)/100.0); }
    int windMax(){return percent(DRAG)/10;}
    double windBonus(double range){return windMax()*.01*Math.clamp((range-20)/40,0,1);}
    double drag() { return (0.99+Math.min(1,percent(DRAG)/100.0)*0.01)/0.99; }
    double lift() { return 0.05*percent(GRAVITY)/100.0; }
    int chargeTicks(Template t){
        return (int)Math.round(Ballistics.charge(t)*(100-percent(CHARGE))/100.0);
    }
    boolean ready(Template t,int extra){return lv(t)>0 && chargeTicks(t)>0 && extra>=chargeTicks(t);}
    double hourBonus(int extra){
        return Ballistics.hour(lv(Template.HOUR),extra,chargeTicks(Template.HOUR));
    }
}
