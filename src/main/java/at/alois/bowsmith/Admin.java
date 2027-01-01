package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import static org.bukkit.Material.*;
import static net.kyori.adventure.text.format.NamedTextColor.*;

final class Admin implements Listener {
    enum Switch {
        LOOT("structure-loot","Structure loot",CHEST,true,"New structure chests and vaults"),
        GEODES("geodes","Crystal generation",AMETHYST_CLUSTER,true,"New geodes only"),
        FORTUNE("fortune","Fortune",DIAMOND_PICKAXE,true,"Extra drops from crystal cores"),
        SKELETONS("skeletons","Skeleton upgrades",SKELETON_SKULL,false,"Natural spawns · Vanilla drops"),
        PVP("pvp","Upgraded bow PvP",BOW,true,"Allow upgraded player shots to hit players"),
        TEAM("friendly-fire","Team hits",SHIELD,true,"Direct hits only · Respects server rules"),
        FARM("farm-limiter","Farm limiter",SPAWNER,true,"Repeated kills and XP / soul caps"),
        XP("xp","Template XP",EXPERIENCE_BOTTLE,true,"Earn XP from hits and kills"),
        LOCAL("private-sounds","Personal sounds",NOTE_BLOCK,true,"Menus and charge cues"),
        WORLD("world-sounds","World sounds",JUKEBOX,true,"Combat cues heard nearby"),
        FISHING("fishing","Fishing loot",FISHING_ROD,true,"Bonus Hook template with enchanted books");
        final String path,label,hint;
        final Material icon;
        final boolean initial;
        Switch(String path,String label,Material icon,boolean initial,String hint){
            this.path="settings."+path;this.label=label;this.icon=icon;this.initial=initial;this.hint=hint;
        }
    }
    final BowSmith b;
    final EnumSet<Switch> enabled=EnumSet.noneOf(Switch.class);
    final EnumSet<Template> disabled=EnumSet.noneOf(Template.class);
    int volume;
    Tuning tuning=Tuning.DEFAULT;
    Admin(BowSmith b){this.b=b;reload();}
    void reload(){
        var c=b.getConfig();
        c.set(Tuning.ROOT+"global",null); // Retired multiplier. Preserve the individual settings.
        tuning=new Tuning(c);
        enabled.clear();disabled.clear();
        for(var s:Switch.values())if(c.getBoolean(s.path,s.initial))enabled.add(s);
        for(var t:Template.values())if(!c.getBoolean("settings.templates."+t.key(),true))disabled.add(t);
        volume=Math.clamp(c.getInt("settings.volume",100),0,100);
        Audio.muted=Set.copyOf(c.getStringList("settings.muted"));
        Audio.localVolume=on(Switch.LOCAL)?volume:0;
        Audio.worldVolume=on(Switch.WORLD)?volume:0;
        if(b.combat!=null)b.combat.drawing.clear();
    }
    boolean on(Switch s){return enabled.contains(s);}
    boolean allowed(Template t){return !disabled.contains(t);}
    // Operates only on freshly decoded shot data, never on a stored inventory item.
    Sockets active(Sockets s){
        if(s==null)return null;
        for(int i=0;i<2;i++)if(disabled.contains(Template.by(s.get(i))))s.clear(i);
        if(!tuning.pairs && Template.rare(s.get(0)) && Template.rare(s.get(1)))s.clear(1);
        return s.count()==0?null:s;
    }
    boolean protectedTarget(Player from,Player target){
        if(from==null || from.equals(target))return false;
        if(!on(Switch.PVP) || !target.getWorld().getPVP())return true;
        var team=from.getScoreboard().getEntryTeam(from.getName());
        return team!=null && team.hasEntry(target.getName()) && (!on(Switch.TEAM) || !team.allowFriendlyFire());
    }
    void open(Player p){
        if(!p.isOp()){p.sendMessage("Only server operators can open this menu.");return;}
        var menu=new Menu(p);
        p.openInventory(menu.inv);
    }
    enum Page { HOME,TEMPLATES,STRENGTH,SOUNDS,CATALOGUE,TOOLS,GEMS }
    final class Menu implements InventoryHolder {
        final Inventory inv=Bukkit.createInventory(this,54,Visuals.panel("BowSmith Admin"));
        final UUID owner;
        final Map<Integer,Runnable> buttons=new HashMap<>();
        Page page=Page.HOME;
        int level=1,grade=0,soundPage=0;
        boolean right;
        final Player p;
        public Inventory getInventory(){return inv;}
        Menu(Player p){owner=p.getUniqueId();this.p=p;draw();}
        void set(int slot,ItemStack icon,Runnable action){
            var display=icon.clone();
            display.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            inv.setItem(slot,display);
            buttons.put(slot,action);
        }
        void button(int slot,Material icon,String name,String hint,Runnable action){
            // Keep the icon, but avoid default smithing, spawn and record tooltips.
            boolean neutral=icon==NETHERITE_UPGRADE_SMITHING_TEMPLATE || icon==SPAWNER || icon==MUSIC_DISC_CAT;
            var it=new ItemStack(neutral?BRICK:icon);
            it.editMeta(m->{
                if(neutral)m.setItemModel(icon.getKey());
                m.itemName(Details.line(name,name.endsWith(" • ON")?GREEN:name.endsWith(" • OFF")?RED:WHITE));
                m.lore(List.of(Details.line(hint,GRAY)));
            });
            set(slot,it,action);
        }
        void change(String key,Object value){
            b.getConfig().set(key,value);b.saveConfig();reload();
            if(key.startsWith("resource-pack."))b.packs.refresh();
        }
        void give(ItemStack it){
            if(p.getInventory().firstEmpty()<0){p.sendActionBar(Details.line("Inventory full",GRAY));return;}
            p.getInventory().addItem(it.clone());
        }
        void strength(){
            var cfg=tuning;
            int slot=9;
            for(var t:Template.values()){
                var it=b.item(t.id());
                int value=cfg.percent(t);
                it.editMeta(m->{
                    m.itemName(Details.line(t.name+" • "+value+"%",value==100?WHITE:AQUA));
                    m.lore(List.of(Details.line(Tuning.label(t),GRAY),Details.line("Left +25%   Right −25%",YELLOW)));
                });
                set(slot++,it,()->change(Tuning.ROOT+t.key(),Math.clamp(tuning.percent(t)+(right?-25:25),25,300)));
            }
            button(47,NETHER_STAR,"Max All • 300%","Set all template strengths to 300%",()->{
                for(var t:Template.values())b.getConfig().set(Tuning.ROOT+t.key(),300);
                b.saveConfig();
                reload();
            });
            button(51,DRAGON_EGG,"Legendary pairs • "+(cfg.pairs?"ON":"OFF"),
                "Off pauses the second legendary slot",()->change("settings.legendary-pairs",!tuning.pairs));
            button(49,BOOK,"Effect Strength","25–300% • Tooltips show base values",()->{});
            button(37,SOUL_LANTERN,"Spirit effects • "+cfg.spirits+"%","Left +10%   Right −10%   Default 40%",
                ()->change(Tuning.ROOT+"spirit-effects",Math.clamp(tuning.spirits+(right?-10:10),10,100)));
            button(39,cfg.stacked?TNT:FEATHER,"Volley push • "+(cfg.stacked?"Stacking":"Capped"),
                "Gust, Hook and Tidal Wave",()->change(Tuning.ROOT+"stack-push",!tuning.stacked));
            button(41,BLAZE_POWDER,"Full volley","100% spirit effects + stacking push",()->{
                b.getConfig().set(Tuning.ROOT+"spirit-effects",100);
                change(Tuning.ROOT+"stack-push",true);
            });
            button(43,CAULDRON,"Reset strength","Right-click to reset strength and volleys",()->{
                if(!right)return;
                for(var t:Template.values())b.getConfig().set(Tuning.ROOT+t.key(),100);
                b.getConfig().set(Tuning.ROOT+"spirit-effects",40);
                change(Tuning.ROOT+"stack-push",false);
            });
        }
        void tab(Page target,Material material,String label,String hint){
            int slot=target.ordinal()+1;
            button(slot,material,label,hint,()->page=target);
            var icon=inv.getItem(slot);
            Visuals.highlight(icon,page==target);
            inv.setItem(slot,icon);
        }
        void draw(){
            inv.clear();buttons.clear();
            tab(Page.HOME,COMPARATOR,"Settings","Server options");
            tab(Page.TEMPLATES,NETHERITE_UPGRADE_SMITHING_TEMPLATE,"Effects","Enable or disable templates");
            tab(Page.STRENGTH,BLAZE_POWDER,"Effect Strength","Tune effects and spirit volleys");
            tab(Page.SOUNDS,MUSIC_DISC_CAT,"Sounds","Toggle or preview sounds");
            tab(Page.CATALOGUE,BOOK,"Templates","Get a template at any level");
            tab(Page.TOOLS,ENDER_CHEST,"Tools","Get a bow or Geode Finder");
            tab(Page.GEMS,AMETHYST_SHARD,"Gems","Get gems at any grade");
            if(page!=Page.HOME)button(45,ARROW,"Back","Server settings",()->page=Page.HOME);
            if(page==Page.STRENGTH){strength();return;}
            if(page==Page.CATALOGUE){
                int i=9;
                for(var t:Template.values()){
                    var it=b.templateItem(t.id(),Template.threshold(level),0);
                    set(i++,it,()->{if(right)level=level%5+1;else give(it);});
                }
                button(49,EXPERIENCE_BOTTLE,"Level "+Template.ROMAN[level],
                    "Click to cycle. Left-click a template to take it.",()->level=level%5+1);
                return;
            }
            if(page==Page.GEMS){
                int i=18;
                for(var g:Gem.values()){
                    var it=b.item(g.id(grade));
                    set(i++,it,()->give(it));
                }
                set(26,b.item("WHITE"),()->give(b.item("WHITE")));
                button(49,DIAMOND,"Grade • "+Gem.QUALITY[grade],"Click to cycle gem grades",()->grade=(grade+1)%4);
                return;
            }
            if(page==Page.TOOLS){
                set(21,new ItemStack(BOW),()->give(new ItemStack(BOW)));
                set(23,b.finder.item(),()->give(b.finder.item()));
                return;
            }
            if(page==Page.SOUNDS){
                int start=soundPage*36;
                if(start>0)button(47,ARROW,"Previous","Previous sounds",()->soundPage--);
                if(start+36<Audio.cues.size())button(51,ARROW,"Next","More sounds",()->soundPage++);
                for(int i=start;i<Math.min(start+36,Audio.cues.size());i++){
                    String sound=Audio.cues.get(i);
                    boolean muted=Audio.muted.contains(sound);
                    button(9+i-start,muted?GRAY_DYE:NOTE_BLOCK,sound, (muted?"Muted":"On")+" · Click to toggle · Right-click to preview",()->{
                        if(right){p.playSound(p.getLocation(),sound,SoundCategory.PLAYERS,.55f,1f);return;}
                        var list=new TreeSet<>(Audio.muted);
                        if(!list.add(sound))list.remove(sound);
                        change("settings.muted",new ArrayList<>(list));
                    });
                }
                return;
            }
            if(page==Page.TEMPLATES){
                int i=9;
                for(var t:Template.values()){
                    var it=b.item(t.id());
                    boolean live=allowed(t);
                    it.editMeta(m->m.lore(List.of(Details.line(live?"Enabled":"Disabled",live?GREEN:RED),
                        Details.line("New loot and shots · Stored XP stays intact",GRAY))));
                    set(i++,it,()->change("settings.templates."+t.key(),!allowed(t)));
                }
                return;
            }
            int k=0;
            for(var s:Switch.values()){
                int pos=11+(k/5)*9+k%5;k++;
                button(pos,s.icon,s.label+" • "+(on(s)?"ON":"OFF"),s.hint,()->change(s.path,!on(s)));
            }

            button(37,BELL,"Sound level • "+volume+"%","Cycle in steps of 25%",()->change("settings.volume",volume>=100?0:Math.min(100,volume+25)));
            String mode=b.getConfig().getString("resource-pack.mode","OPTIONAL").toUpperCase(Locale.ROOT);
            button(40,PAINTING,"Resource pack • "+mode,"Next join · Right-click to change",()->{
                if(right)change("resource-pack.mode",switch(mode){case "DISABLED"->"OPTIONAL";case "OPTIONAL"->"REQUIRED";default->"DISABLED";});
            });
            button(43,SPYGLASS,"Live debug • "+(b.debug.contains(owner)?"ON":"OFF"),"Your shots, XP and loot rolls",()->{
                if(!b.debug.add(owner))b.debug.remove(owner);
            });
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST)
    public void drag(InventoryDragEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Menu m))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p) || !p.isOnline() || !p.isOp() || !m.owner.equals(p.getUniqueId())
            || p.getOpenInventory().getTopInventory().getHolder()!=m || !e.getCursor().getType().isAir()
            || (e.getClick()!=ClickType.LEFT && e.getClick()!=ClickType.RIGHT))return;
        var task=m.buttons.get(e.getRawSlot());
        if(task==null)return;
        m.right=e.getClick()==ClickType.RIGHT;
        // Preview the selected sound alone. Ignore the read-only information button.
        if(!(m.page==Page.SOUNDS && m.right && e.getRawSlot()>=9 && e.getRawSlot()<45)
                && !(m.page==Page.STRENGTH && e.getRawSlot()==49)
                && !(m.page==Page.HOME && e.getRawSlot()==40 && !m.right))
            Audio.adminClick(p);
        task.run();m.draw();
    }
}
