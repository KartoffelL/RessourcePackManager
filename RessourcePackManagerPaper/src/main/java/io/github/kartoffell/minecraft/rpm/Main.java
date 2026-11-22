package io.github.kartoffell.minecraft.rpm;

import io.github.kartoffell.minecraft.rpm.PackLoader.NotAnPackException;
import io.github.kartoffell.minecraft.rpm.PackLoader.ParseError;
import io.github.kartoffell.minecraft.rpm.PackLoader.errorHandler;
import com.google.common.io.Files;
import com.google.gson.JsonSyntaxException;
import io.github.kartoffell.minecraft.rpm.misc.DataPackWriter;
import io.github.kartoffell.minecraft.rpm.packaccess.NativePackAccess;
import io.github.kartoffell.minecraft.rpm.packaccess.PackAccess;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.connection.PlayerCommonConnection;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.connection.PlayerConnection;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.datapack.DatapackSource;
import io.papermc.paper.event.connection.configuration.AsyncPlayerConnectionConfigureEvent;
import io.papermc.paper.event.player.CartographyItemEvent;
import io.papermc.paper.event.player.PlayerTradeEvent;
import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import io.papermc.paper.plugin.lifecycle.event.LifecycleEvent;
import io.papermc.paper.plugin.lifecycle.event.handler.LifecycleEventHandler;
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.plugin.provider.source.FileProviderSource;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.resource.ResourcePackCallback;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.resource.ResourcePackStatus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerConnectionListener;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.ResourceManager;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BrewingStartEvent;
import org.bukkit.event.block.CampfireStartEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent.Cause;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.MerchantView;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.io.*;
import java.lang.System.Logger.Level;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@SuppressWarnings("unused")
public class Main extends JavaPlugin implements Listener, RessourcePackManagerApi/*, PluginMessageListener*/ {


    //TODO make generated datapack be more internally/hidden, and not generate in datapacks folder.
    //        Bukkit.getDatapackManager().refreshPacks();
    //        Bukkit.reloadData(); //Reload commands

//    public static final PersistentDataType<Byte, GameMode> GAMEMODE = new PersistentDataType<Byte, GameMode>() {
//
//        @Override
//        public @NotNull GameMode fromPrimitive(Byte primitive,
//                                               @NotNull PersistentDataAdapterContext context) {
//            switch (primitive) {
//                case 0: {
//                    return GameMode.SURVIVAL;
//                }
//                case 1: {
//                    return GameMode.ADVENTURE;
//                }
//                case 2: {
//                    return GameMode.CREATIVE;
//                }
//                case 3: {
//                    return GameMode.SPECTATOR;
//                }
//            }
//            throw new IllegalStateException("Illegal value: " + primitive);
//        }
//
//        @Override
//        public @NotNull Class<GameMode> getComplexType() {
//            return GameMode.class;
//        }
//
//        @Override
//        public @NotNull Class<Byte> getPrimitiveType() {
//            return Byte.class;
//        }
//
//        @Override
//        public Byte toPrimitive(@NotNull GameMode complex,
//                                @NotNull PersistentDataAdapterContext context) {
//            switch (complex) {
//                case SURVIVAL: {
//                    return 0;
//                }
//                case ADVENTURE: {
//                    return 1;
//                }
//                case CREATIVE: {
//                    return 2;
//                }
//                case SPECTATOR: {
//                    return 3;
//                }
//            }
//            throw new IllegalStateException("Illegal value: " + context);
//        }
//
//    };
//    public static final PersistentDataType<byte[], Location> LOCATION = new PersistentDataType<byte[], Location>() {
//
//        @Override
//        public @NotNull Location fromPrimitive(byte @NotNull [] primitive,
//                                               @NotNull PersistentDataAdapterContext context) {
//            var bb = ByteBuffer.wrap(primitive);
//            double x = bb.getDouble(0);
//            double y = bb.getDouble(8);
//            double z = bb.getDouble(16);
//            float pitch = bb.getFloat(24);
//            float yaw = bb.getFloat(28);
//            var world = primitive.length == 32 ? null : Bukkit.getWorld(new String(primitive, 32, primitive.length - 32));
//            return new Location(world, x, y, z, yaw, pitch);
//        }
//
//        @Override
//        public @NotNull Class<Location> getComplexType() {
//            return Location.class;
//        }
//
//        @Override
//        public @NotNull Class<byte[]> getPrimitiveType() {
//            return byte[].class;
//        }
//
//        @Override
//        public byte @NotNull [] toPrimitive(@NotNull Location complex,
//                                            @NotNull PersistentDataAdapterContext context) {
//            var name = (complex.getWorld() == null ? new byte[0] : complex.getWorld().getName().getBytes());
//            ByteBuffer bb = ByteBuffer.allocate(8 * 3 + 4 * 2 + name.length);
//            bb.putDouble(0, complex.x());
//            bb.putDouble(8, complex.y());
//            bb.putDouble(16, complex.z());
//            bb.putFloat(24, complex.getPitch());
//            bb.putFloat(28, complex.getYaw());
//            bb.put(32, name);
//            return bb.array();
//            //			return new Double[] {complex.x(), complex.y(), complex.z(), (double) complex.getPitch(), (double) complex.getYaw()};
//        }
//
//    };
//    public static final PersistentDataType<byte[], Vector> VECTOR = new PersistentDataType<byte[], Vector>() {
//
//        @Override
//        public @NotNull Vector fromPrimitive(byte @NotNull [] primitive,
//                                             @NotNull PersistentDataAdapterContext context) {
//            var bb = ByteBuffer.wrap(primitive);
//            double x = bb.getDouble(0);
//            double y = bb.getDouble(8);
//            double z = bb.getDouble(16);
//            return new Vector(x, y, z);
//        }
//
//        @Override
//        public @NotNull Class<Vector> getComplexType() {
//            return Vector.class;
//        }
//
//        @Override
//        public @NotNull Class<byte[]> getPrimitiveType() {
//            return byte[].class;
//        }
//
//        @Override
//        public byte @NotNull [] toPrimitive(@NotNull Vector complex,
//                                            @NotNull PersistentDataAdapterContext context) {
//            ByteBuffer bb = ByteBuffer.allocate(8 * 3);
//            bb.putDouble(0, complex.getX());
//            bb.putDouble(8, complex.getY());
//            bb.putDouble(16, complex.getZ());
//            return bb.array();
//        }
//
//    };

    public static Main getInstance() {
        if(that == null)
            return null;
        if(!that.isManagerEnabled())
            return null;
        return that;
    }

    private static Main that;
    public static File location;
    public static Path GENERATED_DATAPACK_PATH;
    public static String GENERATED_DATAPACK_ID = "rpm_generated";
    public final List<ContentHandler> handlers = new ArrayList<>();
    public final List<DiscoveryHandler> handlersL = new ArrayList<DiscoveryHandler>();
//    public final NamespacedKey LIMBO_DATA_GAMEMODE = NamespacedKey.fromString("ressourcepackmanager:prevgamemode");
//    public final NamespacedKey LIMBO_DATA_INVISIBLE = NamespacedKey.fromString("ressourcepackmanager:previnvis");
//    public final NamespacedKey LIMBO_DATA_LOCATION = NamespacedKey.fromString("ressourcepackmanager:prevlocation");
//    public final NamespacedKey LIMBO_DATA_VELOCITY = NamespacedKey.fromString("ressourcepackmanager:prevvelocity");
    public Level l = Level.INFO;
    public Logger log;
    public CustomItemContainer item_container;
    public CustomArmorContainer armor_container;
    public CustomSoundContainer sound_container;
    public CustomBlockContainer block_container; //WIP
    public HashMap<String, ByteBuffer> resource_packs = new HashMap<>(); //All resourcepacks that may be used
    public RessourcepackInfoWrap[] bedrock_infos = null;
    public RessourcepackInfoWrap[] java_infos = null;
    public DataPackWriter.Builder DATAPACK_WRITER; //Datapack writer for everything, that may be reloaded using Bukkit.reloadData()
    public File[] java_packs = null;
    public File[] bedrock_packs = null;
//    public byte[] bedrock_packs_MAP = null; //Item mapping comprimized data
    //Configuration
    public boolean DO_PACK_VALIDATION = false;
    public String UPLOADSCRIPT = "";
    public boolean HOSTRESOURCEPACKS = true;
    public boolean DISABLE_GEYSER_SUPPORT = false;
    public List<Identifier> identifierStream; //Used by the give command
    //Netty connection for pack hosting
    public ChannelInboundHandlerAdapter inbound_channelhandler_acceptor = new RessourcepackConnectionUtil((matchr) -> resource_packs.get(matchr));
//    public ChannelHandler inbound_channelhandler_block = new ChannelInboundHandlerAdapter_BLOCK();
    public List<Map.Entry<String, Long>> loadTimings = new ArrayList<>();
    public String PROPERTY_LOADED = "mc_rpm_loaded";
    public Sites sites;
    public List<File> filesToDelete = new ArrayList<>();
    //State
    volatile boolean enabled = false;
    volatile boolean datareload = false; //True if currently data is reloading

