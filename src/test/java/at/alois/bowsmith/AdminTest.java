package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.*;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import static org.junit.jupiter.api.Assertions.*;

class AdminTest {
    BowSmith b;
    ServerMock server;
    PlayerMock p;
    @BeforeEach void init(){
        server=MockBukkit.mock();b=MockBukkit.load(BowSmith.class);
        p=server.addPlayer();p.openInventory(server.createInventory(null,9));p.setOp(true);
    }
    @AfterEach void close(){MockBukkit.unmock();}
    void click(int slot,ClickType type){
        var e=new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,slot,type,InventoryAction.PICKUP_ALL);
        b.admin.click(e);
        assertTrue(e.isCancelled());
    }
    void left(int slot){click(slot,ClickType.LEFT);}
    @Test void operatorOnlyEvenAfterOpening(){
        p.setOp(false);
        p.addAttachment(b,"bowsmith.debug",true);
        assertTrue(p.performCommand("bow admin"));
        assertFalse(p.getOpenInventory().getTopInventory().getHolder() instanceof Admin.Menu);
        p.setOp(true);
        assertTrue(p.performCommand("bow admin"));
        assertInstanceOf(Admin.Menu.class,p.getOpenInventory().getTopInventory().getHolder());
        left(6);
        click(21,ClickType.SHIFT_LEFT);
        click(21,ClickType.DOUBLE_CLICK);
        p.setOp(false);left(21);
        assertTrue(p.getInventory().isEmpty());
    }
    @Test void privateMenuClickAndDisplayFlags(){
        var other=server.addPlayer();
        b.admin.open(p);
        var inv=p.getOpenInventory().getTopInventory();
        assertTrue(inv.getItem(13).hasItemFlag(ItemFlag.HIDE_ATTRIBUTES));
        int before=p.getHeardSounds().size();
        left(0);click(6,ClickType.SHIFT_LEFT);
        assertEquals(before,p.getHeardSounds().size());
        left(6);
        assertEquals(before+1,p.getHeardSounds().size());
        assertTrue(p.getHeardSounds().getLast().getSound().endsWith("ui.button.click"));
        assertEquals(1f,p.getHeardSounds().getLast().getPitch());
        assertEquals(.25f,p.getHeardSounds().getLast().getVolume());
        assertTrue(other.getHeardSounds().isEmpty());
        left(21);
        assertFalse(p.getInventory().getItem(0).hasItemFlag(ItemFlag.HIDE_ATTRIBUTES));
    }
    @Test void technicalIconsHaveNoNativeTooltip(){
        b.admin.open(p);
        var inv=p.getOpenInventory().getTopInventory();
        Map.of(2,Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE,4,Material.MUSIC_DISC_CAT,21,Material.SPAWNER)
            .forEach((slot,model)->{
                var icon=inv.getItem(slot);
                assertEquals(Material.BRICK,icon.getType());
                assertEquals(model.getKey(),icon.getItemMeta().getItemModel());
                assertEquals(1,icon.lore().size());
            });
    }
    @Test void catalogue(){
        b.admin.open(p);left(5);
        for(int i=0;i<4;i++)click(9,ClickType.RIGHT);
        left(7);for(int i=0;i<3;i++)left(49);
        assertTrue(p.getInventory().isEmpty());
        left(5);left(9);left(7);left(18);left(26);left(6);left(23);
        var inv=p.getInventory();
        assertEquals(8000,b.xp(inv.getItem(0)));
        assertEquals("RUBY:3",b.tag(inv.getItem(1)));
        assertEquals("WHITE",b.tag(inv.getItem(2)));
        assertTrue(b.finder.isFinder(inv.getItem(3)));
    }
    @Test void settingsPersistAndDoNotDestroyOriginal(){
        var s=new Sockets("TIDAL,HOUR,,");s.attach(0,8000,0);
        var data=s.encode();
        b.admin.open(p);left(14);
        assertTrue(b.admin.on(Admin.Switch.SKELETONS));
        left(2);left(9);
        b.reloadConfig();b.admin.reload();
        assertTrue(b.admin.on(Admin.Switch.SKELETONS));
        assertFalse(b.admin.allowed(Template.TIDAL));
        assertEquals(",HOUR,,",b.admin.active(BowSmith.decode(data)).encode());
        left(9);
        assertEquals(data,b.admin.active(BowSmith.decode(data)).encode());
    }
    @Test void audioSettings(){
        b.admin.open(p);left(4);left(9);
        assertTrue(Audio.muted.contains(Audio.cues.getFirst()));
        left(9);assertTrue(Audio.muted.isEmpty());
        left(45);left(37);assertEquals(0,Audio.localVolume);assertEquals(0,Audio.worldVolume);
    }
    @Test void exactDistribution(){
        var group=new SkeletonUpgrades(b);var rng=new Random(10);
        var counts=new int[6];
        for(int n=0;n<1000;n++){
            var s=group.roll(n,rng);
            if(s==null){counts[0]++;continue;}
            int ts=0,gs=0;
            for(var t:Template.values())if(s.level(t)>0){
                assertFalse(t.legendary());assertTrue(s.level(t)<=3);ts++;
            }
            for(int i=2;i<4;i++)if(Gem.parse(s.get(i))!=null)gs++;
            int bin=switch(ts*10+gs){case 1->1;case 10->2;case 11->3;case 20->4;case 22->5;default->-1;};
            counts[bin]++;
        }
        assertArrayEquals(new int[]{800,100,60,30,9,1},counts);
    }
    @Test void skeletonKeepsVanillaEquipment(){
        var group=new SkeletonUpgrades(b);
        var mob=p.getWorld().spawn(p.getLocation(),Skeleton.class);
        var gear=mob.getEquipment();
        var bow=new ItemStack(Material.BOW);
        bow.addEnchantment(Enchantment.POWER,3);gear.setItemInMainHand(bow.clone());
        var rng=new Random(100);
        group.assign(mob,999,rng);
        assertFalse(mob.getPersistentDataContainer().has(group.key));
        b.admin.enabled.add(Admin.Switch.SKELETONS);
        group.assign(mob,999,rng);
        assertEquals(4,BowSmith.decode(mob.getPersistentDataContainer().get(group.key,PersistentDataType.STRING)).count());
        var a=p.getWorld().spawn(p.getLocation(),Arrow.class);
        a.setVelocity(new Vector(0,0,2));
        var event=new EntityShootBowEvent(mob,gear.getItemInMainHand(),new ItemStack(Material.ARROW),a,EquipmentSlot.HAND,1f,true);
        group.shoot(event);
        assertTrue(b.combat.flight.get(a).skeleton);
        assertEquals(bow,gear.getItemInMainHand());
        assertNull(b.read(gear.getItemInMainHand()));
        assertEquals(3,gear.getItemInMainHand().getEnchantmentLevel(Enchantment.POWER));
    }
    @Test void newRecipeOnly(){
        var copies=new Copies(b);
        for(var t:Template.values()){
            if(t.legendary())continue;
            var recipe=(ShapedRecipe)server.getRecipe(Copies.key(b,t));
            assertArrayEquals(new String[]{"DTD","DSD","BBB"},recipe.getShape());
            var grid=new ItemStack[9];
            for(int i=0;i<9;i++)grid[i]=new ItemStack(Material.DIAMOND_BLOCK);
            grid[1]=b.templateItem(t.id(),8000,0);
            grid[4]=new ItemStack(Material.valueOf(t.ingredient));
            assertNull(copies.validate(recipe,grid));
            for(int i:new int[]{0,2,3,5})grid[i]=new ItemStack(Material.DIAMOND);
            assertEquals(t,copies.validate(recipe,grid));
            assertEquals(8000,b.xp(grid[1]));
            assertEquals(0,b.xp(recipe.getResult()));
            grid[8]=new ItemStack(Material.DIAMOND);
            assertNull(copies.validate(recipe,grid));
        }
    }
    @Test void togglesOnlyFilterTheLiveShot(){
        var s=new Sockets("TIDAL,HOUR,,");
        s.attach(0,2000,0);s.attach(1,125,0);
        var bow=new ItemStack(Material.BOW);
        b.write(bow,s);p.getInventory().setItem(0,bow);
        b.admin.disabled.add(Template.TIDAL);
        var active=b.admin.active(b.read(p.getInventory().getItem(0)));
        b.reward(p,active,25,0);
        var after=b.read(p.getInventory().getItem(0));
        assertEquals(2000,after.xp[0]);assertEquals(150,after.xp[1]);
        assertEquals(s.token[0],after.token[0]);
        b.admin.enabled.remove(Admin.Switch.XP);
        b.reward(p,after,25,0);
        assertArrayEquals(after.xp,b.read(p.getInventory().getItem(0)).xp);
        b.getConfig().set("treasure.tidal_wave.percent",100);
        b.treasure.refresh();
        assertFalse(b.treasure.roll(Template.TIDAL));
        b.admin.disabled.clear();
        assertTrue(b.treasure.roll(Template.TIDAL));
        b.admin.enabled.remove(Admin.Switch.LOOT);
        assertFalse(b.treasure.roll(Template.TIDAL));
    }

    @Test void worldAndTeamPolicyOnDirectHits(){
        var victim=server.addPlayer();
        var w=p.getWorld();
        w.setPVP(false);
        assertTrue(b.admin.protectedTarget(p,victim));
        w.setPVP(true);
        assertFalse(b.admin.protectedTarget(p,victim));
        b.admin.enabled.remove(Admin.Switch.PVP);
        assertTrue(b.admin.protectedTarget(p,victim));
        b.admin.enabled.add(Admin.Switch.PVP);
        var team=p.getScoreboard().registerNewTeam("archers");
        team.addEntry(p.getName());
        team.addEntry(victim.getName());
        team.setAllowFriendlyFire(false);
        assertTrue(b.admin.protectedTarget(p,victim));
        team.setAllowFriendlyFire(true);
        assertFalse(b.admin.protectedTarget(p,victim));
        b.admin.enabled.remove(Admin.Switch.TEAM);
        assertTrue(b.admin.protectedTarget(p,victim));
    }
    @Test void chargedSonicTakesPriorityOverSiege(){
        var victim=server.addPlayer();
        p.getWorld().setPVP(true);
        var arrow=p.getWorld().spawn(p.getEyeLocation(),Arrow.class);
        var slots=new Sockets("SONIC,SIEGE,,");
        slots.attach(0,8000,0);
        slots.attach(1,8000,0);
        var shot=new Shot(p,arrow,new Stats(slots),0,true,false);
        assertNull(shot.siege);
        b.combat.flight.register(arrow,shot);
        var source=org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.ARROW)
            .withDirectEntity(arrow).withCausingEntity(p).build();
        var event=new EntityDamageByEntityEvent(arrow,victim,EntityDamageEvent.DamageCause.PROJECTILE,source,6);
        b.combat.damage(event);
        assertFalse(event.isCancelled());
        assertEquals(6*Ballistics.sonic(5),event.getDamage(),1e-8);
        b.admin.enabled.remove(Admin.Switch.PVP);
        b.combat.damage(event);
        assertTrue(event.isCancelled());
    }
    @Test void tabAccessAndAudioPages(){
        b.admin.open(p);
        var inv=p.getOpenInventory().getTopInventory();
        for(int i=1;i<=7;i++){
            left(i);
            for(int j=1;j<=7;j++)assertEquals(i==j,inv.getItem(j).getItemMeta().getEnchantmentGlintOverride());
        }
        left(4);left(51);left(9);
        assertTrue(Audio.muted.contains(Audio.cues.get(36)));
        left(9);left(47);left(9);assertTrue(Audio.muted.contains(Audio.cues.getFirst()));
        left(9);
        left(5);p.setOp(false);left(9);assertTrue(p.getInventory().isEmpty());
    }
}
