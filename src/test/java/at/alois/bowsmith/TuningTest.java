package at.alois.bowsmith;

import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.*;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.bukkit.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.util.Vector;
import static org.junit.jupiter.api.Assertions.*;

class TuningTest {
    BowSmith b;
    ServerMock server;
    PlayerMock p;
    @BeforeEach void init(){
        server=MockBukkit.mock();b=MockBukkit.load(BowSmith.class);
        p=server.addPlayer();p.setOp(true);p.openInventory(server.createInventory(null,9));
    }
    @AfterEach void close(){MockBukkit.unmock();}
    void click(int i,boolean right){
        var e=new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,i,
            right?ClickType.RIGHT:ClickType.LEFT,InventoryAction.PICKUP_ALL);
        b.admin.click(e);
        assertTrue(e.isCancelled());
    }
    @Test void presetResetAndAccess(){
        b.admin.open(p);click(3,false);
        var original=b.admin.tuning;
        assertFalse(original.stacked);
        assertEquals(40,original.spirits);
        click(41,false);
        click(9+Template.GUST.ordinal(),false);
        b.reloadConfig();b.admin.reload();
        assertTrue(b.admin.tuning.stacked);
        assertEquals(100,b.admin.tuning.spirits);
        assertEquals(125,b.admin.tuning.percent(Template.GUST));
        assertEquals(100,original.percent(Template.GUST));
        click(43,false);assertTrue(b.admin.tuning.stacked);
        click(43,true);assertFalse(b.admin.tuning.stacked);
        for(var type:Template.values())assertEquals(100,b.admin.tuning.percent(type));
        assertEquals(40,b.admin.tuning.spirits);
        p.setOp(false);click(41,false);assertFalse(b.admin.tuning.stacked);
    }
    @Test void fullVolley(){
        b.admin.open(p);click(3,false);click(41,false);
        var slots=new Sockets("REAPER,GUST,,");slots.attach(0,8000,2500);
        var arrow=p.getWorld().spawn(p.getEyeLocation(),Arrow.class);
        arrow.setVelocity(new Vector(0,0,3));
        var shot=new Shot(p,arrow,new Stats(slots,b.admin.tuning),0,false,false);
        b.combat.reaper.launch(p,arrow,shot,(player,i,n)->player.getEyeLocation());
        assertNull(shot.impulses);
        assertEquals(5,b.combat.flight.shots.size());
        for(var spirit:b.combat.flight.shots.values()){
            assertNull(spirit.impulses);assertEquals(shot.effectPower(),spirit.effectPower());
            assertEquals(.25,spirit.multiplier(spirit.peakY),1e-8);
            assertEquals(1,spirit.fragmentMultiplier(spirit.peakY),1e-8);
        }
    }
    @Test void templateTooltipAndCommands(){
        for(var t:Template.values()){
            var it=b.templateItem(t.id(),8000,0);
            assertEquals(t.description(5).split("[|]").length+1+t.attributes(5,0).size()+(t==Template.REAPER?1:0),it.lore().size());
        }
        assertTrue(p.performCommand("bow template gust 5"));
        assertEquals(8000,b.xp(p.getInventory().getItem(0)));
        assertTrue(CommandGuide.complete(p,new String[]{"template","sig"}).contains("signal_fire"));
        p.setOp(false);
        assertEquals(java.util.List.of("help","pack"),CommandGuide.complete(p,new String[]{""}));
    }
    @Test void shortChimeAndNoOverlap(){
        var listener=new PlayerMock(server,"Chime"){
            int stops;
            @Override public void stopSound(String sound,org.bukkit.SoundCategory category){
                assertEquals("block.amethyst_block.chime",sound);
                assertEquals(org.bukkit.SoundCategory.UI,category);
                stops++;
            }
        };
        server.addPlayer(listener);
        listener.openInventory(server.createInventory(null,9));
        int before=listener.getHeardSounds().size();
        b.combat.reaper.chime(listener);
        b.combat.reaper.chime(listener);
        assertEquals(before+1,listener.getHeardSounds().size());
        server.getScheduler().performTicks(11);
        assertEquals(0,listener.stops);
        server.getScheduler().performOneTick();
        assertEquals(1,listener.stops);
        listener.disconnect();
    }
    @Test void stockLogoMigration(){
        var c=new org.bukkit.configuration.file.YamlConfiguration();
        var url=b.getConfig().getString("resource-pack.url");
        c.set("resource-pack.url","https://raw.githubusercontent.com/AloisGurtner/BowSmith/ca23bd836e0fdd8b1bb1606b89a669ddd9f02178/downloads/BowSmith-0.13.0-Resources.zip");
        c.set("resource-pack.sha1","custom");
        assertFalse(PackManager.fillUrl(c,url));
        c.set("resource-pack.sha1","auto");
        assertTrue(PackManager.fillUrl(c,url));
        assertEquals(url,c.getString("resource-pack.url"));
        assertFalse(PackManager.fillUrl(c,url));
    }
    org.mockbukkit.mockbukkit.entity.ZombieMock fireTarget(){
        // MockBukkit leaves this overload unimplemented. Use its simulated damage event.
        return new org.mockbukkit.mockbukkit.entity.ZombieMock(server,java.util.UUID.randomUUID()){
            @Override public void damage(double amount,org.bukkit.damage.DamageSource source){
                assertEquals(org.bukkit.damage.DamageType.ON_FIRE,source.getDamageType());
                assertEquals(p,source.getCausingEntity());
                assertEquals(p,source.getDirectEntity());
                simulateDamage(amount,source);
            }
        };
    }
    @Test void fireLevelFiveAgainstZombie(){
        for(int level=1;level<=5;level++)assertEquals(1.75+.35*level,Extras.fireDamage(level,true),1e-8);
        for(int percent:new int[]{100,300}){
            b.getConfig().set(Tuning.ROOT+Template.SIGNAL.key(),percent);
            b.admin.reload();
            var z=fireTarget();
            z.setLocation(p.getLocation());
            z.setMaximumNoDamageTicks(20);
            var slots=new Sockets("SIGNAL,,,");
            slots.attach(0,8000,0);
            var arrow=p.getWorld().spawn(p.getEyeLocation(),Arrow.class);
            var shot=new Shot(p,arrow,new Stats(slots,b.admin.tuning),0,false,false);
            assertEquals(20,z.getHealth());
            int last=-1;
            for(int tick=1;tick<Extras.duration(5) && z.getHealth()>0;tick++){
                z.setNoDamageTicks(Math.max(0,20-tick));
                double before=z.getHealth();
                b.combat.extras.contact(shot,p,z,tick,60);
                if(z.getHealth()<before){
                    assertEquals(last<0?10:last+20,tick);
                    last=tick;
                    assertEquals(Math.max(0,before-(tick==10?3.5:2)*percent/100),z.getHealth());
                }
            }
            assertEquals(50,last);
            assertEquals(percent==100?12.5:0,z.getHealth());
        }
    }
    @Test void burnAfterArrow(){
        var z=fireTarget();
        z.setLocation(p.getLocation());
        var a=p.getWorld().spawn(p.getEyeLocation(),Arrow.class);
        var shot=new Shot(p,a,new Stats(new Sockets("SIGNAL,,,")),0,false,false);
        var e=b.combat.extras;
        z.setMaximumNoDamageTicks(20);z.setNoDamageTicks(18);
        double initial=z.getHealth();
        e.contact(shot,p,z,1,60);
        assertEquals(initial,z.getHealth());
        z.setNoDamageTicks(0);
        e.contact(shot,p,z,10,60);
        assertEquals(initial-2.1,z.getHealth(),1e-5);
        assertEquals(12,z.getFireTicks());
        e.contact(shot,p,z,11,60);
        assertEquals(initial-2.1,z.getHealth(),1e-5);
        z.setFireTicks(100);z.setNoDamageTicks(0);
        e.contact(shot,p,z,30,60);
        assertEquals(initial-3.3,z.getHealth(),1e-5);
        assertEquals(100,z.getFireTicks());
    }

    @Test void afterburnAndOverlappingZones(){
        var z=fireTarget();
        z.setLocation(p.getLocation());
        server.registerEntity(z);
        z.setMaximumNoDamageTicks(20);
        var a=p.getWorld().spawn(p.getEyeLocation(),Arrow.class);
        var slots=new Sockets("SIGNAL,,,");slots.attach(0,8000,0);
        var shot=new Shot(p,a,new Stats(slots),0,false,false);
        var e=b.combat.extras;
        e.contact(shot,p,z,1,60);
        assertEquals(16.5,z.getHealth());
        e.contact(shot,p,z,1,60);
        z.setNoDamageTicks(0);
        for(int i=2;i<=42;i++)e.tick(i);
        assertEquals(14.5,z.getHealth());
        z.setNoDamageTicks(0);
        e.contact(shot,p,z,59,60);
        assertEquals(11,z.getHealth());
        z.setNoDamageTicks(0);
        for(int i=60;i<=81;i++)e.tick(i);
        assertEquals(11,z.getHealth());
    }
    @Test void maxAllAndPairs(){
        b.getConfig().set("settings.strength.global",25);
        b.admin.reload();
        b.admin.open(p);click(3,false);
        assertFalse(b.admin.tuning.pairs);
        click(9+Template.GUST.ordinal(),false);
        assertEquals(1.25,b.admin.tuning.factor(Template.GUST));
        click(47,false);
        b.reloadConfig();b.admin.reload();
        assertFalse(b.getConfig().contains("settings.strength.global"));
        for(var t:Template.values()){
            assertEquals(300,b.admin.tuning.percent(t));
            assertEquals(3,b.admin.tuning.factor(t));
        }
        assertEquals(40,b.admin.tuning.spirits);
        assertFalse(b.admin.tuning.stacked);
        click(9+Template.GUST.ordinal(),true);
        assertEquals(275,b.admin.tuning.percent(Template.GUST));
        assertEquals(300,b.admin.tuning.percent(Template.SIGNAL));
        click(51,false);b.reloadConfig();b.admin.reload();
        assertTrue(b.admin.tuning.pairs);
        click(43,true);
        assertTrue(b.admin.tuning.pairs);
        for(var t:Template.values())assertEquals(100,b.admin.tuning.percent(t));
        for(var a:Template.values())for(var c:Template.values()){
            if(!a.legendary() || !c.legendary() || a==c)continue;
            var s=new Sockets("");
            assertTrue(s.add(a.id()));s.attach(0,8000,400);
            assertFalse(s.add(a.id(),true));
            assertFalse(s.place(1,c.id()));
            assertTrue(s.place(1,c.id(),b.admin.tuning.pairs));s.attach(1,8000,400);
            String raw=s.encode();
            assertEquals(2,b.admin.active(new Sockets(raw)).count());
            click(51,false);
            assertEquals(1,b.admin.active(new Sockets(raw)).count());
            click(51,false);
            assertEquals(raw,b.admin.active(new Sockets(raw)).encode());
        }
    }
    @Test void shiftClickPairAndSeparateCooldowns(){
        var inv=p.getInventory();
        inv.clear();inv.setHeldItemSlot(0);
        inv.setItem(0,new org.bukkit.inventory.ItemStack(org.bukkit.Material.BOW));
        inv.setItem(9,b.templateItem("SONIC",8000,0));
        inv.setItem(10,b.templateItem("VOID",8000,0));
        b.openTable(p);
        shift(27);shift(28);
        assertEquals(1,b.read(inv.getItem(0)).count());
        assertEquals("VOID",b.tag(inv.getItem(10)));
        p.closeInventory();
        b.admin.open(p);click(3,false);click(51,false);p.closeInventory();
        b.openTable(p);shift(28);
        var pair=b.read(inv.getItem(0));
        assertEquals(2,pair.count());
        assertEquals(8000,pair.xp[1]);
        var bar=Charge.display(new Stats(pair),60,120,40,"");
        String text=net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(bar);
        assertTrue(text.contains("Sonic 6s cooldown"),text);
        assertTrue(text.contains("Void Walker 2s cooldown"),text);
    }
    void shift(int slot){
        b.click(new InventoryClickEvent(p.getOpenInventory(),InventoryType.SlotType.CONTAINER,slot,
            ClickType.SHIFT_LEFT,InventoryAction.MOVE_TO_OTHER_INVENTORY));
    }
}
