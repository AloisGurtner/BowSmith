package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import static at.alois.bowsmith.Template.*;

/** Private feedback goes to the owner. Combat cues originate at the action. */
final class Audio {
    private final BowSmith plugin;
    Audio(BowSmith plugin){this.plugin=plugin;}
    static final List<String> cues=List.of(
        "block.amethyst_block.chime",
        "block.amethyst_block.hit",
        "block.anvil.hit",
        "block.bamboo_wood.break",
        "block.beacon.deactivate",
        "block.chain.hit",
        "block.conduit.activate",
        "block.deepslate.break",
        "block.lever.click",
        "block.note_block.bell",
        "block.note_block.flute",
        "block.note_block.hat",
        "block.note_block.pling",
        "block.respawn_anchor.charge",
        "block.wood.break",
        "block.wood.hit",
        "block.wooden_button.click_off",
        "block.wooden_button.click_on",
        "bowsmith:tidal_wave",
        "entity.arrow.hit",
        "entity.breeze.shoot",
        "entity.enderman.scream",
        "entity.enderman.teleport",
        "entity.item.break",
        "entity.player.attack.crit",
        "entity.player.attack.sweep",
        "entity.player.hurt_freeze",
        "entity.player.levelup",
        "entity.shulker_bullet.hit",
        "entity.vex.charge",
        "entity.warden.heartbeat",
        "entity.warden.sonic_boom",
        "entity.warden.sonic_charge",
        "entity.wind_charge.wind_burst",
        "entity.zombie.break_wooden_door",
        "item.armor.equip_gold",
        "item.crossbow.loading_end",
        "item.shield.block",
        "item.trident.hit",
        "particle.soul_escape",
        "ui.button.click",
        "ui.toast.challenge_complete");
    static Set<String> muted=Set.of();
    static int localVolume=100,worldVolume=100;
    private static void uiClick(Player p,float volume,float pitch){
        if(localVolume>0 && !muted.contains("ui.button.click"))
            p.playSound(p.getLocation(),"ui.button.click",SoundCategory.UI,volume*localVolume/100f,pitch);
    }
    static void guideClick(Player p){uiClick(p,.15f,1f);}
    static void adminClick(Player p){uiClick(p,.25f,1f);}
    static float gain(double volume){return (float)(volume*1.5);}
    static void local(Player p,String sound,double volume,double pitch){
        if(localVolume>0 && !muted.contains(sound))p.playSound(p.getLocation(),sound,SoundCategory.PLAYERS,gain(volume*localVolume/100.),(float)pitch);
    }
    static void world(Location at,String sound,double volume,double pitch){
        if(volume>0 && worldVolume>0 && !muted.contains(sound))at.getWorld().playSound(at,sound,SoundCategory.PLAYERS,gain(volume*worldVolume/100.),(float)pitch);
    }

