package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.world.*;
import org.bukkit.persistence.PersistentDataType;

// Only touch freshly generated chunks. Persistent markers distinguish nodes from ordinary blocks.
final class Geodes implements Listener {
    private final BowSmith plugin;
    private final Set<Chunk> restore=new LinkedHashSet<>();
    void close(){restore.clear();queue.clear();}
    private final NamespacedKey fresh, pending;
    private final Set<Chunk> queue=new LinkedHashSet<>();
    private static final BlockFace[] FACES={BlockFace.NORTH,BlockFace.SOUTH,BlockFace.EAST,
        BlockFace.WEST,BlockFace.UP,BlockFace.DOWN};
    Geodes(BowSmith plugin) {
        this.plugin=plugin;
        fresh=new NamespacedKey(plugin,"new_terrain");
        pending=new NamespacedKey(plugin,"geode_scan");
        Bukkit.getScheduler().runTask(plugin,()->{
            for(World world:Bukkit.getWorlds())if(world.getEnvironment()==World.Environment.NORMAL)
                for(var c:world.getLoadedChunks()) request(c);
        });
        Bukkit.getScheduler().runTaskTimer(plugin,()->{
            for(int i=0;i<4 && !restore.isEmpty();i++){
                var chunk=restore.iterator().next();
                restore.remove(chunk);
                if(chunk.isLoaded()) rebuild(chunk);
            }
            if(queue.isEmpty()) return;
            Chunk c=queue.iterator().next();
            queue.remove(c);
            if(c.isLoaded()) scan(c);
        },10,1);
    }
    @EventHandler public void load(ChunkLoadEvent e) {
        Chunk c=e.getChunk();
        if(c.getWorld().getEnvironment()!=World.Environment.NORMAL) return;
        var data=c.getPersistentDataContainer();
        if(e.isNewChunk() && c.contains(Material.BUDDING_AMETHYST.createBlockData())) {
            data.set(fresh,PersistentDataType.BYTE,(byte)1);
            data.set(pending,PersistentDataType.BYTE,(byte)1);
        }
        if(data.has(pending)) queue.add(c);
        request(c);
    }
    private void request(Chunk c){
        for(var k:c.getPersistentDataContainer().getKeys())
            if(k.getNamespace().equals(fresh.getNamespace()) && k.getKey().startsWith("node_")){
                restore.add(c);return;
            }
    }
    private void rebuild(Chunk c){
        var tags=c.getPersistentDataContainer();
        for(var k:new HashSet<>(tags.getKeys())){
            if(!k.getNamespace().equals(fresh.getNamespace()) || !k.getKey().startsWith("node_"))continue;
            String id=tags.get(k,PersistentDataType.STRING);
            if(!Crystals.valid(id))continue;
            String[] coords=k.getKey().split("_");
            if(coords.length!=4)continue;
            Block b=c.getBlock(Integer.parseInt(coords[1]),Integer.parseInt(coords[2]),Integer.parseInt(coords[3]));
            if(Crystals.owns(b,id))continue;
            if(matches(b.getType(),id)){
                Block above=b.getRelative(BlockFace.UP);
                if(above.getType().isAir() && !tags.has(key(above,"node"))){
                    place(above,id,BlockFace.UP);
                    b.setType(Material.AMETHYST_BLOCK,false);
                    tags.remove(k);
                } else place(b,id,BlockFace.UP);
            }
            else tags.remove(k);
        }
    }

