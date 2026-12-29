package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.inventory.*;
import static at.alois.bowsmith.CopyBook.*;

/** Only take over vanilla grid placement when a BowSmith item could be selected. */
final class VanillaBook {
    static RecipeChoice[] layout(Recipe recipe,int size) {
        if(size!=4 && size!=9)return null;
        int width=size==4?2:3;
        var cells=new RecipeChoice[size];
        if(recipe instanceof ShapelessRecipe shapeless){
            var choices=shapeless.getChoiceList();
            if(choices.size()>size || choices.isEmpty())return null;
            choices.toArray(cells);
        } else if(recipe instanceof ShapedRecipe shaped){
            String[] rows=shaped.getShape();
            if(rows.length==0 || rows.length>width || rows[0].length()>width)return null;
            var map=shaped.getChoiceMap();
            for(int y=0;y<rows.length;y++)for(int x=0;x<rows[y].length();x++){
                char key=rows[y].charAt(x);
                if(key==' ')continue;
                if(map.get(key)==null)return null;
                cells[y*width+x]=map.get(key);
            }
        } else return null;
        return cells;
    }

    static boolean conflicts(BowSmith plugin,RecipeChoice[] cells,ItemStack[] items){
        for(var item:items){
            if(empty(item)||plugin.tag(item).isEmpty())continue;
            for(var choice:cells)if(choice!=null && choice.test(item))return true;
        }
        return false;
    }

    static Plan place(BowSmith plugin,RecipeChoice[] cells,ItemStack[] storage,ItemStack[] matrix,boolean all){
        int size=matrix.length;
        var pool=cloneItems(Arrays.copyOf(matrix,size+storage.length));
        System.arraycopy(cloneItems(storage),0,pool,size,storage.length);
        var next=new ItemStack[size];
        // Repeated clicks add one set to a matching grid. Shift fills every possible set.
        int limit=64;
        boolean matching=true;
        for(int i=0;i<size;i++){
            if(cells[i]==null){if(!empty(matrix[i]))matching=false;continue;}
            if(empty(matrix[i]) || !cells[i].test(matrix[i]) || plugin.reserved(matrix[i]))matching=false;
            else limit=Math.min(limit,matrix[i].getAmount());
        }
        int requested=all?64:matching?Math.min(64,limit+1):1;
        for(int n=0;n<requested;n++){
            var trial=cloneItems(pool);
            var grid=cloneItems(next);
            boolean complete=true;
            for(int i=0;i<size;i++){
                var choice=cells[i];
                if(choice==null)continue;
                var current=grid[i];
                if(current!=null && current.getAmount()>=current.getMaxStackSize()){complete=false;break;}
                var one=take(trial,s->choice.test(s) && !plugin.reserved(s)
                    && (current==null?s.isSimilar(new ItemStack(s.getType())):current.isSimilar(s)));
                if(one==null){complete=false;break;}
                if(current==null)grid[i]=one;
                else current.setAmount(current.getAmount()+1);
            }
            if(!complete){
                if(n==0)return new Plan(storage,matrix,false);
                break;
            }
            next=grid;
            pool=trial;
        }
        var returned=Arrays.copyOfRange(pool,size,pool.length);
        for(int i=0;i<size;i++)if(!store(returned,pool[i]))return null;
        return new Plan(returned,next,true);
    }
}
