package at.alois.bowsmith;

import java.util.*;

final class Siege {
    enum Result { BLOCK, FULL, HALF, ALREADY_COUNTED }
    // Shared only by arrows from one release. No references to players or projectiles.
    static final class Volley {
        private final Map<UUID,Result> results=new HashMap<>();
        double damage(UUID target){return results.get(target)==Result.HALF?.5:1;}
    }
    private final Map<UUID,Map<UUID,Integer>> marks=new HashMap<>();

    Result contact(Volley volley,UUID shooter,UUID target,int level,int tick){
        if(volley.results.containsKey(target))return Result.ALREADY_COUNTED;
        var attackers=marks.computeIfAbsent(target,k->new HashMap<>());
        boolean repeat=attackers.getOrDefault(shooter,Integer.MIN_VALUE)>=tick;
        double factor=Ballistics.siege(level,repeat);
        Result result=factor==0?Result.BLOCK:factor==.5?Result.HALF:Result.FULL;
        if(result==Result.BLOCK)attackers.put(shooter,tick+60);
        else marks.remove(target); // Shield down. Start fresh for all attackers next time.
        volley.results.put(target,result);
        return result;
    }

    void clean(int tick){
        marks.values().removeIf(attackers->{
            attackers.values().removeIf(end->end<tick);
            return attackers.isEmpty();
        });
    }
}
