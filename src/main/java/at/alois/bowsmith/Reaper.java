package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import static at.alois.bowsmith.Template.*;

final class Reaper {
    static final int[] GATES={0,25,100,500,2500};
    static int capacity(int souls){
        int n=1;
        while(n<GATES.length && souls>=GATES[n])n++;
        return n;
    }
    private static final int[] PERCENT={0,20,21,22,23,25};
    static int percent(int level){return PERCENT[level];}
    static double damage(int level,int souls){
        return percent(level)/100.+.01*Math.max(0,Math.log(Math.max(1,souls)/2500.)/Math.log(2));
    }
    // Vanilla adds Power at impact via the weapon. Spirits have no weapon.
    static double arrowBase(double base,int power){
        return power>0?base+.5*(power+1):base;
    }
    static String label(int souls){
        int n=capacity(souls);
        return "Souls  "+souls+(n<5?" / "+GATES[n]:"")+" · "+n+" spirit arrow"+(n==1?"":"s");
    }
    static int ready(long[] deadlines,int slots,long now){
        int n=0;
        for(int i=0;i<slots;i++)if(deadlines[i]<=now)n++;
        return n;
    }
    static int fire(long[] deadlines,int slots,int level,long now){
        int count=ready(deadlines,slots,now);
        for(int i=0;i<slots;i++)if(deadlines[i]<=now){
            deadlines[i]=now+1000L*(13-level);
            break;
        }
        return count;
    }
    private final Combat combat;
    private final NamespacedKey key,ghost;
    Reaper(Combat c){
        combat=c;
        key=new NamespacedKey(c.plugin,"spirit_ready");
        ghost=new NamespacedKey(c.plugin,"spirit_arrow");
    }
    boolean ghost(AbstractArrow arrow){
        return arrow.getPersistentDataContainer().has(ghost);
    }
    long[] timers(Player p){
        var times=p.getPersistentDataContainer().get(key,PersistentDataType.LONG_ARRAY);
        return times==null?new long[5]:Arrays.copyOf(times,5);
    }
    static boolean previewFrame(int tick,int playerId){
        return Math.floorMod(tick,3)==Math.floorMod(playerId,3);
    }
    String status(Player p,Sockets bow){
        long now=System.currentTimeMillis();
        long[] times=timers(p);
        int slots=capacity(bow.souls),n=ready(times,slots,now);
        long left=Long.MAX_VALUE;
        for(int i=0;i<slots;i++)if(times[i]>now)left=Math.min(left,times[i]-now);
        int tick=Bukkit.getCurrentTick();
        if(n>0 && previewFrame(tick,p.getEntityId())){
            var eye=p.getEyeLocation();
            boolean sneaking=p.isSneaking();
            for(int i=0;i<n;i++){
                var at=hover(eye,i,n,tick);
                var axis=at.getDirection();
                if(sneaking) outline(p,at);
                else for(int j=0;j<3;j++)
                    p.getWorld().spawnParticle(Particle.DUST,at.clone().add(axis.clone().multiply(.12*j)),1,0,0,0,0,BLUE);
                p.getWorld().spawnParticle(Particle.DUST,at.clone().add(axis.multiply(.36)),1,0,0,0,0,ICE);
            }
        }
        return "◆".repeat(n)+"◇".repeat(slots-n)+(n==slots?"": " "+((left+999)/1000)+"s");
    }
    interface Position { Location get(Player p,int index,int count); }
    // Formation coordinates in screen space, independent of yaw and pitch.
    record Point(int x,int y){}
    private static final Point MID=new Point(0,0),UP=new Point(0,1),LEFT=new Point(-1,0),
            RIGHT=new Point(1,0),DOWN=new Point(0,-1);
    private static final Point[][] FORM={{},{MID},{MID,UP},{LEFT,UP,RIGHT},
            {MID,UP,LEFT,RIGHT},{MID,UP,LEFT,RIGHT,DOWN}};
    static Point point(int i,int n){return FORM[n][i];}
    static Vector offset(Location eye,double x,double y){
        double yaw=Math.toRadians(eye.getYaw());
        var right=new Vector(-Math.cos(yaw),0,-Math.sin(yaw));
        var up=right.clone().crossProduct(eye.getDirection());
        return right.multiply(x).add(up.multiply(y));
    }
    private static final Particle.DustOptions ICE=new Particle.DustOptions(Color.fromRGB(0xB2FFFF),.54f);
    private static final Particle.DustOptions BLUE=new Particle.DustOptions(Color.fromRGB(0x21C8EA),.42f);

