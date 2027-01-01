package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;
import static at.alois.bowsmith.Template.*;

final class Effects implements Listener {
    private final BowSmith plugin;
    private final Combat combat;
    private record Debuff(int end,int visibleUntil,double bonus){}
    private record Chill(int last,int frozen,int level,double amount,Shot shot){}
    private record Pull(Location center,Shot shot,int end){}
    private final Map<UUID,Debuff> curses=new HashMap<>();
    private final Map<UUID,Chill> cold=new HashMap<>();
    private final Map<UUID,Integer> levitation=new HashMap<>();
    private final Siege siege=new Siege();
    private final List<Pull> pulls=new LinkedList<>();
    final Set<UUID> shards=new HashSet<>();
    final Map<UUID,Shot> secondary=new HashMap<>();
    Effects(BowSmith plugin,Combat combat){this.plugin=plugin;this.combat=combat;}
    int now(){return Bukkit.getCurrentTick();}

    boolean eligible(Player p,LivingEntity t) {
        if(p==null || p.equals(t)||t.isDead()||!t.isValid()||t.isInvulnerable() || !(t instanceof Mob || t instanceof Player))return false;
        if(t instanceof Tameable pet && pet.isTamed()) return false;
        if(t instanceof Player other) {
            if(plugin.admin.protectedTarget(p,other) || !t.getWorld().getPVP() || other.getGameMode()==GameMode.CREATIVE || other.getGameMode()==GameMode.SPECTATOR)return false;
            var team=p.getScoreboard().getEntryTeam(p.getName());
            if(team!=null && team.hasEntry(other.getName())) return false;
        }
        return true;
    }
    static Vector closest(org.bukkit.util.BoundingBox b,Vector v){
        return new Vector(Math.clamp(v.getX(),b.getMinX(),b.getMaxX()),
            Math.clamp(v.getY(),b.getMinY(),b.getMaxY()),Math.clamp(v.getZ(),b.getMinZ(),b.getMaxZ()));
    }
    boolean clear(Location at,Vector point){
        var delta=point.clone().subtract(at.toVector());
        return delta.lengthSquared()<.01 || at.getWorld().rayTraceBlocks(at,delta,delta.length(),FluidCollisionMode.NEVER,true)==null;
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void curse(EntityDamageEvent e){
        var c=curses.get(e.getEntity().getUniqueId());
        if(c!=null && c.end>now()) e.setDamage(e.getDamage()*(1+c.bonus));
    }
    void apply(Shot s,LivingEntity t,boolean fragment) {
        UUID id=t.getUniqueId();
        int lv=s.lv(CURSE);
        if(lv>0) {
            double bonus=(.025+.025*lv)*s.effectPower()*s.scale(CURSE);
            var prior=curses.get(id);
            if((prior==null || prior.end<=now()) && Audio.allow(s,"curse"))
                Audio.world(t.getLocation(),"entity.enderman.scream",.25,2);
            if(prior==null||prior.end<=now()||prior.bonus<=bonus)
                curses.put(id,new Debuff(now()+50+10*lv,now()+40+8*lv,bonus));
            t.getWorld().spawnParticle(Particle.WITCH,t.getLocation().add(0,1,0),7,.3,.3,.3,.01);
        }
        lv=s.lv(FROST);
        if(lv>0) {
            Chill old=cold.get(id);
            double f=Math.min(100,(old==null?0:old.amount)+Ballistics.frost(lv)*s.force*s.effectPower()*s.scale(FROST)*(fragment?.5:1));
            if(old==null || old.frozen==0){
                int duration=(int)Math.round(Ballistics.chillTicks(lv)*s.force*(fragment?.5:1));
                if(duration>0)t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,duration,0,false,false));
            }
            boolean frozen=f>=100 && (old==null || old.frozen<=now());
            if(Audio.allow(s,frozen?"freeze":"chill"))
                Audio.world(t.getLocation(),"entity.player.hurt_freeze",frozen?.6:.4,frozen?.65:1.3);
            cold.put(id,new Chill(now(),f>=100?(old!=null && old.frozen>now()?old.frozen:now()+60):0,lv,f,s));
            t.getWorld().spawnParticle(Particle.SNOWFLAKE,t.getEyeLocation(),8,.3,.35,.3,.015);
        }
        lv=s.lv(LEV);
        if(lv>0 && !Experience.boss(t) && levitation.getOrDefault(id,0)<=now()) {
            int length=Math.max(1,(int)Math.round(Ballistics.liftTicks(lv,s.effectPower())*s.scale(LEV)));
            if(t.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION,length,0)))
                plugin.audio.levitate(s,t.getLocation());
            levitation.put(id,now()+length+160);
        }
    }
    static boolean front(Player p,Vector velocity){
        var dir=p.getEyeLocation().getDirection();
        return p.isBlocking() && dir.getX()*velocity.getX()+dir.getZ()*velocity.getZ()<0;
    }
    void block(Shot s,Player p) {
        int lv=s.lv(SIEGE);
        if(s.siege==null || !eligible(s.player(),p))return;
        var result=siege.contact(s.siege,s.owner,p.getUniqueId(),lv,now());
        if(result==Siege.Result.ALREADY_COUNTED)return;
        if(result==Siege.Result.BLOCK){Audio.shield(s,p,false);return;}
        p.clearActiveItem();
        p.setCooldown(Material.SHIELD,(int)Math.round(Ballistics.shieldTicks(lv)*s.effectPower()*s.scale(SIEGE)));
        Audio.shield(s,p,true);
    }
    static boolean leather(Material type){
        return switch(type){case LEATHER_BOOTS,LEATHER_LEGGINGS,LEATHER_CHESTPLATE,LEATHER_HELMET->true;default->false;};
    }
    void frostDamage(Shot shot,LivingEntity target,int level){
        double damage=Ballistics.frostPulse(level);
        if(damage<=0)return;
        var gear=target.getEquipment();
        if(gear!=null)for(var item:gear.getArmorContents())if(item!=null && leather(item.getType()))return;
        var p=shot.player();
        if(p==null || p.getWorld()!=target.getWorld() || Tag.ENTITY_TYPES_FREEZE_IMMUNE_ENTITY_TYPES.isTagged(target.getType()))return;
        boolean self=p.equals(target);
        if(self){
            if(p.isDead() || !p.isValid() || p.isInvulnerable()
                || (p.getGameMode()!=GameMode.SURVIVAL && p.getGameMode()!=GameMode.ADVENTURE))return;
        }else if(!eligible(p,target))return;
        var source=org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.FREEZE)
            .withDirectEntity(p).withCausingEntity(p).build();
        if(self){target.damage(damage,source);return;}
        var id=target.getUniqueId();
        var previous=secondary.put(id,shot);
        try{target.damage(damage,source);}
        finally{
            if(previous==null)secondary.remove(id);
            else secondary.put(id,previous);
        }
    }
    void hurt(Shot s,LivingEntity t,double amount) {
        Player p=s.player();
        if(!eligible(p,t)||amount<=0)return;
        secondary.put(t.getUniqueId(),s);
        try { t.damage(amount,p); } finally {secondary.remove(t.getUniqueId());}
    }
    void finish(Shot s,Location at,UUID direct) {
        if(s.finished) return;
        s.finished=true;
        var world=at.getWorld();
        int tide=s.lv(TIDAL),gust=s.lv(GUST),sh=s.lv(SHATTER);
        if(s.voidShot){
            pulls.add(new Pull(at.clone(),s,now()+25+5*s.lv(VOID)));
            if(Audio.allow(s,"vortex"))Audio.world(at,"block.conduit.activate",.77,.5);
        }
        int best=Math.max(tide,Math.max(gust,sh));
        if(s.lv(SIGNAL)>0)combat.extras.ignite(s,at);
        if(best==0)return;
        if(tide>0) {
            world.spawnParticle(Particle.SPLASH,at,40,1,.25,1,.08);
            Audio.splash(s,at);
        }
        if(gust>0){
            world.spawnParticle(Particle.GUST,at,3,.4,.15,.4,.02);

        }
        if(sh>0) {
            // Short sprays of thin wood-coloured streaks, without spawning entities.
            var random=java.util.concurrent.ThreadLocalRandom.current();
            for(int i=0;i<21;i++){
                var dir=new Vector(random.nextDouble(-1,1),random.nextDouble(-.35,1),random.nextDouble(-1,1));
                var wood=new Particle.DustOptions(Color.fromRGB(i%2==0?0xA07240:0xDFB77B),.66f);
                var point=at.clone().add(dir.clone().multiply(.385));
                dir.multiply(.20125);
                for(int j=0;j<4;j++) world.spawnParticle(Particle.DUST,point.add(dir),1,0,0,0,0,wood);
            }
            world.spawnParticle(Particle.BLOCK,at,12,.44,.28,.44,Material.OAK_PLANKS.createBlockData());
            Audio.shatter(s,at);
        }
        Player p=s.player();
        boolean launch=false;
        for(var t:world.getNearbyLivingEntities(at,1+best*.5)) {
            boolean self=t.equals(p);
            if(!self && !eligible(p,t))continue;
            double distance=t.getLocation().distance(at);
            var box=t.getBoundingBox();
            var point=closest(box,at.toVector());
            double range=1+sh*.5;
            if(sh>0 && !self && point.distanceSquared(at.toVector())<=range*range && !t.getUniqueId().equals(direct)
                && (clear(at,point)||clear(at,box.getCenter())||clear(at,t.getEyeLocation().toVector()))) {
                shards.add(t.getUniqueId());
                try { hurt(s,t,s.base*s.fragmentMultiplier(at.getY())*(.05+.05*sh)*s.power()*s.scale(SHATTER)); }
                finally { shards.remove(t.getUniqueId()); }
            }
            if(t.isDead() || Experience.boss(t))continue;
            Vector impulse=new Vector();
            if(tide>0 && !self && distance<=1+.5*tide) {
                var out=t.getLocation().subtract(at).toVector().setY(0);
                if(out.lengthSquared()>.001) impulse.add(out.normalize().multiply((.2+.1*tide)*s.effectPower()*s.force*s.scale(TIDAL)));
            }
            if(gust>0 && distance<=1+.5*gust && !combat.extras.lifting(s,t)) {
                launch|=self;
                impulse.setY(Ballistics.gust(gust,t.getUniqueId().equals(direct))*s.effectPower()*s.scale(GUST));
            }
            if(s.impulses!=null && impulse.lengthSquared()>0){
                double strength=impulse.length();
                impulse.multiply(s.impulses.take(t.getUniqueId(),strength)/strength);
            }
            if(impulse.lengthSquared()>0)t.setVelocity(t.getVelocity().add(impulse));
        }
        if(gust>0)Audio.gust(s,at,launch);
    }
    // Stagger only cosmetic work. Never skip a pull or extend vortex lifetime.
    static boolean vortexFrame(int count,int tick,int index){
        return count<=16 || Math.floorMod(tick,count<=48?2:3)==index%(count<=48?2:3);
    }
    void tick(){
        int n=now();
        if(n%100==0){
            levitation.values().removeIf(x->x<=n);
            siege.clean(n);
            curses.values().removeIf(c->c.end<=n);
        }
        if(n%8==0) curses.forEach((id,c)->{
            if(n<c.visibleUntil && Bukkit.getEntity(id) instanceof LivingEntity t && !t.isDead())
                t.getWorld().spawnParticle(Particle.WITCH,t.getLocation().add(0,t.getHeight()*.6,0),2,.24,.25,.24,.005);
        });
        if(!cold.isEmpty())for(var entry:new ArrayList<>(cold.entrySet())){
            var id=entry.getKey();
            Chill c=entry.getValue();
            if(!(Bukkit.getEntity(id) instanceof LivingEntity t) || t.isDead()) {
                cold.remove(id);continue;
            }
            if(c.frozen>0 && n>c.frozen) {cold.remove(id);t.setFreezeTicks(0);continue;}
            if(n-c.last>100) {
                if(c.amount<=2){cold.remove(id);continue;}
                c=new Chill(c.last,0,c.level,c.amount-2,c.shot);
                cold.put(id,c);
            }
            // Keep the frost overlay just below the vanilla damage trigger.
            t.setFreezeTicks(Math.max(0,(int)((t.getMaxFreezeTicks()-1)*c.amount/100)));
            if(c.frozen>0) {
                if(n%5==0) t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,7,0,false,false));
                if((c.frozen-n)%20==8) frostDamage(c.shot,t,c.level);
            }
        }
        int active=pulls.size();
        var itPull=pulls.iterator();
        for(int index=0;itPull.hasNext();index++){
            var x=itPull.next();
            var at=x.center;
            if(!at.isWorldLoaded()){itPull.remove();continue;}
            World w=at.getWorld();
            if(!w.isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4)){itPull.remove();continue;}
            if(n>=x.end){
                if(Audio.allow(x.shot,"collapse"))Audio.world(at,"block.beacon.deactivate",.49,2);
                w.spawnParticle(Particle.REVERSE_PORTAL,at,35,.3,.3,.3,.05);itPull.remove();continue;}
            if(vortexFrame(active,n,index)){
                w.spawnParticle(Particle.SQUID_INK,at,2,.07,.07,.07,0);
                for(int i=0;i<3;i++) {
                    double a=n*.35+i*2.0944;
                    w.spawnParticle(Particle.REVERSE_PORTAL,at.clone().add(Math.cos(a),Math.sin(a*.5)*.4,Math.sin(a)),3,0,0,0,0);
                }
            }
            var p=x.shot.player();
            if(p==null || p.getWorld()!=w)continue;
            double radius=2.5+x.shot.lv(VOID)*.5;
            for(var t:w.getNearbyLivingEntities(at,radius)) {
                if(!eligible(p,t)||Experience.boss(t))continue;
                var dir=at.clone().subtract(t.getLocation()).toVector();
                if(dir.lengthSquared()>.16 && dir.lengthSquared()<=radius*radius)
                    t.setVelocity(t.getVelocity().multiply(.88).add(dir.normalize().multiply((t instanceof Player?.04:.085)*x.shot.power()*x.shot.scale(VOID))));
            }
        }
    }
}
