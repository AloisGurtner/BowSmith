package at.alois.bowsmith;

import java.util.*;
import org.bukkit.configuration.ConfigurationSection;

// Immutable snapshots. No config lookups on combat ticks or in flight.
final class Tuning {
    static final String ROOT="settings.strength.";
    static final Tuning DEFAULT=new Tuning(null);
    private final EnumMap<Template,Integer> levels=new EnumMap<>(Template.class);
    final int spirits;
    final boolean pairs;
    final boolean stacked;

    Tuning(ConfigurationSection config){
        for(var t:Template.values()){
            int raw=config==null?100:config.getInt(ROOT+t.key(),100);
            levels.put(t,Math.clamp(raw,25,300));
        }
        pairs=config!=null && config.getBoolean("settings.legendary-pairs",false);
        spirits=config==null?40:Math.clamp(config.getInt(ROOT+"spirit-effects",40),10,100);
        stacked=config!=null && config.getBoolean(ROOT+"stack-push",false);
    }
    int percent(Template t){return levels.get(t);}
    double factor(Template t){return percent(t)/100.0;}
    static String label(Template t){
        return switch(t){
            case GUST,IRON -> "Launch speed";
            case TIDAL -> "Push";
            case HOOK,VOID -> "Pull";
            case SIGNAL -> "Fire damage";
            case SHATTER -> "Splinter damage";
            case HOUR,GOLD,HEAVY,SONIC,CURSE -> "Bonus damage";
            case PIERCE,PHASE -> "Damage retained";
            case RICO -> "Bounce speed retained";
            case REAPER -> "Spirit arrow damage";
            case FROST -> "Frost buildup";
            case LEV -> "Lift duration";
            case SILENCE -> "Detection reduction";
            case SIEGE -> "Shield lock duration";
            case HARVEST -> "Healing";
            case SEEK -> "Range and turn angle";
        };
    }
}
