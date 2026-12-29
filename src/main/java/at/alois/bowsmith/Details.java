package at.alois.bowsmith;

import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;
import org.bukkit.inventory.ItemStack;
import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.*;

final class Details {
    private static final String MARK="bowsmith.stats";
    static Component line(String value, TextColor color) {
        return text(value,color).decoration(TextDecoration.ITALIC,false);
    }
    static TextColor color(Gem gem) {
        return TextColor.color(switch(gem) {
            case RUBY -> 0xFF6868; case SAPPHIRE -> 0x789CFF; case JADE -> 0x62E8A6;
            case TOPAZ -> 0xFFE36D; case AMBER -> 0xFFA653; case ONYX -> 0xB0AAC9;
            case AQUAMARINE -> 0x64E5EB; case AMETHYST -> 0xCF91FF;
        });
    }
    static String amount(int n) { return (n>0?"+":"")+n+"%"; }
    static Component progress(double xp){
        int level=Template.level(xp);
        String status=level==5?"MAX":(int)xp+"/"+Template.threshold(level+1)+" XP";
        return text("  ·  ",DARK_GRAY).append(text(status,level==5?GOLD:DARK_AQUA));
    }
    static List<Component> lines(Sockets s) {
        var lore=new ArrayList<Component>();
        for(int i=0;i<2;i++) if(!s.get(i).isEmpty())
            lore.add(line("✦ ",Template.rare(s.get(i))?GOLD:AQUA)
                .append(text(Template.label(s.get(i),s.xp[i]),GRAY)).append(progress(s.xp[i])));
        if(s.level(Template.REAPER)>0) lore.add(line(Reaper.label(s.souls),AQUA));
        for(int i=2;i<4;i++) {
            var id=s.get(i);
            if(id.isEmpty()) continue;
            var g=Gem.parse(id);
            if(g==null) lore.add(line("◆ Legacy socket",GRAY));
            else lore.add(line("◆ "+g.title(),color(g)).append(text("  "+Gem.QUALITY[Gem.tier(id)],GRAY)));
        }
        var stats=new Stats(s);
        boolean heading=false;
        for(var stat:Gem.Stat.values()) {
            int n=stats.percent(stat);
            if(n==0) continue;
            if(!heading) {
                lore.add(line("",GRAY));
                lore.add(line("When in use:",GRAY));
                heading=true;
            }
            lore.add(line(" "+amount(n)+" "+stat.label,n>0?BLUE:RED));
        }
        if(stats.percent(Gem.Stat.CHARGE)!=0)for(var type:List.of(Template.HOUR,Template.SONIC,Template.VOID)){
            if(stats.lv(type)>0)lore.add(line(String.format(Locale.ROOT," %s · %.2fs extra",type.name,stats.chargeTicks(type)/20.0),AQUA));
        }
        return lore;
    }
    static boolean refresh(ItemStack bow, Sockets s) {
        var old=bow.lore();
        List<Component> lore=new ArrayList<>();
        if(old!=null) for(Component row:old)
            if(!MARK.equals(row.insertion())) lore.add(row);
        for(Component row:lines(s)) lore.add(row.insertion(MARK));
        if(Objects.equals(lore,old) || (old==null && lore.isEmpty())) return false;
        bow.lore(lore.isEmpty()?null:lore);
        return true;
    }
}
