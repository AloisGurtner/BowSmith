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
    static String number(int value){return String.format(Locale.US,"%,d",value);}
    static Component attribute(String value,TextColor color){
        String symbol=value.substring(0,1);
        var glyph=text(symbol).font(net.kyori.adventure.key.Key.key("bowsmith","marks"));
        // Unpacked clients only see the standard character.
        return Component.translatable().key("tooltip.bowsmith.mark").fallback(symbol).arguments(glyph)
            .color(color).decoration(TextDecoration.ITALIC,false).build().append(text(value.substring(1)));
    }
    static Component souls(int n){
        int count=Reaper.capacity(n);
        return attribute("☠ "+number(n)+(count<5?"/"+number(Reaper.GATES[count]):"")+" Souls",LIGHT_PURPLE);
    }
    static Component gem(Gem g,int q,boolean grade){
        var result=line(g.title(),color(g));
        if(grade)result=result.append(text(" "+Gem.QUALITY[q],GRAY));
        return result.append(text(" "+"◆".repeat(q+1),color(g)))
            .append(text("◇".repeat(3-q),DARK_GRAY));
    }
    static List<Component> lines(Sockets s){return lines(s,false);}
    static List<Component> lines(Sockets s,boolean broken){
        var lore=new ArrayList<Component>();
        for(int i=0;i<2;i++) if(!s.get(i).isEmpty()){
            var row=line(Template.label(s.get(i),s.xp[i]),Template.rare(s.get(i))?GOLD:AQUA);
            int level=Template.level(s.xp[i]);
            if(level<5)row=row.append(text(" · "+number((int)s.xp[i])+"/"+number(Template.threshold(level+1))+" XP",GRAY));
            lore.add(row);
            if(Template.by(s.get(i))==Template.REAPER)lore.add(souls(s.souls));
        }
        boolean first=true;
        for(int i=2;i<4;i++){
            String id=s.get(i);
            if(id.isEmpty())continue;
            if(first && !lore.isEmpty())lore.add(line("",GRAY));
            first=false;
            var g=Gem.parse(id);
            lore.add(g==null?line("Legacy socket",GRAY):gem(g,Gem.tier(id),false));
        }
        if(broken)return lore;
        var stats=new Stats(s);
        boolean gap=true;
        for(int sign:new int[]{1,-1})for(var stat:Gem.Stat.values()){
            int n=stats.percent(stat);
            if(n*sign<=0)continue;
            if(gap){lore.add(line("",GRAY));gap=false;}
            lore.add(line(amount(n)+" "+stat.label,n>0?GREEN:RED));
        }
        if(stats.windMax()>0)lore.add(line("+"+stats.windMax()+"% Damage at 60+ Blocks",GREEN));
        return lore;
    }
    private static final String WEAR="bowsmith.durability";
    private static final String BOTH=WEAR+".both";
    static void hideWear(ItemStack item){
        var display=item.getData(TOOLTIP_DISPLAY);
        var flags=new HashSet<>(display==null?Set.<io.papermc.paper.datacomponent.DataComponentType>of():display.hiddenComponents());
        flags.add(DAMAGE);
        flags.add(MAX_DAMAGE);
        item.setData(TOOLTIP_DISPLAY,TooltipDisplay.tooltipDisplay().hideTooltip(display!=null && display.hideTooltip()).hiddenComponents(flags).build());
    }
    static boolean refresh(ItemStack bow, Sockets s) {
        var old=bow.lore();
        List<Component> lore=new ArrayList<>();
        boolean owned=false,ownMax=false;
        if(old!=null)for(Component row:old){
            if(BOTH.equals(row.insertion())){owned=true;ownMax=true;}
            else if(WEAR.equals(row.insertion()))owned=true;
            else if(!MARK.equals(row.insertion()))lore.add(row);
        }
        if(s.count()>0 && (!lore.isEmpty() || bow.getType()==Material.BOW && !bow.getEnchantments().isEmpty()))
            lore.add(line("",GRAY).insertion(MARK));
        for(Component row:lines(s,bow.getType()!=Material.BOW))lore.add(row.insertion(MARK));
        // Preserve other plugins' hidden components and restore vanilla on removal.
        boolean isBow=bow.getType()==Material.BOW;
        var display=isBow?bow.getData(TOOLTIP_DISPLAY):null;
        boolean hidden=display!=null && display.hiddenComponents().contains(DAMAGE);
        boolean maxHidden=display!=null && display.hiddenComponents().contains(MAX_DAMAGE);
        boolean show=false;
        if(isBow && s.count()>0 && (owned || !hidden)
                && bow.getItemMeta() instanceof Damageable meta && !meta.isUnbreakable()){
            int max=meta.hasMaxDamage()?meta.getMaxDamage():Material.BOW.getMaxDurability();
            int left=Math.clamp(max-meta.getDamage(),0,max);
            lore.add(line("Durability: "+left+" / "+max,GRAY).insertion(ownMax || !maxHidden?BOTH:WEAR));
            show=true;
        }
        boolean changed=!Objects.equals(lore,old) && !(old==null && lore.isEmpty());
        if(changed)bow.lore(lore.isEmpty()?null:lore);
        if(isBow && BowTrims.sync(bow,s))changed=true;
        if(!isBow || (!owned && !show))return changed;
        if(show){
            if(hidden && maxHidden)return changed;
            hideWear(bow);
            return true;
        }
        var flags=new HashSet<>(display==null?Set.<io.papermc.paper.datacomponent.DataComponentType>of():display.hiddenComponents());
        flags.remove(DAMAGE);
        if(ownMax)flags.remove(MAX_DAMAGE);
        boolean all=display!=null && display.hideTooltip();
        if(flags.isEmpty() && !all)bow.resetData(TOOLTIP_DISPLAY);
        else bow.setData(TOOLTIP_DISPLAY,TooltipDisplay.tooltipDisplay().hideTooltip(all).hiddenComponents(flags).build());
        return true;
    }
}
