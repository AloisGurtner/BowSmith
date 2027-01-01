package at.alois.bowsmith;

import java.util.HashMap;
import java.util.UUID;

// One instance per Reaper volley. Only one other template fits beside Reaper.
final class VolleyImpulse {
    private static final class Target {
        double requested, strongest, applied;
    }
    private final double limit;
    VolleyImpulse(Template type){
        // Height grows faster than vertical speed. Horizontal pushes keep their original limit.
        limit=type==Template.GUST?1.10:1.15;
    }
    private final HashMap<UUID,Target> targets=new HashMap<>();

    double take(UUID id,double strength){
        if(strength<=0)return 0;
        Target t=targets.computeIfAbsent(id,k->new Target());
        t.requested+=strength;
        t.strongest=Math.max(t.strongest,strength);
        // Keep earlier requests so the total is independent of arrow arrival order.
        double allowed=Math.min(t.requested,limit*t.strongest);
        double extra=allowed-t.applied;
        t.applied=allowed;
        return extra;
    }
}
