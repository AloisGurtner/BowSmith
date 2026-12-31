package at.alois.bowsmith;

import java.util.*;
import org.bukkit.Material;
import org.bukkit.inventory.meta.Damageable;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import static io.papermc.paper.datacomponent.DataComponentTypes.*;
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
        if(stats.windMax()>0)lore.add(line(" +"+stats.windMax()+"% arrow damage at 60+ blocks",BLUE));
        if(stats.percent(Gem.Stat.CHARGE)!=0)for(var type:List.of(Template.HOUR,Template.IRON,Template.SONIC,Template.VOID)){
            if(stats.lv(type)>0)lore.add(line(String.format(Locale.ROOT," %s · %.2fs extra",type.name,stats.chargeTicks(type)/20.0),AQUA));
        }
        return lore;
    }
    private static final String WEAR="bowsmith.durability";
    static boolean refresh(ItemStack bow, Sockets s) {
        var old=bow.lore();
        List<Component> lore=new ArrayList<>();
        boolean owned=false;
        if(old!=null)for(Component row:old){
            if(WEAR.equals(row.insertion()))owned=true;
            else if(!MARK.equals(row.insertion()))lore.add(row);
        }
        for(Component row:lines(s))lore.add(row.insertion(MARK));
        // Preserve other plugins' hidden components and restore vanilla on removal.
        boolean isBow=bow.getType()==Material.BOW;
        var display=isBow?bow.getData(TOOLTIP_DISPLAY):null;
        boolean hidden=display!=null && display.hiddenComponents().contains(DAMAGE);
        boolean show=false;
        if(isBow && s.count()>0 && (owned || !hidden)
                && bow.getItemMeta() instanceof Damageable meta && !meta.isUnbreakable()){
            int max=meta.hasMaxDamage()?meta.getMaxDamage():Material.BOW.getMaxDurability();
            int left=Math.clamp(max-meta.getDamage(),0,max);
            lore.add(line("Durability: "+left+" / "+max,GRAY).insertion(WEAR));
            show=true;
        }
        boolean changed=!Objects.equals(lore,old) && !(old==null && lore.isEmpty());
        if(changed)bow.lore(lore.isEmpty()?null:lore);
        if(isBow && BowTrims.sync(bow,s))changed=true;
        if(!isBow || (!owned && !show) || hidden==show)return changed;
        var flags=new HashSet<>(display==null?Set.<io.papermc.paper.datacomponent.DataComponentType>of():display.hiddenComponents());
        if(show)flags.add(DAMAGE);else flags.remove(DAMAGE);
        boolean all=display!=null && display.hideTooltip();
        if(flags.isEmpty() && !all)bow.resetData(TOOLTIP_DISPLAY);
        else bow.setData(TOOLTIP_DISPLAY,TooltipDisplay.tooltipDisplay().hideTooltip(all).hiddenComponents(flags).build());
        return true;
    }
}