    /**
     * Accesspoint to geyser
     */
    GeyserConnectionUtilsImpl GEYSER_UTILS;

//    private boolean LIMBO_WITH_WORLD = true; //Only affects java players
//    private boolean LIMBO_WITH_PACKETBLOCK = true; //Only affects java players
    //Private Members
//    private boolean enableGeyser = true;
    private UUID generatedPackUUID;
//    private boolean geyserPresent = true;
//    private @Nullable World LIMBO_WORLD;
//    private HashMap<Player, tempPlayerDat> loadingPlayers = new HashMap<>();
    private Channel serverChannel;
    private short SESSIONID = 0;

    private boolean alreadyConfiguredGeyser = false;

    @Override
    public void addHandler(ContentHandler handler) throws NullPointerException, IllegalStateException {
        if (handler == null)
            throw new NullPointerException("Handler can't be null!");
        if (handlers.contains(handler))
            throw new IllegalStateException("Handler is already present! " + handler);
        handlers.add(handler);
    }

    @Override
    public void removeHandler(ContentHandler handler) throws NullPointerException {
        if (handler == null)
            throw new NullPointerException("Handler can't be null!");
        handlers.remove(handler);
    }

    @Override
    public void addDiscoveryHandler(DiscoveryHandler handler) throws NullPointerException, IllegalAccessException {
        if (handler == null)
            throw new NullPointerException("Handler can't be null!");
        if (handlersL.contains(handler))
            throw new IllegalStateException("Handler is already present! " + handler);
        handlersL.add(handler);
    }

    @Override
    public void removeDiscoveryHandler(DiscoveryHandler handler) throws NullPointerException {
        if (handler == null)
            throw new NullPointerException("Handler can't be null!");
        handlersL.remove(handler);
    }

    //Extended-Reload s the server
    @Override
    public void reload() throws IOException {

//        log.info("RELOADING?");
//        List<String> paths = new ArrayList<>();
//        Bukkit.getDatapackManager().getEnabledPacks().forEach((a) -> {
//            var d = a.getName().split("/", 2);
////            DatapackSource.
//            ResourceManager manager;
//            MinecraftServer.getServer().getResourceManager().listPacks()
//            if (d.length == 2)
//                paths.add(d[1]);
//        });
//        var str = getDatapackFolder();
//        var pts = paths.stream().map((a) -> Path.of(str, a));
        loadCustomData(false, false);
        Bukkit.getOnlinePlayers().forEach((a) -> {
            sendRessourcePacksToPlayer(a.getConnection(), false, false);
        });
        //Reload data
        this.datareload = true;
        Bukkit.reloadData();
        this.datareload = false;
        final var p = Bukkit.getDatapackManager().getPack(this.getName()+"/"+GENERATED_DATAPACK_ID);
        if(p == null) {
            log.warning(String.format("RPM generated datapack not found!"));
        } else if(!p.isEnabled()) {
            log.warning(String.format("RPM generated datapack not enabled!"));
        }
        loadRecipes();
    }

    @Override
    public boolean isManagerEnabled() {
        return enabled;
    }

    @Override
    public void onDisable() {
        if (serverChannel != null) {
            if (serverChannel.pipeline().get(RessourcepackConnectionUtil.HANDLER_NAME) != null)
                serverChannel.pipeline().remove(inbound_channelhandler_acceptor);
            log.info("Unregistered netty handler!");
        }
        removeAllRessourcepacks();
        if (item_container != null)
            item_container.unregister();
        if (sound_container != null)
            sound_container.unregister();
        if (block_container != null)
            block_container.unregister();
        if (armor_container != null)
            armor_container.unregister();
        for (File f : filesToDelete)
            f.delete();
        filesToDelete.clear();
        if(GEYSER_UTILS != null)
            GEYSER_UTILS.disable();
    }

