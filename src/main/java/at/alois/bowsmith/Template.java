package at.alois.bowsmith;

import java.util.*;

enum Template {
    TIDAL("Tidal Wave",24,1,12.46,"HEART_OF_THE_SEA","Push enemies away from impact."),
    SHATTER("Shatter",29,2,11.83,"NAUTILUS_SHELL","Scatter splinters on impact."),
    HOUR("Hourglass",38,4,13.94,"GOLDEN_APPLE","Hold longer for extra damage."),
    CURSE("Curse",51,2,23.81,"TOTEM_OF_UNDYING","Mark targets to amplify later hits."),
    FROST("Frostbite",47,1,21.62,"BLUE_ICE","At 100 frost, slow and hurt for 3s."),
    PIERCE("Piercing",34,1,14.81,"CROSSBOW","Pierce enemies in a line."),
    SIEGE("Siege",65,5,40.0,"HEAVY_CORE","Disable a raised shield."),
    RICO("Ricochet",28,3,13.16,"SLIME_BLOCK","Bounce off blocks."),
    SILENCE("Silence",58,12,26.49,"ECHO_SHARD","Muffle shots and evade detection."),
    GUST("Gust",44,7,19.8,"BREEZE_ROD","Launch yourself and nearby enemies."),
    SEEK("Seeker",54,4,18.26,"END_CRYSTAL","Correct aim once on release."),
    PHASE("Phase",21,1,11.27,"CRYING_OBSIDIAN","Shoot through thin walls."),
    HARVEST("Soul Harvest",46,4,16.95,"WITHER_SKELETON_SKULL","Heal on hostile kills."),
    GOLD("Gilded",49,4,15.81,"NETHERITE_INGOT","Gold armor boosts damage."),
    LEV("Levitation",53,4,29.85,"SHULKER_SHELL","Lift targets into the air."),
    HEAVY("Heavy Impact",62,2,34.19,"DRAGON_BREATH","Falling arrows hit harder."),
    HOOK("Hook",50,1,-2,"FISHING_ROD","Pull targets toward you."),
    SIGNAL("Signal Fire",36,3,-2,"SOUL_CAMPFIRE","Burn and reveal targets at impact."),
    IRON("Ironclad",32,4,-2,"IRON_BLOCK","Brace while drawing. Charge to launch."),
    SONIC("Sonic",37,12,1.5,"","Pierce walls and shields after +3s."),
    REAPER("Soul Reaper",38,4,2.0,"","Full draw fires all ready spirits."),
    VOID("Void Walker",39,4,1.7,"","Hold +3s to pull nearby enemies in.");

    final String name,ingredient,hint;
    final int target,rolls;
    final double oldPercent;
    Template(String name,int target,int rolls,double oldPercent,String ingredient,String hint) {
        this.name=name;this.target=target;this.rolls=rolls;this.oldPercent=oldPercent;this.ingredient=ingredient;this.hint=hint;
    }
    private static String num(double n){
        return String.format(Locale.ROOT,"%.2f",n).replaceFirst("[.]?0+$","");
    }
    String detail(int lv) {
        String radius=num(1+lv*.5)+" block radius";
        int passes=Ballistics.pierces(lv);
        return switch(this){
            case TIDAL -> radius+" · scales with draw";
            case SHATTER -> (5+5*lv)+"% damage · "+radius;
            case HOUR -> "Up to +"+(5+5*lv)+"% after +2s";
            case CURSE -> "+"+num(2.5+2.5*lv)+"% damage for "+num(2.5+.5*lv)+"s";
            case FROST -> "Up to "+Ballistics.frost(lv)+" frost per hit";
            case PIERCE -> passes+(passes==1?" extra target":" extra targets")+" · "+Math.round(Ballistics.keep(lv)*100)+"% retained";
            case SIEGE -> (lv<=3?"Hit twice in 3s":"First hit · half damage")+" · "+num(Ballistics.shieldTicks(lv)/20.0)+"s lock";
            case RICO -> passes+(passes==1?" bounce":" bounces")+" · "+Math.round(Ballistics.bounce(lv)*100)+"% speed kept";
            case SILENCE -> "−"+(5+15*lv)+"% detection range for 3s";
            case GUST -> radius+" · aim at the ground";
            case SEEK -> "Up to "+num(Ballistics.aim(lv))+"° within 96 blocks";
            case PHASE -> switch(lv){
                case 1->"1 leaf block";
                case 2->"1 leaf block or glass pane";
                case 3->"2 layers of leaves or glass";
                case 4->"2 layers incl. wooden fences";
                default->"3 layers incl. fences and iron bars";
            };
            case HARVEST -> "+"+num(.5+.5*lv)+" HP · 2s cooldown";
            case GOLD -> "+"+num(1.5+1.5*lv)+"% per gold piece";
            case LEV -> num(Ballistics.liftTicks(lv,1)/20.0)+"s lift · 8s immunity";
            case HEAVY -> "Up to +"+(10+7*lv)+"% after a 24-block fall";
            case HOOK -> "Pull "+num(Extras.pull(lv,1))+" · scales with draw";
            case SIGNAL -> num(Extras.radius(lv))+" block radius · "+num(Extras.duration(lv)/20.)+"s";
            case IRON -> "Up to −"+Extras.defense(lv)+"% damage · −"+Extras.brace(lv)+"% knockback";
            case SONIC -> (1+lv)+" blocks · "+num(100*Ballistics.sonic(lv))+"% damage · "+Ballistics.sonicCooldown(lv)/20+"s cooldown";
            case REAPER -> "One spirit recharges in "+(13-lv)+"s";
            case VOID -> num(2.5+.5*lv)+" block radius · "+num(1.25+.25*lv)+"s · 4s cooldown";
        };
    }
    List<String> instructions(int lv) {
        return switch(this){
            case PHASE -> List.of(lv<3?"−15% damage per layer":"−15% per layer or 1 solid (−39%)");
            case SIGNAL -> List.of("Glow lingers for 1.5s after leaving.");
            case IRON -> List.of("Hold +2s to launch · 4s per target");
            case SONIC -> List.of("Grazes: 80% damage · No critical hit");
            case FROST -> List.of("Leather blocks frost damage.");
            default -> List.of();
        };
    }
    boolean legendary(){ return ingredient.isEmpty(); }
    String id(){return switch(this) {case SEEK->"A";case FROST->"B";case CURSE->"C";case PIERCE->"D";default->name();};}
    String key(){return name.toLowerCase(Locale.ROOT).replace(' ','_');}
    private static final Map<String,Template> INDEX=new HashMap<>();
    static {for(var t:values())INDEX.put(t.id(),t);}
    static Template by(String id){return INDEX.get(id);}
    static boolean rare(String id){var t=by(id);return t!=null && t.legendary();}
    static double perChest(double target,int rolls){
        return 1-Math.pow(1-Math.clamp(target,0,100)/100.0,1.0/Math.max(1,rolls));
    }
    double chance(){return perChest(target,rolls);}
    static final String[] ROMAN={"","I","II","III","IV","V"};
    static int level(double xp){return xp>=8000?5:xp>=4500?4:xp>=2000?3:xp>=500?2:1;}
    static int threshold(int level){return 500*(level-1)*(level-1);}
    static String label(String id,double xp){return by(id).name+" "+ROMAN[level(xp)];}
}
