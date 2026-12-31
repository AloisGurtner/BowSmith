package at.alois.bowsmith;

import com.google.gson.JsonParser;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Milestones.Goal.*;
import static at.alois.bowsmith.Milestones.*;

class MilestonesTest {
    @Test void windCurve(){
        for(int i=0;i<4;i++){
            var s=new Stats(new Sockets(",,AQUAMARINE:"+i+","));
            assertEquals(0,s.windBonus(20));
            assertEquals((2+i)*.005,s.windBonus(40),1e-8);
            assertEquals((2+i)*.01,s.windBonus(60),1e-8);
            assertEquals(s.windBonus(60),s.windBonus(120));
        }
        var s=new Stats(new Sockets(",,AQUAMARINE:3,AQUAMARINE:3"));
        assertEquals(.10,s.windBonus(75),1e-8);
        assertEquals(0,new Stats(new Sockets(",,RUBY:3,")).windBonus(120));
    }
    @Test void distanceAndEmptyBow(){
        var s=new Stats(new Sockets(",,AQUAMARINE:0,"));
        assertFalse(ghastKill(s,59.99));assertTrue(ghastKill(s,60));
        assertFalse(ghastKill(new Stats(new Sockets("")),110));
        assertTrue(ghastKill(new Stats(new Sockets("A,,,")),100));
    }
    @Test void secretShot(){
        var s=new Sockets("SONIC,PHASE,RUBY:3,ONYX:3");
        assertFalse(maxed(s));
        s.attach(0,8000,0);s.attach(1,7999,0);
        assertFalse(secret(s,true,false));
        s.attach(1,8000,0);
        assertTrue(maxed(s));assertTrue(secret(s,true,false));
        assertFalse(secret(s,false,false));assertFalse(secret(s,true,true));
        s.clear(2);s.add("RUBY:2");assertFalse(maxed(s));
    }
    @Test void orderedTree(){
        Set<String> keys=new HashSet<>();
        int challenges=0,goals=0,hidden=0,xp=0;
        for(Goal g:Goal.values()){
            var json=JsonParser.parseString(g.json()).getAsJsonObject();
            if(g!=ROOT)assertTrue(keys.contains(json.get("parent").getAsString()));
            assertTrue(keys.add(g.key.toString()));
            var display=json.getAsJsonObject("display");
            assertTrue(display.get("announce_to_chat").getAsBoolean());
            if(display.get("hidden").getAsBoolean()){assertEquals(SECRET,g);hidden++;}
            if(g.frame().equals("challenge"))challenges++;
            if(g.frame().equals("goal"))goals++;
            if(g.xp>0)xp+=json.getAsJsonObject("rewards").get("experience").getAsInt();
            var criteria=json.getAsJsonObject("criteria");
            assertEquals(g==COLORS?8:g==ARCHIVES?19:1,criteria.size());
            assertEquals(criteria.size(),json.getAsJsonArray("requirements").size());
            for(var k:g.criteria())assertEquals("minecraft:impossible",criteria.getAsJsonObject(k).get("trigger").getAsString());
        }
        assertEquals(17,keys.size());assertEquals(5,challenges);assertEquals(5,goals);
        assertEquals(1,hidden);assertEquals(MASTER,SECRET.parent);assertEquals(400,xp);
        assertEquals(CROWN,COLORS.parent);assertEquals(LEGEND,ARCHIVES.parent);
        assertEquals(ROOT,SENSE.parent);assertEquals(STRING,CORNER.parent);
    }
    @Test void wideLayout(){
        var leaves=EnumSet.allOf(Goal.class);
        int columns=0;
        for(var g:Goal.values()){
            if(g.parent!=null)leaves.remove(g.parent);
            int depth=0;
            for(var n=g;n!=null;n=n.parent)depth++;
            columns=Math.max(columns,depth);
        }
        assertEquals(6,columns);
        assertEquals(Set.of(COLORS,ARCHIVES,SECRET,GHAST),leaves);
    }
    @Test void packIcons()throws Exception{
        for(Goal g:Goal.values()){
            var icon=g.icon.split(":");
            if(icon.length==2){
                String file=java.nio.file.Files.readString(java.nio.file.Path.of("pack/assets/minecraft/items/"+icon[0]+".json"));
                assertTrue(file.contains("bowsmith:"+icon[1]),g.title);
            }
        }
    }
    @Test void migration(){
        var c=new org.bukkit.configuration.file.YamlConfiguration();
        c.set("resource-pack.url","");
        String url="https://example.org/default.zip";
        assertTrue(PackManager.fillUrl(c,url));assertEquals(url,c.getString("resource-pack.url"));
        assertFalse(PackManager.fillUrl(c,"https://other.example/test.zip"));
        assertEquals(url,c.getString("resource-pack.url"));
        c.set("resource-pack.url","");
        for(String mode:List.of("REQUIRED","DISABLED")){
            c.set("resource-pack.mode",mode);assertFalse(PackManager.fillUrl(c,url));
        }
        c.set("resource-pack.mode","OPTIONAL");c.set("resource-pack.sha1","custom");
        assertFalse(PackManager.fillUrl(c,url));
    }
}
