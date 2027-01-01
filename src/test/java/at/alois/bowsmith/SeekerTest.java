package at.alois.bowsmith;

import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SeekerTest {
    @Test void noFlashNearCameraOrOnSpiritArrows(){
        assertFalse(Seeker.showCue(false,0));
        assertFalse(Seeker.showCue(false,15.99));
        assertTrue(Seeker.showCue(false,16));
        assertFalse(Seeker.showCue(true,400));
    }
    final Vector start=new Vector(0,1.4,0), v=new Vector(3,0,0);
    BoundingBox enemy(double x,double z){return new BoundingBox(x-.3,0,z-.3,x+.3,1.8,z+.3);}
    Vector aim(double x,double z,double scale){
        return Seeker.aim(start,v,enemy(x,z),Seeker.range(5)*scale,Math.toRadians(26*scale),p->true);
    }
    @Test void noEarlyDiveEvenAtTriplePower(){
        assertNull(aim(45,0,3));
        assertNull(aim(-2,1,3));
        assertNull(aim(3,7,1));
        assertNotNull(aim(3,7,3));
        assertEquals(v,aim(2,0,3));
    }
    @Test void upperBodyAndCover(){
        var box=enemy(3,1);
        assertNull(Seeker.aim(start,v,box,3.5,.5,p->false));
        var dir=Seeker.aim(start,v,box,3.5,.5,p->p.getY()>1.45);
        assertNotNull(dir);
        assertTrue(start.clone().add(dir).getY()>1.45);
        assertNotNull(box.rayTrace(start,dir,5));
    }
    @Test void fastArrowDetectsSmallRadius(){
        var dir=Seeker.aim(start,v,enemy(2.7,.45),1.5,Math.toRadians(10),p->true);
        assertNotNull(dir);
        var next=Seeker.steer(v,dir,Math.toRadians(10),3);
        assertNotNull(enemy(2.7,.45).rayTrace(start,next,3));
    }
    @Test void turnBudgetAndSpeed(){
        var current=v.clone();
        double total=0;
        for(int i=3;i>0;i--){
            var dir=new Vector(4,0,4);
            var next=Seeker.steer(current,dir,Math.toRadians(26)-total,i);
            total+=Seeker.angle(current,next);
            assertEquals(3,next.length(),1e-8);
            current=next;
        }
        assertEquals(26,Math.toDegrees(total),1e-7);
        assertTrue(current.getZ()>0);
    }
}
