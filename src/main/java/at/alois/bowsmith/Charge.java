package at.alois.bowsmith;

import java.util.*;
import net.kyori.adventure.text.Component;
import static net.kyori.adventure.text.format.NamedTextColor.*;
import static at.alois.bowsmith.Template.HOUR;
import static at.alois.bowsmith.Template.REAPER;
import static at.alois.bowsmith.Template.SONIC;

final class Charge {
    static int percent(int extra,int ticks){return Math.clamp(extra,0,ticks)*100/ticks;}
    static Component display(Stats stats,int extra,int cooldown){
        return display(stats,extra,cooldown,Reaper.label(stats.slots.souls));
    }
    static Component display(Stats stats,int extra,int cooldown,String spirits){
        return display(stats,extra,cooldown,cooldown,spirits);
    }
    static Component display(Stats stats,int extra,int sonicTicks,int voidTicks,String spirits){
        var bow=stats.slots;
        Component out=null;
        for(int i=0;i<2;i++){
            var t=Template.by(bow.get(i));
            if(t==null || (t!=REAPER && Ballistics.charge(t,stats.lv(t))==0)) continue;
            out=out==null?Component.empty():out.append(Component.text("   "));
            out=out.append(Component.text(t.name+" ",t.legendary()?GOLD:AQUA));
            int cooldown=t==SONIC?sonicTicks:t==Template.VOID?voidTicks:0;
            if(cooldown>0){
                out=out.append(Component.text((cooldown+19)/20+"s cooldown",GRAY));continue;
            }
            if(t==REAPER){
                out=out.append(Component.text(spirits,AQUA));continue;
            }
            int pct=t==Template.IRON?percent(extra+20,stats.chargeTicks(t)+20):percent(extra,stats.chargeTicks(t)),bars=pct/10;
            String value=pct==100?"Ready":pct+"%";
            if(t==HOUR)value=String.format(Locale.ROOT,"+%.1f%%",100*stats.hourBonus(extra));
            if(t==Template.IRON)value=String.format(Locale.ROOT,"+%.1f%%",100*stats.ironBonus(extra+20));
            out=out.append(Component.text("▰".repeat(bars),pct==100?GREEN:AQUA))
                .append(Component.text("▰".repeat(10-bars),DARK_GRAY))
                .append(Component.text(" "+value,pct==100?GREEN:WHITE));
        }
        return out;
    }
}
