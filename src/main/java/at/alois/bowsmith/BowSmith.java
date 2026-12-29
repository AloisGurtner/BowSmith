package at.alois.bowsmith;

import net.kyori.adventure.text.Component;
import org.bukkit.*;
import java.util.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.*;

public class BowSmith extends JavaPlugin implements Listener {
    private NamespacedKey data,broken;
    NamespacedKey template;
    NamespacedKey xpKey,soulsKey;
    final Audio audio=new Audio(this);
    Treasure treasure;
    Workshop workshop;
    Combat combat;
    BowMovement movement;
    Geodes geodes;
    Mining mining;
    PackManager packs;
    Finder finder;


    @Override public void onEnable() {
        broken=new NamespacedKey(this,"broken_bow");
        data = new NamespacedKey(this, "sockets_v1");
        template = new NamespacedKey(this, "template");
        xpKey=new NamespacedKey(this,"template_xp");
        soulsKey=new NamespacedKey(this,"stored_souls");
        saveDefaultConfig();
        workshop=new Workshop(this);
        workshop.install();
        var copies=new Copies(this);
        copies.install();
        getServer().getPluginManager().registerEvents(copies,this);
        getServer().getPluginManager().registerEvents(new CopyBook(this),this);
        treasure=new Treasure(this);
        treasure.migrate();
        packs=new PackManager(this);
        getServer().getPluginManager().registerEvents(packs,this);
        getServer().getPluginManager().registerEvents(treasure,this);
        combat=new Combat(this);
        getServer().getPluginManager().registerEvents(workshop,this);
        geodes=new Geodes(this);
        finder=new Finder(this);
        getServer().getPluginManager().registerEvents(finder,this);
        mining=new Mining(this,geodes);
        getServer().getPluginManager().registerEvents(mining,this);
        movement=new BowMovement(this);
        getServer().getPluginManager().registerEvents(geodes,this);
        getServer().getPluginManager().registerEvents(movement,this);
        Bukkit.getOnlinePlayers().forEach(movement::migrate);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(combat, this);
    }

    @Override public void onDisable() {
        if(combat!=null) combat.close();
        if(mining!=null) mining.close();
        if(geodes!=null) geodes.close();
        if(workshop!=null) workshop.recipes.forEach(Bukkit::removeRecipe);
        for(Player p:Bukkit.getOnlinePlayers())
            if(ours(p.getOpenInventory().getTopInventory())) p.closeInventory();
    }

    final Set<UUID> debug = new HashSet<>();

    Sockets read(ItemStack bow) {
        if (bow == null || bow.getType() != Material.BOW || !bow.hasItemMeta()) return null;
        String raw = bow.getItemMeta().getPersistentDataContainer().get(data,PersistentDataType.STRING);
        if (raw == null) return null;
        try { return new Sockets(raw); }
        catch (IllegalArgumentException ex) { return null; }
    }

