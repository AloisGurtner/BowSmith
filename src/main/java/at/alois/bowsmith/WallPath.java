package at.alois.bowsmith;

import org.bukkit.util.Vector;

/** Walk the cells after a confirmed block hit, starting in the hit cell even on a face. */
final class WallPath {
    interface Blocks {
        // Empty = clear, null = outside the loaded world, otherwise a collidable material.
        String at(int x,int y,int z);
    }
    record Exit(Vector position,int cost) {}

    static Exit trace(int x,int y,int z,Vector hit,Vector velocity,int phase,int unrestricted,int spent,Blocks blocks){
        int limit=unrestricted>0?unrestricted:Ballistics.phase(phase);
        if(spent>=limit||velocity.lengthSquared()<1e-8)return null;
        Vector dir=velocity.clone().normalize();
        Vector point=new Vector(Math.clamp(hit.getX(),x,x+1.0),Math.clamp(hit.getY(),y,y+1.0),
                Math.clamp(hit.getZ(),z,z+1.0));
        int cost=0;
        for(int i=0;i<=limit;i++){
            String type=blocks.at(x,y,z);
            if(type==null)return null;
            if(type.isEmpty()){
                // Stay clear of floating-point contact with the exit face.
                Vector clear=point.clone().add(dir.clone().multiply(.035));
                if(clear.getBlockX()==x&&clear.getBlockY()==y&&clear.getBlockZ()==z)point=clear;
                return cost==0?null:new Exit(point,cost);
            }
            if(unrestricted>0 || Ballistics.minPhase(type)<=phase){
                if(spent+(++cost)>limit)return null;
            }else if(phase>=3 && spent==0 && cost==0){
                // One dense block uses the whole shot, even at Phase III and IV.
                cost=3;
            }else return null;
            double distance=Math.min(edge(point.getX(),dir.getX(),x),
                Math.min(edge(point.getY(),dir.getY(),y),edge(point.getZ(),dir.getZ(),z)));
            point.add(dir.clone().multiply(distance+1e-6));
            x=point.getBlockX();y=point.getBlockY();z=point.getBlockZ();
        }
        return null;
    }
    private static double edge(double p,double d,int cell){
        return d==0?Double.POSITIVE_INFINITY:((d>0?cell+1:cell)-p)/d;
    }
}
