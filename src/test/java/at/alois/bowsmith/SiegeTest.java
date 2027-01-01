package at.alois.bowsmith;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static at.alois.bowsmith.Siege.Result.*;

class SiegeTest {
    final Siege siege=new Siege();
    final UUID a=UUID.randomUUID(),b=UUID.randomUUID(),target=UUID.randomUUID();
    @Test void sixArrowsAreOneAttempt(){
        for(int lv=1;lv<=3;lv++){
            var volley=new Siege.Volley();
            assertEquals(BLOCK,siege.contact(volley,a,target,lv,100));
            for(int i=1;i<=5;i++)assertEquals(ALREADY_COUNTED,siege.contact(volley,a,target,lv,100+i));
            assertEquals(FULL,siege.contact(new Siege.Volley(),a,target,lv,160));
        }
    }
    @Test void noRefreshFromLateGhost(){
        var v=new Siege.Volley();
        assertEquals(BLOCK,siege.contact(v,a,target,3,100));
        assertEquals(ALREADY_COUNTED,siege.contact(v,a,target,3,145));
        siege.clean(161);
        assertEquals(BLOCK,siege.contact(new Siege.Volley(),a,target,3,161));
        assertEquals(BLOCK,siege.contact(new Siege.Volley(),a,target,3,222));
    }
    @Test void independentAttackersUntilShieldBreak(){
        assertEquals(BLOCK,siege.contact(new Siege.Volley(),a,target,1,1));
        assertEquals(BLOCK,siege.contact(new Siege.Volley(),b,target,1,2));
        assertEquals(FULL,siege.contact(new Siege.Volley(),a,target,1,3));
        assertEquals(BLOCK,siege.contact(new Siege.Volley(),b,target,1,4));
    }
    @Test void highLevelHalfDamageIsPerTarget(){
        for(int lv=4;lv<=5;lv++){
            var v=new Siege.Volley();
            assertEquals(HALF,siege.contact(v,a,target,lv,1));
            assertEquals(ALREADY_COUNTED,siege.contact(v,a,target,lv,3));
            assertEquals(.5,v.damage(target));
            assertEquals(1,v.damage(b));
            assertEquals(HALF,siege.contact(v,a,b,lv,4));
            assertEquals(1,new Siege.Volley().damage(target));
        }
    }
}
