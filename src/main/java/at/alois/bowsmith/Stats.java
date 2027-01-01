package at.alois.bowsmith;
import static at.alois.bowsmith.Gem.Stat.*;
import java.util.*;

final class Stats {
    static final Map<String,String> NAMES = new HashMap<>();
    static {for(var t:Template.values()) NAMES.put(t.id(),t.name);}
    final Sockets slots;
    private static final int STAT_COUNT=Gem.Stat.values().length;
    private final int[] modifiers = new int[STAT_COUNT];
    final Tuning tuning;
    Stats(Sockets slots){this(slots,Tuning.DEFAULT);}
    Stats(Sockets slots,Tuning tuning) {
        this.tuning=tuning;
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
        return (int)Math.round(Ballistics.charge(t,lv(t))*(100-percent(CHARGE))/100.0);
    }
    int activeCharge(Template t){return lv(t)==0?0:chargeTicks(t);}
    boolean justReady(Template t,int extra,int remaining){
        if(lv(t)==0 || remaining>0)return false;
        int need=chargeTicks(t);
        return extra==need || (extra>need && remaining==0);
    }
    boolean ready(Template t,int extra){return lv(t)>0 && chargeTicks(t)>0 && extra>=chargeTicks(t);}
    double ironBonus(int used){
        int lv=lv(Template.IRON);
        return lv==0?0:Extras.defense(lv)*.01*Math.clamp(used/(20.+chargeTicks(Template.IRON)),0,1);
    }
    double hourBonus(int extra){
        return Ballistics.hour(lv(Template.HOUR),extra,chargeTicks(Template.HOUR))*tuning.factor(Template.HOUR);
    }
}
