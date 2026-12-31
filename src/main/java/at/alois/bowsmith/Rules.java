package at.alois.bowsmith;

import java.util.function.IntPredicate;
import java.util.function.IntToDoubleFunction;

final class Rules {
    // Vanilla ore bonus. Rolls 0 and 1 both award one gem.
    static int gemCount(int fortune, boolean silk, java.util.random.RandomGenerator rng) {
        if (silk || fortune <= 0) return 1;
        return Math.max(1, rng.nextInt(Math.min(3, fortune) + 2));
    }

    static int miningTicks(String tool) {
        return switch(tool) {
            case "IRON_PICKAXE" -> 80;
            case "DIAMOND_PICKAXE" -> 60;
            case "NETHERITE_PICKAXE" -> 54;
            default -> 0;
        };
    }
    static float speed(float base,int percent) {
        return Math.clamp((base<0?0.2f:base)*(1+percent/100f),0f,1f);
    }

    static int returnSlot(int size,IntPredicate empty,IntPredicate stackable) {
        int free=-1;
        for(int i=0;i<size;i++) {
            if(empty.test(i)) { if(free<0) free=i; }
            else if(stackable.test(i)) return i;
        }
        return free;
    }

    // Only candidates with an exposed face are eligible. Prefer a neighbour of the first colour.
    static int whiteIndex(int size,IntToDoubleFunction distanceSquared) {
        if(size<3) throw new IllegalArgumentException();
        int best=1;
        for(int i=2;i<size;i++) if(distanceSquared.applyAsDouble(i)<distanceSquared.applyAsDouble(best)) best=i;
        return best;
    }
}
