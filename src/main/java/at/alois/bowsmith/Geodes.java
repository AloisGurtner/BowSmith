package at.alois.bowsmith;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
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
    private final Set<Chunk> edges=new HashSet<>();
    void close(){restore.clear();queue.clear();edges.clear();}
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
        if(plugin.admin.on(Admin.Switch.GEODES) && e.isNewChunk() && c.contains(Material.BUDDING_AMETHYST.createBlockData())) {
            data.set(fresh,PersistentDataType.BYTE,(byte)1);
            data.set(pending,PersistentDataType.BYTE,(byte)1);
        }
        request(c);
        // A core on the edge may have been loaded before the supporting chunk.
        if(!edges.isEmpty())for(BlockFace f:SIDES){
            int x=c.getX()+f.getModX(),z=c.getZ()+f.getModZ();
            if(c.getWorld().isChunkLoaded(x,z)){
                var neighbor=c.getWorld().getChunkAt(x,z);
                if(edges.contains(neighbor))restore.add(neighbor);
            }
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void unload(ChunkUnloadEvent event){
        edges.remove(event.getChunk());
        restore.remove(event.getChunk());
        queue.remove(event.getChunk());
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void unloadWorld(WorldUnloadEvent event){
        edges.removeIf(c->c.getWorld().equals(event.getWorld()));
        restore.removeIf(c->c.getWorld().equals(event.getWorld()));
        queue.removeIf(c->c.getWorld().equals(event.getWorld()));
    }
    private void request(Chunk c){
        if(c.getPersistentDataContainer().has(pending))queue.add(c);
        for(var k:c.getPersistentDataContainer().getKeys())
            if(k.getNamespace().equals(fresh.getNamespace()) && k.getKey().startsWith("node_")){
                restore.add(c);return;
            }
    }
    private static final List<BlockFace> SIDES=List.of(BlockFace.NORTH,BlockFace.SOUTH,BlockFace.EAST,BlockFace.WEST);
    static BlockFace chooseMount(BlockFace current,Set<BlockFace> faces){
        if(current!=null && current!=BlockFace.DOWN && faces.contains(current))return current;
        if(faces.contains(BlockFace.UP))return BlockFace.UP;
        for(var f:SIDES)if(faces.contains(f))return f;
        return null;
    }
    private BlockFace support(Block b,BlockFace current){
        var valid=EnumSet.noneOf(BlockFace.class);
        var w=b.getWorld();
        for(BlockFace f:FACES){
            if(f==BlockFace.DOWN || (f==BlockFace.UP && b.getY()<=w.getMinHeight()))continue;
            int x=b.getX()-f.getModX(),z=b.getZ()-f.getModZ();
            if(!w.isChunkLoaded(x>>4,z>>4)){
                edges.add(b.getChunk());
                if(current==f)return current;
                continue;
            }
            var base=b.getRelative(f.getOppositeFace());
            if(shell(base) || base.getBlockData().isFaceSturdy(f,org.bukkit.block.BlockSupport.FULL))valid.add(f);
        }
        return chooseMount(current,valid);
    }
    private Block landing(Block b){
        var tags=b.getChunk().getPersistentDataContainer();
        for(int i=1;i<=16 && b.getY()-i>b.getWorld().getMinHeight();i++){
            var target=b.getRelative(BlockFace.DOWN,i);
            if(!target.getType().isAir() || tags.has(key(target,"node")))break;
            var floor=target.getRelative(BlockFace.DOWN);
            if(shell(floor) || floor.getBlockData().isFaceSturdy(BlockFace.UP,org.bukkit.block.BlockSupport.FULL))
                return target;
        }
        return null;
    }
    private void rebuild(Chunk c){
        edges.remove(c);
        var tags=c.getPersistentDataContainer();
        for(var k:new HashSet<>(tags.getKeys())){
            if(!k.getNamespace().equals(fresh.getNamespace()) || !k.getKey().startsWith("node_"))continue;
            if(!tags.has(k,PersistentDataType.STRING))continue;
            String id=tags.get(k,PersistentDataType.STRING);
            if(!Crystals.valid(id))continue;
            var pos=position(k.getKey(),c.getWorld().getMinHeight(),c.getWorld().getMaxHeight());
            if(pos==null)continue;
            Block b=c.getBlock(pos.x,pos.y,pos.z);
            if(Crystals.owns(b,id)){
                var current=Crystals.mountedFace(b);
                var actual=support(b,current);
                if(actual!=null && (actual!=current || Crystals.needsRotation(b)))place(b,id,actual);
                // No support remains. Move only through air, within this same column.
                if(actual==null && !edges.contains(c)){
                    var target=landing(b);
                    if(target!=null){
                        place(target,id,BlockFace.UP);
                        b.setType(Material.AIR,false);
                        tags.remove(k);
                    }
                }
                continue;
            }
            if(matches(b.getType(),id)){
                Block above=b.getRelative(BlockFace.UP);
                if(above.getType().isAir() && !tags.has(key(above,"node"))){
                    place(above,id,BlockFace.UP);
                    b.setType(Material.AMETHYST_BLOCK,false);
                    tags.remove(k);
                } else {
                    var face=support(b,null);
                    if(face!=null)place(b,id,face);
                }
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
        else {
            UUID worldId=w.getUID();
            int x=c.getX(),z=c.getZ();
            Bukkit.getScheduler().runTaskLater(plugin,()->{
                World world=Bukkit.getWorld(worldId);
                if(world==null || !world.isChunkLoaded(x,z))return;
                Chunk current=world.getChunkAt(x,z);
                if(current.getPersistentDataContainer().has(pending))queue.add(current);
            },400);
        }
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
    record Position(int x,int y,int z){}
    static Position position(String key,int minY,int maxY){
        String[] parts=key.split("_",-1);
        if(parts.length!=4 || !parts[0].equals("node"))return null;
        try{
            int x=Integer.parseInt(parts[1]),y=Integer.parseInt(parts[2]),z=Integer.parseInt(parts[3]);
            return x<0 || x>15 || z<0 || z>15 || y<minY || y>=maxY?null:new Position(x,y,z);
        }catch(NumberFormatException ignored){return null;}
    }
    private static double gap(double coordinate,int chunk){
        double lo=chunk*16.0+.5;
        return Math.clamp(Math.floor(coordinate)+.5,lo,lo+15)-coordinate;
    }
    // A lower bound on distance to any block centre. Keep equality for tie ordering.
    static double minimumSquared(double x,double z,int cx,int cz){
        double dx=gap(x,cx),dz=gap(z,cz);
        return dx*dx+dz*dz;
    }
    // Search concentric chunk rings. A nearby match tightens the distance bound early.
    static int ringX(int r,int i){
        if(r==0)return 0;
        if(i<2*r)return i-r;
        if(i<4*r)return r;
        return i<6*r?5*r-i:-r;
    }
    static int ringZ(int r,int i){return r==0?0:ringX(r,(i+6*r)%(8*r));}
    Block nearestWhite(Location start) {return nearest(start,24,true);}
    Block nearest(Location start,int radius,boolean whiteOnly) {
        World w=start.getWorld();
        Block nearest=null;
        double limit=(double)radius*radius;
        int cx=start.getBlockX()>>4,cz=start.getBlockZ()>>4;
        for(int r=0;r<=(radius+15)/16;r++){
            if(r>0 && 256.0*(r-1)*(r-1)>limit)break;
            for(int i=0;i<Math.max(1,8*r);i++){
                int x=cx+ringX(r,i),z=cz+ringZ(r,i);
                if(minimumSquared(start.getX(),start.getZ(),x,z)>limit || !w.isChunkLoaded(x,z)) continue;
                Chunk c=w.getChunkAt(x,z);
                var tags=c.getPersistentDataContainer();
                for(var k:tags.getKeys()) {
                    if(!k.getNamespace().equals(fresh.getNamespace()) || !k.getKey().startsWith("node_"))continue;
                    if(!tags.has(k,PersistentDataType.STRING))continue;
                    String id=tags.get(k,PersistentDataType.STRING);
                    if(!Crystals.valid(id) || (whiteOnly && !"WHITE".equals(id)))continue;
                    var pos=position(k.getKey(),w.getMinHeight(),w.getMaxHeight());
                    if(pos==null)continue;
                    double dx=x*16.0+pos.x+.5-start.getX(), dz=z*16.0+pos.z+.5-start.getZ();
                    double dy=pos.y+.5-start.getY(),d=dx*dx+dy*dy+dz*dz;
                    if(d>limit)continue;
                    // Preserve the old ascending X/Z traversal's tie preference.
                    if(d==limit && nearest!=null){
                        int bx=nearest.getX()>>4,bz=nearest.getZ()>>4;
                        if(x<bx || (x==bx && z<bz))continue;
                    }
                    Block b=c.getBlock(pos.x,pos.y,pos.z);
                    if(id.equals(node(b))) {
                        nearest=b;
                        limit=d;
                    }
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
        var tags=b.getChunk().getPersistentDataContainer();
        var marker=key(b,"node");
        if(!tags.has(marker,PersistentDataType.STRING))return null;
        String id=tags.get(marker,PersistentDataType.STRING);
        return (Crystals.owns(b,id) || matches(b.getType(),id))?id:null;
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void mine(BlockBreakEvent e) {
        Block b=e.getBlock();
        String id=node(b);
        if(id==null) return;
        var tool=e.getPlayer().getInventory().getItemInMainHand();
        boolean drop=e.isDropItems() && e.getPlayer().getGameMode()==GameMode.SURVIVAL
            && Rules.miningTicks(tool.getType().name())>0;
        // Snapshot the yield before the scheduled task or a tool change.
        int count=drop ? Rules.gemCount(plugin.admin.on(Admin.Switch.FORTUNE)?tool.getEnchantmentLevel(Enchantment.FORTUNE):0,
            tool.containsEnchantment(Enchantment.SILK_TOUCH),java.util.concurrent.ThreadLocalRandom.current()) : 0;
        e.setDropItems(false);
        var chunk=b.getChunk();
        var marker=key(b,"node");
        Bukkit.getScheduler().runTask(plugin,()->{
            if(e.isCancelled() || !chunk.isLoaded() || !chunk.getPersistentDataContainer().has(marker)) return;
            chunk.getPersistentDataContainer().remove(marker);
            if(count>0){
                b.getWorld().dropItemNaturally(b.getLocation().add(.5,.5,.5),plugin.item(id).asQuantity(count));
                if(e.getPlayer().isOnline())plugin.milestones.grant(e.getPlayer(),Milestones.Goal.CORE);
            }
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
