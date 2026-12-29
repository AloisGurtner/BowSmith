package at.alois.bowsmith;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RulesTest {
    private int destination(int... amounts) {
        return Rules.returnSlot(amounts.length,i->amounts[i]==0,i->amounts[i]>0 && amounts[i]<64);
    }
    @Test void preferMatchingStack() {
        assertEquals(3,destination(0,-1,64,63,12));
        assertEquals(1,destination(64,3,64));
    }
    @Test void useEmptyOnlyIfNeeded() {
        assertEquals(1,destination(64,0,-1));
        assertEquals(-1,destination(64,-1,64));
    }
    @Test void whiteIsNearFirstColorAndTwoColorsRemain() {
        double[] d={0,6,1,7};
        assertEquals(2,Rules.whiteIndex(4,i->d[i]));
        assertEquals(2,Rules.whiteIndex(3,i->d[i]));
        assertThrows(IllegalArgumentException.class,()->Rules.whiteIndex(2,i->d[i]));
    }
    float draw(String gems) {
        var stats=new Stats(new Sockets(",,"+gems));
        return Rules.speed(-1,stats.percent(Gem.Stat.MOVE));
    }
    @Test void movementDuringDraw() {
        assertEquals(.20f,draw(","),1e-6);
        assertEquals(.26f,draw("TOPAZ:3,"),1e-6);
        assertEquals(.32f,draw("TOPAZ:3,TOPAZ:3"),1e-6);
        assertEquals(.24f,draw("TOPAZ:3,AMETHYST:0"),1e-6);
        assertEquals(.18f,draw(",AMETHYST:0"),1e-6);
    }
    @Test void respectOriginalSpeed() {
        assertEquals(.65f,Rules.speed(.5f,30),1e-6);
        assertEquals(.5f,Rules.speed(.5f,0));
        assertEquals(1f,Rules.speed(.9f,60));
    }
}