    // One gate per volley, including all spirits and secondary hits. Preserve
    // individual bounce and penetration stages even within the same tick.
    static final class Volley {
        private final Set<String> played=new HashSet<>();
        boolean allow(String key){return played.add(key);}
    }
    static boolean allow(Shot s,String key){return !s.quiet() && s.audio.allow(key);}
    static void reject(Player p){
        local(p,"block.wooden_button.click_off",.15,.62);
    }
    static void bow(Player p,boolean insert){
        local(p,"block.wood.hit",insert?.42:.28,insert?.7:1);
        local(p,"block.wooden_button.click_on",insert?.18:.12,insert?.65:.95);
    }
    static void socket(Player p,boolean gem,boolean insert){
        local(p,gem?"block.note_block.bell":"block.chain.hit",gem?.18:.25,insert?2:1.4);
    }
    static void level(Player p,int level){
        if(level==5)local(p,"ui.toast.challenge_complete",.25,1.2);
        else local(p,"entity.player.levelup",.4,.8+.2*level);
    }
    static final int[] TICKS={0,25,45,61,74,84,92};
    static int tickIndex(int extra,int total){
        for(int i=0;i<TICKS.length;i++)if(extra==Math.round(TICKS[i]*total/100f))return i;
        return -1;
    }
    static void draw(Player p,Stats stats,int extra,int remaining,boolean shortReady,boolean longReady){
        if(extra<0)return;
        if(shortReady)local(p,"block.note_block.bell",.35,1.5);
        else if(stats.lv(HOUR)>0 && stats.lv(SILENCE)==0 && extra<stats.chargeTicks(HOUR)){
            int i=tickIndex(extra,stats.chargeTicks(HOUR));
            if(i>=0)local(p,i%2==0?"block.lever.click":"block.note_block.hat",i%2==0?.25:.4,i%2==0?1.5:.7);
        }
        if(stats.lv(SONIC)>0 && stats.lv(SILENCE)==0 && extra==0 && remaining<=0)
            local(p,"entity.warden.sonic_charge",.2,1.5);
        if(longReady){
            if(stats.lv(VOID)>0 && extra>=stats.chargeTicks(VOID) && !stats.justReady(SONIC,extra,remaining))local(p,"entity.warden.heartbeat",.7,.85);
            else local(p,"block.respawn_anchor.charge",.4,2);
        }
    }
    static void seek(Player p,Shot s){
        if(allow(s,"seek"))uiClick(p,.25f,1.8f);
    }
    static void release(Player p,Shot s){
        if(s.quiet())return;
        if(s.sonic)world(s.start,"entity.warden.sonic_boom",.6,.7);
    }
    static void pierce(Shot s,Location at){
        if(!allow(s,"pierce"+s.passes))return;
        double rise=.1*Math.max(0,s.passes-1);
        world(at,"item.trident.hit",.4,Math.min(2,1.6+rise));
        world(at,"entity.player.attack.sweep",.5,Math.min(2,1.8+rise));
    }
    static void bounce(Shot s,Location at){
        if(!allow(s,"bounce"+s.bounces))return;
        double pitch=Math.min(2,1.4+.3*(s.bounces-1));
        world(at,"block.anvil.hit",.3,pitch);
        world(at,"block.chain.hit",.6,pitch);
    }
    static void phase(Shot s,Location in,Location out){
        if(!allow(s,"phase"+s.walls))return;
        world(in,"entity.vex.charge",.1,2);
        world(out,"entity.enderman.teleport",.21,1.8);
    }
    static void shield(Shot s,Player target,boolean broken){
        if(!allow(s,broken?"disable":"block"))return;
        String sound=broken?"entity.item.break":"item.shield.block";
        var at=target.getLocation();
        world(at,sound,broken?.6:.7,.65);
        var p=s.player();
        if(p!=null && p.getWorld()==at.getWorld() && p.getLocation().distanceSquared(at)>=256)
            local(p,sound,broken?.6:.7,.65);
    }
    static void hit(Shot s,Location at,double y){
        if(s.lv(PIERCE)>0 && s.passes<=Ballistics.pierces(s.lv(PIERCE)))pierce(s,at);
        if(s.gold>0 && allow(s,"gold")){
            world(at,"item.armor.equip_gold",.08,1.5);
            world(at,"block.note_block.bell",.32,1.2+.2*s.gold);
        }
        heavy(s,at,y);
    }
    static int weight(double drop){return drop<4?0:drop<8?1:drop<12?2:drop<16?3:4;}
    static void heavy(Shot s,Location at,double y){
        if(s.lv(HEAVY)==0)return;
        int tier=weight(s.peakY-y);
        if(tier==0 || !allow(s,"heavy"))return;
        double v=.6+.1*tier, pitch=.1*(4-tier);
        world(at,"entity.arrow.hit",.8*v,.65+pitch);
        if(tier>=2)world(at,"block.deepslate.break",.7*v,.6+pitch);
        if(tier==3)world(at,"entity.player.attack.crit",.5*v,.6+pitch);
        if(tier==4)world(at,"block.wood.break",.4,.7);
    }
    static void gust(Shot s,Location at,boolean self){
        if(!allow(s,"gust"))return;
        world(at,"entity.wind_charge.wind_burst",.42,self?1.5:1.3);
        world(at,"entity.breeze.shoot",.18,self?1.7:1.5);
    }
    static void splash(Shot s,Location at){
        if(allow(s,"splash"))world(at,"bowsmith:tidal_wave",.7*s.force,.5);
    }
    static void shatter(Shot s,Location at){
        if(!allow(s,"shatter"))return;
        world(at,"entity.zombie.break_wooden_door",.26,1.8);
        world(at,"block.bamboo_wood.break",.14,1.4);
    }
    void levitate(Shot s,Location at){
        if(!allow(s,"lift"))return;
        world(at,"entity.shulker_bullet.hit",.5,1.4);
        world(at,"block.note_block.flute",.4,1);
        for(int i=1;i<=2;i++){
            double pitch=1+.3*i;
            Bukkit.getScheduler().runTaskLater(plugin,()->{
                if(Bukkit.getWorld(at.getWorld().getUID())==at.getWorld())
                    world(at,"block.note_block.flute",.4,pitch);
            },2L*i);
        }
    }
    void heal(Player p,Location at){
        world(at,"particle.soul_escape",1,1.6);
        Bukkit.getScheduler().runTaskLater(plugin,()->{
            if(p.isOnline() && p.getWorld()==at.getWorld())local(p,"block.amethyst_block.chime",4.5,1.5);
        },3);
    }
}