    // Keep the entire preview behind the eye plane, independent of aim.
    // The released arrows still use the separate, collision-tested origin().
    static Location hover(Location eye,int i,int count,int tick){
        boolean top=(count==3 || count==5) && i==count-1;
        double side=top?0:(i%2==0?-1:1)*(i<2?.68:.88);
        double height=(top?.83:i<2?.24:-.25)+.045*Math.sin(tick*.14+i*1.2);
        return eye.clone().subtract(eye.getDirection().multiply(.74)).add(offset(eye,side,height));
    }
    private static void outline(Player p,Location at){
        var axis=at.getDirection();
        for(int j=0;j<5;j++)
            p.getWorld().spawnParticle(Particle.DUST,at.clone().add(axis.clone().multiply(.072*j)),1,0,0,0,0,BLUE);
        for(int sign:new int[]{-1,1}){
            var wing=offset(at,sign*.09,0);
            p.getWorld().spawnParticle(Particle.DUST,at.clone().add(axis.clone().multiply(.25)).add(wing),1,0,0,0,0,ICE);
            p.getWorld().spawnParticle(Particle.DUST,at.clone().add(wing),1,0,0,0,0,BLUE);
        }
    }

    private final Map<UUID,Integer> chimes=new HashMap<>();
    void chime(Player player){
        String key="block.amethyst_block.chime";
        if(Audio.localVolume<=0 || Audio.muted.contains(key))return;
        var id=player.getUniqueId();
        int tick=Bukkit.getCurrentTick();
        if(chimes.containsKey(id))return;
        chimes.put(id,tick);
        player.playSound(player.getLocation(),key,SoundCategory.UI,Audio.gain(3.5*Audio.localVolume/100.),1.25f);
        Bukkit.getScheduler().runTaskLater(combat.plugin,()->{
            if(chimes.remove(id,tick) && player.isOnline())player.stopSound(key,SoundCategory.UI);
        },12L);
    }
    private record Recharge(long deadline,boolean quiet){}
    private final Map<UUID,List<Recharge>> pending=new HashMap<>();
    void tick(){
        if(pending.isEmpty())return;
        long now=System.currentTimeMillis();
        pending.entrySet().removeIf(entry->{
            var queue=entry.getValue();
            boolean sound=false;
            for(var it=queue.iterator();it.hasNext();){
                var r=it.next();
                if(r.deadline>now)continue;
                it.remove();
                sound|=!r.quiet;
            }
            if(sound){
                var player=Bukkit.getPlayer(entry.getKey());
                if(player!=null){
                    var bow=combat.plugin.read(player.getInventory().getItemInMainHand());
                    if(bow==null || bow.level(REAPER)==0)bow=combat.plugin.read(player.getInventory().getItemInOffHand());
                    if(bow!=null && bow.level(REAPER)>0 && bow.level(SILENCE)==0)
                        chime(player);
                }
            }
            return queue.isEmpty();
        });
    }
    static Vector launchOffset(Location eye,int i,int count){
        Point q=point(i,count);
        return offset(eye,.215*q.x(),.215*q.y());
    }
    static Location origin(Player p,int i,int count){
        var eye=p.getEyeLocation();
        var delta=launchOffset(eye,i,count);
        if(delta.lengthSquared()==0)return eye;
        for(double scale:new double[]{1,.6,.25}){
            var off=delta.clone().multiply(scale);
            var at=eye.clone().add(off);
            if(at.getBlock().isPassable() && eye.getWorld().rayTraceBlocks(eye,off,off.length(),FluidCollisionMode.NEVER,false)==null)return at;
        }
        return eye;
    }
    // A small fan around the actual shot before any Seeker turn. Preserve speed
    // and launch formation. Only the spirits deviate from the aimed trajectory.
    static Vector spread(Vector velocity,Point point,double yaw,double jitter,double radius){
        double speed=velocity.length();
        var forward=velocity.clone().normalize();
        var side=new Vector(-Math.cos(yaw),0,-Math.sin(yaw));
        var up=side.clone().crossProduct(forward);
        if(up.lengthSquared()<1e-8)up=new Vector(0,1,0).crossProduct(forward);
        up.normalize();
        side=forward.clone().crossProduct(up).normalize();
        boolean middle=point.x()==0 && point.y()==0;
        double angle=middle?2*Math.PI*jitter:Math.atan2(point.y(),point.x())+Math.toRadians(28*jitter-14);
        double slope=Math.tan(Math.toRadians(middle?.325+.25*radius:1.05+.55*radius));
        return forward.add(side.multiply(Math.cos(angle)*slope)).add(up.multiply(Math.sin(angle)*slope))
            .normalize().multiply(speed);
    }
    void launch(Player p,AbstractArrow main,Shot parent,int power){
        launch(p,main,parent,power,Reaper::origin);
    }
    void launch(Player p,AbstractArrow main,Shot parent,Position positions){
        launch(p,main,parent,0,positions);
    }
    void launch(Player p,AbstractArrow main,Shot parent,int power,Position positions){
        int level=parent.lv(REAPER);
        if(level==0 || parent.force<.999)return;
        long[] times=timers(p);
        long now=System.currentTimeMillis();
        int n=fire(times,capacity(parent.stats.slots.souls),level,now);
        if(n==0)return;
        p.getPersistentDataContainer().set(key,PersistentDataType.LONG_ARRAY,times);
        var velocity=main.getVelocity();
        double speed=velocity.length();
        if(speed<.01)return;
        pending.computeIfAbsent(p.getUniqueId(),id->new ArrayList<>()).add(new Recharge(now+1000L*(13-level),parent.quiet()));
        if(!parent.quiet())Audio.world(parent.start,"entity.vex.charge",.15,1.2);
        var random=java.util.concurrent.ThreadLocalRandom.current();
        double yaw=Math.toRadians(p.getEyeLocation().getYaw());
        for(var type:List.of(Template.GUST,Template.TIDAL,Template.HOOK))
            if(!parent.stats.tuning.stacked && parent.lv(type)>0){parent.impulses=new VolleyImpulse(type);break;}
        for(int i=0;i<n;i++){
            var at=positions.get(p,i,n);

            var path=spread(velocity,point(i,n),yaw,random.nextDouble(),random.nextDouble());
            var arrow=p.getWorld().spawn(at.setDirection(path),Arrow.class,a->{
                a.setShooter(p);
                a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
                a.setDamage(arrowBase(main.getDamage(),power));
                a.setCritical(false);
                a.setVelocity(path);
                a.setPierceLevel(Ballistics.pierces(parent.lv(PIERCE)));
                a.getPersistentDataContainer().set(ghost,PersistentDataType.BYTE,(byte)1);
                a.setPersistent(false);
            });
            if(!arrow.isValid())continue;
            var shot=new Shot(p,arrow,parent.stats,parent.bonus,false,false,parent.audio);
            shot.spirit=true;
            shot.impulses=parent.impulses;
            shot.siege=parent.siege;
            shot.gold=parent.gold;
            combat.flight.register(arrow,shot);
        }
    }
}
