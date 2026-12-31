package at.alois.bowsmith;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Gem.Stat.*;

class StatsTest {
    Stats stats(String a,String b) { return new Stats(new Sockets("A,C,"+a+","+b)); }
    @Test void allLayouts() {
        int n=0;
        for(var a:Gem.values()) for(var b:Gem.values())
            for(int i=0;i<4;i++) for(int j=0;j<4;j++)
                for(String x:Sockets.TEMPLATES) for(String y:Sockets.TEMPLATES) if(!x.equals(y) && !(Template.rare(x)&&Template.rare(y))) {
                    var s=new Sockets("");
                    assertTrue(s.add(a.id(i))); assertTrue(s.add(b.id(j)));
                    assertTrue(s.add(x)); assertTrue(s.add(y));
                    assertEquals(s.encode(),new Sockets(s.encode()).encode());
                    n++;
                }
        assertEquals(466944,n);
    }
    @Test void weights() {
        for(var g:Gem.values()) {
            int rolls=0;
            for(int i=0;i<100;i++) if(Gem.roll(i)==g) rolls++;
            assertEquals(g.weight,rolls);
        }
        assertThrows(IllegalArgumentException.class,()->Gem.roll(100));
    }
    @Test void recipes() {
        int cost=0,rough=1;
        for(int extra:Gem.COST) { cost=2*cost+extra; rough*=2; }
        assertEquals(19,cost); assertEquals(8,rough);
    }
    @Test void levels() {
        for(var g:Gem.values()) for(int q=0;q<4;q++) {
            var s=stats(g.id(q),"");
            assertEquals(g.max*(4+2*q)/10,s.percent(g.bonus));
            assertEquals(new int[]{-10,-6,-3,0}[q],s.percent(g.penalty));
        }
    }
    @Test void combine() {
        var s=stats("RUBY:0","JADE:3");
        assertEquals(15,s.percent(CHARGE));
        assertEquals(1.04,s.damage(),1e-8);
        assertEquals(1,s.lv(Template.CURSE));
        assertEquals(-9,stats("ONYX:3","").armor(-10),1e-8);
        assertEquals(-8,stats("ONYX:3","ONYX:3").armor(-10),1e-8);
        assertEquals(0.035,stats("AMBER:3","AMBER:3").lift(),1e-8);
        assertEquals(1,stats("AQUAMARINE:3","AQUAMARINE:3").drag()*0.99,1e-8);
        assertEquals(1.25,stats("AMETHYST:3","").power(),1e-8);
        assertEquals(30,stats("JADE:3","").chargeTicks(Template.HOUR));
    }
    @Test void oldBows() {
        assertEquals(1,stats("*DIAMOND","REDSTONE").damage());
        assertNull(Gem.parse("RUBY:4"));
        assertNull(Gem.parse("RUBY:"));
        assertFalse(new Sockets("").add("WHITE"));
    }
}
