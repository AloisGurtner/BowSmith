package at.alois.bowsmith;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SocketsTest {
    @Test void limitsAreIndependent() {
        var s = new Sockets("");
        assertTrue(s.add("DIAMOND"));
        assertTrue(s.add("DIAMOND"));
        assertFalse(s.add("REDSTONE"));
        assertTrue(s.add("A"));
        assertFalse(s.add("A"));
        assertTrue(s.add("B"));
        assertEquals("A,B,DIAMOND,DIAMOND", s.encode());
    }

    @Test void emptyPositionsSurviveReopening() {
        var s = new Sockets("A,B,DIAMOND,REDSTONE");
        s.clear(0);
        s.clear(3);
        var reopened = new Sockets(s.encode());
        assertEquals(",B,DIAMOND,", reopened.encode());
        assertTrue(reopened.add("A"));
        assertTrue(reopened.add("QUARTZ"));
        assertEquals("A,B,DIAMOND,QUARTZ", reopened.encode());
    }

    @Test void invalidDataIsRejected() {
        for (String invalid : new String[]{"A,A,,", "DIAMOND,,,", "A,B,A,", "A,B", ",,,,", ",,AIR,"})
            assertThrows(IllegalArgumentException.class, () -> new Sockets(invalid));
        assertFalse(new Sockets("").add("STONE"));
    }

    @Test void allFullCombinationsRoundTrip() {
        for (String a : Sockets.TEMPLATES)
            for (String x : Sockets.GEMS)
                for (String y : Sockets.GEMS) {
                    var s = new Sockets("");
                    assertTrue(s.add(x));
                    assertTrue(s.add(a));
                    assertTrue(s.add(y));
                    assertTrue(s.add(a.equals("A") ? "B" : "A"));
                    assertEquals(s.encode(), new Sockets(s.encode()).encode());
                }
    }
}
