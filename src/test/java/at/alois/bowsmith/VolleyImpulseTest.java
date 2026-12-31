package at.alois.bowsmith;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.bukkit.entity.Arrow;
import org.bukkit.util.Vector;

class VolleyImpulseTest {
    @Test void allGustOrders(){
        var target=UUID.randomUUID();
        for(int main=0;main<6;main++)for(int mask=0;mask<64;mask++)for(double echo:new double[]{1,1.25,1.5}){
            var v=new VolleyImpulse();
            double total=0,max=0,raw=0;
            for(int i=0;i<6;i++){
                double amount=Ballistics.gust(5,(mask&(1<<i))!=0)*echo*(i==main?1:.4);
                double extra=v.take(target,amount);
                assertTrue(extra>=0 && extra<=amount+1e-10);
                total+=extra;max=Math.max(max,amount);raw+=amount;
                assertEquals(Math.min(raw,1.15*max),total,1e-10);
            }
        }
    }

    @Test void separateTargetsAndShots(){
        var a=UUID.randomUUID();var b=UUID.randomUUID();
        var v=new VolleyImpulse();
        assertEquals(.7,v.take(a,.7),1e-9);
        assertEquals(.105,v.take(a,.28),1e-9);
        assertEquals(0,v.take(a,.28),1e-9);
        assertEquals(.7,v.take(b,.7),1e-9);
        assertEquals(.7,new VolleyImpulse().take(a,.7),1e-9);
    }

    @Test void spiritsShareOnlyTheirOwnVolley(){
        var server=MockBukkit.mock();
        try {
            var plugin=MockBukkit.load(BowSmith.class);
            for(String type:new String[]{"GUST","TIDAL","SHATTER"}){
                var p=server.addPlayer();
                p.openInventory(server.createInventory(null,9));
                var sockets=new Sockets("REAPER,"+type+",,");
                sockets.attach(0,8000,2500);
                var main=p.getWorld().spawn(p.getEyeLocation(),Arrow.class);
                main.setVelocity(new Vector(0,0,3));
                var parent=new Shot(p,main,new Stats(sockets),0,false,false);
                var shots=plugin.combat.flight.shots;
                shots.clear();
                plugin.combat.reaper.launch(p,main,parent,(player,i,n)->player.getEyeLocation());
                assertEquals(5,shots.size());
                assertEquals(type.equals("SHATTER"),parent.impulses==null);
                for(var s:shots.values())assertSame(parent.impulses,s.impulses);
            }
        }finally{MockBukkit.unmock();}
    }
}
