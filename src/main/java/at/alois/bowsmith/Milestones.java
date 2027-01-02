package at.alois.bowsmith;

import com.google.gson.JsonObject;
import java.util.*;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.server.ServerLoadEvent;
import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import com.google.gson.JsonArray;

final class Milestones implements Listener {
    enum Goal {
        // These links control the vanilla tree layout only. Criteria remain independent.
        ROOT("bowsmith",null,"fletching_table","BowSmith","Open a Fletching Table."),
        SENSE("a_sixth_sense",ROOT,"clock:geode_finder","A Sixth Sense","Detect a Crystal Core using a Geode Finder."),
        CORE("diamonds_arent_forever",SENSE,"white_dye:prism_gem","Diamonds Aren't Forever","Obtain a Gem from a Crystal Core."),
        CUT("rough_around_the_edges",CORE,"red_dye:cut_blood_gem","Rough Around the Edges","Upgrade a Raw Gem into a Cut Gem."),
        CROWN("the_crown_jewel",CUT,"purple_dye:pristine_echo_gem","The Crown Jewel","Craft a Pristine Gem."),
        COLORS("true_colors",CROWN,"amethyst_cluster","True Colors","Collect all eight types of Gems.",50),
        ART("an_ancient_art",ROOT,"netherite_upgrade_smithing_template:hourglass","An Ancient Art","Obtain a Bow Template."),
        COPY("worth_every_diamond",ART,"diamond_block","Worth Every Diamond","Duplicate a Bow Template."),
        WAR("the_art_of_war",COPY,"experience_bottle","The Art of War","Reach Level V with a Bow Template."),
        LEGEND("legends_never_die",WAR,"netherite_upgrade_smithing_template:sonic","Legends Never Die","Obtain a legendary Bow Template."),
        ARCHIVES("the_lost_archives",LEGEND,"knowledge_book","The Lost Archives","Collect the 19 original Bow Templates.",100),
        STRING("string_theory",ROOT,"bow","String Theory","Upgrade a Bow at a Fletching Table."),
        FULL("bow_up",STRING,"bow","Bow Up","Equip a Bow with two Templates and two Gems."),
        MASTER("bow_before_me",FULL,"bow","Bow Before Me","Equip a Bow with two Level V Templates and two Pristine Gems.",100),
        SECRET("exploding_feathers",MASTER,"feather","Exploding Feathers","Kill a Chicken with a fully charged Sonic shot from a fully upgraded Bow.",100),
        CORNER("around_the_corner",STRING,"netherite_upgrade_smithing_template:shatter","Around the Corner","Hit a mob around a corner using wooden splinters."),
        GHAST("a_ghastly_distance",CORNER,"ghast_tear","A Ghastly Distance","Kill a Ghast from at least 60 blocks away using an upgraded Bow.",50);

        final NamespacedKey key;
        final Goal parent;
        final String icon,title,description;
        final int xp;
        Goal(String id,Goal parent,String icon,String title,String description){
            this(id,parent,icon,title,description,0);
        }
        Goal(String id,Goal parent,String icon,String title,String description,int xp){
            key=new NamespacedKey("bowsmith","progress/"+id);
            this.parent=parent;this.icon=icon;this.title=title;this.description=description;this.xp=xp;
        }
        List<String> criteria(){
            if(this==COLORS)return Arrays.stream(Gem.values()).map(Milestones::gemKey).toList();
            if(this==ARCHIVES)return Arrays.stream(Template.values()).filter(t->t!=Template.HOOK && t!=Template.SIGNAL && t!=Template.IRON).map(Template::key).toList();
            return List.of("done");
        }
        String frame(){
            if(xp>0)return "challenge";
            return switch(this){case CROWN,WAR,LEGEND,FULL,CORNER->"goal";default->"task";};
        }
        String json(){
            JsonObject root=new JsonObject(),display=new JsonObject(),item=new JsonObject();
            if(parent!=null)root.addProperty("parent",parent.key.toString());
            else display.addProperty("background","minecraft:gui/advancements/backgrounds/adventure");
            var parts=icon.split(":");
            item.addProperty("id","minecraft:"+parts[0]);
            JsonObject components=new JsonObject();
            if(parts.length>1){
                var data=new JsonObject();var labels=new JsonArray();
                labels.add("bowsmith:"+parts[1]);data.add("strings",labels);
                components.add("minecraft:custom_model_data",data);
            }
            if(this==FULL||this==MASTER)components.addProperty("minecraft:enchantment_glint_override",true);
            if(components.size()>0)item.add("components",components);
            display.add("icon",item);
            display.addProperty("title",title);display.addProperty("description",description);
            display.addProperty("frame",frame());display.addProperty("hidden",this==SECRET);
            display.addProperty("announce_to_chat",true);root.add("display",display);
            var criteria=new JsonObject();var required=new JsonArray();
            for(String key:criteria()){
                var done=new JsonObject();done.addProperty("trigger","minecraft:impossible");
                criteria.add(key,done);var one=new JsonArray();one.add(key);required.add(one);
            }
            root.add("criteria",criteria);root.add("requirements",required);
            if(xp>0){var rewards=new JsonObject();rewards.addProperty("experience",xp);root.add("rewards",rewards);}
            return root.toString();
        }
    }
    private final BowSmith plugin;
    private final EnumSet<Goal> registered=EnumSet.noneOf(Goal.class);
    Milestones(BowSmith plugin){this.plugin=plugin;}

