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
    private static final NamespacedKey WALL_SKIN=new NamespacedKey("bowsmith","wall_skin");
    static String texture(String id,BlockFace face){
        return "crystal/"+SKINS.get(id)+(face==BlockFace.UP?"":"_wall");
    }
    static boolean needsRotation(Block b){
        return b.getType()==Material.PLAYER_WALL_HEAD && b.getState(false) instanceof Skull skull
            && !skull.getPersistentDataContainer().has(WALL_SKIN,PersistentDataType.BYTE);
    }
    static boolean valid(String id){return id!=null && SKINS.containsKey(id);}
    static boolean head(Material m){return m==Material.PLAYER_HEAD || m==Material.PLAYER_WALL_HEAD;}
    static boolean owns(Block b,String id){
        return valid(id) && head(b.getType()) && b.getState(false) instanceof Skull skull
            && id.equals(skull.getPersistentDataContainer().get(MARKER,PersistentDataType.STRING));
    }
    static BlockFace mountedFace(Block b){
        if(b.getType()==Material.PLAYER_HEAD)return BlockFace.UP;
        return b.getBlockData() instanceof Directional wall?wall.getFacing():null;
    }
    static void apply(Block block,String id,BlockFace face){
        var profile=ResolvableProfile.resolvableProfile()
            .skinPatch(p->p.body(Key.key("bowsmith",texture(id,face)))).build();
        var data=(face==BlockFace.UP?Material.PLAYER_HEAD:Material.PLAYER_WALL_HEAD).createBlockData();
        if(data instanceof Directional wall)wall.setFacing(face);
        var previous=block.getBlockData();
        block.setBlockData(data,false);
        try{
            var skull=(Skull)block.getState();
            skull.setProfile(profile);
            skull.setBlockData(data);
            skull.getPersistentDataContainer().set(MARKER,PersistentDataType.STRING,id);
            if(face==BlockFace.UP)skull.getPersistentDataContainer().remove(WALL_SKIN);
            else skull.getPersistentDataContainer().set(WALL_SKIN,PersistentDataType.BYTE,(byte)1);
            if(!skull.update(false,false))throw new IllegalStateException("Crystal placement failed at "+block);
        }catch(RuntimeException ex){
            block.setBlockData(previous,false);
            throw ex;
        }
    }
}
