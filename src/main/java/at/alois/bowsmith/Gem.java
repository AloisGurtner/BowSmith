package at.alois.bowsmith;

import java.util.*;

enum Gem {
    RUBY("Blood Gem",16,"RED","RED_DYE",Stat.DAMAGE,10,Stat.CHARGE),
    SAPPHIRE("Storm Gem",16,"BLUE","BLUE_DYE",Stat.SPEED,20,Stat.PUSH),
    JADE("Pulse Gem",16,"LIME","LIME_DYE",Stat.CHARGE,25,Stat.DAMAGE),
    TOPAZ("Zephyr Gem",12,"YELLOW","YELLOW_DYE",Stat.MOVE,30,Stat.SPEED),
    AMBER("Feather Gem",12,"ORANGE","ORANGE_DYE",Stat.GRAVITY,35,Stat.CHARGE),
    ONYX("Fracture Gem",8,"BLACK","BLACK_DYE",Stat.ARMOR,20,Stat.SPEED),
    AQUAMARINE("Wind Gem",12,"LIGHT_BLUE","LIGHT_BLUE_DYE",Stat.DRAG,50,Stat.DAMAGE),
    AMETHYST("Echo Gem",8,"PURPLE","PURPLE_DYE",Stat.EFFECT,25,Stat.MOVE);

    enum Stat {
        DAMAGE("Damage"), CHARGE("Charge Speed"), SPEED("Arrow Speed"), PUSH("Knockback"),
        MOVE("Movement While Drawing"), GRAVITY("Gravity Reduction"),
        ARMOR("Armor Penetration"), DRAG("Drag Reduction"),
        EFFECT("Template Power");
        final String label;
        Stat(String label) { this.label=label; }
    }
    static final String[] QUALITY={"Raw","Cut","Polished","Pristine"};
    static final int[] COST={1,4,7};
    static final int[] PLUS={40,60,80,100}, MINUS={100,60,30,0};
    final int weight, max;
    final String title,color,material;
    final Stat bonus,penalty;
    Gem(String title,int weight,String color,String material,Stat bonus,int max,Stat penalty) {
        this.title=title; this.weight=weight; this.color=color; this.material=material;
        this.bonus=bonus; this.max=max; this.penalty=penalty;
    }
    String id(int tier) { return name()+":"+tier; }
    String title() { return title; }
    static Gem roll(int x) {
        for(Gem g:values()) if((x-=g.weight)<0) return g;
        throw new IllegalArgumentException();
    }
    static Gem parse(String id) {
        int n=id.indexOf(':');
        if(n<1 || n!=id.length()-2 || tier(id)<0 || tier(id)>3) return null;
        for(var g:values()) if(g.id(tier(id)).equals(id)) return g;
        return null;
    }
    static int tier(String id) { return id.charAt(id.length()-1)-'0'; }
    int plus(int q) { return max*PLUS[q]/100; }
    int minus(int q) { return MINUS[q]/10; }
}
