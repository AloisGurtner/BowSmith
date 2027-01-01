package at.alois.bowsmith;

import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UpdateTest {
    @Test void miningTools() {
        for(String tool:List.of("WOODEN_PICKAXE","STONE_PICKAXE","GOLDEN_PICKAXE","COPPER_PICKAXE","IRON_AXE","AIR"))
            assertEquals(0,Rules.miningTicks(tool));
        assertEquals(80,Rules.miningTicks("IRON_PICKAXE"));
        assertEquals(60,Rules.miningTicks("DIAMOND_PICKAXE"));
        assertEquals(54,Rules.miningTicks("NETHERITE_PICKAXE"));
    }
    @Test void exactPlacementThenShiftClick() {
        var s=new Sockets("");
        assertTrue(s.place(3,"JADE:2"));
        assertFalse(s.place(3,"RUBY:3"));
        assertTrue(s.add("RUBY:3"));
        assertTrue(s.place(1,"C"));
        assertFalse(s.place(0,"C"));
        assertTrue(s.add("D"));
        assertEquals("D,C,RUBY:3,JADE:2",s.encode());
    }
    @Test void rejectWrongSlots() {
        var s=new Sockets("");
        assertFalse(s.place(0,"SAPPHIRE:2"));
        assertFalse(s.place(3,"D"));
        assertFalse(s.place(-1,"A"));
        assertFalse(s.place(4,"A"));
        assertFalse(s.place(2,"WHITE"));
        assertFalse(s.place(2,"DIAMOND"));
        assertEquals(",,,",s.encode());
    }
    private String plain(Component c) {
        String result=((TextComponent)c).content();
        for(var child:c.children()) result+=plain(child);
        return result;
    }
    @Test void vanillaBowStaysPlain() {
        assertTrue(Details.lines(new Sockets("")).isEmpty());
    }
    @Test void combineDuplicatesAndDisplayPenalties() {
        var lines=Details.lines(new Sockets("A,C,RUBY:0,RUBY:0")).stream().map(this::plain).toList();
        assertTrue(lines.contains("Seeker I · 0/500 XP"));
        assertTrue(lines.contains("Curse I · 0/500 XP"));
        assertEquals(2,Collections.frequency(lines,"Blood Gem ◆◇◇◇"));
        assertTrue(lines.contains("+8% Damage"));
        assertTrue(lines.contains("-20% Ability Charge Speed"));
    }
    @Test void hideNeutralModifiers() {
        var lines=Details.lines(new Sockets(",,RUBY:1,JADE:1")).stream().map(this::plain).toList();
        assertFalse(lines.stream().anyMatch(x->x.contains("Damage")));
        assertTrue(lines.contains("+9% Ability Charge Speed"));
    }
}
