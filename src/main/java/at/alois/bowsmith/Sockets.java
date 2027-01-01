package at.alois.bowsmith;

import java.util.*;

final class Sockets {
    static final List<String> TEMPLATES = Arrays.stream(Template.values()).map(Template::id).toList();
    static final List<String> GEMS = List.of("COAL", "COPPER_INGOT", "IRON_INGOT",
        "GOLD_INGOT", "LAPIS_LAZULI", "REDSTONE", "EMERALD", "DIAMOND",
        "QUARTZ", "AMETHYST_SHARD", "NETHERITE_INGOT");
    private final String[] slots;

    final double[] xp=new double[2];
    final String[] token={"",""};
    int souls;
    int index(Template type) {return slots[0].equals(type.id())?0:slots[1].equals(type.id())?1:-1;}
    int level(Template type){int i=index(type);return i<0?0:Template.level(xp[i]);}
    void attach(int i,double value,int stored) {
        token[i]=UUID.randomUUID().toString();
        xp[i]=Double.isFinite(value)?Math.clamp(value,0,8000):0;
        if(slots[i].equals("REAPER")) souls=Math.max(stored,0);
    }
    boolean identify() {
        boolean changed=false;
        for(int i=0;i<2;i++) if(!slots[i].isEmpty() && token[i].isEmpty()) {
            attach(i,xp[i],souls);changed=true;
        }
        return changed;
    }

    Sockets(String data) {
        slots = data.isEmpty() ? new String[]{"", "", "", ""} : data.split(",", -1);
        if (slots.length != 4) throw new IllegalArgumentException();
        for (int i = 0; i < slots.length; i++) {
            if(i<2 && slots[i].contains("~")) {
                var parts=slots[i].split("~",-1);
                if(parts.length!=4 || Template.by(parts[0])==null) throw new IllegalArgumentException();
                slots[i]=parts[0];
                xp[i]=Double.parseDouble(parts[1]);
                if(!Double.isFinite(xp[i]) || xp[i]<0 || xp[i]>8000) throw new IllegalArgumentException();
                token[i]=UUID.fromString(parts[2]).toString();
                if(slots[i].equals("REAPER")) souls=Math.max(Integer.parseInt(parts[3]),0);
            }
            if (!slots[i].isEmpty() && !(i < 2 ? TEMPLATES.contains(slots[i]) : gem(slots[i])))
                throw new IllegalArgumentException();
        }
        if (Template.rare(slots[0]) && Template.rare(slots[1]) && (token[0].isEmpty() || token[1].isEmpty())) throw new IllegalArgumentException();
        if (mythic(slots[2]) && mythic(slots[3])) throw new IllegalArgumentException();
        if (!slots[0].isEmpty() && slots[0].equals(slots[1])) throw new IllegalArgumentException();
    }

    int count(){int n=0;for(var id:slots)if(!id.isEmpty())n++;return n;}
    String get(int i) { return slots[i]; }
    String encode() {
        String[] result=slots.clone();
        for(int i=0;i<2;i++) if(!token[i].isEmpty())
            result[i]+="~"+xp[i]+"~"+token[i]+"~"+(slots[i].equals("REAPER")?souls:0);
        return String.join(",",result);
    }
    void clear(int i) {
        if(i<2) {xp[i]=0;token[i]="";if(slots[i].equals("REAPER")) souls=0;}
        slots[i]="";
    }

    static boolean mythic(String id) { return id.startsWith("*") && GEMS.contains(id.substring(1)); }
    static boolean gem(String id) { return Gem.parse(id)!=null || GEMS.contains(id) || mythic(id); }

    boolean place(int index,String id) {return place(index,id,false);}
    boolean place(int index,String id,boolean pairs) {
        if(index<0 || index>=4 || !slots[index].isEmpty()) return false;
        if(index<2) {
            if((!pairs && Template.rare(id) && Template.rare(slots[1-index])) || !TEMPLATES.contains(id) || slots[1-index].equals(id)) return false;
        } else if(Gem.parse(id)==null) return false;
        slots[index]=id;
        return true;
    }

    boolean add(String id) {return add(id,false);}
    boolean add(String id,boolean pairs) {
        int start = TEMPLATES.contains(id) ? 0 : 2;
        if (start == 2 && !gem(id)) return false;
        if (mythic(id) && (mythic(slots[2]) || mythic(slots[3]))) return false;
        if (!pairs && Template.rare(id) && (Template.rare(slots[0])||Template.rare(slots[1]))) return false;
        if (start == 0 && Arrays.asList(slots).contains(id)) return false;
        for (int i = start; i < start + 2; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = id;
                return true;
            }
        }
        return false;
    }
}
