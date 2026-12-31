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
    Admin(BowSmith b){this.b=b;reload();}
    void reload(){
        var c=b.getConfig();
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
        if(s==null || disabled.isEmpty())return s;
        for(int i=0;i<2;i++)if(disabled.contains(Template.by(s.get(i))))s.clear(i);
        return s.count()==0?null:s;
    }
    boolean protectedTarget(Player from,Player target){
        if(from==null || from.equals(target))return false;
        if(!on(Switch.PVP))return true;
        if(on(Switch.TEAM))return false;
        var team=from.getScoreboard().getEntryTeam(from.getName());
        return team!=null && team.hasEntry(target.getName());
    }
    void open(Player p){
        if(!p.isOp()){p.sendMessage("Only server operators can open this menu.");return;}
        var menu=new Menu(p);
        p.openInventory(menu.inv);
    }
    enum Page { HOME,TEMPLATES,CATALOGUE,SOUNDS }
    final class Menu implements InventoryHolder {
        final Inventory inv=Bukkit.createInventory(this,54,Details.line("BowSmith • Admin",DARK_GRAY));
        final UUID owner;
        final Map<Integer,Runnable> buttons=new HashMap<>();
        Page page=Page.HOME;
        int level=1,grade=0;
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
                m.itemName(Details.line(name,WHITE));
                m.lore(List.of(Details.line(hint,GRAY)));
            });
            set(slot,it,action);
        }
        void change(String key,Object value){
            b.getConfig().set(key,value);b.saveConfig();reload();
            if(key.startsWith("resource-pack."))b.packs.refresh();
        }
        void give(ItemStack it){
            if(p.getInventory().firstEmpty()<0){p.sendMessage("Free one inventory slot.");return;}
            p.getInventory().addItem(it.clone());
        }
        void draw(){
            inv.clear();buttons.clear();
            if(page!=Page.HOME)button(45,ARROW,"Back","Server settings",()->page=Page.HOME);
            if(page==Page.CATALOGUE){
                int i=0;
                for(var t:Template.values()){
                    var it=b.templateItem(t.id(),Template.threshold(level),0);
                    set(i++,it,()->{if(right)level=level%5+1;else give(it);});
                }
                i=27;
                for(var g:Gem.values()){
                    var it=b.item(g.id(grade));
                    set(i++,it,()->give(it));
                }
                set(36,b.item("WHITE"),()->give(b.item("WHITE")));
                set(37,b.finder.item(),()->give(b.finder.item()));
                set(38,new ItemStack(BOW),()->give(new ItemStack(BOW)));
                button(51,DIAMOND,"Grade • "+Gem.QUALITY[grade],"Click to cycle gem grades",()->grade=(grade+1)%4);
                button(49,EXPERIENCE_BOTTLE,"Level "+Template.ROMAN[level],
                    "Click to cycle levels. Right-click a template to cycle too.",()->level=level%5+1);
                button(53,BOOK,"Catalogue","Left-click an item to receive one.",()->{});
                return;
            }
            if(page==Page.SOUNDS){
                int i=0;
                for(String sound:Audio.cues){
                    boolean muted=Audio.muted.contains(sound);
                    button(i++,muted?GRAY_DYE:NOTE_BLOCK,sound, (muted?"Muted":"On")+" · Click to toggle · Right-click to preview",()->{
                        if(right){p.playSound(p.getLocation(),sound,SoundCategory.PLAYERS,.55f,1f);return;}
                        var list=new TreeSet<>(Audio.muted);
                        if(!list.add(sound))list.remove(sound);
                        change("settings.muted",new ArrayList<>(list));
                    });
                }
                return;
            }
            if(page==Page.TEMPLATES){
                int i=0;
                for(var t:Template.values()){
                    var it=b.item(t.id());
                    boolean live=allowed(t);
                    it.editMeta(m->m.lore(List.of(Details.line(live?"Enabled":"Disabled",live?GREEN:RED),
                        Details.line("New loot and shots · Stored XP stays intact",GRAY))));
                    set(i++,it,()->change("settings.templates."+t.key(),!allowed(t)));
                }
                return;
            }
            button(2,NETHERITE_UPGRADE_SMITHING_TEMPLATE,"Templates","Toggle individual effects",()->page=Page.TEMPLATES);
            button(6,ENDER_CHEST,"Creative Catalogue","Get templates, gems and tools",()->page=Page.CATALOGUE);
            int k=0;
            for(var s:Switch.values()){
                int pos=11+(k/5)*9+k%5;k++;
                button(pos,s.icon,s.label+" • "+(on(s)?"ON":"OFF"),s.hint,()->change(s.path,!on(s)));
            }
            button(4,MUSIC_DISC_CAT,"Sound library","Preview and mute individual cues",()->page=Page.SOUNDS);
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
        if(!(m.page==Page.SOUNDS && m.right && e.getRawSlot()!=45)
                && !(m.page==Page.CATALOGUE && e.getRawSlot()==53)
                && !(m.page==Page.HOME && e.getRawSlot()==40 && !m.right))
            Audio.adminClick(p);
        task.run();m.draw();
    }
}