    @EventHandler public void start(ServerLoadEvent event){install();}
    @EventHandler public void reload(ServerResourcesReloadedEvent event){install();}

    @SuppressWarnings("deprecation")
    private void install(){
        registered.clear();
        for(Goal g:Goal.values()){
            try{
                var a=Bukkit.getAdvancement(g.key);
                if(a==null)a=Bukkit.getUnsafe().loadAdvancement(g.key,g.json());
                if(a!=null && a.getCriteria().containsAll(g.criteria()))registered.add(g);
                else plugin.getLogger().warning("Unavailable advancement "+g.key);
            }catch(RuntimeException ex){
                plugin.getLogger().warning("Cannot register "+g.key+" ("+ex.getMessage()+")");
            }
        }
    }

    static String gemKey(Gem g){return g.name().toLowerCase(Locale.ROOT);}
    private boolean completed(Player p,Goal g){
        var a=Bukkit.getAdvancement(g.key);
        return a!=null && p.getAdvancementProgress(a).isDone();
    }
    // Paper fires the completion event synchronously. Some award paths are silent.
    private record Completion(UUID player,NamespacedKey key){}
    private final Set<Completion> pending=new HashSet<>();

    static Component announcement(Goal goal,Component player){
        var color=goal.xp>0?NamedTextColor.DARK_PURPLE:NamedTextColor.GREEN;
        var title=Component.text("["+goal.title+"]",color)
            .hoverEvent(Component.text(goal.title+"\n"+goal.description,color));
        return Component.translatable("chat.type.advancement."+goal.frame(),player,title);
    }
    static boolean visible(Player p){
        return Boolean.TRUE.equals(p.getWorld().getGameRuleValue(GameRules.SHOW_ADVANCEMENT_MESSAGES));
    }
    @EventHandler(priority=EventPriority.LOWEST)
    public void completion(PlayerAdvancementDoneEvent event){
        var key=event.getAdvancement().getKey();
        if(!key.getNamespace().equals("bowsmith"))return;
        var player=event.getPlayer();
        pending.remove(new Completion(player.getUniqueId(),key));
        if(event.message()!=null || !visible(player))return;
        for(var goal:Goal.values())if(goal.key.equals(key)){
            event.message(announcement(goal,player.displayName()));
            break;
        }
    }
    void grant(Player p,Goal g){award(p,g,"done");}
    boolean award(Player p,Goal g,String criterion){
        if(!registered.contains(g)||p.getGameMode()!=GameMode.SURVIVAL)return false;
        var a=Bukkit.getAdvancement(g.key);
        if(a==null)return false;
        var progress=p.getAdvancementProgress(a);
        if(!a.getCriteria().contains(criterion)||progress.isDone()||progress.getDateAwarded(criterion)!=null)return false;
        var notice=new Completion(p.getUniqueId(),g.key);
        if(!pending.add(notice))return false;
        try{
            if(!progress.awardCriteria(criterion)||!progress.isDone())return false;
            if(pending.contains(notice) && visible(p)){
                var message=announcement(g,p.displayName());
                for(var viewer:Bukkit.getOnlinePlayers())if(viewer.canSee(p))viewer.sendMessage(message);
            }
            return true;
        }finally{pending.remove(notice);}
    }

