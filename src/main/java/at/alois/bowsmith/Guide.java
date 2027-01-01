package at.alois.bowsmith;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.*;
import static at.alois.bowsmith.Details.line;
import static net.kyori.adventure.text.format.NamedTextColor.*;
import static org.bukkit.Material.*;

/** A read-only view. Navigation state belongs to this window only. */
final class Guide implements InventoryHolder {
    private final BowSmith plugin;
    private final Inventory inv=Bukkit.createInventory(this,54,Visuals.panel("Fletching Guide"));
    private final Map<Integer,Runnable> links=new HashMap<>();
    private final Deque<Runnable> pages=new ArrayDeque<>();
    private static final int[] GRID={11,12,13,20,21,22,29,30,31};
    final Runnable returnToTable;

    Guide(BowSmith plugin,Runnable back){
        this.plugin=plugin;
        returnToTable=back;
        show(this::home);
    }
    public Inventory getInventory(){return inv;}
    boolean exit(int slot){return slot==53 || (slot==45 && pages.size()==1);}
    boolean click(int slot){
        var action=links.get(slot);
        if(action==null)return false;
        action.run();
        return true;
    }
    private void show(Runnable page){
        if(pages.size()>=12){pages.clear();pages.push(this::home);}
        pages.push(page);page.run();
    }
    private static ItemStack icon(Material type,String title,String... lines){
        var icon=new ItemStack(type==NETHERITE_UPGRADE_SMITHING_TEMPLATE?BRICK:type);
        if(icon.getType()!=type)icon.editMeta(m->m.setItemModel(type.getKey()));
        return label(icon,title,lines);
    }
    private static ItemStack label(ItemStack it,String title,String... lines){
        it.editMeta(m->{
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            m.displayName(line(title,AQUA));
            m.lore(Arrays.stream(lines).map(s->line(s,s.startsWith("›")?YELLOW:GRAY)).toList());
        });
        return it;
    }
    static ItemStack help(){
        var it=icon(BOOK,"Fletching Guide");
        it.editMeta(m->Visuals.model(m,"help"));
        return it;
    }
    private void link(int slot,ItemStack icon,Runnable next){
        inv.setItem(slot,icon);
        links.put(slot,()->show(next));
    }
    private void tab(int slot,int active,Material material,String title,Runnable page){
        var it=icon(material,title);
        Visuals.highlight(it,slot==active);
        inv.setItem(slot,it);
        links.put(slot,()->{
            pages.clear();
            pages.push(this::home);
            show(page);
        });
    }
    private void page(int active,Material type,String name,String... lines){
        links.clear();
        inv.clear();
        tab(1,active,BOW,"Getting Started",this::start);
        tab(2,active,NETHERITE_UPGRADE_SMITHING_TEMPLATE,"Templates",this::templates);
        tab(3,active,AMETHYST_SHARD,"Gems",this::gems);
        tab(4,active,CRAFTING_TABLE,"Crafting",this::recipes);
        tab(5,active,EXPERIENCE_BOTTLE,"Progression",this::xp);
        tab(6,active,CLOCK,"Geodes",this::geodes);
        tab(7,active,ANVIL,"Broken Bows",this::broken);
        inv.setItem(47,icon(type,name,lines));
        inv.setItem(45,icon(ARROW,"Back",pages.size()==1?"› Fletching Table":"› Previous page"));
        if(pages.size()>1){
            links.put(45,()->{pages.pop();pages.element().run();});
            inv.setItem(49,icon(BOOK,"Guide Index","› All topics"));
            links.put(49,()->{pages.clear();show(this::home);});
        }
        inv.setItem(53,icon(FLETCHING_TABLE,"Return to Table","› Resume editing your bow"));
    }
    private void home(){
        page(0,BOOK,"Fletching Guide","Use the tabs above to switch topics.");
        link(19,icon(BOW,"Getting Started","› Equip your first upgrade"),this::start);
        link(21,icon(NETHERITE_UPGRADE_SMITHING_TEMPLATE,"Bow Templates","› Effects, levels and locations"),this::templates);
        link(23,icon(AMETHYST_SHARD,"Gemstones","› Compare bonuses and penalties"),this::gems);
        link(25,icon(CRAFTING_TABLE,"Crafting Recipes","› View crafting grids"),this::recipes);
        link(29,icon(EXPERIENCE_BOTTLE,"XP & Progression","› Rewards and level thresholds"),this::xp);
        link(31,label(plugin.finder.item(),"Geodes & Exploration","› Find and mine crystal cores"),this::geodes);
        link(33,icon(ANVIL,"Broken Bows","› Recover installed upgrades"),this::broken);
    }
    private void start(){
        page(1,BOW,"Getting Started","Read from left to right.");
        inv.setItem(19,icon(FLETCHING_TABLE,"1 • Select a bow","Right-click a Fletching Table.","Sneak to use your held item instead.","Hold a bow or click one in your inventory.","Your bow stays in its original slot."));
        link(21,icon(PAPER,"2 • Choose effects","Left slots hold two different templates.",plugin.admin.tuning.pairs?"Two legendaries allowed.":"Only one legendary is active.","› Browse templates"),this::templates);
        link(23,icon(EMERALD,"3 • Tune your stats","Right slots hold two optional gems.","Matching gems can stack their bonuses.","› Compare gems"),this::gems);
        inv.setItem(25,icon(ARROW,"4 • Install or remove","Shift-click to insert automatically.","Or drop an upgrade into a matching slot.","Click an installed upgrade to take it back.","Changes are saved immediately."));
    }
    static String location(Template t){
        return switch(t){
            case TIDAL->"Ocean Ruins";
            case SHATTER->"Shipwrecks";
            case HOUR->"Desert Pyramids";
            case CURSE->"Jungle Temples";
            case FROST->"Igloo Basements";
            case PIERCE->"Pillager Outposts";
            case SIEGE->"Woodland Mansions";
            case RICO->"Mineshafts";
            case SILENCE,SONIC->"Ancient Cities";
            case GUST->"Trial Chambers and Vaults";
            case SEEK->"Strongholds";
            case PHASE->"Ruined Portals";
            case HARVEST,REAPER->"Nether Fortresses";
            case GOLD->"Bastion Remnants";
            case LEV->"End City Towers";
            case HOOK->"Fishing · Enchanted Books";
            case SIGNAL->"Abandoned Camps";
            case IRON->"Villages";
            case HEAVY->"End Ships";
            case VOID->"End Cities and Ships";
        };
    }
    private void templates(){
        page(2,PAPER,"Bow Templates","Bottom row • Legendary","› Select a template to compare levels");
        int ordinary=0,rare=0;
        for(var t:Template.values()){
            int slot=t.legendary()?39+rare++:ordinary>=16?30+ordinary-16:9+ordinary+(ordinary/8)+(ordinary%8>=4?1:0);
            if(!t.legendary())ordinary++;
            var it=plugin.item(t.id());
            it.editMeta(m->{
                m.displayName(line(t.name,t.legendary()?GOLD:AQUA));
                m.lore(List.of(line(t.hint,GRAY),line(location(t),DARK_AQUA),plugin.admin.allowed(t)?line("› View levels I–V",YELLOW):line("Disabled on this server",DARK_GRAY)));
            });
            link(slot,it,()->template(t));
        }
    }
    private void template(Template t){
        page(2,BOOK,t.name,t.hint,t.legendary()?"Legendary • Cannot be copied":"Standard • Can be copied",
            "Hover over levels I–V for stats.");
        for(int lv=1;lv<=5;lv++){
            var it=plugin.templateItem(t.id(),Template.threshold(lv),0);
            var lines=new ArrayList<String>();
            it.setAmount(lv);
            lines.add(t.hint);lines.add(t.detail(lv));lines.addAll(t.instructions(lv));
            lines.add(Template.threshold(lv)+" total XP");
            inv.setItem(18+2*(lv-1),label(it,t.name+" "+Template.ROMAN[lv],lines.toArray(String[]::new)));
        }
        boolean fishing=t==Template.HOOK;
        String chance=String.format(Locale.ROOT,fishing?"%.2f%% per enchanted book":"%.2f%% per eligible loot roll",plugin.treasure.percent(t));
        if(!plugin.admin.allowed(t))chance="Effect disabled on this server";
        else if(!plugin.admin.on(fishing?Admin.Switch.FISHING:Admin.Switch.LOOT))chance="Drops disabled on this server";
        inv.setItem(38,icon(fishing?FISHING_ROD:CHEST,location(t),chance));
        inv.setItem(31,icon(TARGET,"Field tip",tips(t)));
        int strength=plugin.admin.tuning.percent(t);
        if(strength!=100)inv.setItem(13,icon(BLAZE_POWDER,"Server strength",Tuning.label(t)+" • "+strength+"%","Level cards show base values."));
        link(40,icon(EXPERIENCE_BOTTLE,"Level up","› How XP works"),this::xp);
        if(!t.legendary())link(42,icon(CRAFTING_TABLE,"Copy this template","› View recipe"),()->copy(t));
        else if(t==Template.REAPER)inv.setItem(42,icon(SOUL_LANTERN,"Spirit arrows","Unlock 1 to 5 spirits at","0, 25, 100, 500 and 2,500 souls.","Full draw fires all ready spirits.","One spirit recharges per volley.","Bow kills add permanent souls.","Power applies. Spirits cannot crit.","Each doubling past 2,500 souls","adds 1 percentage point of damage."));
    }
    private static String[] tips(Template t){
        String tip=switch(t){
            case TIDAL -> "Draw fully for maximum push.|Aim behind a target to push it closer.";
            case SHATTER -> "Aim beside a group.|Splinters can also trigger Levitation.";
            case HOUR -> "Watch the charge bar after full draw.|Pulse gems shorten the extra wait.";
            case CURSE -> "Hit first, then let an ally follow up.|Repeated marks refresh the timer.";
            case FROST -> "Full draws build frost faster.|At 100 Frost, freeze for 3s.|Leather blocks freeze damage.";
            case PIERCE -> "Line up targets in a narrow passage.|Each pass reduces the next hit.";
            case SIEGE -> "At I–III, fire twice within 3s.|A spirit volley counts as one shot.|At IV–V, a shield break halves damage.";
            case RICO -> "Shoot at a shallow angle to reach|around a corner.";
            case SILENCE -> "Muffles your shots. Bosses resist it.|Distant mobs lose you for 3s.|Nearby mobs can still detect you.";
            case GUST -> "Hit the ground near a target.|Direct hits launch it less.|Shoot near your feet to jump.";
            case SEEK -> "Aim normally and allow for arrow drop.|Arrows turn toward one visible enemy|for up to 3 ticks near the target.";
            case PHASE -> "I Leaves · II Glass panes · III Glass|IV Wooden fences · V Iron bars|From III, 1 solid costs 3 layers.|Leave room for the arrow to exit.";
            case HARVEST -> "Time your kills two seconds apart|to heal from both.";
            case GOLD -> "Every gold trim counts.|Gold armor takes priority over its trim.|Gear is checked when you shoot.";
            case LEV -> "After the effect, targets resist|another lift for eight seconds.";
            case HEAVY -> "The drop starts at the arrow’s peak.|Shoot from above for a longer fall.";
            case HOOK -> "Draw fully for a stronger pull.|Bosses resist it. Keep a block of space.";
            case SIGNAL -> "After leaving: 1s burn, 1.5s glow.|Water and Fire Resistance prevent burns.";
            case IRON -> "Any draw launches on a direct hit.|Hold longer for damage and defense.|Protection ends when you release.|Launch cooldown: 4s per target.";
            case SONIC -> "Charge to bypass a shield.|Sonic takes priority over Siege.|A miss still starts the cooldown.";
            case REAPER -> "Fire early to save ready spirits.|A full draw fires every ready spirit.|Firing never spends collected souls.";
            case VOID -> "Aim at the floor to anchor a vortex.|Fire through it while enemies gather.|Cooldown: 4s.";
        };
        return tip.split("[|]");
    }
    private void gems(){
        page(3,AMETHYST_SHARD,"Gemstones","› Choose a gem to compare all four grades");
        int i=0;
        for(var g:Gem.values()){
            int slot=18+i+(i>=4?1:0);i++;
            link(slot,label(plugin.item(g.id(0)),g.title,"Boosts "+g.bonus.label,"Reduces "+g.penalty.label+" until Pristine","› Compare grades and recipes"),()->gem(g));
        }
        link(31,label(plugin.item("WHITE"),"Prism Gem","Used to upgrade colored gems.","Cannot be socketed.","› Find a geode"),this::geodes);
    }
    private void gem(Gem g){
        page(3,AMETHYST_SHARD,g.title,"Hover to compare grades.","Click a crafting table to upgrade.");
        for(int i=0;i<4;i++){
            int q=i;
            inv.setItem(19+i*2,plugin.item(g.id(i)));
            if(i<3)link(28+i*2,icon(CRAFTING_TABLE,"Craft "+Gem.QUALITY[i+1]+" "+g.title,"› Show the recipe"),()->upgrade(g,q));
        }
        inv.setItem(34,icon(NETHER_STAR,"Pristine","Maximum bonus. No penalty."));
        if(g==Gem.JADE || g==Gem.RUBY || g==Gem.AMBER)
            inv.setItem(33,icon(CLOCK,"Ability Charge Speed","Only affects extra charge time.","Normal bow draw speed stays the same."));
        if(g==Gem.AQUAMARINE)inv.setItem(33,icon(ARROW,"Tailwind","Extra damage grows from 20 to 60 blocks.","Up to +5% per Pristine gem.","Horizontal distance only. Both gems stack."));
    }
    private void recipes(){
        page(4,CRAFTING_TABLE,"Crafting Recipes","Choose an ingredient to get started.");
        link(21,icon(PAPER,"Copy a template","Legendary templates cannot be copied.","› Choose a template"),()->{
            page(4,PAPER,"Copy a template","› Select a template to see its recipe");
            int i=0;
            for(var t:Template.values())if(!t.legendary()){
                int slot=i>=16?39+i-16:18+i+i/8+(i%8>=4?1:0);i++;
                link(slot,label(plugin.item(t.id()),t.name,"› View recipe"),()->copy(t));
            }
        });
        link(23,icon(AMETHYST_SHARD,"Upgrade a gemstone","Select a gem, then choose a grade.","› Choose a gem"),this::gems);
    }
    private void copy(Template t){
        page(4,CRAFTING_TABLE,"Copy • "+t.name,"Use this exact pattern.","The original keeps its XP.");
        for(int i=0;i<9;i++)inv.setItem(GRID[i],new ItemStack(Copies.ingredient(t,i)));
        inv.setItem(GRID[1],plugin.item(t.id()));
        inv.setItem(GRID[4],new ItemStack(Material.valueOf(t.ingredient)));
        inv.setItem(23,icon(ARROW,"Craft one copy","Keep one inventory slot free.","Use an empty cursor."));
        inv.setItem(25,label(plugin.item(t.id()),t.name+" I","New copy • 0 XP","The original stays in the grid."));
    }
    private void upgrade(Gem g,int q){
        page(4,CRAFTING_TABLE,"Upgrade • "+g.title,"Shapeless • Any arrangement works.");
        inv.setItem(GRID[0],plugin.item(g.id(q)));
        inv.setItem(GRID[1],plugin.item(g.id(q)));
        for(int i=0;i<Gem.COST[q];i++)inv.setItem(GRID[i+2],plugin.item("WHITE"));
        inv.setItem(23,icon(ARROW,"Craft one gem","2 matching "+Gem.QUALITY[q]+" gems",Gem.COST[q]+" × Prism Gem"));
        inv.setItem(25,plugin.item(g.id(q+1)));
    }
    private void xp(){
        page(5,EXPERIENCE_BOTTLE,"XP & Progression",plugin.admin.on(Admin.Switch.XP)?"Both templates earn the full reward.":"Template XP is paused on this server.");
        for(int i=1;i<=5;i++){
            var step=icon(EXPERIENCE_BOTTLE,"Level "+Template.ROMAN[i],Template.threshold(i)+" total XP");
            step.setAmount(i);inv.setItem(9+2*(i-1),step);
        }
        inv.setItem(29,icon(ARROW,"Survival combat","Deal damage and land killing blows.","A typical hostile gives 0.5 XP per HP","plus 3 XP for the kill.","PvP and command spawns give no XP."));
        inv.setItem(31,icon(DRAGON_HEAD,"Boss participation","Deal at least this much damage","and stay online until the boss dies.","Warden • 100 HP for 10 XP","Wither • 50 HP for 150 XP","Ender Dragon • 40 HP for 250 XP"));
        if(!plugin.admin.on(Admin.Switch.FARM))inv.setItem(33,icon(CLOCK,"Repeated kills","Farm limits are off on this server."));
        else inv.setItem(33,icon(CLOCK,"Repeated kills","Spawner mobs give at most 25%.","After 50 local kills in five minutes,","each kill earns a smaller share.","Non-boss XP budget • 390 maximum","+130 XP per minute"));
    }
    private void geodes(){
        page(6,AMETHYST_BLOCK,"Geodes & Exploration","Explore new Overworld terrain.");
        inv.setItem(19,icon(AMETHYST_CLUSTER,"Amethyst geodes","Look for small cores on floors and walls.","A suitable geode has 2–3 colored cores","of one type and one white Prism core."));
        inv.setItem(21,label(plugin.finder.item(),"Geode Finder","Trade with a level 3+ Fletcher.","Base price • 16 emeralds + 1 compass","Right-click in your main hand.",Finder.USES+" scans • "+Finder.TICKS/20+"s cooldown","A scan counts even without a signal."));
        inv.setItem(23,icon(COMPASS,"Read the signal","Searches loaded terrain within "+Finder.RANGE+" blocks.","The arrow is relative to your facing.","↓ means behind you. Below means deeper.","A higher chime means you are closer."));
        inv.setItem(25,icon(IRON_PICKAXE,"Mine carefully","Use iron, diamond or netherite.","Other tools destroy the core without loot.","Keep the same tool until it breaks the core.","Fortune increases all gem drops.","Silk Touch gives one gem."));
        link(40,label(plugin.item("WHITE"),"Prism Gem","› Browse gem upgrades"),this::gems);
    }
    private void broken(){
        page(7,ANVIL,"Broken Bows","Protect the upgrades before replacing your bow.");
        inv.setItem(20,icon(BOW,"When a bow breaks","A bow with upgrades becomes a Broken Bow.","It cannot shoot or be repaired.","Its name and enchantments are lost."));
        inv.setItem(22,icon(FLETCHING_TABLE,"Recover your upgrades","Select the Broken Bow at a Fletching Table.","Click each installed upgrade to recover it.","XP, souls and gem grades are preserved."));
        inv.setItem(24,icon(CHEST,"Full inventory","Upgrades stay inside until you have room.","Removing the final upgrade consumes","the Broken Bow and frees its slot."));
    }
}
