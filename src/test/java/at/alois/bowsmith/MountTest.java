package at.alois.bowsmith;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.bukkit.block.BlockFace.*;

class MountTest {
    @Test void skinFollowsTheMount(){
        Crystals.SKINS.forEach((id,skin)->{
            assertEquals("crystal/"+skin,Crystals.texture(id,UP));
            for(var side:Set.of(NORTH,SOUTH,EAST,WEST))
                assertEquals("crystal/"+skin+"_wall",Crystals.texture(id,side));
        });
    }
    @Test void unsupportedFloorAndWrongWalls(){
        for(var f:Set.of(NORTH,SOUTH,EAST,WEST)){
            assertEquals(f,Geodes.chooseMount(UP,Set.of(f)));
            assertEquals(f,Geodes.chooseMount(f.getOppositeFace(),Set.of(f)));
            assertEquals(f,Geodes.chooseMount(f,Set.of(UP,f)));
        }
        assertEquals(UP,Geodes.chooseMount(null,Set.of(EAST,UP)));
        assertNull(Geodes.chooseMount(null,Set.of(DOWN)));
        assertNull(Geodes.chooseMount(UP,Set.of()));
    }
}