    void obtained(Player p,String id){
        if(registered.isEmpty())return;
        Gem gem=Gem.parse(id);
        if(gem!=null)award(p,Goal.COLORS,gemKey(gem));
        Template t=Template.by(id);
        if(t!=null){
            grant(p,Goal.ART);
            if(t.legendary())grant(p,Goal.LEGEND);
            award(p,Goal.ARCHIVES,t.key());
        }
    }
    static boolean maxed(Sockets s){
        if(s.count()!=4 || s.xp[0]<8000 || s.xp[1]<8000)return false;
        for(int i=2;i<4;i++)if(Gem.parse(s.get(i))==null || Gem.tier(s.get(i))!=3)return false;
        return true;
    }
    void equipped(Player p,Sockets s,boolean inserted){
        if(registered.isEmpty()||p.getGameMode()!=GameMode.SURVIVAL)return;
        if(inserted)grant(p,Goal.STRING);
        if(s.count()==4)grant(p,Goal.FULL);
        if(maxed(s))grant(p,Goal.MASTER);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void crafted(CraftItemEvent e){
        if(!(e.getWhoClicked() instanceof Player p)||p.getGameMode()!=GameMode.SURVIVAL||
           !plugin.workshop.own(e.getRecipe())||Copies.own(e.getRecipe()))return;
        var result=e.getCurrentItem();
        String id=plugin.tag(result);
        var gem=Gem.parse(id);
        if(gem==null||Gem.tier(id)==0||!(e.getRecipe() instanceof Keyed k)||
            !k.getKey().equals(plugin.workshop.key(gem,Gem.tier(id)-1)))return;
        switch(e.getAction()){
            case MOVE_TO_OTHER_INVENTORY -> {
                if(p.getInventory().firstEmpty()<0 && Arrays.stream(p.getInventory().getStorageContents())
                    .noneMatch(it->it!=null&&it.isSimilar(result)&&it.getAmount()<it.getMaxStackSize()))return;
            }
            case PICKUP_ALL,PICKUP_SOME,PICKUP_HALF,PICKUP_ONE,DROP_ALL_SLOT,DROP_ONE_SLOT,HOTBAR_SWAP,HOTBAR_MOVE_AND_READD -> {}
            default -> {return;}
        }
        if(Gem.tier(id)==1)grant(p,Goal.CUT);
        if(Gem.tier(id)==3)grant(p,Goal.CROWN);
    }
    static boolean ghastKill(Stats stats,double distance){
        return distance>=60 && stats.slots.count()>0;
    }
    static boolean secret(Sockets s,boolean sonic,boolean spirit){
        return sonic&&!spirit&&s.level(Template.SONIC)==5&&maxed(s);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void death(EntityDeathEvent event){
        var victim=event.getEntity();
        if(registered.isEmpty()||!(victim instanceof Ghast || victim instanceof Chicken))return;
        var direct=event.getDamageSource().getDirectEntity();
        if(!(direct instanceof AbstractArrow))return;
        Shot shot=plugin.combat.flight.get(direct);
        if(shot==null)return;
        var p=shot.player();
        if(p==null||p.getGameMode()!=GameMode.SURVIVAL)return;
        if(victim instanceof Ghast && ghastKill(shot.stats,shot.horizontal(victim.getLocation())))grant(p,Goal.GHAST);
        if(victim instanceof Chicken && secret(shot.stats.slots,shot.sonic,shot.spirit) && completed(p,Goal.MASTER) && award(p,Goal.SECRET,"done"))
            victim.getWorld().spawnParticle(Particle.ITEM,victim.getLocation().add(0,.35,0),24,.25,.25,.25,.12,new ItemStack(Material.FEATHER));
    }
}
