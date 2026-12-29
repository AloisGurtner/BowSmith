package at.alois.bowsmith;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TableLayoutTest {
    @Test void sixInteractiveCells() {
        int count=0;
        for(int i=0;i<TableLayout.SIZE;i++) {
            if(TableLayout.background(i)) count++;
            else assertTrue(i==4 || i==8 || i==19 || i==20 || i==24 || i==25);
        }
        assertEquals(21,count);
        assertFalse(TableLayout.background(-999));
        assertFalse(TableLayout.background(27));
    }

    @Test void directTransferGoesToCorrectPositions() {
        var s=new Sockets("");
        assertTrue(s.add("RUBY:3"));
        assertTrue(s.add("JADE:0"));
        assertFalse(s.add("JADE:0"));
        assertTrue(s.add("B"));
        assertTrue(s.add("D"));
        assertEquals("RUBY:3",s.get(TableLayout.socket(24)));
        assertEquals("JADE:0",s.get(TableLayout.socket(25)));
        assertEquals("B",s.get(TableLayout.socket(19)));
        assertEquals("D",s.get(TableLayout.socket(20)));
        s.clear(2);
        assertTrue(s.add("TOPAZ:2"));
        assertEquals("TOPAZ:2",s.get(TableLayout.socket(24)));
    }

    @Test void socketsAreReversibleAndExcludeBowAndBackground() {
        for(int i=0;i<4;i++) assertEquals(i,TableLayout.socket(TableLayout.position(i)));
        assertEquals(-1,TableLayout.socket(TableLayout.BOW));
        assertEquals(-1,TableLayout.socket(0));
        assertEquals(-1,TableLayout.socket(27));
    }
}
