package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.*;
import org.bukkit.loot.*;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Template.*;

class RevisionTest {
    record Table(NamespacedKey key) implements LootTable {
        public NamespacedKey getKey(){return key;}
        public Collection<ItemStack> populateLoot(Random rand,LootContext ctx){return List.of();}
        public void fillInventory(Inventory inv,Random rand,LootContext ctx){}
    }
    @Test void lootDispatchAndConfig() throws Exception {
        var server=MockBukkit.mock();
        try {
            var plugin=MockBukkit.load(BowSmith.class);
            var world=server.addSimpleWorld("loot");
            var ctx=new LootContext.Builder(new Location(world,2,70,2)).build();
            var treasure=new Treasure(plugin);
            for(var t:Template.values())assertEquals(t.chance()*100,treasure.percent(t),1e-8);
            for(int percent:new int[]{100,0}){
                for(var t:Template.values())plugin.getConfig().set("treasure."+t.key()+".percent",percent);
                plugin.treasure.refresh();
                var keys=Map.ofEntries(
                    Map.entry("ancient_city",List.of(SILENCE,SONIC)),
                    Map.entry("ancient_city_ice_box",List.of(SILENCE,SONIC)),
                    Map.entry("desert_pyramid",List.of(HOUR)),
                    Map.entry("stronghold_library",List.of(SEEK)),
                    Map.entry("stronghold_corridor",List.of(SEEK)),
                    Map.entry("stronghold_crossing",List.of(SEEK)),
                    Map.entry("jungle_temple",List.of(CURSE)),
                    Map.entry("woodland_mansion",List.of(SIEGE)),
                    Map.entry("trial_chambers/entrance",List.of(GUST)),
                    Map.entry("trial_chambers/supply",List.of(GUST)),
                    Map.entry("trial_chambers/intersection",List.of(GUST)),
                    Map.entry("trial_chambers/intersection_barrel",List.of(GUST)),
                    Map.entry("trial_chambers/corridor",List.of(GUST)),
                    Map.entry("simple_dungeon",List.<Template>of()));
                for(var pair:keys.entrySet()) for(boolean generatedByPlugin:new boolean[]{false,true}){
                    var table=new Table(NamespacedKey.minecraft("chests/"+pair.getKey()));
                    var event=new LootGenerateEvent(world,null,null,table,ctx,new ArrayList<>(),generatedByPlugin);
                    server.getPluginManager().callEvent(event);
                    var actual=event.getLoot().stream().map(plugin::tag).toList();
                    assertEquals(percent==0?List.of():pair.getValue().stream().map(Template::id).toList(),actual,pair.getKey());
                }
            }
            var file=plugin.getDataFolder().toPath().resolve("config.yml");
            java.nio.file.Files.writeString(file,"treasure:\n  hourglass: {containers: 4, percent: 100}\n  seeker: {containers: 2}\n  sonic: {percent: 0.75}\n  void_walker: {percent: 1.7}\n  soul_reaper: {percent: 9.2}\n");
            treasure.migrate();
            assertEquals(100,treasure.percent(HOUR));
            assertEquals(100*SONIC.chance(),treasure.percent(SONIC),1e-8);
            assertEquals(100*VOID.chance(),treasure.percent(VOID),1e-8);
            assertEquals(9.2,treasure.percent(REAPER));
            assertEquals(100*SEEK.chance(),treasure.percent(SEEK),1e-8);
            assertFalse(plugin.getConfig().contains("treasure.seeker.containers"));
        } finally {MockBukkit.unmock();}
    }

