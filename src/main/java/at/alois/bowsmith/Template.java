package at.alois.bowsmith;

import java.util.*;

enum Template {
    TIDAL("Tidal Wave",24,1,12.46,"HEART_OF_THE_SEA","Push enemies away."),
    SHATTER("Shatter",29,2,11.83,"NAUTILUS_SHELL","Scatter wooden splinters."),
    HOUR("Hourglass",38,4,13.94,"GOLDEN_APPLE","Hold for extra damage."),
    CURSE("Curse",51,2,23.81,"TOTEM_OF_UNDYING","Mark foes for extra damage."),
    FROST("Frostbite",47,1,21.62,"BLUE_ICE","Slow on hit. Freeze at 100 frost."),
    PIERCE("Piercing",34,1,14.81,"CROSSBOW","Hit enemies in a line."),
    SIEGE("Siege",65,5,40.0,"HEAVY_CORE","Break a raised shield."),
    RICO("Ricochet",28,3,13.16,"SLIME_BLOCK","Bounce off blocks."),
    SILENCE("Silence",58,12,26.49,"ECHO_SHARD","Muffle shots and evade mobs."),
    GUST("Gust",44,7,19.8,"BREEZE_ROD","Launch nearby targets."),
    SEEK("Seeker",54,4,18.26,"END_CRYSTAL","Arrows curve toward nearby enemies."),
    PHASE("Phase",21,1,11.27,"CRYING_OBSIDIAN","Shoot through thin walls."),
    HARVEST("Soul Harvest",46,4,16.95,"WITHER_SKELETON_SKULL","Heal on hostile kills."),
    GOLD("Gilded",49,4,15.81,"NETHERITE_INGOT","Gold gear and trims boost damage."),
    LEV("Levitation",53,4,29.85,"SHULKER_SHELL","Lift enemies into the air."),
    HEAVY("Heavy Impact",62,2,34.19,"DRAGON_BREATH","Falling arrows hit harder."),
    HOOK("Hook",50,1,-2,"FISHING_ROD","Pull enemies closer."),
    SIGNAL("Signal Fire",36,3,-2,"SOUL_CAMPFIRE","Burn and reveal enemies."),
    IRON("Ironclad",32,4,-2,"IRON_BLOCK","Direct hits launch enemies upward."),
    SONIC("Sonic",37,12,1.5,"","Pierce walls and shields."),
    REAPER("Soul Reaper",38,4,2.0,"","Full draw fires ready spirits."),
    VOID("Void Walker",39,4,1.7,"","Create a pulling vortex.");

