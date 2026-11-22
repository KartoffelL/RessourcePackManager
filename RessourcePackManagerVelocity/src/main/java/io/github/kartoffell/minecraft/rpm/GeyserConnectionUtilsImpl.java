package io.github.kartoffell.minecraft.rpm;


import net.kyori.adventure.text.Component;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineCustomItemsEvent;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class GeyserConnectionUtilsImpl extends GeyserConnectionUtils{


//    static class GeyserConnectionRPMResourcePackStatus {
//        List<ResourcePackInfo> requiredPacks = new ArrayList<>();
//        List<UUID> loaded = new ArrayList<>();
//
//    }

//    Map<String, GeyserConnectionRPMResourcePackStatus> loader_rpm_resourcePacks = new HashMap<>();
//    public record cachedResourcepack(File resourcePack, long startTimeMilli) {
//        cachedResourcepack(File resourcePack) {
//            this(resourcePack, System.currentTimeMillis());
//        }
//    }
//    Map<String, cachedResourcepack> CACHED_RPPACKS = new HashMap<>();

    private final Path file, hostFile;
    private final Path packsFolder;

    public GeyserConnectionUtilsImpl(Path loadFile, Path hostFile, Path packsFolder) {
        this.file = loadFile;
        this.hostFile = hostFile;
        this.packsFolder = packsFolder;
        if(Files.notExists(hostFile)) {
            Main.that.logger.info("Geyser not configured to a backend yet.");
            return;
        }
        try {
            final var addrs = Files.readString(hostFile);
            load(Files.readAllBytes(this.file), true);
            Main.that.logger.info("Loaded Geyser configuration from {}! It is currently configured to backend {}.", this.file, addrs);
        } catch (Exception e) {
            Main.that.logger.info("Failed to load Geyser configuration! Clearing..", e);
            try {
                Files.deleteIfExists(loadFile);
                Files.deleteIfExists(hostFile);
            } catch (IOException ex) {
                Main.that.logger.info("Failed to clear Geyser configuration!", ex);
            }
        }
    }

    //Loads the data.
    private void load(byte[] data, boolean init) throws IOException {
        final var bedrock_packs = new File[data[0]];
        for(int i = 0; i < bedrock_packs.length; i++) {
            final var pack = new String(data, 1+i*RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
            bedrock_packs[i] = packsFolder.resolve(pack).toFile();
        }
        final var mappings = new ArrayList<GeyserCustomItemMapping>();
        final var offset = 1+bedrock_packs.length*RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
        final var dis = new DataInputStream(new ByteArrayInputStream(data, offset, data.length-offset));
        while(dis.available() > 0) {
            mappings.add(new GeyserCustomItemMapping().deserialize(dis));
        }
        reload(mappings, bedrock_packs, !init);
    }
    public void reloadGeyser() {
        Main.that.server.getCommandManager().executeImmediatelyAsync(Main.that.server.getConsoleCommandSource(), "geyser reload");
        if(!this.definitionList.isEmpty()) {
            if(Main.that.config.ALLOW_SHUTDOWN_ON_RECONFIGURATION) {
                Main.that.logger.info("Restarting proxy in 2 seconds to reload geyser mappings...");
                Main.that.server.getScheduler().buildTask(Main.that, ()->{
                    Main.that.server.shutdown(Component.text("Reconfiguring"));
                }).delay(2, TimeUnit.SECONDS).schedule();
            } else {
                Main.that.logger.info("Proxy shutdown has been blocked! Restart the server to update geyser mappings.");
            }
        }

    }
    public void configure(byte[] data, InetSocketAddress addrs) throws IOException {
        try {
            Files.write(this.file, data);
            final var host = addrs.getHostString()+":"+addrs.getPort();
            Files.writeString(this.hostFile, host);
            final var bedrock_packs = new String[data[0]];
            //Clear existing packs
            try(final var str = Files.list(this.packsFolder)){
                str.forEach(f->{
                    if(!f.toString().endsWith(".mcpack")) {
                        Main.that.logger.warn("Found file {} in packs folder ({}), not deleting!", f.getFileName(), this.packsFolder);
                        return;
                    }
                    try {
                        Files.deleteIfExists(f);
                    } catch (IOException e) {
                        //ignore, but should always succed.
                    }
                });
            }
            for(int i = 0; i < bedrock_packs.length; i++) {
                bedrock_packs[i] = new String(data, 1+i*RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
                //Download pack
                var cach = Main.that.getResourcePack(Main.getUriString(addrs.getHostString(), addrs.getPort(), bedrock_packs[i]), bedrock_packs[i]);
                Files.write(packsFolder.resolve(bedrock_packs[i]), cach.data().array());
//                CACHED_RPPACKS.put(name,
//                        new cachedResourcepack(file.toFile()));
            }
            Main.that.logger.info("Saved {} bytes to {} and downloaded {} packs! {}", data.length, this.file,
                    bedrock_packs.length, Arrays.toString(bedrock_packs));
        } catch (IOException e) {
            Main.that.logger.info("Failed to save {} bytes to {}!", data.length, this.file, e);
        }
        load(data, false);
    }

//    public void reload(List<GeyserCustomItemMapping> datas, String[] bedrock_pack_names, String hostString, int port) throws IOException {
//        //There's additional cacheing logic, since packs have to also be downloaded first!
//        final var files = new File[bedrock_pack_names.length];
//        int indx = 0;
//        for(final var b : bedrock_pack_names) {
//            final var url = Main.getUriString(hostString, port, b);
//            final var pck = loadCacheBedrockPack(b, url);
//            files[indx] = pck.resourcePack();
//            indx++;
//        }
//
//        super.reload(datas, files);
////        Main.that.logger.info("PACKS " + bedrock_packs + " " + Arrays.toString(bedrock_pack_names));
//    }

//    public cachedResourcepack loadCacheBedrockPack(String name, String downloadURL) throws IOException {
//        if(!CACHED_RPPACKS.containsKey(name)) {
////            final var url = URI.create(downloadURL).toURL(); //Get pack name.
////            final var name = url.getPath().substring(1);
//            final var resourcepack = Main.that.getResourcePack(downloadURL, name);
//            if(resourcepack == null)
//                throw new IllegalStateException(String.format("Resourcepack %s is not present in cache!", name));
//            final var file = Files.createTempFile(name, ".mcpack");
//            Files.copy(new ByteArrayInputStream(resourcepack.data().array()), file, StandardCopyOption.REPLACE_EXISTING);
//            CACHED_RPPACKS.put(name,
//                    new cachedResourcepack(file.toFile()));
//        }
//        return CACHED_RPPACKS.get(name);
//    }

    //    @Override
//    public void onGeyserDefineCustomItemsEvent(GeyserDefineCustomItemsEvent event) {
//        Main.that.logger.info("GeyserDefineCustomItemsEvent " + event.customItemDefinitions());
//        Main.that.logger.info("Default server " + GeyserApi.api().defaultRemoteServer().address());
//    }

//    @Override
//    public void onSessionLoadResourcePacksEvent(SessionLoadResourcePacksEvent event) {
//        final var uuid = event.connection().xuid();
//        if(loader_rpm_resourcePacks.containsKey(uuid)) {
//            final var d = loader_rpm_resourcePacks.get(uuid);
//            d.loaded.clear();
//            for(final var rp : d.requiredPacks) {
//                try {
//                    if(!CACHED_RPPACKS.containsKey(rp.getId())) {
//                        final var url = URI.create(rp.getUrl()).toURL(); //Get pack name.
//                        final var name = url.getPath().substring(1);
//                        final var resourcepack = Main.that.getResourcePack(name);
//                        if(resourcepack == null)
//                            throw new IllegalStateException(String.format("Resourcepack %s is not present in cache!", rp.getUrl()));
//                        final var file = Files.createTempFile(name, ".mcpack");
//                        Files.copy(new ByteArrayInputStream(resourcepack.data().array()), file, StandardCopyOption.REPLACE_EXISTING);
//                        CACHED_RPPACKS.put(rp.getId(),
//                                new cachedResourcepack(ResourcePack.create(PackCodec.path(file))));
//                    }
//                    event.register(CACHED_RPPACKS.get(rp.getId()).resourcePack(), new ResourcePackOption[0]);
//                    d.loaded.add(rp.getId());
//                } catch (Exception e) {
//                    if(e.getMessage() != null)
//                        Main.that.logger.warn("Removed invalid pack {}! {}", rp.getUrl(), e.getMessage());
//                    else
//                        Main.that.logger.warn("Removed invalid pack {}!", rp.getUrl(), e);
//                    //If any exception occurs, like the rp not existing anymore
//                    continue;
//                }
//            }
//            d.requiredPacks.clear();
//        }
//        Main.that.logger.info("Setup packs! {}", event.connection());
//    }

//    public void onSessionLoginEvent(SessionLoginEvent event) {
////        Main.that.logger.info("onSessionLoginEvent " + event.connection());
//        final var uuid = event.connection().xuid();
//        if(loader_rpm_resourcePacks.containsKey(uuid))
//            loader_rpm_resourcePacks.get(uuid).requiredPacks.clear();
//    }
//
//
//    public void onSessionInitializeEvent(SessionInitializeEvent event) {
////        Main.that.logger.info("SessionInitializeEvent " + event.connection());
//        final var uuid = event.connection().xuid();
////        Main.that.logger.warn("put "+uuid);
//        if(!loader_rpm_resourcePacks.containsKey(uuid))
//            loader_rpm_resourcePacks.put(uuid, new GeyserConnectionRPMResourcePackStatus());
//    }


    //Returns if the rp is loaded
//    public boolean bedrockPlayerRPPackEvent(ResourcePackInfo info, ServerConnection connection) {
//        if(!info.getUrl().endsWith(".mcpack"))
//            return true; //Fake that the java pack is loaded!
//        final var uuid = Objects.requireNonNull(GeyserApi.api().connectionByUuid(connection.getPlayer().getUniqueId())).xuid();
//        Main.that.logger.warn(uuid);
//        final var rpmpacks = loader_rpm_resourcePacks.get(uuid);
//        rpmpacks.requiredPacks.add(info);
//        Main.that.logger.info("Received rp request for bedrockplayer: " + info.getUrl() + ", loaded " + rpmpacks.loaded.contains(info.getId()) );
//        return rpmpacks.loaded.contains(info.getId());
//    }

    //Called before onSessionJoinEvent
//    public boolean verifyBedrockPlayer(GeyserConnection con) {
//        final var uuid = con.xuid();
//        final var rpmpacks = loader_rpm_resourcePacks.get(uuid);
//        Main.that.logger.info("Verifying player... loaded packs {}, required {}", rpmpacks.loaded, rpmpacks.requiredPacks);
//        for(final var d : rpmpacks.requiredPacks) { //Some packs are still missing
//            if(rpmpacks.loaded.contains(d.getId()))
//                continue;
//            //Reconnect player
//            Main.that.logger.info("Reconnecting player...");
//            con.transfer(con.joinAddress(), con.joinPort());
////            player.transferToHost(new InetSocketAddress(con.joinAddress(), con.joinPort()));
////            player.disconnect(Component.text("yey"));
////            con.connection().transfer()
//            return true;
//        }
//        return false;
//    }

//    public void onSessionJoinEvent(SessionJoinEvent event) {
//        Main.that.logger.info("SessionJoinEvent " + event.connection());
//        final var uuid = event.connection().xuid();
//        loader_rpm_resourcePacks.remove(uuid); //Is not needed anymore
//        if(verifyBedrockPlayer(event.connection())) {
//            final var con = event.connection();
//            con.transfer(con.joinAddress(), con.joinPort());
//        }
//    }

//    public void periodicCacheClear() {
//        {	//Removes TEMP_ALLOWED_REDIRECTS that are older than 2mins!
//            List<String> toRemove = new ArrayList<>();
//            CACHED_RPPACKS.forEach((a, b)->{
//                if(System.currentTimeMillis()-b.startTimeMilli() > 30_000*2)
//                    toRemove.add(a);
//            });
//            toRemove.forEach(CACHED_RPPACKS::remove);
//        }
//    }



//    @Override
//    public void enable() {
//        super.enable();
//        var eb = GeyserApi.api().eventBus();
//        eb.subscribe(registrar, SessionJoinEvent.class, this::onSessionJoinEvent);
//        eb.subscribe(registrar, SessionInitializeEvent.class, this::onSessionInitializeEvent);
//        eb.subscribe(registrar, SessionLoginEvent.class, this::onSessionLoginEvent);
//    }

    //
//
//	/**
//	 * Creates or returns the Bedrock ResourcePack object (gets cached).
//	 * @param host the host when creating
//	 * @param pack the pack name (cache key)
//	 * @return the pack
//	 */
//	private static ResourcePack createOrGet(String host, String pack) {
//		if(!BEDROCK_PACK_CACHE.containsKey(pack)) {
//			BEDROCK_PACK_CACHE.put(pack, ResourcePack.create(PackCodec.url(String.format("http://%s/%s", host, pack))));
//		}
//		return BEDROCK_PACK_CACHE.get(pack);
//	}
//	/**
//	 * Returns the Player name.
//	 * @param p the player
//	 * @return the name
//	 */
//	public static String getPlayerName(Player p) {
//		if (!check())
//			return p.getUsername();
//		var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
//		if (con == null)
//			return p.getUsername();
//		return con.bedrockUsername();
//	}
//
//
//	/**
//	 * Reconnects the bedrock Player. Does nothing if the player is not a bedrock player.
//	 * @param p the player
//	 */
//	public void reconnectBedrockPlayer(Player p) {
//		var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
//		if(con == null)
//			return;
//		con.transfer(con.joinAddress(), con.joinPort());
//	}
//
//	/**
//	 * Sets the resourcepacks to be downloaded by the specific bedrock player, and reconnects that player to apply the new packs.
//	 * Does nothing if the player is not a bedrock player.
//	 * @param p the bedrock player
//	 * @param PORT the por
//	 * @param other the pack names
//	 */
//	public static void sendResourcePacks2BedrockPlayer(Player p, int PORT, String...other) {
//		if(!check())
//			return;
//		var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
//		if(con == null)
//			return;
//		String key = con.bedrockUsername();
//		String host = String.format("%s:%s", con.joinAddress(), PORT);
//		for(var o : other)
//			PACKS_TO_SEND.put(key, createOrGet(host, o));
//		con.transfer(con.joinAddress(), con.joinPort()); //Make player rejoin
//	}

}