    @Test void sneakUsesItemsNormallyAtTable(){
        var server=MockBukkit.mock();
        try{
            MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            var inv=server.createInventory(null,9);
            p.openInventory(inv);
            var block=p.getWorld().getBlockAt(4,70,4);
            block.setType(Material.FLETCHING_TABLE);
            p.setSneaking(true);
            for(var hand:List.of(EquipmentSlot.HAND,EquipmentSlot.OFF_HAND)){
                for(var material:List.of(Material.WIND_CHARGE,Material.STONE,Material.TORCH,Material.AIR)){
                    var item=material.isAir()?null:new ItemStack(material);
                    p.getInventory().setItem(hand,item);
                    var e=new PlayerInteractEvent(p,Action.RIGHT_CLICK_BLOCK,item,block,BlockFace.UP,hand);
                    var use=e.useItemInHand();
                    var interact=e.useInteractedBlock();
                    server.getPluginManager().callEvent(e);
                    assertEquals(use,e.useItemInHand());
                    assertEquals(interact,e.useInteractedBlock());
                    assertSame(inv,p.getOpenInventory().getTopInventory());
                }
            }
            p.setSneaking(false);
            var wind=new ItemStack(Material.WIND_CHARGE);
            p.getInventory().setItemInMainHand(wind);
            var e=new PlayerInteractEvent(p,Action.RIGHT_CLICK_BLOCK,wind,block,BlockFace.UP,EquipmentSlot.HAND);
            server.getPluginManager().callEvent(e);
            assertEquals(Event.Result.DENY,e.useItemInHand());
            assertEquals(27,p.getOpenInventory().getTopInventory().getSize());
        } finally {MockBukkit.unmock();}
    }

