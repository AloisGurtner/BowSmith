package at.alois.bowsmith;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.persistence.PersistentDataType;
import static at.alois.bowsmith.Template.*;

// Never edit equipment or drops. Only the skeleton remembers its combat modifiers.
final class SkeletonUpgrades implements Listener {
    final BowSmith b;
    final NamespacedKey key;
    SkeletonUpgrades(BowSmith b){this.b=b;key=new NamespacedKey(b,"skeleton_loadout");}
    static final List<Template> POOL=List.of(CURSE,LEV,RICO,PHASE,HEAVY);
    static final List<Gem> GEMS=List.of(Gem.RUBY,Gem.SAPPHIRE,Gem.AMBER,Gem.ONYX,Gem.AQUAMARINE);
    Sockets roll(int roll,Random random){
        if(roll<800)return null;
        int templates=roll>=990?2:roll>=900?1:0;
        int gems=roll>=999?2:roll<900 || (roll>=960 && roll<990)?1:0;
        var s=new Sockets("");
        var pool=new ArrayList<>(POOL);
        pool.removeIf(t->!b.admin.allowed(t));
        for(int i=0;i<templates && !pool.isEmpty();i++){
            s.place(i,pool.remove(random.nextInt(pool.size())).id());
            s.xp[i]=Template.threshold(1+random.nextInt(3));
        }
        for(int i=0;i<gems;i++)s.place(2+i,GEMS.get(random.nextInt(GEMS.size())).id(random.nextInt(3)));
        return s.count()==0?null:s;
    }
    void assign(Skeleton mob,int roll,Random random){
        if(!b.admin.on(Admin.Switch.SKELETONS))return;
        var s=roll(roll,random);
        if(s==null)return;
        // Encoding XP requires the normal socket identities. They never reach an item.
        for(int i=0;i<2;i++)if(!s.get(i).isEmpty())s.attach(i,s.xp[i],0);
        mob.getPersistentDataContainer().set(key,PersistentDataType.STRING,s.encode());
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void spawn(CreatureSpawnEvent e){
        if(e.getSpawnReason()!=CreatureSpawnEvent.SpawnReason.NATURAL || !(e.getEntity() instanceof Skeleton mob))return;
        var random=ThreadLocalRandom.current();
        assign(mob,random.nextInt(1000),random);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void shoot(EntityShootBowEvent event){
        if(!b.admin.on(Admin.Switch.SKELETONS) || !(event.getEntity() instanceof Skeleton mob)
            || !(event.getProjectile() instanceof AbstractArrow arrow)
            || event.getBow()==null || event.getBow().getType()!=Material.BOW)return;
        var data=mob.getPersistentDataContainer();
        if(!data.has(key,PersistentDataType.STRING))return;
        var s=b.admin.active(BowSmith.decode(data.get(key,PersistentDataType.STRING)));
        if(s==null)return;
        var stats=new Stats(s,b.admin.tuning);
        var shot=new Shot(mob,arrow,stats,0,false,false);
        double speed=stats.factor(Gem.Stat.SPEED);
        arrow.setVelocity(arrow.getVelocity().multiply(speed));
        arrow.setDamage(arrow.getDamage()/speed);
        b.combat.stage(event,arrow,shot);
    }
}
