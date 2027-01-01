package at.alois.bowsmith;

final class Ballistics {
    static int pierces(int lv){return (lv+1)/2;}
    static int phase(int lv){return (lv+1)/2;}
    static double keep(int lv){return switch(lv){case 1->.4;case 2,3->.6;default->.8;};}
    static double bounce(int lv){return switch(lv){case 1->.5;case 2,3->.7;default->.85;};}
    static double hour(int lv,int extra,int duration){
        return lv==0?0:(.025+.075*lv)*Math.clamp(extra/(double)duration,0,1);
    }
    static double gold(int lv,int pieces){return lv==0?0:(.025+.015*lv)*pieces;}
    static double trim(int lv,int count){return lv==0?0:(.015+.005*lv)*count;}
    static double heavy(int lv,double drop){return lv==0?0:(.10+.07*lv)*Math.clamp(drop/16,0,1);}
    static int frost(int lv){return switch(lv){case 1->40;case 2->45;case 3->50;case 4->60;case 5->70;default->0;};}
    static double retain(double base,double power){return 1-(1-base)/power;}
    static double phaseLoss(int count,double power){return Math.pow(retain(.85,power),count);}
    static int liftTicks(int lv,double power){return Math.min(40,(int)Math.round((lv==5?30:8+4*lv)*power));}
    static double sonic(int lv){return (105+7*lv)*1.10/100;}
    static int sonicCooldown(int lv){return (11-lv)*20;}
    static double frostPulse(int lv){
        return lv==0?0:(5+lv)/10.;
    }
    static double aim(int lv){return 10+4*(lv-1);}
    static double gust(int lv,boolean direct){return Math.sqrt(.16*(.5+.5*lv))*(direct?.36:1);}
    private static final int[] SHORT={40,40,36,32,28,25}, LONG={60,60,58,56,53,50};
    static int charge(Template t,int lv){return switch(t){case HOUR,IRON->SHORT[lv];case SONIC,VOID->LONG[lv];default->0;};}
    static int chillTicks(int lv){return Math.round(10+2.5f*(lv-1));}
    static int shieldTicks(int level){return 30+10*level;}
    static double siege(int level,boolean repeat){
        if(level>=4)return .5;
        return level>0 && repeat?1:0;
    }
    static double force(int ticks,int full){
        double f=Math.clamp(ticks/(double)full,0,1);
        return (f*f+2*f)/3;
    }
    static int minPhase(String m){
        if(m.endsWith("_LEAVES"))return 1;
        if(m.equals("GLASS_PANE")||m.endsWith("_STAINED_GLASS_PANE"))return 2;
        if(m.equals("GLASS")||m.equals("TINTED_GLASS")||m.endsWith("_STAINED_GLASS"))return 3;
        if(m.endsWith("_FENCE")&&!m.equals("NETHER_BRICK_FENCE"))return 4;
        if(m.equals("IRON_BARS"))return 5;
        return 99;
    }
}
