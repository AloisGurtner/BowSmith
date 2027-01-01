package at.alois.bowsmith;

import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Effects061Test {
    WallPath.Exit wall(int lv,int sonic,int spent,String... types){
        return WallPath.trace(0,0,0,new Vector(-.1,.5,.5),new Vector(3,0,0),lv,sonic,spent,
                (x,y,z)->x<types.length?types[x]:"");
    }
    @Test void densePhase(){
        for(int lv=1;lv<=5;lv++){
            var hit=wall(lv,0,0,"STONE");
            if(lv<3)assertNull(hit);
            else{
                assertEquals(3,hit.cost());
                assertEquals(.614125,Ballistics.phaseLoss(hit.cost(),1),1e-8);
                assertNull(wall(lv,0,hit.cost(),"OAK_LEAVES"));
            }
            assertNull(wall(lv,0,0,"STONE","STONE"));
            assertNull(wall(lv,0,0,"STONE","OAK_LEAVES"));
            assertNull(wall(lv,0,0,"GLASS","STONE"));
            assertNull(wall(lv,0,1,"STONE"));
        }
    }
    @Test void lightPhase(){
        assertEquals(3,wall(5,0,0,"OAK_LEAVES","OAK_LEAVES","OAK_LEAVES").cost());
        assertNull(wall(4,0,0,"OAK_LEAVES","GLASS","GLASS_PANE"));
        assertEquals(2,wall(3,0,0,"GLASS","OAK_LEAVES").cost());
        assertEquals(3,wall(3,0,0,"IRON_BARS").cost());
        assertEquals(1,wall(5,0,0,"IRON_BARS").cost());
        assertNull(wall(1,0,0,"GLASS_PANE"));
    }
    @Test void sonicAllLevels(){
        for(int n=2;n<=6;n++){
            String[] blocks=new String[n];
            java.util.Arrays.fill(blocks,"OBSIDIAN");
            var exit=wall(0,n,0,blocks);
            assertEquals(n,exit.cost());assertEquals(n,exit.position().getBlockX());
            assertNull(wall(0,n,1,blocks));
            assertNull(wall(5,n,n,"GLASS"));
        }
    }
    @Test void boundaries(){
        for(Vector v:java.util.List.of(new Vector(-1,0,0),new Vector(0,1,0),new Vector(0,0,-1),new Vector(1,0,1))){
            var hit=WallPath.trace(-1,-1,-1,new Vector(-.5,-.5,-.5),v,0,2,0,
                (x,y,z)->x==-1&&y==-1&&z==-1?"STONE":"");
            assertEquals(1,hit.cost());
            assertTrue(hit.position().clone().subtract(new Vector(-.5,-.5,-.5)).dot(v)>0);
        }
        assertNull(WallPath.trace(0,0,0,new Vector(),new Vector(1,0,0),0,6,0,(x,y,z)->x==0?"STONE":null));
    }
    @Test void formation(){
        String[] pattern={"","C","CU","LUR","CULR","CULRD"};
        for(int n=1;n<=5;n++){
            StringBuilder got=new StringBuilder();
            for(int i=0;i<n;i++){
                var q=Reaper.point(i,n);
                got.append(q.x()<0?'L':q.x()>0?'R':q.y()>0?'U':q.y()<0?'D':'C');
            }
            assertEquals(pattern[n],got.toString());
        }
        for(int pitch:new int[]{-90,0,34,90}){
            var eye=new Location(null,0,0,0,130,pitch);
            var up=Reaper.offset(eye,0,1);
            assertEquals(1,up.length(),1e-9);
            assertEquals(0,up.dot(eye.getDirection()),1e-9);
        }
    }
    @Test void shortDescriptions(){
        for(var t:Template.values())for(int lv=1;lv<=5;lv++){
            assertTrue(t.hint.length()<=40,t.hint);
            assertTrue(t.detail(lv).length()<=44,t.detail(lv));
            assertTrue(t.instructions(lv).size()<=1);
        }
        assertTrue(Template.VOID.instructions(5).isEmpty());
        assertEquals("3.5 block range · 26° correction",Template.SEEK.detail(5));
        assertTrue(Template.CURSE.detail(3).contains("10%"));
    }
}
