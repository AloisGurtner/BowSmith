package at.alois.bowsmith;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

// Each player has two independent, continuously refilling allowances.
// Store the balance and timestamp on the player so relogging cannot reset them.
final class Budget {
    static final int XP=0, SOUL=1;
    static final double[] CAP={390,30}, RATE={130,6};
    static double debit(double[] state,int type,double requested,long now){
        int k=2*type;
        double balance=state[k+1]==0?CAP[type]:
            Math.min(CAP[type],state[k]+Math.max(0,now-state[k+1])*RATE[type]/60000.);
        double paid=Math.min(requested,balance);
        if(type==SOUL)paid=balance>=1-1e-8?1:0;
        state[k]=Math.max(0,balance-paid);
        state[k+1]=now;
        return paid;
    }
    final NamespacedKey key;
    Budget(BowSmith plugin){key=new NamespacedKey(plugin,"farm_budget");}
    double pay(Player p,int type,double amount){
        if(amount<=0)return 0;
        var data=p.getPersistentDataContainer();
        var saved=data.get(key,PersistentDataType.LONG_ARRAY);
        var state=new double[4];
        if(saved==null || saved.length!=4)saved=new long[4];
        for(int i=0;i<4;i++)state[i]=Double.longBitsToDouble(saved[i]);
        double result=debit(state,type,amount,System.currentTimeMillis());
        for(int i=0;i<4;i++)saved[i]=Double.doubleToLongBits(state[i]);
        data.set(key,PersistentDataType.LONG_ARRAY,saved);
        return result;
    }
}
