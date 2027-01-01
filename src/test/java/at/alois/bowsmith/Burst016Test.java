package at.alois.bowsmith;

import java.util.ArrayList;
import org.bukkit.entity.Arrow;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;

class Burst016Test {
    @Test void simultaneousReleasesAndCleanup(){
        var server=MockBukkit.mock();
        try{
            var b=MockBukkit.load(BowSmith.class);
            var flight=b.combat.flight;
            var actors=new ArrayList<org.bukkit.entity.Player>();
            var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
            for(int count:new int[]{10,25,50,100}){
                while(actors.size()<count){
                    var player=server.addPlayer();
                    player.openInventory(server.createInventory(null,9));
                    actors.add(player);
                }
                var sockets=new Sockets("REAPER,GUST,,");
                sockets.attach(0,8000,2500);
                long before=bean.getCurrentThreadAllocatedBytes();
                for(var p:actors){
                    var arrow=p.getWorld().spawn(p.getEyeLocation(),Arrow.class);
                    arrow.setVelocity(new Vector(0,0,3));
                    var s=new Shot(p,arrow,new Stats(sockets),0,false,false);
                    flight.register(arrow,s);
                    b.combat.reaper.launch(p,arrow,s,(shooter,i,n)->shooter.getEyeLocation());
                }
                long bytes=bean.getCurrentThreadAllocatedBytes()-before;
                int total=flight.shots.size();
                assertEquals(6*count,total);
                for(var id:flight.shots.keySet())server.getEntity(id).remove();
                flight.tick();
                assertTrue(flight.shots.isEmpty());
                System.out.printf("MOCK16 players=%d arrows=%d remaining=%d allocatedBytes=%d%n",count,total,flight.shots.size(),bytes);
                actors.clear();
                for(var p:new ArrayList<>(server.getOnlinePlayers()))((org.mockbukkit.mockbukkit.entity.PlayerMock)p).disconnect();
            }
        }finally{MockBukkit.unmock();}
    }
}