    private NamespacedKey key(Block b,String type) {
        return new NamespacedKey(plugin,type+"_"+(b.getX()&15)+"_"+b.getY()+"_"+(b.getZ()&15));
    }
    private boolean shell(Block b) {
        return b.getType()==Material.AMETHYST_BLOCK || b.getType()==Material.BUDDING_AMETHYST;
    }
    private void scan(Chunk c) {
        World w=c.getWorld();
        if(!c.contains(Material.BUDDING_AMETHYST.createBlockData())) {
            c.getPersistentDataContainer().remove(pending);
            return;
        }
        var snap=c.getChunkSnapshot(false,false,false);
        Set<Block> seen=new HashSet<>();
        boolean retry=false;
        for(int y=w.getMinHeight();y<w.getMaxHeight();y++) {
            for(int x=0;x<16;x++) for(int z=0;z<16;z++) {
                if(snap.getBlockType(x,y,z)!=Material.BUDDING_AMETHYST) continue;
                Block start=c.getBlock(x,y,z);
                if(!seen.add(start)) continue;
                var shell=new ArrayList<Block>();
                shell.add(start);
                boolean missing=false, done=false;
                int buds=0;
                for(int i=0;i<shell.size() && shell.size()<=2048;i++) {
                    Block b=shell.get(i);
                    if(b.getType()==Material.BUDDING_AMETHYST) {
                        buds++;
                        if(b.getChunk().getPersistentDataContainer().has(key(b,"done"))) done=true;
                    }
                    for(BlockFace f:FACES) {
                        int nx=b.getX()+f.getModX(), nz=b.getZ()+f.getModZ();
                        if(!w.isChunkLoaded(nx>>4,nz>>4)) { missing=true; continue; }
                        Block n=b.getRelative(f);
                        if(shell(n) && seen.add(n)) shell.add(n);
                    }
                }
                if(done || shell.size()>2048) continue;
                if(missing) { retry=true; continue; }
                if(buds>=3 && shell.size()>=24) decorate(shell,w);
            }
        }
        if(!retry) c.getPersistentDataContainer().remove(pending);
        else Bukkit.getScheduler().runTaskLater(plugin,()->{
            if(c.isLoaded() && c.getPersistentDataContainer().has(pending)) queue.add(c);
        },400);
    }
    private void decorate(List<Block> shell, World world) {
        Map<Block,BlockFace> spots=new HashMap<>();
        for(Block b:shell) {
            if(b.getType()!=Material.AMETHYST_BLOCK || !b.getChunk().getPersistentDataContainer().has(fresh))continue;
            for(BlockFace face:FACES){
                if(face==BlockFace.DOWN)continue;
                Block target=b.getRelative(face);
                if(!target.getType().isAir())continue;
                var tags=target.getChunk().getPersistentDataContainer();
                if(!tags.has(fresh) || tags.has(key(target,"node")))continue;
                // Prefer a floor mount if two shell faces share the same space.
                if(face==BlockFace.UP)spots.put(target,face);
                else spots.putIfAbsent(target,face);
            }
        }
        List<Block> exposed=new ArrayList<>(spots.keySet());
        if(exposed.size()<3) return;
        Comparator<Block> order=Comparator.comparingInt(Block::getX).thenComparingInt(Block::getY).thenComparingInt(Block::getZ);
        Block anchor=Collections.min(shell,order);
        var random=new Random(world.getSeed() ^ anchor.getLocation().toBlockKey());
        Gem g=Gem.roll(random.nextInt(100));
        exposed.sort(order);
        Collections.shuffle(exposed,random);
        Location first=exposed.getFirst().getLocation();
        Block white=exposed.remove(Rules.whiteIndex(exposed.size(),
            n->exposed.get(n).getLocation().distanceSquared(first)));
        int count=Math.min(exposed.size(),2+random.nextInt(2));
        for(Block b:shell) if(b.getType()==Material.BUDDING_AMETHYST && b.getChunk().getPersistentDataContainer().has(fresh))
            b.getChunk().getPersistentDataContainer().set(key(b,"done"),PersistentDataType.BYTE,(byte)1);
        place(white,"WHITE",spots.get(white));
        for(int i=0;i<count;i++) place(exposed.get(i),g.id(0),spots.get(exposed.get(i)));
    }
    // Also works on 0.3.0 markers. Do not generate or load terrain to search it.
    Block nearestWhite(Location start) {return nearest(start,24,true);}
    Block nearest(Location start,int radius,boolean whiteOnly) {
        World w=start.getWorld();
        Block nearest=null;
        double limit=(double)radius*radius;
        for(int x=(start.getBlockX()-radius)>>4;x<=(start.getBlockX()+radius)>>4;x++)
            for(int z=(start.getBlockZ()-radius)>>4;z<=(start.getBlockZ()+radius)>>4;z++) {
                if(!w.isChunkLoaded(x,z)) continue;
                Chunk c=w.getChunkAt(x,z);
                var tags=c.getPersistentDataContainer();
                for(var k:tags.getKeys()) {
                    if(!k.getNamespace().equals(fresh.getNamespace()) || !k.getKey().startsWith("node_"))continue;
                    String id=tags.get(k,PersistentDataType.STRING);
                    if(!Crystals.valid(id) || (whiteOnly && !"WHITE".equals(id)))continue;
                    String[] coords=k.getKey().split("_");
                    if(coords.length!=4) continue;
                    int bx,by,bz;
                    try{
                        bx=Integer.parseInt(coords[1]);
                        by=Integer.parseInt(coords[2]);
                        bz=Integer.parseInt(coords[3]);
                    }catch(NumberFormatException ignored){continue;}
                    if(bx<0 || bx>15 || bz<0 || bz>15 || by<w.getMinHeight() || by>=w.getMaxHeight())continue;
                    Block b=c.getBlock(bx,by,bz);
                    double d=b.getLocation().add(.5,.5,.5).distanceSquared(start);
                    if(d<=limit && id.equals(node(b))) {
                        nearest=b;
                        limit=d;
                    }
                }
            }
        return nearest;
    }
    Material glass(String id) {
        return Material.valueOf((id.equals("WHITE")?"WHITE":Gem.parse(id).color)+"_STAINED_GLASS");
    }
    private void place(Block b,String id,BlockFace face) {
        Crystals.apply(b,id,face);
        b.getChunk().getPersistentDataContainer().set(key(b,"node"),PersistentDataType.STRING,id);
    }
    private boolean matches(Material type,String id){
        return Crystals.valid(id) && (type==Material.MUSHROOM_STEM || type==Material.AMETHYST_BLOCK || type==glass(id));
    }
    String node(Block b) {
        if(!Crystals.head(b.getType()) && b.getType()!=Material.MUSHROOM_STEM && b.getType()!=Material.AMETHYST_BLOCK && !b.getType().name().endsWith("_STAINED_GLASS")) return null;
        String id=b.getChunk().getPersistentDataContainer().get(key(b,"node"),PersistentDataType.STRING);
        return (Crystals.owns(b,id) || matches(b.getType(),id))?id:null;
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void mine(BlockBreakEvent e) {
        Block b=e.getBlock();
        String id=node(b);
        if(id==null) return;
        boolean drop=e.isDropItems() && e.getPlayer().getGameMode()==GameMode.SURVIVAL
            && Rules.miningTicks(e.getPlayer().getInventory().getItemInMainHand().getType().name())>0;
        e.setDropItems(false);
        var chunk=b.getChunk();
        var marker=key(b,"node");
        Bukkit.getScheduler().runTask(plugin,()->{
            if(e.isCancelled() || !chunk.isLoaded() || !chunk.getPersistentDataContainer().has(marker)) return;
            chunk.getPersistentDataContainer().remove(marker);
            if(drop) b.getWorld().dropItemNaturally(b.getLocation().add(.5,.5,.5),plugin.item(id));
        });
    }
    @EventHandler(ignoreCancelled=true) public void push(BlockPistonExtendEvent e) {
        if(e.getBlocks().stream().anyMatch(b->node(b)!=null)) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled=true) public void pull(BlockPistonRetractEvent e) {
        if(e.getBlocks().stream().anyMatch(b->node(b)!=null)) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled=true) public void blast(EntityExplodeEvent e) {
        e.blockList().removeIf(b->node(b)!=null);
    }
    @EventHandler(ignoreCancelled=true) public void blast(BlockExplodeEvent e) {
        e.blockList().removeIf(b->node(b)!=null);
    }
}