    @Test void torchInOffHand(){
        var server=MockBukkit.mock();
        try{
            MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            var block=p.getWorld().getBlockAt(4,70,4);
            block.setType(Material.FLETCHING_TABLE);
            var event=new PlayerInteractEvent(p,Action.RIGHT_CLICK_BLOCK,new ItemStack(Material.TORCH),block,BlockFace.UP,EquipmentSlot.OFF_HAND);
            server.getPluginManager().callEvent(event);
            assertEquals(Event.Result.DENY,event.useItemInHand());
            assertEquals(Event.Result.DENY,event.useInteractedBlock());
        } finally {MockBukkit.unmock();}
    }
    @Test void fragmentsAndArmor(){
        var server=MockBukkit.mock();
        try{
            var plugin=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            var target=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Zombie.class);
            var arrow=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Arrow.class);
            var s=new Sockets("SHATTER,LEV,,");
            var shot=new Shot(p,arrow,new Stats(s),0,false,false);
            plugin.combat.effects.apply(shot,target,true);
            assertTrue(target.hasPotionEffect(org.bukkit.potion.PotionEffectType.LEVITATION));
            var items=new ArrayList<ItemStack>();
            for(int i=0;i<27;i++)items.add(new ItemStack(Material.BONE));
            Treasure.compact(items);
            assertEquals(1,items.size());assertEquals(27,items.getFirst().getAmount());
        } finally {MockBukkit.unmock();}
    }

    @Test void hitbox(){
        var box=new BoundingBox(-.3,0,-.3,.3,1.8,.3);
        var hit=new Vector(1,1.75,0);
        assertTrue(hit.length()>1.5);
        assertEquals(.7,Effects.closest(box,hit).distance(hit),1e-8);
        assertEquals(0,Effects.closest(box,new Vector(0,1.7,0)).distance(new Vector(0,1.7,0)));
    }
    @Test void extraCharge(){
        for(int i=0;i<3;i++){
            var sockets=new Sockets("HOUR,SONIC,"+(i>0?"JADE:3":"")+","+(i>1?"JADE:3":""));
            var stats=new Stats(sockets);
            int hour=40-10*i, sonic=60-15*i;
            assertEquals(hour,stats.chargeTicks(HOUR));
            assertEquals(sonic,stats.chargeTicks(SONIC));
            assertEquals(sonic,stats.chargeTicks(VOID));
            assertFalse(stats.ready(SONIC,sonic-1));
            assertTrue(stats.ready(SONIC,sonic));
            assertEquals(.05,stats.hourBonus(hour/2),1e-9);
            assertEquals(.10,stats.hourBonus(hour),1e-9);
            var plain=net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
            assertTrue(plain.serialize(Charge.display(stats,sonic,0)).contains("Ready"));
            assertFalse(plain.serialize(Charge.display(stats,sonic-1,0)).contains("Ready"));
        }
        assertEquals(72,new Stats(new Sockets(",,RUBY:0,AMBER:0")).chargeTicks(VOID));
        for(int lv=1;lv<=5;lv++){
            assertEquals((11-lv)*20,Ballistics.sonicCooldown(lv));
            assertEquals((1.05+.07*lv)*1.10,Ballistics.sonic(lv),1e-9);
        }
    }
    @Test void lootOverrides(){
        var server=MockBukkit.mock();
        try{
            var plugin=MockBukkit.load(BowSmith.class);
            var loot=new Treasure(plugin);
            var cfg=plugin.getConfig();
            cfg.set("treasure.hourglass.target",50);
            cfg.set("treasure.hourglass.rolls",4);
            loot.refresh();
            assertEquals(.5,Math.pow(1-loot.percent(HOUR)/100,4),1e-8);
            cfg.set("treasure.hourglass.percent",0);
            loot.refresh();
            assertFalse(loot.roll(HOUR));
            cfg.set("treasure.hourglass.percent",100);
            loot.refresh();
            assertTrue(loot.roll(HOUR));
        }finally{MockBukkit.unmock();}
    }
    @Test void chargedShotTiming(){
        var server=MockBukkit.mock();
        try{
            var plugin=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            for(var type:List.of(SONIC,VOID)){
                var sockets=new Sockets("HOUR,"+type.id()+",JADE:3,JADE:3");
                sockets.attach(0,8000,0);
                sockets.attach(1,8000,0);
                var bow=new ItemStack(Material.BOW);
                plugin.write(bow,sockets);
                for(int ticks:new int[]{20,30,40,49,50,51}){
                    var arrow=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Arrow.class);
                    arrow.setVelocity(new Vector(0,0,3));
                    var event=new org.bukkit.event.entity.EntityShootBowEvent(p,bow,new ItemStack(Material.ARROW),
                        arrow,EquipmentSlot.HAND,1f,true);
                    var draw=Combat.Draw.reuse(null,sockets.encode()); draw.used=ticks;
                    plugin.combat.drawing.put(p.getUniqueId(),draw);
                    plugin.combat.shoot(event);
                    var shot=plugin.combat.flight.get(arrow);
                    assertEquals(.3*Math.min(1,(ticks-20)/20.),shot.bonus,1e-8);
                    assertEquals(ticks==50,type==SONIC?shot.sonic:shot.voidShot);
                    plugin.combat.commit(event);
                    if(ticks==50)assertEquals(type==SONIC?120:80,
                        (type==SONIC?plugin.combat.cooldown:plugin.combat.voidCooldown).get(p.getUniqueId())-Bukkit.getCurrentTick());
                }
            }
        }finally{MockBukkit.unmock();}
    }

    @Test void jadeLaunch(){
        var server=MockBukkit.mock();
        try{
            var plugin=MockBukkit.load(BowSmith.class);
            var p=server.addPlayer();
            p.openInventory(server.createInventory(null,9));
            for(int gems=0;gems<=2;gems++){
                var sockets=new Sockets(gems==0?"B,,,":gems==1?"B,,JADE:3,":"B,,JADE:3,JADE:3");
                var bow=new ItemStack(Material.BOW);
                plugin.write(bow,sockets);
                for(int ticks:new int[]{14,15,16,17,19,20}){
                    var arrow=p.getWorld().spawn(p.getLocation(),org.bukkit.entity.Arrow.class);
                    float force=(float)Ballistics.force(ticks,20);
                    arrow.setVelocity(new Vector(0,0,force*3));
                    var event=new org.bukkit.event.entity.EntityShootBowEvent(p,bow,new ItemStack(Material.ARROW),
                        arrow,EquipmentSlot.HAND,force,true);
                    plugin.combat.shoot(event);
                    int full=20;
                    assertEquals(3*Ballistics.force(ticks,full),arrow.getVelocity().length(),1e-5);
                    assertEquals(ticks>=full,plugin.combat.flight.get(arrow).force>=.999);
                }
            }
        }finally{MockBukkit.unmock();}
    }

    @Test void drawAndShields(){
        for(int lv=1;lv<=5;lv++){
            assertEquals(lv<4?0:.5,Ballistics.siege(lv,false));
            assertEquals(lv<4?1:.5,Ballistics.siege(lv,true));
            assertEquals(30+10*lv,Ballistics.shieldTicks(lv));
            assertFalse(PHASE.instructions(lv).isEmpty());
        }
        assertEquals(2.72,Ballistics.aim(1));
        assertEquals(60,new Stats(new Sockets("")).chargeTicks(SONIC));
        assertEquals(30,new Stats(new Sockets(",,JADE:3,JADE:3")).chargeTicks(SONIC));
        for(int ticks:new int[]{15,17,20,25}){
            assertEquals(1,Ballistics.force(ticks,ticks));
            assertTrue(Ballistics.force(ticks-1,ticks)<1);
            assertEquals(0,Ballistics.force(0,ticks));
        }
    }
}
