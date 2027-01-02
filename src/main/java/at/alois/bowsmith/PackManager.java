package at.alois.bowsmith;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.kyori.adventure.resource.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import static net.kyori.adventure.text.Component.text;

final class PackManager implements Listener {
    static final UUID ID=UUID.fromString("6d43b18b-6249-43a7-b2a2-398f484037b2");
    enum Mode {
        AUTO, EXTERNAL, DISABLED, REQUIRED;
        static Mode parse(String value){
            String key=value.trim().toUpperCase(Locale.ROOT);
            return key.equals("OPTIONAL")?AUTO:valueOf(key);
        }
        Mode next(){return values()[(ordinal()+1)%values().length];}
    }
    Mode mode=Mode.DISABLED;
    private final BowSmith plugin;
    private final Set<UUID> recent=new HashSet<>();
    private final String bundled;
    ResourcePackRequest request;

    PackManager(BowSmith plugin){
        this.plugin=plugin;
        String hash="";
        try(var in=plugin.getResource("pack.sha1")){
            if(in!=null)hash=new String(in.readAllBytes(),StandardCharsets.UTF_8).trim();
        }catch(IOException ex){plugin.getLogger().warning("Cannot read bundled resource pack checksum.");}
        bundled=hash;
        appendDefaults();
        refresh();
    }
    private void appendDefaults(){
        Path file=plugin.getDataFolder().toPath().resolve("config.yml");
        if(!Files.isRegularFile(file))return;
        try{
            var config=new YamlConfiguration();
            config.load(file.toFile());
            if(config.contains("resource-pack")){
                if(fillUrl(config,plugin.getConfig().getDefaults().getString("resource-pack.url",""))){
                    config.save(file.toFile());
                    plugin.reloadConfig();
                }
                return;
            }
            try(var in=plugin.getResource("config.yml")){
                if(in==null)return;
                String defaults=new String(in.readAllBytes(),StandardCharsets.UTF_8);
                int start=defaults.indexOf("# DISABLED =");
                if(start<0)return;
                Files.writeString(file,"\n\n"+defaults.substring(start),StandardOpenOption.APPEND);
                plugin.reloadConfig();
            }
        }catch(Exception ex){plugin.getLogger().warning("Could not add resource-pack section. Check config.yml.");}
    }
    static boolean fillUrl(org.bukkit.configuration.ConfigurationSection config,String url){
        String delivery=config.getString("resource-pack.mode","AUTO").trim();
        if("EXTERNAL".equalsIgnoreCase(delivery))return false;
        // Only move stock URLs when the server uses the bundled checksum.
        String old=config.getString("resource-pack.url","").trim();
        String root="https://raw.githubusercontent.com/AloisGurtner/BowSmith/";
        String path="/downloads/BowSmith-0.9.1-Resources.zip";
        if(!url.isBlank() && !url.equals(old) && (old.equals(root+"v0.9.1"+path) || old.equals(root+"main"+path) || old.equals(root+"ca23bd836e0fdd8b1bb1606b89a669ddd9f02178/downloads/BowSmith-0.13.0-Resources.zip")
                || old.equals(root+"a0883390ad83a2a0f7b02d90f63ec374540c88a9/downloads/BowSmith-0.17.0-Resources.zip"))
                && "auto".equalsIgnoreCase(config.getString("resource-pack.sha1","auto").trim())){
            config.set("resource-pack.url",url);
            return true;
        }
        // Respect explicit opt-outs, third-party URLs and custom checksums.
        if(url.isBlank() || !config.getString("resource-pack.url","").isBlank()
            || !("OPTIONAL".equalsIgnoreCase(delivery)||"AUTO".equalsIgnoreCase(delivery))
            || !"auto".equalsIgnoreCase(config.getString("resource-pack.sha1","auto").trim()))return false;
        config.set("resource-pack.url",url);
        return true;
    }
    void refresh(){
        var c=plugin.getConfig();
        request=null;
        recent.clear();
        try{
            mode=Mode.DISABLED;
            mode=Mode.parse(c.getString("resource-pack.mode","AUTO"));
            if(mode==Mode.DISABLED || mode==Mode.EXTERNAL)return;
            String url=c.getString("resource-pack.url","").trim();
            if(url.isEmpty()){
                plugin.getLogger().warning("Pack delivery inactive: set resource-pack.url and run /bow reload. Manual installation still works.");
                return;
            }
            URI uri=URI.create(url);
            if(uri.getHost()==null || uri.getRawUserInfo()!=null || uri.getFragment()!=null ||
               !Set.of("http","https").contains(uri.getScheme().toLowerCase(Locale.ROOT)))throw new IllegalArgumentException();
            String hash=c.getString("resource-pack.sha1","auto").trim().toLowerCase(Locale.ROOT);
            if(hash.equals("auto"))hash=url.equals("https://raw.githubusercontent.com/AloisGurtner/BowSmith/a0883390ad83a2a0f7b02d90f63ec374540c88a9/downloads/BowSmith-0.17.0-Resources.zip")
                ?"30ccf8dbab8cef45f1d4f9003465218d1e0f3672":bundled;
            if(!hash.matches("[a-f0-9]{40}"))throw new IllegalArgumentException();
            request=ResourcePackRequest.resourcePackRequest()
                .packs(ResourcePackInfo.resourcePackInfo(ID,uri,hash))
                .replace(false).required(mode==Mode.REQUIRED)
                .prompt(text(c.getString("resource-pack.prompt","Enable BowSmith textures?"))).build();
        }catch(IllegalArgumentException ex){
            plugin.getLogger().warning("Invalid resource-pack mode, URL or SHA-1. Delivery is inactive until corrected.");
        }
    }
    @EventHandler public void join(PlayerJoinEvent event){send(event.getPlayer(),false);}
    void send(Player p,boolean manual){
        if(request==null){
            if(manual && mode==Mode.EXTERNAL)p.sendMessage("The server manages BowSmith textures separately.");
            else if(manual)p.sendMessage("Server pack delivery is inactive. Ask the server owner for the BowSmith resource pack.");
            return;
        }
        UUID id=p.getUniqueId();
        if(manual && !recent.add(id)){p.sendMessage("Please wait a few seconds before retrying.");return;}
        if(manual)plugin.getServer().getScheduler().runTaskLater(plugin,()->recent.remove(id),100L);
        p.sendResourcePacks(request);
    }
    @EventHandler public void status(PlayerResourcePackStatusEvent e){
        if(request==null || !ID.equals(e.getID()))return;
        switch(e.getStatus()){
            case DECLINED -> {
                if(!request.required())e.getPlayer().sendMessage("BowSmith textures are off. Set Server Resource Packs to Prompt or Enabled, then use /bow pack.");
            }
            case FAILED_DOWNLOAD,FAILED_RELOAD,INVALID_URL -> {
                e.getPlayer().sendMessage("BowSmith textures could not load. Retry with /bow pack.");
                plugin.getLogger().warning("BowSmith resource pack: "+e.getStatus()+" for "+e.getPlayer().getName()+". Check the download URL and SHA-1.");
            }
            default -> {}
        }
    }
}