    @Override
    public void onEnable() {
        //Basic static fields
        log = getLogger();
        Main.that = this;
        Main.location = getFile();
        Main.GENERATED_DATAPACK_PATH = getDataPath().resolve("generated");
        //Loading config
        reloadConfig();
        {
            try {
                var config = getConfig();
                HOSTRESOURCEPACKS = config.getBoolean("hostResourcepacks", true);
                DISABLE_GEYSER_SUPPORT = config.getBoolean("disableGeyserSupport", false);
                UPLOADSCRIPT = config.getString("uploadScript", "");
                DO_PACK_VALIDATION = config.getBoolean("doPackValidation", false);
//                LIMBO_WITH_WORLD = config.getBoolean("limboWithWorld", true); //Only affects java players
//                LIMBO_WITH_PACKETBLOCK = config.getBoolean("limboWithPacketblock", true); //Only affects java players
                generatedPackUUID = UUID.fromString(config.getString("generatedPackUUID", UUID.randomUUID().toString()));
            } catch (Exception e) {
                log.warning(String.format("Failed to load config! %s", e));
            }
            try {
                var d = new YamlConfiguration();
                String ymlfile = getDataFolder().getAbsolutePath() + "/messages.yml";
                new File(ymlfile).createNewFile();
                d.load(ymlfile);
                var fields = Messages.class.getDeclaredFields();
                for (var f : fields) {
                    var name = f.getName();
                    if (d.contains(name))
                        f.set(null, d.get(name));
                    else
                        d.set(name, f.get(null));
                }
                d.save(ymlfile);
            } catch (Exception e) {
                log.warning(String.format("Failed to load messages! %s", e));
            }
        }
        //Registration
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(CustomItemEffect.INSTANCE = new CustomItemEffect(), this);
        getServer().getMessenger().registerOutgoingPluginChannel(this, RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER);
//        getServer().getMessenger().registerIncomingPluginChannel(this, RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER, this);
        //Installing netty handlers
        if (HOSTRESOURCEPACKS) {
            try {

                var d = MinecraftServer.getServer().getConnection();
                var f = ServerConnectionListener.class.getDeclaredField("channels");
                f.setAccessible(true);
                @SuppressWarnings("unchecked")
                var channels = (List<ChannelFuture>) f.get(d);
                for (var a : channels)
                    if (a.channel().localAddress() instanceof InetSocketAddress add)
                        if (add.getPort() == Bukkit.getPort())
                            if (serverChannel != null)
                                throw new IllegalStateException(String.format("Multiple channels running on local port %s found! Please report!", Bukkit.getPort()));
                            else
                                serverChannel = a.channel();
                if (serverChannel == null) {
                    throw new IllegalStateException(String.format("No channel found running on local port %s! Please report! The Plugin will not start, since it can't send any ressourcepacks!", Bukkit.getPort()));
                } else {
                    serverChannel.pipeline().addFirst(RessourcepackConnectionUtil.HANDLER_NAME, inbound_channelhandler_acceptor);
                    log.info("Registered netty handler (hosting resourcepacks)!");
                }
            } catch (NoSuchFieldException | IllegalArgumentException | IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        //Geyser connection
        final var plugin_geyser = getServer().getPluginManager().getPlugin("Geyser-Spigot"); //Check if plugin is loaded and ready.
        if(GeyserConnectionUtils.check() && plugin_geyser != null && !DISABLE_GEYSER_SUPPORT) {
            GEYSER_UTILS = new GeyserConnectionUtilsImpl();
            GEYSER_UTILS.enable();
            log.info("Found local Geyser Plugin. Setup Geyser support!");
        }
        if(DISABLE_GEYSER_SUPPORT)
            log.info("Geyser support was disabled within the config.");
    }

    public void setLoad() {
        System.setProperty(PROPERTY_LOADED, "nuggets");
    }
    public void unsetLoad() {
        System.clearProperty(PROPERTY_LOADED);
    }

    public boolean isFirstLoad() {
        return System.getProperty(PROPERTY_LOADED) == null;
    }

//    public String getDatapackFolder() {
//        return Bukkit.getWorlds().get(0).getName() + "/datapacks";
//    }


    //Loads the packs
    private void loadPacks(/*Stream<Path> pcks,*/ File configFile, File rpackJava, File rpackBedrock, CustomItemContainer item_container, CustomSoundContainer sound_container, CustomBlockContainer block_container, errorHandler errors, Consumer<Runnable> executionFactory) throws IOException {
//        pcks = pcks.parallel();
        File assetsf = new File(configFile.getAbsolutePath() + "/assets"); //Folder for assets
        assetsf.mkdir();
//		File packsf = new File(rsrc.getAbsolutePath()+"/packs"); //Folder for packs
//		packsf.mkdir();
        HashMap<String, PackAccess> ps = new HashMap<>();
        List<PackAccess> dependencyFlow = new ArrayList<>(ps.values());
        {
//            log.warning("LOADING PACKS");
            var resourceManager = MinecraftServer.getServer().getResourceManager();
            resourceManager.listPacks().forEach((pck)->{
//                log.warning(pck.packId() + " " + pck.getClass());

                var namespaces = pck.getNamespaces(PackType.SERVER_DATA);

//                log.info("Namespaces " + namespaces);

                for (String namespace : namespaces) {
                    if(namespace.equalsIgnoreCase("minecraft")) //Ignore minecraft namespace!
                        continue;
                    ps.put(pck.packId()+":"+namespace, new NativePackAccess(namespace, pck));
                }
            });
            //TODO
        }
//        pcks.forEach((pck) -> {
//            try {
//                PackAccess pacc = PackLoader.getPackAccess(pck);
//                ps.put(pacc.getNamespace(), pacc);
//                loadTimings.add(Map.entry("init pack " + pacc.getDescriptiveName(), System.nanoTime()));
//            } catch (NotAnPackException e) {
//                //Print nothing
//            } catch (ParseError e) {
//                log.warning(String.format("Found file %s, but an error occured while loading! %s", pck, e));
//            } catch (Exception e) {
//                log.warning(String.format("Found file %s, but failed to load as a pack! %s", pck, e));
//                e.printStackTrace();
//            }
//        });
        var reg = new PackRegistrar(ps);
        for (var hnld : handlersL)
            hnld.handle(reg);
        { //Dependency resolving
            var asd = new ArrayList<>(ps.values());
            asd.removeIf((ad) -> {
                if (ad == null)
                    return true;
                for (String s : ad.getDependencies()) {
                    if (!ps.containsKey(s)) {
                        errors.of(ad).add(new ParseError(String.format("Missing dependency '%s'! This pack will not be loaded!", s), ad, null));
                        return true;
                    }
                }
                return false;
            });
            boolean chang = false;
            int index = 0;
            whil:
            while (true) {
                out:
                for (int i = 0; i < asd.size(); i++) { //For every still to be resolved pack
                    var pasd = asd.get(i);
                    //					if(pasd.getDependencies().length > index) //Current dependency level?
                    //						continue out;

                    for (String depend : pasd.getDependencies()) {
                        boolean has = false;
                        for (PackAccess lll : dependencyFlow) //If all dependencies are already resolved, resolve this one!
                            if (lll.getNamespace().equals(depend))
                                has = true;
                        if (!has)
                            continue out; //Skipp outer, at least one dependency not met!
                    }

                    dependencyFlow.add(asd.remove(i));
                    chang = true;
                }
                if (asd.isEmpty())
                    break whil;
                index++;
                if (!chang) {
                    for (var sss : asd) {
                        var err = errors.of(sss);
                        err.add(new ParseError(String.format("Missing dependencies! one of %s", Arrays.toString(sss.getDependencies())), sss, null));
                    }
                    break whil; //Ignore packs with missing dependencies
                }
                chang = false;
            }
        }
        loadTimings.add(Map.entry("dependency resolving", System.nanoTime()));
        for (var pacc : dependencyFlow) {
            var err = errors.of(pacc);
            PackLoader.loadPack(pacc, item_container, sound_container, armor_container, err);
//            log.info(String.format("Loaded pack '%s' with %s Errors!", pacc.getDescriptiveName(), errors.count()));
            loadTimings.add(Map.entry("load pack " + pacc.getDescriptiveName(), System.nanoTime()));
        }

        { //Here one can apply last modifications. to every container.
            for (var a : handlers)
                a.handle(block_container, item_container, sound_container, armor_container, DATAPACK_WRITER);
            //			if(ENABLE_BLOCK_FILTER)
            //				block_container.getBlocks().add(new CustomBlock(NamespacedKey.fromString("test:blocktest"), getResourceOrThrow("/ralf-schumacher.png"), null,
            //						CustomBlock.OAK_LEAVES));
        } //###########################################################
        loadTimings.add(Map.entry("mods", System.nanoTime()));
        { //Parallel things with all items
            var set = item_container.getParsedItems().entrySet();
            var nwSet = set.parallelStream()
                    .filter((a) -> {
                        if (a.getValue().isInvalid())
                            return false;
                        try {
                            a.getValue().parseItem(item_container.getNBTProcessor());
                        } catch (ParseError e) {
                            errors.of(e.pack).add(e);
                            a.getValue().makeInalid();
                            return false;
                        } //Parse the item itself, since all items are "loaded". This behaviour is not needed for blocks or sounds.
                        return true;
                    }).collect(Collectors.toSet());
            loadTimings.add(Map.entry("item parsing", System.nanoTime()));
            var nwMap = nwSet.parallelStream()
                    .filter((a) -> {
                        if (a.getValue().isInvalid())
                            return false;
                        try {
                            a.getValue().parseItemEffect();
                        } catch (ParseError e) {
                            errors.of(e.pack).add(e);
                            a.getValue().makeInalid();
                            return false;
                        } //Parse the item itself, since all items are "loaded". This behaviour is not needed for blocks or sounds.
                        return true;
                    }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            loadTimings.add(Map.entry("item effect parsing", System.nanoTime()));
            item_container.setParsedItems(nwMap);
        }
        //Last step, indexify and set model data!
        item_container.indexify();
        loadTimings.add(Map.entry("indexify", System.nanoTime()));
        CustomItemEffect.INSTANCE.container = item_container; //Update container

        { //After indexification
            var nwMap = item_container.getParsedItems().entrySet().parallelStream()
                    .filter((a) -> {
                        if (a.getValue().isInvalid())
                            return false;
                        try {
                            a.getValue().parseItemRecipies();
                        } catch (ParseError e) {
                            errors.of(e.pack).add(e);
                            a.getValue().makeInalid();
                            return false;
                        } //Parse the item itself, since all items are "loaded". This behaviour is not needed for blocks or sounds.
                        return true;
                    }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            loadTimings.add(Map.entry("Recipe parsing", System.nanoTime()));
            item_container.setParsedItems(nwMap);
        }

        { //Apply last things.
            HashSet<NamespacedKey> recps = new HashSet<>();
            item_container.getParsedItems().forEach((a, b) -> {
                if (b.isInvalid())
                    return;
                var keys = b.getRecipes();
//				var recipes = b.getBukkitRecipes();
                for (int i = 0; i < keys.length; i++) {
                    if (recps.contains(keys[i].key()))
                        errors.of(b.getPack()).add(new ParseError("Duplicate recipe '" + keys[i] + "'!", b.getPack(), new IllegalStateException()));
                    else
                        recps.add(keys[i].key());
                }
                String nbt = NBTString2JsonFormatter.format(b.getNbtString());
                DATAPACK_WRITER.namespace(b.getPack().getNamespace()).lootable("item/" + b.getName().value(), DataPackWriter.Builder.JsonBuilder.create()
                        .with("type", "chest")
                        .withArrayJ("pools", DataPackWriter.Builder.JsonBuilder.create()
                                .with("rolls", 1)
                                .withArrayJ("entries", DataPackWriter.Builder.JsonBuilder.create()
                                        .with("type", "item")
                                        .with("name", b.getMat().key().toString())
                                        .withArrayJ("functions",
                                                DataPackWriter.Builder.JsonBuilder.create()
                                                        .with("function", "set_components")
                                                        .with("components", DataPackWriter.Builder.JsonBuilder.create(nbt)
                                                                .with("custom_model_data", DataPackWriter.Builder.JsonBuilder.create()
                                                                        .withArrayN("floats", b.getIndex())
                                                                        .withArrayS("strings", b.getDataName(), CustomItemContainer.defaultGovenor)
                                                                )
                                                        )
                                        )
                                )
                        )
                );

            });
            loadTimings.add(Map.entry("data generation", System.nanoTime()));
        }

//		log.info("Loaded " + item_container.getParsedItems().size() + " Custom Items, " + sound_container.getSounds().size() + " Custom Sounds and " + block_container.getBlocks().size() + " Custom Blocks with " + errors.count() + " Errors!");
        errors.print(log);

        //Resource PACKS----------------------------------------
        File icon = new File(assetsf.getAbsolutePath() + "/icon.png");
        if (!icon.exists()) {
            var a = Main.class.getResourceAsStream("/pack.png");
            icon.createNewFile();
            Files.write(a.readAllBytes(), icon);
        }
        byte[] iconBytes = java.nio.file.Files.readAllBytes(icon.toPath());
        //Generation of resourcepacks
        { //Java
            rpackJava.createNewFile();
            File packmcmeta = new File(assetsf.getAbsolutePath() + "/pack.mcmeta");
            if (!packmcmeta.exists()) {
                packmcmeta.createNewFile();
                FileOutputStream fos = new FileOutputStream(packmcmeta);
                JavaResourcepackWriter.writeDefaultPackInfo(fos);
                fos.flush();
                fos.close();
            }
            byte[] packmcmetaBytes = java.nio.file.Files.readAllBytes(packmcmeta.toPath());
            JavaResourcepackWriter jrw = new JavaResourcepackWriter(rpackJava, packmcmetaBytes, iconBytes);
            item_container.getParsedItems().forEach((a, b) -> {
                try {
                    jrw.addCustomItemTexture(b.getName(), b.getImageFile(), b.getModelFile() == null ? null : new String(b.getModelFile(), StandardCharsets.UTF_8), null);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            sound_container.getSounds().forEach((a) -> {
                try {
                    jrw.addCustomSound(a.getName(), a.getCategory(), a.getOgg());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
//            block_container.getBlocks().forEach((a) -> {
//                try {
//                    a.applyModel(jrw.addCustomBlock(a.getDataName(), a.getPng(), a.getModel(), a.cbm));
//                } catch (IOException e) {
//                    throw new RuntimeException(e);
//                }
//            });
            armor_container.getArmors().forEach((a) -> {
                try {
                    jrw.addCustomArmor(a.getKey(), a.getValue());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            loadTimings.add(Map.entry("java pack generation", System.nanoTime()));
            jrw.close();
        }
        { //Bedrock TODO Implement custom sounds and models and new PackAccess
            rpackBedrock.createNewFile();
            File manifest = new File(assetsf.getAbsolutePath() + "/manifest.json");
            if (!manifest.exists()) {
                manifest.createNewFile();
                BedrockResourcepackWriter.writeDefaultManifest(manifest);
            } else
                try {
                    BedrockResourcepackWriter.randomizeUUIDs(manifest);
                } catch (JsonSyntaxException | IOException e) {
                    log.warning(String.format("Failed to update UUID of default pack! Manifest might be invalid. %s", e));
                }
            byte[] manifestBytes = java.nio.file.Files.readAllBytes(manifest.toPath());

            BedrockResourcepackWriter brw = new BedrockResourcepackWriter(rpackBedrock, manifestBytes, iconBytes);
            item_container.getParsedItems().forEach((a, b) -> {
                try {
                    if (b.getImageFile() != null) {
                        brw.addCustomItemTexture(b.getIndex(), b.getName(), b.getImageFile());
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            sound_container.getSounds().forEach((a) -> {
                try {
                    brw.addCustomSound(a.getName(), a.getDataName(), a.getCategory(), a.getOgg());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
//			block_container.getBlocks().forEach((a)->{
//
//			});
            loadTimings.add(Map.entry("bedrock pack generation", System.nanoTime()));
            brw.close();
        }

    }

    public boolean updateInventoryShow(Player p, ItemStack click, Inventory iv) {
        if (sites.match(iv) == null)
            return false;
        p.openInventory(iv);
        return true;
    }

    public RessourcepackInfoWrap uploadResourcepack(File f, UUID uuid, String name, boolean isbedrock) throws UnknownHostException, IOException {
        byte[] nkey = RessourcepackConnectionUtil.generateKey(uuid, isbedrock);
        String path = new String(nkey);
        if (HOSTRESOURCEPACKS) {
            resource_packs.put(path, ByteBuffer.wrap(Files.toByteArray(f)));
        }
        return new RessourcepackInfoWrap(uuid, "", name, path);
    }

//    /*
//     * Returns replacement, same as input if nothing happens. Makes this item useless if no custom item is registered or cooldown is in use
//     */
//    public ItemStack fixItem(ItemStack item, Entity p/*/* Event actionType, boolean allowCooldownActivate*/) { //TODO add namespace to custom items so custom items governed by this plugin are distinct
//        if (item == null)
//            return item;
//        if (item_container == null)
//            return item;
//        io.papermc.paper.datacomponent.item.@Nullable CustomModelData d = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
//        if (d != null) { //Is custom item
//            List<String> s = d.strings();
//            int size = s.size();
//            boolean needsReset = size == 3;
//            if (s.size() >= 2) {
//                String[] name = s.get(0).split("/", 2);
//                String governor = s.get(1);
//                if (governor.equals(CustomItemContainer.defaultGovenor)) { //Its a custom item!################################
//                    CustomItem i = item_container.getCustomItemByNameOrNull(new NamespacedKey(name[0], name[1]));
//                    boolean isblocker = item_container.isBlocker(item);
//                    if (i != null) {
//                        if (needsReset)
//                            return i.getItem().add(item.getAmount() - 1); //Resets item
////								if(i.getCIType() != CUSTOM_ITEM_TYPE.MUTABLE || isblocker) //Only MUTABLE objects should never be updated.
//                        if (!item_container.isItemUptoDate(item)) { //Update
//                            ItemStack nw = fixItem_getItemStack(item, i);
//                            if (item.hasData(DataComponentTypes.CUSTOM_NAME))//keep name
//                                nw.setData(DataComponentTypes.CUSTOM_NAME, item.getData(DataComponentTypes.CUSTOM_NAME));
//                            if (item.hasData(DataComponentTypes.ENCHANTMENTS)) //keep enchantments
//                                nw.setData(DataComponentTypes.ENCHANTMENTS, item.getData(DataComponentTypes.ENCHANTMENTS));
////										}//#####
//                            nw.setAmount(item.getAmount());
//                            return nw;
//                        }
//                    } else { //When item not found, block
//                        return isblocker ? item : item_container.generateBlocked(item, String.format(Messages.INGAME_INVALID_ITEM, d.strings()));
//                    }
//                }//################################################################################################################################
//            }
//        }
//        return item;
//    }

//    private static @NonNull ItemStack fixItem_getItemStack(ItemStack item, CustomItem i) {
//        ItemStack nw = i.getItem(); //Item should have new update fixer
////										if(i.getCIType() == CUSTOM_ITEM_TYPE.PRODUCT) { //Products may be updated, but they should keep important info, like custom names and damage
//        var mt = nw.getItemMeta();
//        var mto = item.getItemMeta();
//        if (mt instanceof org.bukkit.inventory.meta.Damageable && mto instanceof org.bukkit.inventory.meta.Damageable) {
//            var mtd = (org.bukkit.inventory.meta.Damageable) mt;
//            var mtod = (org.bukkit.inventory.meta.Damageable) mto;
//            if (mtod.hasDamageValue())
//                mtd.setDamage(Math.min(mtod.getDamage(), mtd.hasMaxDamage() ? mtd.getMaxDamage() : Integer.MAX_VALUE));
//        }
//        nw.setItemMeta(mt);
//        return nw;
//    }

    public String getHost(PlayerConnection player) {
        var d = player.getVirtualHost();
        if(d == null)
            throw new IllegalArgumentException(String.format("Player %s does not have virtual host!", player));
        return d.getHostString() + ":" + (d.getPort());
    }

    public String getPackName(UUID uuid, String host) {
        for (var inf : java_infos) {
            if (inf.getId().equals(uuid))
                return inf.toRessourcepackInfo(host).uri().toASCIIString();
        }
        return "[UNKNOWN]";
    }


//
//	/**
//	 * Runs setResult if the ingredient is a custom item wich does not allows to be used in vanilla recipes, and the recipe result is
//	 * a custom item that does not has the specified recipe defined.
//	 * If the recipe result is not a custom item, but the ingredient is and does not allow usage in vanilla recipes, the recipe gets blocked.
//	 * when the item_container == null, then it always blocks (something is defenetly wrong)
//	 * @param ingredient
//	 * @param recipe
//	 * @param setResult
//	 */
//	void blockRecipe(ItemStack ingredient, Recipe recipe, Consumer<ItemStack> setResult) {
//		if(ingredient == null)
//			return;
//		var itm = item_container.getCustomItem(ingredient);
//		if(itm == null)
//			return;
//		if(recipe instanceof Keyed rk) {
//			if(rk.getKey().namespace().equals("minecraft"))
//				setResult.accept(ItemStack.empty());
//		}
//	}

    public UUID getUUIDFromName(String name) {
        return UUID.nameUUIDFromBytes(name.getBytes());
    }


    //Reloads all custom data (does not reload the server)
    public void loadCustomData(boolean printTimings/*, Stream<Path> packs*/, boolean init) throws IOException {
//        for (var p : Bukkit.getOnlinePlayers())
//            if (GeyserConnectionUtils.isBedrockPlayer(p.getConnection()))
//                p.kick(Component.text(Messages.CLIENT_RELOADING_PACKS), Cause.RESOURCE_PACK_REJECTION);
        removeAllRessourcepacks();
        loadTimings.clear();
        loadTimings.add(Map.entry("start", System.nanoTime()));
        DATAPACK_WRITER = DataPackWriter.builder(); //If world with datapacks is loaded
        if (item_container != null)
            item_container.unregister();
        if (sound_container != null)
            sound_container.unregister();
        if (block_container != null)
            block_container.unregister();
        if (armor_container != null)
            armor_container.unregister();
        resource_packs.clear();
//        bedrock_packs_MAP = null;
//        {
//
//        }
        {
            SESSIONID = (short) System.nanoTime();
            for (File f : filesToDelete)
                f.delete();
            filesToDelete.clear();
        }
        loadTimings.add(Map.entry("unregister", System.nanoTime()));
        item_container = new CustomItemContainer(SESSIONID);
        sound_container = new CustomSoundContainer();
        block_container = new CustomBlockContainer();
        armor_container = new CustomArmorContainer();
        File cache = new File(getDataFolder().getAbsolutePath() + "/cache");
        cache.mkdirs();
        String uuida = UUID.randomUUID().toString();
        File rpackJava = new File(cache.getAbsolutePath() + "/serverAssets.zip");
        File rpackBedrock = new File(cache.getAbsolutePath() + "/serverAssets.mcpack");
        rpackJava.deleteOnExit();
        rpackBedrock.deleteOnExit();
        filesToDelete.add(rpackJava);
        filesToDelete.add(rpackBedrock);
        errorHandler errors = new errorHandler();
        loadTimings.add(Map.entry("init", System.nanoTime()));
        try { //Loading packs

            loadPacks(getDataFolder(), rpackJava, rpackBedrock, item_container, sound_container, block_container, errors, null);
        } catch (IOException e) {
            log.warning("Failed to load packs! All known collected errors: ");
            errors.print(log);
            throw e;
        }
        File rsrc = new File("resourcepacks");
        rsrc.mkdirs();
        sites = new Sites();
        sites.generateSites(item_container, sound_container, block_container);
        loadTimings.add(Map.entry("site generation", System.nanoTime()));
        //		sound_container.generateSites(); //TODO
        //##################################################################
        File[] javaRes = rsrc.listFiles((dir, name) -> name.endsWith(".zip"));
        assert javaRes != null;
        Arrays.sort(javaRes, Comparator.comparing(File::getName));
        File[] bedrockRes = rsrc.listFiles((dir, name) -> name.endsWith(".mcpack"));
        assert bedrockRes != null;
        Arrays.sort(bedrockRes, Comparator.comparing(File::getName));
        if (DO_PACK_VALIDATION) {
            javaRes = Stream.of(javaRes).filter((f) -> { //Disable pack validation
                boolean hasInfo = false;
                boolean hasPng = false;
                try {
                    ZipInputStream zis = new ZipInputStream(new FileInputStream(f));
                    ZipEntry e = zis.getNextEntry();
                    while (e != null) {
                        if ("pack.mcmeta".equals(e.getName()))
                            hasInfo = true;
                        if ("pack.png".equals(e.getName()))
                            hasPng = true;
                        zis.closeEntry();
                        e = zis.getNextEntry();
                    }
                    zis.close();
                } catch (IOException e) {
                    log.warning(String.format("Found .zip (%s) in resourcepacks-folder, but there was an exception while checking it! %s", f.getName(), e));
                }
                if (!hasInfo) {
                    log.warning(String.format("Found .zip (%s) in resourcepacks-folder, but it is missing a pack.mcmeta!!", f.getName()));
                    return false;
                }
                if (!hasPng) {
                    log.warning(String.format("Found .zip (%s) in resourcepacks-folder, but it is missing a pack icon!", f.getName()));
                    return false;
                }
                return true;
            }).toArray(File[]::new);
            if (!DISABLE_GEYSER_SUPPORT) {
                bedrockRes = Stream.of(bedrockRes).filter((f) -> {
                    boolean hasInfo = false;
                    boolean hasPng = false;
                    try {
                        ZipInputStream zis = new ZipInputStream(new FileInputStream(f));
                        ZipEntry e = zis.getNextEntry();
                        while (e != null) {
                            if ("manifest.json".equals(e.getName()))
                                hasInfo = true;
                            if ("pack_icon.png".equals(e.getName()))
                                hasPng = true;
                            zis.closeEntry();
                            e = zis.getNextEntry();
                        }
                        zis.close();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                    if (!hasInfo) {
                        log.warning(String.format("Found .zip (%s) in resourcepacks-folder, but it is missing a manifest!", f.getName()));
                        return false;
                    }
                    if (!hasPng) {
                        log.warning(String.format("Found .zip (%s) in resourcepacks-folder, but it is missing a pack icon!", f.getName()));
                        return false;
                    }
                    return true;
                }).toArray(File[]::new);
            }
        }
        //Pack size validation
        if(javaRes.length + 1 > Byte.MAX_VALUE)
            throw new IllegalStateException("Too many java resourcepacks! Got " + (javaRes.length + 1) + " (Max is 127)");
        java_infos = new RessourcepackInfoWrap[javaRes.length + 1];
        java_packs = new File[javaRes.length+1];
        java_packs[0] = rpackJava;
        System.arraycopy(javaRes, 0, java_packs, 1, javaRes.length);
        if(bedrockRes.length + 1 > Byte.MAX_VALUE)
            throw new IllegalStateException("Too many bedrock resourcepacks! Got " + (bedrockRes.length + 1) + " (Max is 127)");
        bedrock_infos = new RessourcepackInfoWrap[bedrockRes.length + 1];
        bedrock_packs = new File[bedrockRes.length+1];
        bedrock_packs[0] = rpackBedrock;
        System.arraycopy(bedrockRes, 0, bedrock_packs, 1, bedrockRes.length);
        //Uploading resourcepacks
        try {
            int i = 1;
            for (File ff : javaRes) { //Normal java resourcepacks
                File f = new File(cache.getAbsolutePath() + "/" + ff.getName());
                f.createNewFile();
                f.deleteOnExit();
                filesToDelete.add(f);
                Files.copy(ff, f);
                java_infos[i] = uploadResourcepack(f, getUUIDFromName(f.getName()), ff.getName(), false);
                i++;
            }
            {
                java_infos[0] = uploadResourcepack(rpackJava, generatedPackUUID, rpackJava.getName(), false);
            }
            if (!DISABLE_GEYSER_SUPPORT) {
                i = 1;
                for (File ff : bedrockRes) { //Normal bedrock resourcepacks
                    File f = new File(cache.getAbsolutePath() + "/" + ff.getName());
                    f.createNewFile();
                    f.deleteOnExit();
                    filesToDelete.add(f);
                    Files.copy(ff, f);
                    bedrock_infos[i] = uploadResourcepack(f, getUUIDFromName(f.getName()), ff.getName(), true);
                    i++;
                }
                {
                    bedrock_infos[0] = uploadResourcepack(rpackBedrock, generatedPackUUID, rpackBedrock.getName(), true);
                }
            }
//            if (enableGeyser) { //Generate bedrock item mappings
//                { //TODO add bedrock support
//                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
//                    DataOutputStream dos = new DataOutputStream(baos);
//
//                    final Multimap<Material, Object[]> entries = HashMultimap.create();
//                    item_container.getParsedItems().forEach((a, b) -> {
//                        entries.put(b.getMat(), new Object[]{b.getDataName(), b.getIndex(), Util.getWidth(b.getImageFile())});
//                    });
//                    var m = entries.asMap();
//                    dos.writeShort(m.size());
//                    m.forEach((a, b) -> {
//                        String nam = a.getKey().toString();
//                        try {
//                            dos.writeShort(nam.length());
//                            dos.write(nam.getBytes());
//                            dos.writeShort(b.size());
//                            b.forEach((c) -> {
//                                try {
//                                    String cinam = (String) c[0];
//                                    dos.writeShort(cinam.length());
//                                    dos.write(cinam.getBytes());
//                                    dos.writeInt((int) c[1]);
//                                    dos.writeInt((int) c[2]);
//                                    dos.writeByte(4);
//                                } catch (IOException e) {
//                                }
//                            });
//                        } catch (IOException e) {
//                        }
//                    });
//                    byte[] mapData = baos.toByteArray();
//                    bedrock_packs_MAP = mapData;
//                    					GeyserConnectionUtils.injectMappings(mapData);
//                }
//            }
        } catch (Exception e1) {
            log.warning("Failed to load resourcepacks!" +" " + e1);
        }

        loadTimings.add(Map.entry("pack uploading", System.nanoTime()));
        writeDatapackData();
        identifierStream = item_container.getParsedItems().keySet().parallelStream().map((a) -> Identifier.fromNamespaceAndPath(a.namespace(), a.getKey())).toList();
        loadTimings.add(Map.entry("datapack write", System.nanoTime()));
        if (printTimings)
            printTimings();
        if (!UPLOADSCRIPT.isEmpty())
            try {
                Runtime.getRuntime().exec(new String[]{UPLOADSCRIPT});
            } catch (IOException e) {
                log.warning(String.format("Failed to execute script '%s'! %s", UPLOADSCRIPT, e));
            }
        //Register recipes
        item_container.recipify();
        item_container.geyserfy();
        if(GEYSER_UTILS != null) {
            GEYSER_UTILS.reload(item_container.getGeyserCustomItemMappings(), bedrock_packs, init);
        }
        //Mark as enabled
        this.enabled = true;
        this.alreadyConfiguredGeyser = false;
    }



    public void loadRecipes() {
        item_container.getRecipes().forEach((a, b) -> {
            Bukkit.removeRecipe(a);
            Bukkit.addRecipe(b.recipe());
        });
    }

    /**
     * Writes datapack data
     */
    public void writeDatapackData() {
        try {
//			log.info("Writing datapack with " + DATAPACK_WRITER.getFiles() + " files à " + DATAPACK_WRITER.getSize() + " namespaces!");
            DATAPACK_WRITER.build(GENERATED_DATAPACK_PATH);
        } catch (IOException e) {
            log.warning(String.format("Failed to write datapack! %s", e));
            e.printStackTrace();
        }
//		log.info("Reloading minecraft data...");
        DATAPACK_WRITER = null;
    }

    public void printTimings() {
        long last = 0;
        log.info("Timings:");
        long total = 0;
        for (var t : loadTimings) {
            log.info((t.getValue() - last) / 1000 + "µs " + t.getKey());
            if (last != 0)
                total += t.getValue() - last;
            last = t.getValue();
        }
        log.warning("Total: " + (total / 1000000) + "ms");
    }

//    public void prepareLimboWorld() {
//        if (LIMBO_WORLD != null)
//            return;
//        //Limbo World
//        //String.format("%s/%s/prw", Bukkit.getPluginsFolder().getName(), getDataFolder().getName())
//        LIMBO_WORLD = Bukkit.createWorld(WorldCreator.name("rpm_limbo").generator(new ChunkGenerator() {
//            @Override
//            public void generateBedrock(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
//                                        @NotNull ChunkData chunkData) {
//            }
//
//            @Override
//            public void generateCaves(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
//                                      @NotNull ChunkData chunkData) {
//            }
//
//            @Override
//            public void generateNoise(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
//                                      @NotNull ChunkData chunkData) {
//            }
//
//            @Override
//            public void generateSurface(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
//                                        @NotNull ChunkData chunkData) {
//            }
//
//            @Override
//            public BiomeProvider getDefaultBiomeProvider(@NotNull WorldInfo worldInfo) {
//                return new BiomeProvider() {
//                    final List<Biome> biomes = List.of(Biome.THE_END);
//
//                    @Override
//                    public @NotNull Biome getBiome(@NotNull WorldInfo worldInfo, int x, int y, int z) {
//                        return Biome.THE_END;
//                    }
//
//                    @Override
//                    public @NotNull List<Biome> getBiomes(@NotNull WorldInfo worldInfo) {
//                        return biomes;
//                    }
//                };
//            }
//        }));
////        LIMBO_WORLD.setSpawnFlags(false, false);
//        LIMBO_WORLD.setVoidDamageEnabled(false);
//        LIMBO_WORLD.setDifficulty(Difficulty.PEACEFUL);
//        LIMBO_WORLD.setViewDistance(2);
//        LIMBO_WORLD.setAutoSave(false);
//    }

    public void removeAllRessourcepacks() {
        if (java_packs == null)
            return;
        CustomItemEffect.INSTANCE.subscribed.clear();
        resource_packs.clear();
    }

    /**
     * Sends all managed resourcepacks to the given player, and optionally puts them into a limbo while loading.
     *
     * @param p the player
     */
    //----When called on a player, the function first tries to communicate to any proxy about the packs needed to download and (for bedrock) any item mappings.---
    //---Java players will have the function only be invoked once upon, after which it is important to call unlimbo on them.---
    //---Bedrock players will be reconnected to apply the packs if the plugin message is send.---
    //---Each loading player will have an entry in the loadingPlayers map while they are loading.---
    
    //Removed all state-changing code (eg. invisibility) to make the process more forgiving

    //Generally, resourcepacks are sent to the player in configuration phase, but on eg. reload, it would be game-phase
    public void sendRessourcePacksToPlayer(PlayerConnection p, boolean allowBlocking, boolean use_bedrockPacks) throws IllegalStateException {
        //		String uniquePlayerKey = getUniquePlayerKey(p.getName());
//        boolean bedrock = isBedrockPlayer(p);
//        boolean initConnection = !loadingPlayers.containsKey(p); //Always true for java players
//        if (!initConnection) { //The player initiated pack loading, but hasn't finished yet!
//            if (bedrock) { //The player is a bedrock player
//                //The bedrock player connected a second time now, so we consider it having loaded
//                unlimboPlayer(p, loadingPlayers.get(p), false);
//                return;
//            } else {
//                throw new IllegalStateException("Invoked method twice on player before they had the chance to load!");
//            }
//        }
//        var dat = new tempPlayerDat(new int[]{java_infos.length}, loadMessage, p.playerListName());
//        loadingPlayers.put(p, dat);
        //Sending metadata to (potential) proxy
//    	boolean bedrock = false;
//        Bukkit.getScheduler().runTaskLater(that, () -> { //Run a tick after, since plugin messaging does not work immediately!
//            if (bedrock)
//                GeyserConnectionUtilsImpl.injectMappings(bedrock_packs_MAP, 0);
////            if (initConnection) //Always true for java players
//
//        }, 2);//TODO testing, 0&1 ticks are too few->guaranteed rejection of first plugin message?
//        updateVelocityResourcepacks(p, false); //Since the player is here, update the list of resourcepacks. Include mappings if it's a bedrock player
        //Handle pack loading
        String host = getHost(p);
//        log.info("SENDING RP PACKS " + use_bedrockPacks);
        //TODO idea: proxy will try to connect the geyser player to the rpm server, rpm server will
        //TODO  send rps (and mappings), proxy player declines rps since they cannot be loaded anymore,
        //TODO ->autoreconnects bedrock player with intended rps, checks rps, rp load succeeds-> bedrockplayer joins
//        if(isGeyserPlayer) //TODO send mappings before resourcepacks.
//            sendMappings();
        final var infos = use_bedrockPacks ? bedrock_infos : java_infos;
//        if (!bedrock) {
            if (infos.length != 0) {
//                    var first = packs[0].toRessourcepackInfo(host);
                ResourcePackInfo[] other = new ResourcePackInfo[infos.length];
                for (int i = 0; i < infos.length; i++)
                    other[i] = infos[i].toRessourcepackInfo(host);
                sendRessourcePacks(p, other, allowBlocking);
//                    p.sendResourcePacks(first, other);
//                    limboPlayer(p/*, LIMBO_WITH_PACKETBLOCK, LIMBO_WITH_WORLD*/);
            }
//        } else { //Only do limboing and resourcepack-sending when geyser is present. If not, the proxy will handle pack loading
//            //Bedrock players are handled explicitly in the joinEvent (in PLAY-phase)
////                limboPlayer(p/*, false, false*/);
////                Bukkit.getScheduler().runTaskLater(that, () -> GeyserConnectionUtilsImpl.sendResourcePacks2BedrockPlayer(p, Bukkit.getPort(), packs), 1);
//        }
    }


    public void sendRessourcePacks(PlayerConnection connection, ResourcePackInfo[] infos, boolean block) {
        //TODO
    	switch (connection) {
    	case PlayerConfigurationConnection con: { //Preferred time, will sent packs in configuration phase
    		final var future = new CompletableFuture<Void>();
            final Consumer<String> callback = (string)-> {
                if(string != null)
                    con.disconnect(Component.text(string).color(NamedTextColor.RED).append(Component.text(" (ConfigConnection)")));
            };
//    		log.warning("DEBUG: " + con.getProfile().getName() + " send packs using configuration connection");
			con.getAudience().sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(Set.of(infos))
		    		  .callback(getCallback(future, callback, (uuid)->{
                          for(final var i : infos)
                              if(i.id().equals(uuid))
                                  return String.format("%s(#%s)", i.uri(), i.hash());
                          throw new IllegalStateException();
                      }))
		    		  .replace(false)
		    		  .required(true)
		    		  .prompt(Component.text(Messages.RESOURCEPACK_PROMPT))
		    		  .build());
            if(block)
                try {future.get();} catch (ExecutionException | InterruptedException e) {throw new RuntimeException(e);}
            break;
		}
    	case PlayerGameConnection con: { //Fallback, sends packs in game
            final var future = new CompletableFuture<Void>();
            final Consumer<String> callback = (string)-> {
                if(string != null)
                    con.getPlayer().kick(Component.text(string).color(NamedTextColor.RED).append(Component.text(" (GameConnection)")),
                            Cause.RESOURCE_PACK_REJECTION);
            };
//    		log.warning("DEBUG: " + con.getPlayer().getName() + " send packs using game connection");
    		con.getPlayer().sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(Set.of(infos))
		    		  .callback(getCallback(future, callback, (uuid)->{
                          for(final var i : infos)
                              if(i.id().equals(uuid))
                                  return String.format("%s(#%s)", i.uri(), i.hash());
                          throw new IllegalStateException();
                      }))
		    		  .replace(false)
		    		  .required(true)
		    		  .prompt(Component.text(Messages.RESOURCEPACK_PROMPT))
		    		  .build());
		      break;
		}
		default:
			throw new IllegalArgumentException("Unexpected value: " + connection);
		}
    }
    
    private static ResourcePackCallback getCallback(final CompletableFuture<Void> future, Consumer<String> callback, Function<UUID, String> packName) {
    	return (UUID uuid, ResourcePackStatus status, Audience audience)->{
    		switch (status) {
	    		case INVALID_URL: {
                    callback.accept(Messages.CLIENT_FAILED_URI_PACK.formatted(packName.apply(uuid)));
                    future.complete(null);
	              return;
	          }
	          case FAILED_DOWNLOAD: {
                  callback.accept(Messages.CLIENT_FAILED_DOWNLOAD_PACK.formatted(packName.apply(uuid)));
                  future.complete(null);
	              return;
	          }
	          case FAILED_RELOAD: {
                  callback.accept(Messages.CLIENT_FAILED_PACK.formatted(packName.apply(uuid)));
                  future.complete(null);
	          }
	          case DISCARDED:
	          case DECLINED: {
                  callback.accept(Messages.CLIENT_DECLINED_PACK.formatted(packName.apply(uuid)));
                  future.complete(null);
	              return;
	          }
	          case SUCCESSFULLY_LOADED: {
                  callback.accept(null);
                  future.complete(null);
	              return;
	          }
	          case ACCEPTED: {
	              return;
	          }
	          case DOWNLOADED: {

              }
			}
    	};
    }

    //Sends bedrock mappings
    public void sendPluginMessage(Player connection) {
        final var mappings = item_container.getSerializedGeyserCustomItemMappings();
        final var packSiz = RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE*bedrock_infos.length+1;
        final var bedrockPacks = new byte[packSiz+mappings.length];
        bedrockPacks[0] = (byte) bedrock_infos.length;
        for(int i = 0; i < bedrock_infos.length; i++) {
            System.arraycopy(bedrock_infos[i].getMatchr().getBytes(), 0, bedrockPacks, 1+i*RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
        }
        System.arraycopy(mappings, 0, bedrockPacks, packSiz, mappings.length);
        connection.sendPluginMessage(this, RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER, bedrockPacks);
        connection.getConnection().sendPluginMessage(this, RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER, bedrockPacks);
//        log.info("LISTENING " + connection.getListeningPluginChannels());
//        log.info("Sent plugin message! V3 " + RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER);
        alreadyConfiguredGeyser = true;
    }

//    @EventHandler
//    public void eventTest(PlayerToggleSneakEvent event) {
//        sendPluginMessage(event.getPlayer());
//    }


//    //Called when the player is a bedrock player
//    @Override
//    public void onPluginMessageReceived(@NotNull String channel, @NotNull PlayerConnection connection, byte @NotNull [] message) {
//        if(!enabled)
//            return;
//        log.info("Received plugin message!! " + channel + " " + connection);
//        log.info(""+connection.getClass());
//        if (!channel.equals(RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER)) {
//            return;
//        }
//        if(connection instanceof PlayerCommonConnection cc)
//            sendPluginMessage(cc);
//    }

//    @Override
//    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, byte @NotNull [] message) {
//        //Do nothing
//    }











    //    //Sends an information message to the (maybe not present) velocity proxy, telling what player will need to access what packs
//    //The sent byte array will have following format:
//    //[byte java_resourcepacks_count]+[java_resourcepacks_count times the mtchr of size RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE ]
//    //+[byte bedrock_resourcepacks_count]+[bedrock_resourcepacks_count times the mtchr of size RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE ]
//    //(if includeMapping=true)+[bedrock_packs_MAP]
//    public void updateVelocityResourcepacks(PlayerCommonConnection p, boolean includeMapping) {
//        var a = RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE * (java_infos.length + bedrock_infos.length);
//        byte[] res = new byte[2 + a + (includeMapping ? bedrock_packs_MAP.length : 0)];
//        int cntr = 0;
//        res[0] = (byte) (java_infos.length);
//        cntr++;
//        for (RessourcepackInfoWrap javaInfo : java_infos) {
//            System.arraycopy(javaInfo.getMatchr().getBytes(), 0, res, cntr, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
//            cntr += RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
//        }
//        res[cntr] = (byte) (bedrock_infos.length);
//        cntr++;
//        for (RessourcepackInfoWrap bedrockInfo : bedrock_infos) {
//            System.arraycopy(bedrockInfo.getMatchr().getBytes(), 0, res, cntr, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
//            cntr += RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
//        }
//        if (includeMapping)
//            System.arraycopy(bedrock_packs_MAP, 0, res, cntr, bedrock_packs_MAP.length);
//        p.sendPluginMessage(this, RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER, res);
//    }
    AtomicBoolean loading = new AtomicBoolean();
    @EventHandler(ignoreCancelled = true)
    public synchronized void onWorldLoadEvent(WorldLoadEvent event) {
        if (!isFirstLoad())
            return;
        if (loading.getAcquire())
            return;
        {
            loading.setRelease(true);
            if (isFirstLoad()) {
                try {
                    reload();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                setLoad();
            }
            loading.setRelease(false);
        }
    }
    @EventHandler(ignoreCancelled = true)
    public void onServerResourcesReloadedEvent(ServerResourcesReloadedEvent event) throws IOException {
        if(!isManagerEnabled())
            return;
        if(datareload)
            return;
//        Bukkit.broadcast(Component.text("RELOAD EVENT"));
        reload();
    }

    //RECIPE FIXING########################################
    @EventHandler(ignoreCancelled = true)
    public void onPlayerTradeEvent(PlayerTradeEvent event) {
        if (!isManagerEnabled())
            return;
        if (event.getPlayer().getOpenInventory() instanceof MerchantView view) {
            var c = view.getTopInventory().getContents();
            if (CustomItemContainer.isCustomItem(c[0]) || CustomItemContainer.isCustomItem(c[1]))
                event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBrewingStartEvent(BrewingStartEvent event) {
        if (!isManagerEnabled())
            return;
        if (CustomItemContainer.isCustomItem(event.getSource()))
            event.setBrewingTime(Integer.MAX_VALUE);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBrewingStandFuelEvent(BrewingStandFuelEvent event) {
        if (!isManagerEnabled())
            return;
        if (CustomItemContainer.isCustomItem(event.getFuel()))
            event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCartographyItemEvent(CartographyItemEvent event) {
        if (!isManagerEnabled())
            return;
        var inv = event.getInventory();
        if (CustomItemContainer.isCustomItem(event.getCurrentItem()))
            event.setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrepareSmithingEvent(PrepareSmithingEvent event) {
        if (!isManagerEnabled())
            return;
        var inv = event.getInventory();
        if (CustomItemContainer.isCustomItem(event.getInventory().getInputMineral()))
            event.setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCampfireStartEvent(CampfireStartEvent event) { //TODO see if this causes any bugs....
        if (!isManagerEnabled())
            return;
        if (CustomItemContainer.isCustomItem(event.getSource()))
            event.setTotalCookTime(Integer.MAX_VALUE);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFurnaceStartSmeltEvent(FurnaceStartSmeltEvent event) { //TODO see if this causes any bugs....
        if (!isManagerEnabled())
            return;
        if (CustomItemContainer.isCustomItem(event.getSource()))
            event.setTotalCookTime(Integer.MAX_VALUE);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFurnaceBurnEvent(FurnaceBurnEvent event) { //TODO see if this causes any bugs....
        if (!isManagerEnabled())
            return;
        if (CustomItemContainer.isCustomItem(event.getFuel()))
            event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrepareAnvilEvent(PrepareAnvilEvent event) {
        if (!isManagerEnabled())
            return;
        var inv = event.getInventory();
        if ((inv.getFirstItem() == null) || (inv.getSecondItem() == null))
            return;
        var cif = item_container.getCustomItem(inv.getFirstItem());
        var cis = item_container.getCustomItem(inv.getSecondItem());
        if (cif != cis)
            event.setResult(null);
    }

    //PrepareResultEvent is never called?!?
    @EventHandler(ignoreCancelled = true)
    public void onPrepareItemCraftEvent(PrepareItemCraftEvent event) { //TODO see if this causes any bugs....
        if (!isManagerEnabled())
            return;
        var contents = event.getInventory().getMatrix();
        var cleansed = new ItemStack[contents.length];
        int index = -1;
        boolean containsCustomItems = false;
        for (var d : contents) { //For every ingreedient
            index++;
            if (d == null)
                continue;
            var ci = item_container.getCustomItem(d);
            if (ci != null) {
                cleansed[index] = ci.getItem();
                containsCustomItems = true;
            } else {
                cleansed[index] = new ItemStack(d.getType());
            }
        }
        if (event.getRecipe() != null) {
            boolean isCustomRecipe = CustomItemContainer.isCustomItem(event.getRecipe().getResult());
            if (containsCustomItems && !isCustomRecipe) {
                event.getInventory().setResult(ItemStack.empty());
            }
        }
        var cast = cleansed; //If size of grid does not fit
        if (cleansed.length == 4) {
            cast = new ItemStack[9];
            cast[0] = cleansed[0];
            cast[1] = cleansed[0];
            cast[3] = cleansed[0];
            cast[4] = cleansed[0];
        }
        var recipe = Bukkit.getCraftingRecipe(cast, event.getInventory().getLocation().getWorld());
        if (recipe != null) {
            var res = recipe.getResult();
            if (CustomItemContainer.isCustomItem(res))
                event.getInventory().setResult(res);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onCraftItemEvent(CraftItemEvent event) {
        if (!isManagerEnabled())
            return;
        var contents = event.getInventory().getMatrix();
        var key = Util.getKey(event.getRecipe());
        var crd = item_container.getRecipes().get(key);
        if (crd != null) {
            var processors = crd.processors();
            var replaceContent = new ItemStack[contents.length];
            var player = event.getViewers().size() == 0 ? null : event.getViewers().get(0) instanceof Player p ? p : null;
            for (int i = 0; i < contents.length; i++) {
                if (contents[i] == null)
                    continue;
                ItemStack is = null;
                for (var pr : processors) {
                    is = pr.accept(contents[i], is, crd, player, item_container);
                }
//				System.err.println(is);
                replaceContent[i] = is == null ? null : new ItemStack(is);
            }
//			Bukkit.getScheduler().runTaskLater(that, (a)->{
//				var inv = event.getInventory();
//				var m = inv.getMatrix();
////				for(int i = 0; i < replaceContent.length; i++) {
////					if(replaceContent[i] != null)
////						m[i] = replaceContent[i];
////                }
////				System.out.println(Arrays.toString(m) + " " + Arrays.toString(replaceContent));
//				inv.setMatrix(m);
//			}, 0);
//			event.getInventory().setMatrix(replaceContent);
//			if(event.getCurrentItem() == null)
//				event.setCurrentItem(event.getRecipe().getResult());
        }
    }

    //CUSTOM ITEM VIEWER##########################################

    //Those two are, as for now, all subclasses of InventoryInteractEvent
    @EventHandler(ignoreCancelled = true)
    public void onInventoryClickEvent(InventoryClickEvent event) {
        if (!isManagerEnabled())
            return;
        sites.handleClick(event, this);
    }
    @EventHandler(ignoreCancelled = true)
    public void onInventoryDragEvent(InventoryDragEvent event) {
        if (!isManagerEnabled())
            return;
        sites.handleClick(event, this);
    }

    //ITEM FIXING##########################################

//    @EventHandler(ignoreCancelled = true)
//    public void onPlayerDropItemEvent(PlayerDropItemEvent event) {
//        if (!isManagerEnabled())
//            return;
//        var p = event.getItemDrop().getItemStack();
//        ItemStack a = fixItem(p, event.getPlayer());
//        if (!a.equals(p))
//            event.getItemDrop().setItemStack(a);
//    }

//    @EventHandler(ignoreCancelled = true)
//    public void onPlayerInteractEvent(PlayerInteractEvent event) {
//        if (!isManagerEnabled())
//            return;
//        var p = event.getPlayer().getEquipment().getItemInMainHand();
//        ItemStack s = fixItem(p, event.getPlayer());
//        if (!s.equals(p))
//            event.getPlayer().getEquipment().setItemInMainHand(s);
//
//    }
//
//    @EventHandler(ignoreCancelled = true)
//    public void onPlayerInventorySlotChangeEvent(PlayerInventorySlotChangeEvent event) {
//        if (!isManagerEnabled())
//            return;
//        //		event.getPlayer().sendMessage(Component.text("test"));
//        var p = event.getNewItemStack();
//        ItemStack a = fixItem(p, event.getPlayer());
//        if (!a.equals(p))
//            event.getPlayer().getInventory().setItem(event.getSlot(), a);
//    }
//
//    @EventHandler(ignoreCancelled = true)
//    public void onPlayerItemHeldEvent(PlayerItemHeldEvent event) {
//        if (!isManagerEnabled())
//            return;
//        ItemStack c = event.getPlayer().getInventory().getItem(event.getNewSlot());
//        ItemStack a = fixItem(c, event.getPlayer());
//        if (a != c)
//            event.getPlayer().getInventory().setItem(event.getNewSlot(), a);
//    }

    //RESOURCEPACK SENDING##############################################

    //Old-school join event
  @EventHandler
  public void onPlayerJoinEvent(PlayerJoinEvent event) {
      if (!isManagerEnabled())
          return;
      if(!alreadyConfiguredGeyser)
        sendPluginMessage(event.getPlayer());
//      var p = event.getPlayer();
//      sendRessourcePacksToPlayer(p, event.joinMessage());
//      updatePackStatus(p, loadingPlayers.get(p));
//      //First after loading resourcepacks!
//      event.joinMessage(null);
  }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAsyncPlayerConnectionConfigureEvent(AsyncPlayerConnectionConfigureEvent event) {
        if (!isManagerEnabled())
            return;
        final var connection = event.getConnection();
        if(GEYSER_UTILS != null) //Do not send resourcepacks if geyser is locally installed and player is bedrock
            if(GEYSER_UTILS.isGeyserPlayer(connection))
                return;
        sendRessourcePacksToPlayer(connection, true, false);
    }

//	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
//	public void onPlayerJoinEvent(PlayerJoinEvent event) {
//	    if (!isManagerEnabled())
//	        return;
////	    if(isBedrockPlayer(event.getPlayer().getConnection()))
////	    	Bukkit.getScheduler().runTaskLater(that, () -> GeyserConnectionUtilsImpl.sendResourcePacks2BedrockPlayer(event.getPlayer(), Bukkit.getPort(), bedrock_infos), 1);
//	}

    public static class Messages {
//    public static String PLAYER_DATA_DESERIALIZE_FAIL = "Failed to deserialize player data! %s";
//        public static String PLAYER_DATA_SERIALIZE_FAIL = "Failed to serialize player data! %s";
//        public static String INGAME_INVALID_ITEM = "Unknown custom item with tags %s!";
//    public static String CLIENT_RELOADING_PACKS = "Reloading Resssources!";

        public static String CLIENT_DECLINED_PACK = "You need to allow the resourcepack to play on this server! (%s)\n Check the Server-info and set to either 'Prompt' or 'Enabled'.";
        public static String CLIENT_FAILED_PACK = "Failed to reload '%s'! Try rejoining, or report to admin.";
        public static String CLIENT_FAILED_URI_PACK = "Invalid uri '%s'! Try rejoining, or report to admin.";
        public static String CLIENT_FAILED_DOWNLOAD_PACK = "Failed to download '%s'! Try rejoining, or report to admin.";
        public static String COMMAND_FAILED_RELOAD = "Failed to reload!";
        public static String COMMAND_PLAYERS_ONLY = "Only players can execute this command!";
        public static String COMMAND_NO_ITEMS = "No items registered!";
        public static String RESOURCEPACK_PROMPT = "Download required resourcepacks";
        public static String NOT_ENABLED = "Not enabled.";
    }

//    public static class tempPlayerDat/*(int[] rp, Component joinMessage, Component titlt)*/ {
//    	int rp = 0;
//    }

    //	@EventHandler
    //	public void onBlockBreakEvent(BlockBreakEvent event) {
    //		var p = event.getPlayer().getEquipment().getItemInMainHand();
    //		ItemStack s = fixItem(p, event.getPlayer(), event, true);
    //		if(!s.equals(p))
    //			event.getPlayer().getEquipment().setItemInMainHand(s);
    //	}
    //	@EventHandler
    //	public void onPlayerItemConsumeEvent(PlayerItemConsumeEvent event) {
    //		{
    //			var p = event.getItem();
    //			ItemStack s = fixItem(p, event.getPlayer(), event, true);
    //			if(!p.equals(s))
    //				event.setItem(s);
    //		}
    //		{
    //			var p = event.getReplacement();
    //			if(p != null) {
    //				ItemStack s = fixItem(p, event.getPlayer(), event, true);
    //				if(!p.equals(s))
    //					event.setReplacement(new ItemStack(Material.STONE));
    //			}
    //		}
    //	}
    //	@EventHandler
    //	public void onEntityDamageByEntityEvent(EntityDamageByEntityEvent event) {
    //		if(!(event.getDamager() instanceof HumanEntity))
    //			return;
    //		HumanEntity e = (HumanEntity) event.getDamager();
    //		var p = e.getEquipment().getItemInMainHand();
    //		ItemStack s = fixItem(p, e);
    //		if(!s.equals(p))
    //			e.getEquipment().setItemInMainHand(s);
    //	}
    //	@EventHandler
    //	public void onEntityPickupItemEvent(EntityPickupItemEvent event) {
    //		var p = event.getItem().getItemStack();
    //		ItemStack a = fixItem(p, event.getEntity());
    //		if(!a.equals(p))
    //			event.getItem().setItemStack(a);
    //
    //	}
//	@EventHandler
//	public void onPrepareItemEnchantEvent(PrepareItemEnchantEvent event) {
//		if(!isManagerEnabled())
//			return;
//		if (item_container.isItemIngredient(event.getItem())) {
//			event.setCancelled(true);
//		}
//	}


}
