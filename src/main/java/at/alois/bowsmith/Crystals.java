package at.alois.bowsmith;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.Map;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Skull;
import org.bukkit.block.data.Directional;
import org.bukkit.persistence.PersistentDataType;

final class Crystals {
    static final Map<String,String> SKINS=Map.of("RUBY:0","blood","SAPPHIRE:0","storm",
        "JADE:0","pulse","TOPAZ:0","zephyr","AMBER:0","feather","ONYX:0","fracture",
        "AQUAMARINE:0","wind","AMETHYST:0","echo","WHITE","prism");
    static final NamespacedKey MARKER=new NamespacedKey("bowsmith","crystal_core");
    static boolean valid(String id){return id!=null && SKINS.containsKey(id);}
    static boolean head(Material m){return m==Material.PLAYER_HEAD || m==Material.PLAYER_WALL_HEAD;}
    static boolean owns(Block b,String id){
        return valid(id) && head(b.getType()) && b.getState(false) instanceof Skull skull
            && id.equals(skull.getPersistentDataContainer().get(MARKER,PersistentDataType.STRING));
    }
    static void apply(Block block,String id,BlockFace face){
        var profile=ResolvableProfile.resolvableProfile()
            .skinPatch(p->p.body(Key.key("bowsmith","crystal/"+SKINS.get(id)))).build();
        var data=(face==BlockFace.UP?Material.PLAYER_HEAD:Material.PLAYER_WALL_HEAD).createBlockData();
        if(data instanceof Directional wall)wall.setFacing(face);
        var previous=block.getBlockData();
        block.setBlockData(data,false);
        try{
            var skull=(Skull)block.getState();
            skull.setProfile(profile);
            skull.getPersistentDataContainer().set(MARKER,PersistentDataType.STRING,id);
            if(!skull.update(false,false))throw new IllegalStateException("Crystal placement failed at "+block);
        }catch(RuntimeException ex){
            block.setBlockData(previous,false);
            throw ex;
        }
    }
}