    // An inert item with the vanilla bow model has no durability or shooting component.
    private static final Material REMNANT=Material.DISC_FRAGMENT_5;
    boolean broken(ItemStack item){
        return item!=null && item.getType()==REMNANT && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(broken,PersistentDataType.BYTE);
    }
    boolean selectable(ItemStack item){
        return item!=null && (item.getType()==Material.BOW || broken(item));
    }
    Sockets stored(ItemStack item){
        if(!broken(item))return read(item);
        var raw=item.getItemMeta().getPersistentDataContainer().get(data,PersistentDataType.STRING);
        if(raw==null)return null;
        try{return new Sockets(raw);}catch(IllegalArgumentException ex){return null;}
    }
    ItemStack remnant(Sockets s){
        var result=new ItemStack(REMNANT);
        result.editMeta(meta->{
            meta.setMaxStackSize(1);
            meta.setItemModel(NamespacedKey.minecraft("bow"));
            meta.displayName(Details.line("Broken Bow",RED));
            meta.lore(List.of(Details.line("Beyond repair",DARK_RED),
                Details.line("Recover upgrades at a fletching table.",GRAY),
                Details.line("Disappears when emptied.",DARK_GRAY)));
            meta.getPersistentDataContainer().set(broken,PersistentDataType.BYTE,(byte)1);
        });
        write(result,s);
        return result;
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void wear(org.bukkit.event.player.PlayerItemDamageEvent event){
        var item=event.getItem();
        if(item.getType()!=Material.BOW || event.getDamage()<=0
            || !(item.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable meta) || meta.isUnbreakable())return;
        int maximum=meta.hasMaxDamage()?meta.getMaxDamage():item.getType().getMaxDurability();
        if(event.getDamage()<maximum-meta.getDamage())return;
        var sockets=read(item);
        if(sockets==null || sockets.count()==0)return;
        var p=event.getPlayer();
        var inv=p.getInventory();
        int slot=inv.getHeldItemSlot();
        if(!item.equals(inv.getItem(slot))){
            slot=40;
            if(!item.equals(inv.getItemInOffHand())){
                slot=-1;
                for(int i=0;i<36;i++)if(item.equals(inv.getItem(i))){slot=i;break;}
            }
        }
        // Never allow the original to vanish if another plugin already moved it.
        event.setCancelled(true);
        if(slot<0)return;
        var replacement=remnant(sockets);
        inv.setItem(slot,replacement);
        p.playSound(p.getLocation(),Sound.ENTITY_ITEM_BREAK,Audio.gain(1),1f);
        p.sendActionBar(Details.line("Bow broken • Recover upgrades at a fletching table.",RED));
    }

    private String describe(String id) {
        if (id.isEmpty()) return "Empty";
        if (Sockets.TEMPLATES.contains(id)) return Stats.NAMES.get(id);
        Gem g=Gem.parse(id);
        if(g==null) return "Legacy item • remove to recover";
        return Gem.QUALITY[Gem.tier(id)]+" "+g.title();
    }

    ItemStack item(String id) {
        if (Sockets.GEMS.contains(id)) return new ItemStack(Material.valueOf(id));
        if (Sockets.mythic(id) || id.equals("WHITE") || Gem.parse(id)!=null)
            return workshop.stone(Sockets.mythic(id)?"WHITE":id);
        return templateItem(id,0,0);
    }

    ItemStack socketItem(Sockets s,int i) {
        return i<2?templateItem(s.get(i),s.xp[i],s.souls):item(s.get(i));
    }

    double xp(ItemStack stack) {
        return stack.getItemMeta().getPersistentDataContainer().getOrDefault(xpKey,PersistentDataType.DOUBLE,0.0);
    }
    int souls(ItemStack stack) {
        return stack.getItemMeta().getPersistentDataContainer().getOrDefault(soulsKey,PersistentDataType.INTEGER,0);
    }
    // Neutral base prevents hard-coded smithing text. The model stays vanilla.
    static final Material BASE=Material.BRICK;
    ItemStack templateItem(String id,double xp,int souls) {
        Template t=Objects.requireNonNull(Template.by(id));
        int level=Template.level(xp);
        var result=new ItemStack(BASE);
        result.editMeta(meta->{
            meta.setItemModel(NamespacedKey.minecraft("netherite_upgrade_smithing_template"));
            Visuals.model(meta,t.name);
            meta.itemName(Details.line("✦ "+Template.label(id,xp),t.legendary()?GOLD:AQUA));
            var lines=new ArrayList<Component>();
            lines.add(Details.line(t.legendary()?"Legendary Bow Template":"Bow Template",t.legendary()?GOLD:DARK_AQUA));
            lines.add(Details.line(t.hint,GRAY));
            lines.add(Details.line(t.detail(level),AQUA));
            for(String line:t.instructions(level))lines.add(Details.line(line,GRAY));
            if(t==Template.REAPER) lines.add(Details.line(Reaper.label(souls),AQUA));
            int low=Template.threshold(level),goal=level==5?8000:Template.threshold(level+1);
            int bars=level==5?10:(int)((xp-low)*10/(goal-low));
            lines.add(Details.line("▰".repeat(bars),GREEN).append(Details.line("▰".repeat(10-bars),DARK_GRAY))
                .append(Details.line("  "+(int)xp+" / "+goal+" XP",GRAY)));
            if(t.legendary()) lines.add(Details.line("One per bow • Cannot be copied",YELLOW));
            meta.lore(lines);
            var tags=meta.getPersistentDataContainer();
            tags.set(template,PersistentDataType.STRING,id);
            if(xp>0) tags.set(xpKey,PersistentDataType.DOUBLE,xp);
            if(souls>0 && t==Template.REAPER) tags.set(soulsKey,PersistentDataType.INTEGER,souls);
        });
        return result;
    }

    void write(ItemStack bow,Sockets s) {
        bow.editMeta(m->m.getPersistentDataContainer().set(data,PersistentDataType.STRING,s.encode()));
        Details.refresh(bow,s);
    }

    // Only the two actual socket instances present on release can receive credit.
    void reward(Player p,Sockets origin,double amount,int soulChange) {
        int unlocked=0;
        var inv=p.getInventory();
        for(int slot=0;slot<inv.getSize();slot++) {
            var stack=inv.getItem(slot);
            if(!selectable(stack)) continue;
            var s=stored(stack);
            if(s==null) continue;
            boolean changed=false;
            for(int i=0;i<2;i++) {
                if(s.token[i].isEmpty()) continue;
                if(!s.token[i].equals(origin.token[0]) && !s.token[i].equals(origin.token[1])) continue;
                int before=Template.level(s.xp[i]);
                double previous=s.xp[i];
                s.xp[i]=Math.clamp(previous+amount,0,8000);
                if(previous!=s.xp[i]) changed=true;
                if(Template.level(s.xp[i])>before) {
                    p.sendActionBar(Details.line("✦ "+Template.label(s.get(i),s.xp[i])+" unlocked!",GOLD));
                    unlocked=Math.max(unlocked,Template.level(s.xp[i]));
                }
                if(s.get(i).equals("REAPER") && soulChange!=0) {
                    s.souls=Math.clamp((long)s.souls+soulChange,0,Integer.MAX_VALUE); changed=true;
                    if(soulChange>0 && origin.level(Template.SILENCE)==0)Audio.local(p,"particle.soul_escape",.74,.75);
                    if(soulChange>0) p.sendActionBar(Details.line(Reaper.label(s.souls),AQUA));
                }
            }
            if(changed) {
                var copy=stack.clone();write(copy,s);inv.setItem(slot,copy);
                if(p.getOpenInventory().getTopInventory().getHolder() instanceof Menu m && m.slot==slot) {
                    m.sockets=s;m.bow=copy.clone();m.draw();
                }
            }
        }
        if(unlocked>0)Audio.level(p,unlocked);
    }

    String tag(ItemStack stack) {
        if(stack==null || !stack.hasItemMeta()) return "";
        String id=stack.getItemMeta().getPersistentDataContainer().getOrDefault(template,PersistentDataType.STRING,"");
        var gem=Gem.parse(id);
        if(gem!=null && stack.getType().name().equals(gem.material)) return id;
        if(id.equals("WHITE") && stack.getType()==Material.WHITE_DYE) return id;
        if(Sockets.TEMPLATES.contains(id) && (stack.getType()==BASE || stack.getType()==Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE)) return id;
        return "";
    }

    ItemStack translated(ItemStack stack) {
        if(finder!=null && finder.isFinder(stack) && new NamespacedKey(this,"geode_finder").equals(stack.getItemMeta().getItemModel())){
            var updated=stack.clone();
            updated.editMeta(m->{m.setItemModel(NamespacedKey.minecraft("amethyst_shard"));Visuals.model(m,"geode_finder");});
            return updated;
        }
        String id=tag(stack);
        if(id.isEmpty()) return null;
        var replacement=Template.by(id)==null?item(id):templateItem(id,xp(stack),souls(stack));
        if(stack.isSimilar(replacement)) return null;
        if(Template.by(id)!=null) return replacement.asQuantity(stack.getAmount());
        var copy=stack.clone();
        var standard=replacement.getItemMeta();
        copy.editMeta(m->{
            m.displayName(null);
            m.itemName(standard.itemName());
            m.lore(standard.lore());
            m.setCustomModelDataComponent(standard.getCustomModelDataComponent());
            if(m.hasEnchantmentGlintOverride()) m.setEnchantmentGlintOverride(null);
        });
        return copy.equals(stack)?null:copy;
    }

    @Override public List<String> onTabComplete(CommandSender sender,Command cmd,String label,String[] args){
        if(args.length!=1)return List.of();
        var choices=sender.hasPermission("bowsmith.debug")?List.of("pack","kit","rules","survival","templates","template","spirits","max","all","raw","cut","polished","pristine","finder","white","inspect","debug","reload"):List.of("pack");
        return choices.stream().filter(s->s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
    }

    @Override public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return false;
        String op = String.join(" ",args).toLowerCase(Locale.ROOT);
        if(op.equals("pack")){packs.send(p,true);return true;}
        if(!p.hasPermission("bowsmith.debug")){
            p.sendMessage("Use /bow pack to request the BowSmith resource pack.");
            return true;
        }
        if(op.equals("survival")) { SurvivalKit.give(p); return true; }
        if(op.equals("rules")) {
            if(!p.hasPermission("minecraft.command.gamerule")){
                p.sendMessage("You need permission to change game rules.");
                return true;
            }
            var world=p.getWorld();
            var keep=GameRules.KEEP_INVENTORY;
            var sleep=GameRules.PLAYERS_SLEEPING_PERCENTAGE;
            p.sendMessage("Previous rules in "+world.getName()+" • keep_inventory "+world.getGameRuleValue(keep)
                +" • players_sleeping_percentage "+world.getGameRuleValue(sleep));
            world.setGameRule(keep,true);
            world.setGameRule(sleep,0);
            p.sendMessage("Current rules • keep_inventory "+world.getGameRuleValue(keep)
                +" • players_sleeping_percentage "+world.getGameRuleValue(sleep));
            return true;
        }
        List<ItemStack> kit = new ArrayList<>();
        if(args.length>=2 && args[0].equalsIgnoreCase("template")) {
            for(var t:Template.values()) if(t.key().equalsIgnoreCase(args[1])) {
                int level=1;
                if(args.length==3 && args[2].matches("[1-5]")) level=Integer.parseInt(args[2]);
                if(p.getInventory().firstEmpty()<0) {p.sendMessage("Free up one slot.");return true;}
                var stack=templateItem(t.id(),Template.threshold(level),0);
                workshop.discover(p,stack);p.getInventory().addItem(stack);
                return true;
            }
            p.sendMessage(String.join(", ",Arrays.stream(Template.values()).map(Template::key).toList()));
            return true;
        }
        switch(op) {
            case "templates" -> Sockets.TEMPLATES.forEach(k->kit.add(item(k)));
            case "spirits" -> {
                var held=p.getInventory().getItemInMainHand();
                var s=read(held);
                if(s==null || s.level(Template.REAPER)==0){p.sendMessage("Hold a Soul Reaper bow.");return true;}
                s.souls=Math.max(2500,s.souls);
                write(held,s);p.getInventory().setItemInMainHand(held);p.sendMessage(Reaper.label(s.souls));return true;
            }
            case "max" -> {
                var held=p.getInventory().getItemInMainHand();
                var s=read(held);
                if(s==null) {p.sendMessage("Hold a socketed bow.");return true;}
                for(int i=0;i<2;i++) if(!s.get(i).isEmpty()) s.xp[i]=8000;
                write(held,s);p.getInventory().setItemInMainHand(held);p.sendMessage("Equipped templates set to level V.");
                return true;
            }
            case "finder" -> kit.add(finder.item());
            case "white" -> {
                var b=geodes.nearestWhite(p.getLocation());
                if(b==null) p.sendMessage("No Prism Gem found within 24 blocks.");
                else p.sendMessage("Prism crystal • X "+b.getX()+"  Y "+b.getY()+"  Z "+b.getZ());
                return true;
            }
            case "debug" -> {
                if (!debug.add(p.getUniqueId())) debug.remove(p.getUniqueId());
                p.sendMessage("Live stats " + (debug.contains(p.getUniqueId()) ? "on" : "off"));
                return true;
            }
            case "reload" -> {
                reloadConfig(); treasure.refresh(); packs.refresh(); p.sendMessage("BowSmith configuration reloaded."); return true;
            }
            case "inspect" -> {
                Sockets s = read(p.getInventory().getItemInMainHand());
                if (s == null) p.sendMessage("Hold an upgraded bow in your main hand.");
                else for(int i=0;i<4;i++) p.sendMessage(text((i+1)+" • "+(i<2&&!s.get(i).isEmpty()?Template.label(s.get(i),s.xp[i])+" • "+(int)s.xp[i]+" XP":describe(s.get(i))),AQUA));
                return true;
            }
            case "all","give all","raw","cut","polished","pristine","perfect","fine","flawless" -> {
                int q=switch(op) {case "perfect","pristine" -> 3; case "fine","cut" -> 1; case "flawless","polished" -> 2; default -> 0;};
                kit.add(new ItemStack(Material.BOW));
                kit.add(new ItemStack(Material.ARROW,64));
                kit.add(item("WHITE").asQuantity(38));
                Sockets.TEMPLATES.forEach(k -> kit.add(item(k)));
                for(Gem g:Gem.values()) kit.add(item(g.id(q)).asQuantity(16));
            }
            case "kit" -> kit.addAll(List.of(new ItemStack(Material.BOW),item("A"),item("B"),item("RUBY:0"),item("SAPPHIRE:0")));
            default -> { return false; }
        }
        int free = 0;
        for(var stack : p.getInventory().getStorageContents()) if(stack==null) free++;
        if (free < kit.size()) {
            p.sendMessage("Free up "+kit.size()+" inventory slots."); return true;
        }
        kit.forEach(k -> workshop.discover(p,k));
        p.getInventory().addItem(kit.toArray(ItemStack[]::new));
        p.sendMessage(op.equals("finder")?"Hold the Geode Finder and right-click to scan.":"Right-click a fletching table to begin.");
        return true;
    }

    private final class Menu implements InventoryHolder {
        final Inventory inv=Bukkit.createInventory(this,TableLayout.SIZE,Visuals.title());
        int slot=-1;
        ItemStack bow;
        Sockets sockets=new Sockets("");

        Menu(Player p) {
            // Occupied, non-stackable with ordinary panes, and no tooltip.
            // This also stops the client predicting a shift transfer to a blank cell.
            var background=new ItemStack(Material.WHITE_STAINED_GLASS_PANE);
            background.editMeta(meta->{meta.setHideTooltip(true);Visuals.model(meta,"background");});
            for(int i=0;i<inv.getSize();i++)
                if(TableLayout.background(i)) inv.setItem(i,background.clone());
            inv.setItem(TableLayout.HELP,Guide.help());
            var held=p.getInventory().getItemInMainHand();
            if(selectable(held)) select(p,p.getInventory().getHeldItemSlot());
            else if(broken(p.getInventory().getItemInOffHand())) select(p,40);
            else draw();
        }
        void select(Player p,int index) {
            movement.update(p,index);
            var held=p.getInventory().getItem(index);
            if(!selectable(held) || held.getAmount()!=1) return;
            try {
                sockets=new Sockets(held.getItemMeta().getPersistentDataContainer().getOrDefault(data,PersistentDataType.STRING,""));
            } catch(IllegalArgumentException ex) {
                p.sendMessage("Invalid bow data. No changes made.");
                draw(); return;
            }
            slot=index;
            bow=held.clone();
            draw();
        }
        boolean ready(Player p) {
            if(slot<0) { p.sendActionBar(text("Select a bow first.",YELLOW)); return false; }
            if(bow.equals(p.getInventory().getItem(slot))) return true;
            clear();
            p.sendActionBar(text("Bow moved. Select it again.",YELLOW));
            return false;
        }
        void clear() { slot=-1; bow=null; sockets=new Sockets(""); draw(); }
        @Override public Inventory getInventory() { return inv; }

        void draw() {
            if(bow!=null) inv.setItem(TableLayout.BOW,bow.clone());
            else {
                var icon=new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
                icon.editMeta(m->{
                    Visuals.model(m,"empty_bow");
                    m.displayName(Details.line("Select a bow",WHITE));
                    m.lore(List.of(Details.line("Click a bow in your inventory.",GRAY)));
                });
                inv.setItem(TableLayout.BOW,icon);
            }
            for(int i=0;i<4;i++) {
                String id=sockets.get(i);
                if(!id.isEmpty()) { inv.setItem(TableLayout.position(i),socketItem(sockets,i)); continue; }
                if(broken(bow)){
                    var locked=new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
                    locked.editMeta(m->{Visuals.model(m,"locked");m.displayName(Details.line("Broken Bow • Removal only",GRAY));});
                    inv.setItem(TableLayout.position(i),locked);
                    continue;
                }
                boolean upgrade=i<2;
                var pane=new ItemStack(upgrade?Material.LIGHT_BLUE_STAINED_GLASS_PANE:Material.LIME_STAINED_GLASS_PANE);
                String title=(upgrade?"✦ Template ":"◆ Crystal ")+(i%2+1);
                pane.editMeta(m->{
                    Visuals.model(m,upgrade?"empty_template":"empty_crystal");
                    m.displayName(Details.line(title,upgrade?AQUA:GREEN));
                    m.lore(List.of(Details.line("Drop here or shift-click to insert.",GRAY)));
                });
                inv.setItem(TableLayout.position(i),pane);
            }
        }

        void save(PlayerInventory inventory) {
            if(broken(bow)){
                if(sockets.count()==0){inventory.setItem(slot,null);clear();return;}
                bow=remnant(sockets);
                inventory.setItem(slot,bow.clone());
                draw();return;
            }
            bow.editMeta(meta -> {
                var tags=meta.getPersistentDataContainer();
                if(sockets.encode().equals(",,,")) tags.remove(data);
                else tags.set(data,PersistentDataType.STRING,sockets.encode());
            });
            movement.apply(bow,sockets);
            Details.refresh(bow,sockets);
            inventory.setItem(slot,bow.clone());
            draw();
        }
    }

    @EventHandler
    public void open(PlayerInteractEvent event) {
        if(event.getAction()!=Action.RIGHT_CLICK_BLOCK || event.getClickedBlock()==null
           || event.getClickedBlock().getType()!=Material.FLETCHING_TABLE) return;
        boolean denied=event.useInteractedBlock()==Event.Result.DENY;
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        if(denied || event.getHand()!=EquipmentSlot.HAND)return;
        Player p=event.getPlayer();
        openTable(p);
    }

    void openTable(Player p) {
        var menu=new Menu(p);
        if(p.openInventory(menu.inv)!=null && p.getOpenInventory().getTopInventory().getHolder()==menu)
            p.swingMainHand();
    }

    private boolean ours(Inventory inv){
        return inv!=null && (inv.getHolder() instanceof Menu || inv.getHolder() instanceof Guide);
    }
    private void switchView(Player p,InventoryHolder current,Runnable open){
        Bukkit.getScheduler().runTask(this,()->{
            if(!p.isOnline() || p.getGameMode()==GameMode.SPECTATOR || !p.getItemOnCursor().getType().isAir())return;
            var top=p.getOpenInventory().getTopInventory();
            if(top!=null && top.getHolder()==current)open.run();
        });
    }

    // A client may close the window before receiving the cancelled quick-move
    // correction. Send authoritative contents after the window transition.
    @EventHandler(priority=EventPriority.MONITOR)
    public void closeTable(InventoryCloseEvent event) {
        if (!ours(event.getInventory())
                || !(event.getPlayer() instanceof Player player) || !isEnabled()) return;
        Bukkit.getScheduler().runTask(this, () -> {
            if (player.isOnline()) player.updateInventory();
        });
    }

    private void refund(Player p,Menu menu,int index) {
        ItemStack refund=socketItem(menu.sockets,index);
        var inv=p.getInventory();
        var contents=inv.getStorageContents();
        int dest=Rules.returnSlot(contents.length,
            n->contents[n]==null || contents[n].getType().isAir(),
            n->contents[n].isSimilar(refund) && contents[n].getAmount() <
                Math.min(inv.getMaxStackSize(),contents[n].getMaxStackSize()));
        if(dest<0 && broken(menu.bow) && menu.sockets.count()==1){
            inv.setItem(menu.slot,refund);
            menu.clear();
            Audio.socket(p,index>=2,false);
            return;
        }
        if(dest<0) { p.sendActionBar(text("No inventory space.",RED)); return; }
        var existing=contents[dest];
        if(existing!=null && !existing.getType().isAir()) refund.setAmount(existing.getAmount()+1);
        menu.sockets.clear(index);
        menu.save(inv);
        inv.setItem(dest,refund);
        Audio.socket(p,index>=2,false);
    }

    private void insert(Player p,Menu menu,int target,int source) {
        if(!menu.ready(p)) return;
        if(broken(menu.bow)){p.sendActionBar(Details.line("Broken bows only allow removal.",RED));return;}
        var inv=p.getInventory();
        var stack=source<0?p.getItemOnCursor():inv.getItem(source);
        String id=tag(stack);
        if(!(Gem.parse(id)!=null || Sockets.TEMPLATES.contains(id))) {
            p.sendActionBar(text("Use a crystal or template.",YELLOW)); return;
        }
        if(!(target<0?menu.sockets.add(id):menu.sockets.place(target,id))) {
            p.sendActionBar(text("Choose a free matching slot. Unique templates, one legendary.",YELLOW));
            return;
        }
        if(Template.by(id)!=null) menu.sockets.attach(menu.sockets.get(0).equals(id)?0:1,xp(stack),souls(stack));
        var left=stack.getAmount()==1?null:stack.asQuantity(stack.getAmount()-1);
        menu.save(inv);
        if(source<0) p.setItemOnCursor(left);
        else inv.setItem(source,left);
        Audio.socket(p,Gem.parse(id)!=null,true);
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void drag(InventoryDragEvent e) {
        if(e.getView().getTopInventory().getHolder() instanceof Guide){e.setCancelled(true);return;}
        if(!(e.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        for(int raw:e.getRawSlots()) {
            if(raw<menu.inv.getSize() || (menu.slot>=0 && e.getView().convertSlot(raw)==menu.slot)) {
                e.setCancelled(true);
                int target=TableLayout.socket(raw);
                if(target<0 || e.getRawSlots().size()!=1 || !(e.getWhoClicked() instanceof Player p)) return;
                var before=e.getOldCursor().clone();
                Bukkit.getScheduler().runTask(this,()->{
                    if(p.getOpenInventory().getTopInventory().getHolder()==menu &&
                       p.getGameMode()!=GameMode.SPECTATOR && before.equals(p.getItemOnCursor()))
                        insert(p,menu,target,-1);
                });
                return;
            }
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void click(InventoryClickEvent e) {
        if(e.getView().getTopInventory().getHolder() instanceof Guide guide){
            e.setCancelled(true);
            if(e.getWhoClicked() instanceof Player p && p.getGameMode()!=GameMode.SPECTATOR
                && e.getCursor().getType().isAir() && (e.getClick()==ClickType.LEFT || e.getClick()==ClickType.RIGHT)){
                if(guide.exit(e.getRawSlot()))switchView(p,guide,guide.returnToTable);
                else guide.click(e.getRawSlot());
            }
            return;
        }
        if(!(e.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p) || p.getGameMode()==GameMode.SPECTATOR) return;
        if(e.getClick()!=ClickType.LEFT && e.getClick()!=ClickType.RIGHT &&
           e.getClick()!=ClickType.SHIFT_LEFT && e.getClick()!=ClickType.SHIFT_RIGHT) return;
        var cursor=e.getCursor();
        if(e.getRawSlot()==TableLayout.HELP){
            if(!e.isShiftClick() && cursor.getType().isAir())switchView(p,menu,()->{
                var guide=new Guide(this,()->{
                    if(menu.slot>=0){
                        if(menu.bow.equals(p.getInventory().getItem(menu.slot)))menu.select(p,menu.slot);
                        else menu.clear();
                    }
                    p.openInventory(menu.inv);
                });
                p.openInventory(guide.getInventory());
            });
            return;
        }
        if(TableLayout.background(e.getRawSlot())) return;
        if(e.getRawSlot()>=menu.inv.getSize()) {
            int slot=e.getSlot();
            if(slot<0 || slot>=36) return;
            var stack=e.getCurrentItem();
            if(cursor.getType().isAir() && selectable(stack)) {
                int old=menu.slot;
                menu.select(p,slot);
                if(menu.slot==slot && old!=slot)Audio.bow(p,true);
                return;
            }
            if(slot==menu.slot) return;
            if(e.isShiftClick()) {
                if(stack!=null && !stack.getType().isAir() && cursor.getType().isAir()) insert(p,menu,-1,slot);
            } else e.setCancelled(false); // Vanilla pickup, split, merge and place.
            return;
        }
        if(e.getRawSlot()==TableLayout.BOW) {
            if(cursor.getType().isAir()) {
                if(menu.bow!=null)Audio.bow(p,false);
                menu.clear();
            }
            else if(selectable(cursor) && cursor.getAmount()==1) {
                int free=p.getInventory().firstEmpty();
                if(free<0) { p.sendActionBar(text("Free one inventory slot first.",RED)); return; }
                p.getInventory().setItem(free,cursor.clone());
                p.setItemOnCursor(null);
                menu.select(p,free);
                if(menu.slot==free)Audio.bow(p,true);
            }
            return;
        }
        int index=TableLayout.socket(e.getRawSlot());
        if(index<0) return;
        if(!cursor.getType().isAir()) insert(p,menu,index,-1);
        else if(!menu.sockets.get(index).isEmpty() && menu.ready(p)) refund(p,menu,index);
    }

    boolean reserved(ItemStack stack) {
        return stack != null && stack.hasItemMeta()
            && (broken(stack) || stack.getItemMeta().getPersistentDataContainer().has(template) || read(stack) != null);
    }

    @EventHandler public void craft(PrepareItemCraftEvent e) {
        if (!workshop.own(e.getRecipe()) && Arrays.stream(e.getInventory().getMatrix()).anyMatch(this::reserved))
            e.getInventory().setResult(null);
    }

    @EventHandler public void smith(PrepareSmithingEvent e) {
        if (reserved(e.getInventory().getItem(0)) || broken(e.getInventory().getItem(1)) || broken(e.getInventory().getItem(2))) e.setResult(null);
    }

    @EventHandler public void anvil(PrepareAnvilEvent e) {
        ItemStack first = e.getInventory().getItem(0);
        if (reserved(e.getInventory().getItem(1)) ||
            (reserved(first) && first.getType()!=Material.BOW)) e.setResult(null);
    }

    @EventHandler public void grind(PrepareGrindstoneEvent e) {
        if (reserved(e.getInventory().getItem(0)) || reserved(e.getInventory().getItem(1)))
            e.setResult(null);
    }

    @EventHandler(ignoreCancelled=true) public void autoCraft(org.bukkit.event.block.CrafterCraftEvent e) {
        if (Copies.own(e.getRecipe())) { e.setCancelled(true); return; }
        if (!workshop.own(e.getRecipe()) && e.getBlock().getState() instanceof org.bukkit.block.Crafter crafter
            && Arrays.stream(crafter.getInventory().getContents()).anyMatch(this::reserved))
            e.setCancelled(true);
    }
}
