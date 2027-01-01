package at.alois.bowsmith;

import java.util.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Template.*;

class Balance014Test {
    // One stationary target, no ceiling or other movement. Only a height estimate.
    static double rise(double v){
        double y=0;
        while(v>0){y+=v;v=(v-.08)*.98;}
        return y;
    }
    @Test void volleys(){
        var target=UUID.randomUUID();
        for(int lv=1;lv<=5;lv++)for(int echo:new int[]{0,10,16,20,25,32,40,45,50}){
            double power=1+echo/100.;
            for(var type:List.of(GUST,HOOK,TIDAL)){
                double base=power*switch(type){
                    case GUST -> Ballistics.gust(lv,false);
                    case HOOK -> Extras.pull(lv,1);
                    default -> .2+.1*lv;
                };
                for(int main=0;main<6;main++){
                    var budget=new VolleyImpulse(type);
                    double sum=0;
                    for(int i=0;i<6;i++)sum+=budget.take(target,i==main?base:base*.4);
                    assertEquals(base*(type==GUST?1.10:1.15),sum,1e-8);
                    if(type==GUST)assertTrue(rise(sum)<=rise(base)*1.20);
                }
            }
        }
        var hook=new VolleyImpulse(HOOK);
        assertEquals(.69,hook.take(target,.6)+hook.take(target,.24),1e-8);
        assertEquals(0,hook.take(target,.24),1e-8);
    }
    @Test void directMatrix()throws Exception{
        List<String> gems=new ArrayList<>(List.of(""));
        for(var g:Gem.values())for(int q=0;q<4;q++)gems.add(g.id(q));
        var rows=new ArrayList<String>();
        rows.add("first,second,level,full_draw,charged,charged_gold,charged_gold_fall,peak_gems");
        int count=0,pairs=0;
        for(var a:values())for(var b:values()){
            if(a.ordinal()>=b.ordinal() || (a.legendary()&&b.legendary()))continue;
            pairs++;
            for(int lv=1;lv<=5;lv++){
                double[] max=new double[4];
                String best="";
                for(int i=0;i<gems.size();i++)for(int j=i;j<gems.size();j++){
                    var s=new Sockets(a.id()+","+b.id()+","+gems.get(i)+","+gems.get(j));
                    s.xp[0]=s.xp[1]=threshold(lv);s.souls=2500;
                    var stats=new Stats(s);
                    count++;
                    for(int sc=0;sc<4;sc++){
                        int extra=sc==0?0:Math.max(stats.chargeTicks(SONIC),stats.chargeTicks(HOUR));
                        double bonus=Ballistics.gold(stats.lv(GOLD),sc>=2?4:0)+stats.hourBonus(extra);
                        double hit=Shot.direct(stats,bonus,sc==3?24:0,10,stats.ready(SONIC,extra),1,false);
                        if(!Double.isFinite(hit)||hit<=0)fail(s.encode());
                        if(hit>max[sc]){
                            max[sc]=hit;
                            if(sc==3)best=gems.get(i)+"+"+gems.get(j);
                        }
                    }
                }
                rows.add(String.format(Locale.ROOT,"%s,%s,%d,%.5f,%.5f,%.5f,%.5f,%s",
                        a.name,b.name,lv,max[0],max[1],max[2],max[3],best));
            }
        }
        assertEquals(228,pairs);assertEquals(639540,count);
        Files.write(Path.of("target","bow-matrix.csv"),rows);
    }
    @Test void lootDefaults()throws Exception{
        var rows=new ArrayList<String>();
        rows.add("effect,rolls,chance_per_roll,one_group,three_groups,five_groups,groups_for_90_percent");
        for(var t:values()){
            double miss=1-t.chance();
            double groupMiss=Math.pow(miss,t.rolls);
            assertEquals(t.target/100.,1-groupMiss,1e-8);
            rows.add(String.format(Locale.ROOT,"%s,%d,%.6f,%.6f,%.6f,%.6f,%d",t.name,t.rolls,t.chance(),
                1-groupMiss,1-Math.pow(groupMiss,3),1-Math.pow(groupMiss,5),(int)Math.ceil(Math.log(.1)/Math.log(groupMiss))));
        }
        Files.write(Path.of("target","bow-loot.csv"),rows);
    }
}