    final String name,ingredient,hint;
    final int target,rolls;
    final double oldPercent;
    Template(String name,int target,int rolls,double oldPercent,String ingredient,String hint) {
        this.name=name;this.target=target;this.rolls=rolls;this.oldPercent=oldPercent;this.ingredient=ingredient;this.hint=hint;
    }
    private static String num(double n){
        return String.format(Locale.ROOT,"%.2f",n).replaceFirst("[.]?0+$","");
    }
    String description(int lv){
        return switch(this){
            case TIDAL -> "A wave knocks enemies back.";
            case SHATTER -> "Scatter splinters on impact.";
            case HOUR -> "Overcharge your arrows.";
            case CURSE -> "Weaken enemies on hit.";
            case FROST -> "Slow enemies on hit.|Freeze them at 100 Frost.";
            case PIERCE -> "Pierce up to "+Ballistics.pierces(lv)+" additional "+(lv<3?"enemy.":"enemies.");
            case SIEGE -> lv<=3?"Hit a shield twice within 3s.":"Disable shields for "+num(Ballistics.shieldTicks(lv)/20.)+"s.";
            case RICO -> "Bounce off blocks "+(lv<3?"once.":"up to "+Ballistics.pierces(lv)+" times.");
            case SILENCE -> "Distant mobs lose track of you for 3s.";
            case GUST -> "Create a wind burst on impact.";
            case SEEK -> "Arrows seek nearby targets.";
            case PHASE -> lv==1?"Pass through leaves.":lv==2?"Pass through leaves or glass panes.":"Pierce "+Ballistics.phase(lv)+" thin blocks or 1 solid block.";
            case HARVEST -> "Heal on hostile mob kills.";
            case GOLD -> "Gold equipment increases damage.";
            case LEV -> "Make enemies float for "+num(Ballistics.liftTicks(lv,1)/20.)+"s.";
            case HEAVY -> "Damage increases with arrow fall distance.";
            case HOOK -> "Reel in enemies on hit.";
            case SIGNAL -> "Burn and reveal nearby enemies.";
            case IRON -> "Launch enemies on hit.|Charge for strength and protection.";
            case SONIC -> "Unleash a shield-piercing sonic boom.";
            case REAPER -> "Collect souls to fire spirit arrows.";
            case VOID -> "Charged shots create a black hole.";
        };
    }
    List<String> attributes(int lv,int souls){
        String radius="◎ "+num(1+lv*.5)+" Block Radius";
        String lock=num(Ballistics.shieldTicks(lv)/20.)+"s";
        return switch(this){
            case TIDAL,GUST -> List.of(radius);
            case SHATTER -> List.of("➶ "+(5+5*lv)+"% Splinter Damage",radius);
            case HOUR -> List.of("➶ +"+num(100*Ballistics.hour(lv,1,1))+"% Damage","⌛ +"+num(Ballistics.charge(this,lv)/20.)+"s Charge");
            case CURSE -> List.of("✧ +"+num(2.5+2.5*lv)+"% Vulnerability · "+num(2.5+.5*lv)+"s");
            case FROST -> List.of("❄ +"+Ballistics.frost(lv)+" Frost per Hit");
            case PIERCE -> List.of("➶ −"+num(100*(1-Ballistics.keep(lv)))+"% Damage per Hit");
            case SIEGE -> List.of(lv<=3?"➶ Full Damage · "+lock+" Disable":"➶ 50% Damage through Shields");
            case RICO -> List.of("➶ −"+num(100*(1-Ballistics.bounce(lv)))+"% Speed per Bounce");
            case SILENCE -> List.of("✧ −"+(5+15*lv)+"% Detection Range");
            case SEEK -> List.of("◎ "+num(Seeker.range(lv))+" Blocks · "+num(Ballistics.aim(lv))+"° Correction");
            case PHASE -> List.of("➶ −15% Damage per Layer");
            case HARVEST -> List.of("❤ +"+num(.5+.5*lv)+" HP · 2s Cooldown");
            case GOLD -> List.of("➶ +"+num(100*Ballistics.gold(lv,1))+"% per Gold Armor Piece","➶ +"+num(100*Ballistics.trim(lv,1))+"% per Gold Trim");
            case LEV -> List.of("◷ 8s Target Immunity");
            case HEAVY -> List.of("➶ +"+num(100*Ballistics.heavy(lv,16))+"% Damage at 16 Blocks");
            case HOOK -> List.of("↔ "+num(Extras.pull(lv,1))+" Pull Strength");
            case SIGNAL -> List.of(radius+" · "+num(Extras.duration(lv)/20.)+"s");
            case IRON -> List.of("➶ +"+Extras.defense(lv)+"% Damage · +"+Extras.defense(lv)+"% Defense");
            case SONIC -> List.of("➶ +"+num(100*(Ballistics.sonic(lv)-1))+"% Damage","↔ "+(1+lv)+" Blocks · "+Ballistics.sonicCooldown(lv)/20+"s Cooldown");
            case REAPER -> List.of("➶ "+Reaper.capacity(souls)+" × "+num(100*Reaper.damage(lv,souls))+"% Damage","◷ "+(13-lv)+"s Recharge");
            case VOID -> List.of("◎ "+num(2.5+.5*lv)+" Blocks · "+num(1.25+.25*lv)+"s","◷ 4s Cooldown");
        };
    }
    String detail(int lv) {
        String hold=num(Ballistics.charge(this,lv)/20.)+"s";
        String radius=num(1+lv*.5)+" block radius";
        int passes=Ballistics.pierces(lv);
        return switch(this){
            case TIDAL -> radius;
            case SHATTER -> (5+5*lv)+"% · "+radius;
            case HOUR -> "Hold +"+hold+" for +"+num(100*Ballistics.hour(lv,1,1))+"% damage";
            case CURSE -> "+"+num(2.5+2.5*lv)+"% damage for "+num(2.5+.5*lv)+"s";
            case FROST -> "Up to "+Ballistics.frost(lv)+" frost per hit";
            case PIERCE -> passes+(passes==1?" extra target":" extra targets")+" · "+Math.round(Ballistics.keep(lv)*100)+"% retained";
            case SIEGE -> (lv<=3?"Hit twice in 3s":"First hit · half damage")+" · "+num(Ballistics.shieldTicks(lv)/20.0)+"s lock";
            case RICO -> passes+(passes==1?" bounce":" bounces")+" · "+Math.round(Ballistics.bounce(lv)*100)+"% speed kept";
            case SILENCE -> "−"+(5+15*lv)+"% detection range for 3s";
            case GUST -> radius;
            case SEEK -> num(Seeker.range(lv))+" block range · "+num(Ballistics.aim(lv))+"° correction";
            case PHASE -> switch(lv){
                case 1->"1 leaf block";
                case 2->"1 leaf block or glass pane";
                case 3->"2 layers of leaves or glass";
                case 4->"2 layers incl. wooden fences";
                default->"3 layers incl. fences and iron bars";
            };
            case HARVEST -> "+"+num(.5+.5*lv)+" HP · 2s cooldown";
            case GOLD -> "+"+num(100*Ballistics.gold(lv,1))+"% gold armor · +"+num(100*Ballistics.trim(lv,1))+"% gold trim";
            case LEV -> num(Ballistics.liftTicks(lv,1)/20.0)+"s lift · 8s immunity";
            case HEAVY -> "Up to +"+(10+7*lv)+"% after a 16-block fall";
            case HOOK -> "Pull "+num(Extras.pull(lv,1))+" at full draw";
            case SIGNAL -> num(Extras.radius(lv))+" blocks · "+num(Extras.duration(lv)/20.)+"s";
            case IRON -> "+"+hold+": deal "+Extras.defense(lv)+"% more · take "+Extras.defense(lv)+"% less";
            case SONIC -> (1+lv)+" blocks · "+num(100*Ballistics.sonic(lv))+"% · Hold +"+hold;
            case REAPER -> Reaper.percent(lv)+"% damage · "+(13-lv)+"s recharge";
            case VOID -> "Hold +"+hold+" · "+num(2.5+.5*lv)+" blocks · "+num(1.25+.25*lv)+"s";
        };
    }
    List<String> instructions(int lv) {
        return switch(this){
            case PHASE -> List.of(lv<3?"−15% damage per layer":"−15% per layer or 1 solid (−39%)");
            case SIGNAL -> List.of(num(Extras.fireDamage(lv,true))+" HP first · "+num(Extras.fireDamage(lv,false))+" HP after");
            case IRON -> List.of("Up to "+Extras.brace(lv)+"% less knockback · 4s per launch target");
            case SONIC -> List.of("80% on grazes · "+Ballistics.sonicCooldown(lv)/20+"s cooldown");
            case FROST -> List.of("3 × "+num(Ballistics.frostPulse(lv))+" HP freeze · Leather blocks damage.");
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
