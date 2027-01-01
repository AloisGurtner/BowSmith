package at.alois.bowsmith;

import java.util.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.*;

final class CommandGuide {
    static final Map<String,String> aliases=Map.of("starter","kit","equipment","survival","maxlevel","max",
        "souls","spirits","locateprism","white","testrules","rules");
    static final List<String> grades=List.of("raw","cut","polished","pristine");
    static List<String> complete(CommandSender sender,String[] args){
        boolean debug=sender.hasPermission("bowsmith.debug");
        List<String> choices=new ArrayList<>();
        if(args.length==1){
            choices.addAll(List.of("help","pack"));
            if(sender.isOp())choices.add("admin");
            if(debug)choices.addAll(List.of("starter","equipment","testkit","templates","template","finder","maxlevel","souls","inspect","locateprism","debug","testrules","reload"));
        }else if(debug && args.length==2 && args[0].equalsIgnoreCase("template")){
            for(var t:Template.values())choices.add(t.key());
        }else if(debug && args.length==3 && args[0].equalsIgnoreCase("template"))choices.addAll(List.of("1","2","3","4","5"));
        else if(debug && args.length==2 && args[0].equalsIgnoreCase("testkit"))choices.addAll(grades);
        if(args.length==0)return List.of();
        String prefix=args[args.length-1].toLowerCase(Locale.ROOT);
        return choices.stream().filter(s->s.startsWith(prefix)).toList();
    }
    static void line(Player p,String command,String hint){
        p.sendMessage(text("/bow "+command,AQUA).append(text("  "+hint,GRAY)));
    }
    static void show(Player p){
        p.sendMessage(text("BowSmith • Commands",GOLD));
        line(p,"pack","Request the resource pack");
        if(p.isOp())line(p,"admin","Settings, strength and item catalogue");
        if(!p.hasPermission("bowsmith.debug"))return;
        line(p,"starter","Bow and starter upgrades");
        line(p,"equipment","Survival gear and travel tools");
        line(p,"testkit <grade>","All upgrades • raw, cut, polished, pristine");
        line(p,"templates","One of each template");
        line(p,"template <name> [1-5]","One template at a chosen level");
        line(p,"finder","Receive a Geode Finder");
        line(p,"locateprism","Nearby Prism coordinates");
        line(p,"inspect","Show held bow slots and XP");
        line(p,"maxlevel","Set installed templates to V");
        line(p,"souls","Raise Soul Reaper to 2,500 souls");
        line(p,"debug","Toggle live combat and loot messages");
        line(p,"testrules","Change world rules • keep inventory, sleep 0%");
        line(p,"reload","Reload BowSmith settings");
    }
}
