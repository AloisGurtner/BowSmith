package at.alois.bowsmith;

import java.util.*;

final class Progress {
    record Rate(double damage,int kill,int threshold) {}
    static Rate rate(String type,boolean passive) {
        return switch(type){
            case "WARDEN" -> new Rate(.1,10,100);
            case "ENDER_DRAGON" -> new Rate(2.5,250,40);
            case "WITHER" -> new Rate(2.5,150,50);
            case "ELDER_GUARDIAN" -> new Rate(2,50,0);
            case "PIGLIN_BRUTE","EVOKER","RAVAGER" -> new Rate(1.5,20,0);
            case "GUARDIAN","SHULKER","WITCH" -> new Rate(1,10,0);
            case "CREEPER","BLAZE","PILLAGER" -> new Rate(.75,5,0);
            case "SILVERFISH","ENDERMITE","SLIME_SMALL" -> new Rate(.3,1,0);
            default -> passive ? new Rate(.1,0,0):new Rate(.5,3,0);
        };
    }
    static double source(String reason){
        return switch(reason){
            case "BREEDING","SPAWNER_EGG","DISPENSE_EGG","EGG","COMMAND" -> 0;
            case "SPAWNER" -> .25;
            default -> 1;
        };
    }
    static double penalty(int kills) {return Math.min(1,20.0/(kills+1.0));}
    record Kill(UUID world,int tick,double x,double y,double z) {
        boolean near(Kill b) {
            double a=x-b.x,c=y-b.y,d=z-b.z;
            return b.world.equals(world) && a*a+c*c+d*d<=256;
        }
    }
    final Map<UUID,Deque<Kill>> history=new HashMap<>();
    double farm(UUID player,Kill current,boolean record) {
        var list=history.computeIfAbsent(player,k->new ArrayDeque<>());
        while(!list.isEmpty() && current.tick-list.getFirst().tick>=6000) list.removeFirst();
        int n=0;
        for(var past:list) if(past.near(current))n++;
        if(record) list.addLast(current);
        return penalty(n);
    }
}
