package io.github.kartoffell.minecraft.rpm;

import io.github.kartoffell.minecraft.rpm.PackLoader.NotAnPackException;
import io.github.kartoffell.minecraft.rpm.PackLoader.ParseError;
import io.github.kartoffell.minecraft.rpm.PackLoader.errorHandler;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.google.common.io.Files;
import com.google.gson.JsonSyntaxException;
import io.github.kartoffell.minecraft.rpm.misc.DataPackWriter;
import io.github.kartoffell.minecraft.rpm.packaccess.PackAccess;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.util.ReferenceCountUtil;
import io.papermc.paper.connection.PlayerCommonConnection;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.connection.PlayerConnection;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.event.connection.configuration.PlayerConnectionInitialConfigureEvent;
import io.papermc.paper.event.player.CartographyItemEvent;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import io.papermc.paper.event.player.PlayerTradeEvent;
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
import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BrewingStartEvent;
import org.bukkit.event.block.CampfireStartEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.event.player.PlayerKickEvent.Cause;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.MerchantView;
import org.bukkit.persistence.PersistentDataAdapterContext;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.io.*;
import java.lang.System.Logger.Level;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@SuppressWarnings("unused")
public class Main extends JavaPlugin implements Listener, RessourcePackManagerApi {

    public static final PersistentDataType<Byte, GameMode> GAMEMODE = new PersistentDataType<Byte, GameMode>() {

        @Override
        public @NotNull GameMode fromPrimitive(Byte primitive,
                                               @NotNull PersistentDataAdapterContext context) {
            switch (primitive) {
                case 0: {
                    return GameMode.SURVIVAL;
                }
                case 1: {
                    return GameMode.ADVENTURE;
                }
                case 2: {
                    return GameMode.CREATIVE;
                }
                case 3: {
                    return GameMode.SPECTATOR;
                }
            }
            throw new IllegalStateException("Illegal value: " + primitive);
        }

        @Override
        public @NotNull Class<GameMode> getComplexType() {
            return GameMode.class;
        }

        @Override
        public @NotNull Class<Byte> getPrimitiveType() {
            return Byte.class;
        }

        @Override
        public Byte toPrimitive(@NotNull GameMode complex,
                                @NotNull PersistentDataAdapterContext context) {
            switch (complex) {
                case SURVIVAL: {
                    return 0;
                }
                case ADVENTURE: {
                    return 1;
                }
                case CREATIVE: {
                    return 2;
                }
                case SPECTATOR: {
                    return 3;
                }
            }
            throw new IllegalStateException("Illegal value: " + context);
        }

    };
    public static final PersistentDataType<byte[], Location> LOCATION = new PersistentDataType<byte[], Location>() {

        @Override
        public @NotNull Location fromPrimitive(byte @NotNull [] primitive,
                                               @NotNull PersistentDataAdapterContext context) {
            var bb = ByteBuffer.wrap(primitive);
            double x = bb.getDouble(0);
            double y = bb.getDouble(8);
            double z = bb.getDouble(16);
            float pitch = bb.getFloat(24);
            float yaw = bb.getFloat(28);
            var world = primitive.length == 32 ? null : Bukkit.getWorld(new String(primitive, 32, primitive.length - 32));
            return new Location(world, x, y, z, yaw, pitch);
        }

        @Override
        public @NotNull Class<Location> getComplexType() {
            return Location.class;
        }

        @Override
        public @NotNull Class<byte[]> getPrimitiveType() {
            return byte[].class;
        }

        @Override
        public byte @NotNull [] toPrimitive(@NotNull Location complex,
                                            @NotNull PersistentDataAdapterContext context) {
            var name = (complex.getWorld() == null ? new byte[0] : complex.getWorld().getName().getBytes());
            ByteBuffer bb = ByteBuffer.allocate(8 * 3 + 4 * 2 + name.length);
            bb.putDouble(0, complex.x());
            bb.putDouble(8, complex.y());
            bb.putDouble(16, complex.z());
            bb.putFloat(24, complex.getPitch());
            bb.putFloat(28, complex.getYaw());
            bb.put(32, name);
            return bb.array();
            //			return new Double[] {complex.x(), complex.y(), complex.z(), (double) complex.getPitch(), (double) complex.getYaw()};
        }

    };
    public static final PersistentDataType<byte[], Vector> VECTOR = new PersistentDataType<byte[], Vector>() {

        @Override
        public @NotNull Vector fromPrimitive(byte @NotNull [] primitive,
                                             @NotNull PersistentDataAdapterContext context) {
            var bb = ByteBuffer.wrap(primitive);
            double x = bb.getDouble(0);
            double y = bb.getDouble(8);
            double z = bb.getDouble(16);
            return new Vector(x, y, z);
        }

        @Override
        public @NotNull Class<Vector> getComplexType() {
            return Vector.class;
        }

        @Override
        public @NotNull Class<byte[]> getPrimitiveType() {
            return byte[].class;
        }

        @Override
        public byte @NotNull [] toPrimitive(@NotNull Vector complex,
                                            @NotNull PersistentDataAdapterContext context) {
            ByteBuffer bb = ByteBuffer.allocate(8 * 3);
            bb.putDouble(0, complex.getX());
            bb.putDouble(8, complex.getY());
            bb.putDouble(16, complex.getZ());
            return bb.array();
        }

    };
    public static Main that;
    public static File location;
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
    public byte[] bedrock_packs_MAP = null; //Item mapping comprimized data
    //Configuration
    public boolean DO_PACK_VALIDATION = false;
    public String UPLOADSCRIPT = "";
    public boolean HOSTRESOURCEPACKS = true;
    public List<Identifier> identifierStream; //Used by the give command
    //Netty connection for pack hosting
    public ChannelInboundHandlerAdapter inbound_channelhandler_acceptor = new RessourcepackConnectionUtil((matchr) -> resource_packs.get(matchr));
//    public ChannelHandler inbound_channelhandler_block = new ChannelInboundHandlerAdapter_BLOCK();
    public List<Map.Entry<String, Long>> loadTimings = new ArrayList<>();
    public String PROPERTY_LOADED = "mc_rpm_loaded";
    public Sites sites;
    public List<File> filesToDelete = new ArrayList<>();
    //State
    boolean enabled = false;
    boolean datareload = false;
//    private boolean LIMBO_WITH_WORLD = true; //Only affects java players
//    private boolean LIMBO_WITH_PACKETBLOCK = true; //Only affects java players
    //Private Members
    private boolean enableGeyser = true;
    private UUID generatedPackUUID;
    private boolean geyserPresent = true;
    private @Nullable World LIMBO_WORLD;
//    private HashMap<Player, tempPlayerDat> loadingPlayers = new HashMap<>();
    private Channel serverChannel;
    private short SESSIONID = 0;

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

    @Override
    public void reload() throws IOException {
        List<String> paths = new ArrayList<>();
        Bukkit.getDatapackManager().getEnabledPacks().forEach((a) -> {
            var d = a.getName().split("/", 2);
            if (d.length == 2)
                paths.add(d[1]);
        });
        var str = getDatapackFolder();
        var pts = paths.stream().map((a) -> Path.of(str, a));
        loadCustomData(false, pts);
        Bukkit.getOnlinePlayers().forEach((a) -> {
            sendRessourcePacksToPlayer(a.getConnection(), null);
        });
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
            log.info(Messages.UNREGISTERED_NETTY_HANDLER);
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
        if (enableGeyser) {
            GeyserConnectionUtilsImpl.uninit(); //Close geyser
        }
    }

    @Override
    public void onEnable() {
        //Basic static fields
        log = getLogger();
        Main.that = this;
        Main.location = getFile();
        //Loading config
        reloadConfig();
        {
            try {
                var config = getConfig();
                HOSTRESOURCEPACKS = config.getBoolean("hostResourcepacks", true);
                UPLOADSCRIPT = config.getString("uploadScript", "");
                DO_PACK_VALIDATION = config.getBoolean("doPackValidation", false);
//                LIMBO_WITH_WORLD = config.getBoolean("limboWithWorld", true); //Only affects java players
//                LIMBO_WITH_PACKETBLOCK = config.getBoolean("limboWithPacketblock", true); //Only affects java players
                generatedPackUUID = UUID.fromString(config.getString("generatedPackUUID", UUID.randomUUID().toString()));
            } catch (Exception e) {
                log.warning(String.format(Messages.CONFIG_LOAD_FAIL, e));
                e.printStackTrace();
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
                log.warning(String.format(Messages.MESSAGE_LOAD_FAIL, e));
                e.printStackTrace();
            }
        }
        //Registration
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(CustomItemEffect.INSTANCE = new CustomItemEffect(), this);
        getServer().getMessenger().registerOutgoingPluginChannel(this, RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER);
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
                    log.info(Messages.REGISTERED_NETTY_HANDLER);
                }
            } catch (NoSuchFieldException | IllegalArgumentException | IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        //Geyser connection
        if (enableGeyser) {
            Plugin geyser = getServer().getPluginManager().getPlugin("Geyser-Spigot"); //Check if plugin is loaded and ready.
            geyserPresent = GeyserConnectionUtilsImpl.init(geyser != null, this);
        }
        //Register commands
        PluginCommands.register(this);
        Bukkit.reloadData(); //Reload commands
        log.info(Messages.REGISTERED_COMMANDS);
        
    }

    public void setLoad() {
        System.setProperty(PROPERTY_LOADED, "nuggets");
    }

    public boolean isFirstLoad() {
        return System.getProperty(PROPERTY_LOADED) == null;
    }

    public String getDatapackFolder() {
        return Bukkit.getWorlds().get(0).getName() + "/datapacks";
    }

    public void loadPacks(Stream<Path> pcks, File configFile, File rpackJava, File rpackBedrock, CustomItemContainer item_container, CustomSoundContainer sound_container, CustomBlockContainer block_container, errorHandler errors, Consumer<Runnable> executionFactory) throws IOException {
        pcks = pcks.parallel();
        File assetsf = new File(configFile.getAbsolutePath() + "/assets"); //Folder for assets
        assetsf.mkdir();
//		File packsf = new File(rsrc.getAbsolutePath()+"/packs"); //Folder for packs
//		packsf.mkdir();
        HashMap<String, PackAccess> ps = new HashMap<>();
        List<PackAccess> dependencyFlow = new ArrayList<>(ps.values());
        pcks.forEach((pck) -> {
            try {
                PackAccess pacc = PackLoader.getPackAccess(pck);
                ps.put(pacc.getNamespace(), pacc);
                loadTimings.add(Map.entry("init pack " + pacc.getDescriptiveName(), System.nanoTime()));
            } catch (NotAnPackException e) {
                //Print nothing
            } catch (ParseError e) {
                log.warning(String.format(Messages.FAILED_LOAD_PACK_FROM_FILE_ERROR, pck, e));
            } catch (Exception e) {
                log.warning(String.format(Messages.FAILED_LOAD_PACK_FROM_FILE, pck, e));
                e.printStackTrace();
            }
        });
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
                        errors.of(ad).add(new ParseError(String.format(Messages.MISSING_DEPENDENCY, s), ad, null));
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
                        err.add(new ParseError(String.format(Messages.MISSING_DEPENDENCY_2, Arrays.toString(sss.getDependencies())), sss, null));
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
            log.info(String.format(Messages.LOADED_PACK, pacc.getDescriptiveName(), errors.count()));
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
                    jrw.addCustomItemTexture(b.getType(), b.getDataName(), b.getImageFile(), b.getModelFile() == null ? null : new String(b.getModelFile(), StandardCharsets.UTF_8), null);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            sound_container.getSounds().forEach((a) -> {
                try {
                    jrw.addCustomSound(a.getDataName(), a.getCategory(), a.getOgg());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            block_container.getBlocks().forEach((a) -> {
                try {
                    a.applyModel(jrw.addCustomBlock(a.getDataName(), a.getPng(), a.getModel(), a.cbm));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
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
                    log.warning(String.format(Messages.FAILED_MUTATE_MANIFEST, e));
                }
            byte[] manifestBytes = java.nio.file.Files.readAllBytes(manifest.toPath());

            BedrockResourcepackWriter brw = new BedrockResourcepackWriter(rpackBedrock, manifestBytes, manifestBytes);
            item_container.getParsedItems().forEach((a, b) -> {
                try {
                    if (b.getImageFile() != null) {
                        brw.addCustomItemTexture(b.getIndex(), b.getDataName(), b.getImageFile());
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            sound_container.getSounds().forEach((a) -> {
                try {
                    brw.addCustomSound(a.getDataName(), a.getCategory(), a.getOgg());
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
        byte[] nkey = RessourcepackConnectionUtil.generateKey(isbedrock);
        String path = new String(nkey);
        if (HOSTRESOURCEPACKS) {
            resource_packs.put(path, ByteBuffer.wrap(Files.toByteArray(f)));
        }
        return new RessourcepackInfoWrap(uuid, "", name, path);
    }

    /*
     * Returns replacement, same as input if nothing happens. Makes this item useless if no custom item is registered or cooldown is in use
     */
    public ItemStack fixItem(ItemStack item, Entity p/*/* Event actionType, boolean allowCooldownActivate*/) { //TODO add namespace to custom items so custom items governed by this plugin are distinct
        if (item == null)
            return item;
        if (item_container == null)
            return item;
        io.papermc.paper.datacomponent.item.@Nullable CustomModelData d = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (d != null) { //Is custom item
            List<String> s = d.strings();
            if (s != null) {
                int size = s.size();
                boolean needsReset = size == 3;
                if (s.size() >= 2) {
                    String[] name = s.get(0).split("/", 2);
                    String governor = s.get(1);
                    if (governor.equals(CustomItemContainer.defaultGovenor)) { //Its a custom item!################################
                        CustomItem i = item_container.getCustomItemByNameOrNull(new NamespacedKey(name[0], name[1]));
                        boolean isblocker = item_container.isBlocker(item);
                        if (i != null) {
                            if (needsReset)
                                return i.getItem().add(item.getAmount() - 1); //Resets item
//								if(i.getCIType() != CUSTOM_ITEM_TYPE.MUTABLE || isblocker) //Only MUTABLE objects should never be updated.
                            if (!item_container.isItemUptoDate(item)) { //Update
                                ItemStack nw = fixItem_getItemStack(item, i);
                                if (item.hasData(DataComponentTypes.CUSTOM_NAME))//keep name
                                    nw.setData(DataComponentTypes.CUSTOM_NAME, item.getData(DataComponentTypes.CUSTOM_NAME));
                                if (item.hasData(DataComponentTypes.ENCHANTMENTS)) //keep enchantments
                                    nw.setData(DataComponentTypes.ENCHANTMENTS, item.getData(DataComponentTypes.ENCHANTMENTS));
//										}//#####
                                nw.setAmount(item.getAmount());
                                return nw;
                            }
                        } else { //When item not found, block
                            return isblocker ? item : item_container.generateBlocked(item, String.format(Messages.INGAME_INVALID_ITEM, d.strings()));
                        }
                    }//################################################################################################################################
                }
            }
        }
        return item;
    }

    private static @NonNull ItemStack fixItem_getItemStack(ItemStack item, CustomItem i) {
        ItemStack nw = i.getItem(); //Item should have new update fixer
//										if(i.getCIType() == CUSTOM_ITEM_TYPE.PRODUCT) { //Products may be updated, but they should keep important info, like custom names and damage
        var mt = nw.getItemMeta();
        var mto = item.getItemMeta();
        if (mt instanceof org.bukkit.inventory.meta.Damageable && mto instanceof org.bukkit.inventory.meta.Damageable) {
            var mtd = (org.bukkit.inventory.meta.Damageable) mt;
            var mtod = (org.bukkit.inventory.meta.Damageable) mto;
            if (mtod.hasDamageValue())
                mtd.setDamage(Math.min(mtod.getDamage(), mtd.hasMaxDamage() ? mtd.getMaxDamage() : Integer.MAX_VALUE));
        }
        nw.setItemMeta(mt);
        return nw;
    }

    public String getHost(PlayerConnection player) {
        var d = player.getVirtualHost();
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

    public boolean isBedrockPlayer(PlayerCommonConnection p) {
        return p.getClientBrandName().equalsIgnoreCase("Geyser");
    }

//    public void limboPlayer(Player pl/*, boolean withBlock, boolean withWorld*/) { //Note that certain things (eg. fire ticks) might continue ticki!
////        if (withWorld)
////            prepareLimboWorld();
//        var dtc = pl.getPersistentDataContainer();
////        if (!dtc.has(LIMBO_DATA_LOCATION))
////            dtc.set(LIMBO_DATA_LOCATION, LOCATION, pl.getLocation());
////        if (withWorld)
////            pl.teleport(LIMBO_WORLD.getSpawnLocation());
////        if (!dtc.has(LIMBO_DATA_VELOCITY))
////            dtc.set(LIMBO_DATA_VELOCITY, VECTOR, pl.getVelocity());
////        if (!dtc.has(LIMBO_DATA_GAMEMODE))
////            dtc.set(LIMBO_DATA_GAMEMODE, GAMEMODE, pl.getGameMode());
////        if (!dtc.has(LIMBO_DATA_INVISIBLE))
////            dtc.set(LIMBO_DATA_INVISIBLE, PersistentDataType.BOOLEAN, pl.isInvisible());
////        pl.setInvisible(true);
////        pl.setGameMode(GameMode.SPECTATOR);
//        //		pl.sendMessage("Saved data! ");
////        if (withBlock)
////            setBlockEnable(pl, true);
//    }

    public void loadCustomData(boolean printTimings, Stream<Path> packs) throws IOException {
        for (var p : Bukkit.getOnlinePlayers())
            if (isBedrockPlayer(p.getConnection()))
                p.kick(Component.text(Messages.CLIENT_RELOADING_PACKS), Cause.RESOURCE_PACK_REJECTION);
        removeAllRessourcepacks();
        loadTimings.clear();
        loadTimings.add(Map.entry("start", System.nanoTime()));
        DATAPACK_WRITER = DataPackWriter.builder(getDatapackFolder()); //If world with datapacks is loaded
        if (item_container != null)
            item_container.unregister();
        if (sound_container != null)
            sound_container.unregister();
        if (block_container != null)
            block_container.unregister();
        if (armor_container != null)
            armor_container.unregister();
        resource_packs.clear();
        bedrock_packs_MAP = null;
        GeyserConnectionUtilsImpl.clear();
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
        if(!cache.mkdirs())
            throw new IllegalStateException(String.format("Failed to create dirs %s!", cache.getAbsolutePath()));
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
            loadPacks(packs, getDataFolder(), rpackJava, rpackBedrock, item_container, sound_container, block_container, errors, null);
        } catch (IOException e) {
            log.warning(Messages.UNEXPECTED_FAILITURE);
            errors.print(log);
            throw e;
        }
        File rsrc = new File("resourcepacks");
        if(!rsrc.mkdirs())
            throw new IllegalStateException(String.format("Failed to create dirs %s!", rsrc.getAbsolutePath()));
        sites = new Sites();
        sites.generateSites(item_container, sound_container, block_container);
        loadTimings.add(Map.entry("site generation", System.nanoTime()));
        //		sound_container.generateSites(); //TODO
        //##################################################################
        File[] javaRes = rsrc.listFiles((dir, name) -> name.endsWith(".zip"));
        File[] bedrockRes = rsrc.listFiles((dir, name) -> name.endsWith(".mcpack"));
        assert javaRes != null;
        assert bedrockRes != null;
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
                    log.warning(String.format(Messages.PACK_LOAD_IOEXCEPTION, f.getName(), e));
                }
                if (!hasInfo) {
                    log.warning(String.format(Messages.PACK_LOAD_MISSING_MCMETA, f.getName()));
                    return false;
                }
                if (!hasPng) {
                    log.warning(String.format(Messages.PACK_LOAD_MISSING_IMAGE, f.getName()));
                    return false;
                }
                return true;
            }).toArray(File[]::new);
            if (enableGeyser) {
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
                        log.warning(String.format(Messages.PACK_LOAD_MISSING_MANIFEST, f.getName()));
                        return false;
                    }
                    if (!hasPng) {
                        log.warning(String.format(Messages.PACK_LOAD_MISSING_IMAGE, f.getName()));
                        return false;
                    }
                    return true;
                }).toArray(File[]::new);
            }
        }
        if(javaRes.length + 1 > Byte.MAX_VALUE)
            throw new IllegalStateException("Too many java resourcepacks! Got " + (javaRes.length + 1) + " (Max is 127)");
        java_infos = new RessourcepackInfoWrap[javaRes.length + 1];
        java_packs = javaRes;
        if(bedrockRes.length + 1 > Byte.MAX_VALUE)
            throw new IllegalStateException("Too many bedrock resourcepacks! Got " + (bedrockRes.length + 1) + " (Max is 127)");
        bedrock_infos = new RessourcepackInfoWrap[bedrockRes.length + 1];
        java_packs = bedrockRes;
        int i = 0;
        try {
            for (File ff : javaRes) { //Normal java resourcepacks
                File f = new File(cache.getAbsolutePath() + "/" + ff.getName());
                f.createNewFile();
                f.deleteOnExit();
                filesToDelete.add(f);
                Files.copy(ff, f);
                java_infos[i] = uploadResourcepack(f, getUUIDFromName(f.getName()), ff.getName(), false);
                i++;
            }
            { //Generated java resourcepack
                java_infos[i] = uploadResourcepack(rpackJava, generatedPackUUID, rpackJava.getName(), false);
            }
            if (enableGeyser) {
                i = 0;
                for (File ff : bedrockRes) { //Normal bedrock resourcepacks
                    File f = new File(cache.getAbsolutePath() + "/" + ff.getName());
                    f.createNewFile();
                    f.deleteOnExit();
                    filesToDelete.add(f);
                    Files.copy(ff, f);
                    bedrock_infos[i] = uploadResourcepack(f, getUUIDFromName(f.getName()), ff.getName(), true);
                    i++;
                }
                { //Generated bedrock resourcepacks
                    bedrock_infos[i] = uploadResourcepack(rpackBedrock, generatedPackUUID, rpackBedrock.getName(), true);
                }
            }
            if (enableGeyser) { //Generate bedrock item mappings
                { //TODO add bedrock support
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    DataOutputStream dos = new DataOutputStream(baos);

                    final Multimap<Material, Object[]> entries = HashMultimap.create();
                    item_container.getParsedItems().forEach((a, b) -> {
                        entries.put(b.getMat(), new Object[]{b.getDataName(), b.getIndex(), Util.getWidth(b.getImageFile())});
                    });
                    var m = entries.asMap();
                    dos.writeShort(m.size());
                    m.forEach((a, b) -> {
                        String nam = a.getKey().toString();
                        try {
                            dos.writeShort(nam.length());
                            dos.write(nam.getBytes());
                            dos.writeShort(b.size());
                            b.forEach((c) -> {
                                try {
                                    String cinam = (String) c[0];
                                    dos.writeShort(cinam.length());
                                    dos.write(cinam.getBytes());
                                    dos.writeInt((int) c[1]);
                                    dos.writeInt((int) c[2]);
                                    dos.writeByte(4);
                                } catch (IOException e) {
                                }
                            });
                        } catch (IOException e) {
                        }
                    });
                    byte[] mapData = baos.toByteArray();
                    bedrock_packs_MAP = mapData;
                    //					GeyserConnectionUtils.injectMappings(mapData);
                }
            }
        } catch (Exception e1) {
            log.warning(Messages.FAIL_LOAD_RESOURCEPACK);
            e1.printStackTrace();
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
                log.warning(String.format(Messages.FAIL_UPLOAD_SCRIPT, UPLOADSCRIPT, e));
            }
        //Reload data
        this.datareload = true;
//		Bukkit.reloadData();
        //Register recipes
        item_container.recipify();
        //Mark as enabled
        this.enabled = true;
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
            DATAPACK_WRITER.build();
        } catch (IOException e) {
            log.warning(String.format(Messages.FAIL_WRITE_DATAPACK, e));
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

    public void prepareLimboWorld() {
        if (LIMBO_WORLD != null)
            return;
        //Limbo World
        //String.format("%s/%s/prw", Bukkit.getPluginsFolder().getName(), getDataFolder().getName())
        LIMBO_WORLD = Bukkit.createWorld(WorldCreator.name("rpm_limbo").generator(new ChunkGenerator() {
            @Override
            public void generateBedrock(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                                        @NotNull ChunkData chunkData) {
            }

            @Override
            public void generateCaves(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                                      @NotNull ChunkData chunkData) {
            }

            @Override
            public void generateNoise(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                                      @NotNull ChunkData chunkData) {
            }

            @Override
            public void generateSurface(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                                        @NotNull ChunkData chunkData) {
            }

            @Override
            public BiomeProvider getDefaultBiomeProvider(@NotNull WorldInfo worldInfo) {
                return new BiomeProvider() {
                    final List<Biome> biomes = List.of(Biome.THE_END);

                    @Override
                    public @NotNull Biome getBiome(@NotNull WorldInfo worldInfo, int x, int y, int z) {
                        return Biome.THE_END;
                    }

                    @Override
                    public @NotNull List<Biome> getBiomes(@NotNull WorldInfo worldInfo) {
                        return biomes;
                    }
                };
            }
        }));
//        LIMBO_WORLD.setSpawnFlags(false, false);
        LIMBO_WORLD.setVoidDamageEnabled(false);
        LIMBO_WORLD.setDifficulty(Difficulty.PEACEFUL);
        LIMBO_WORLD.setViewDistance(2);
        LIMBO_WORLD.setAutoSave(false);
    }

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
    
    public void sendRessourcePacksToPlayer(PlayerCommonConnection p, Component loadMessage) throws IllegalStateException {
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
    	boolean bedrock = false;
        Bukkit.getScheduler().runTaskLater(that, () -> { //Run a tick after, since plugin messaging does not work immediately!
            if (bedrock)
                GeyserConnectionUtilsImpl.injectMappings(bedrock_packs_MAP, 0);
//            if (initConnection) //Always true for java players
                updateVelocityResourcepacks(p, bedrock); //Since the player is here, update the list of resourcepacks. Include mappings if it's a bedrock player
        }, 2);//TODO testing, 0&1 ticks are too few->guaranteed rejection of first plugin message?
        //Handle pack loading
        Bukkit.getScheduler().runTaskLater(that, () -> {
            String host = getHost(p);
            if (!bedrock) {
                if (java_infos.length != 0) {
//                    var first = packs[0].toRessourcepackInfo(host);
                    ResourcePackInfo[] other = new ResourcePackInfo[java_infos.length];
                    for (int i = 0; i < java_infos.length; i++)
                        other[i] = java_infos[i].toRessourcepackInfo(host);
                    sendRessourcePacks(p, other);
//                    p.sendResourcePacks(first, other);
//                    limboPlayer(p/*, LIMBO_WITH_PACKETBLOCK, LIMBO_WITH_WORLD*/);
                }
            } else { //Only do limboing and resourcepack-sending when geyser is present. If not, the proxy will handle pack loading
            	//Bedrock players are handled explicitly in the joinEvent (in PLAY-phase)
//                limboPlayer(p/*, false, false*/);
//                Bukkit.getScheduler().runTaskLater(that, () -> GeyserConnectionUtilsImpl.sendResourcePacks2BedrockPlayer(p, Bukkit.getPort(), packs), 1);
            }
        }, 3);
    }
    
    public void sendRessourcePacks(PlayerCommonConnection connection, ResourcePackInfo[] infos) {
        //TODO
    	switch (connection) {
    	case PlayerConfigurationConnection con: { //Preferred time, will sent packs in configuration phase
    		final var future = new CompletableFuture<String>().whenComplete((string, _)->{
    			if(string != null)
    				con.disconnect(Component.text(string).color(NamedTextColor.RED).append(Component.text("(GameConnection)")));
    		});
    		log.warning("DEBUG: " + con.getProfile().getName() + " send packs using configuration connection");
			con.getAudience().sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(Set.of(infos))
		    		  .callback(getCallback(future))
		    		  .replace(false)
		    		  .required(true)
		    		  .prompt(Component.text(Messages.RESOURCEPACK_PROMPT))
		    		  .build());
		      break;
		}
    	case PlayerGameConnection con: { //Fallback, sends packs in game
    		final var future = new CompletableFuture<String>().whenComplete((string, _)->{
    			if(string != null)
    				con.disconnect(Component.text(string).color(NamedTextColor.RED).append(Component.text("(GameConnection)")));
    		});
    		log.warning("DEBUG: " + con.getPlayer().getName() + " send packs using game connection");
    		con.getPlayer().sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(Set.of(infos))
		    		  .callback(getCallback(future))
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
    
    private static ResourcePackCallback getCallback(final CompletableFuture<String> future) {
    	return (UUID uuid, ResourcePackStatus status, Audience audience)->{
//    		IO.print("Status " + status + " " + uuid);
    		switch (status) {
	    		case INVALID_URL: {
//	              event.getPlayer().kick(Component.text(String.format(Messages.CLIENT_FAILED_URI_PACK, name)), Cause.RESOURCE_PACK_REJECTION);
	    			future.complete(Messages.CLIENT_FAILED_URI_PACK);
	//			log.log(java.util.logging.Level.WARNING, "Player " + event.getPlayer() + " Tried downloading Pack: '" + name + "', but failed due to an invalid URL");
	              return;
	          }
	          case FAILED_DOWNLOAD: {
//	              event.getPlayer().kick(Component.text(String.format(Messages.CLIENT_FAILED_DOWNLOAD_PACK, name)), Cause.RESOURCE_PACK_REJECTION);
	              future.complete(Messages.CLIENT_FAILED_DOWNLOAD_PACK);
	//			log.log(java.util.logging.Level.WARNING, "Player " + event.getPlayer() + " Tried downloading Pack: '" + name + "', but failed to download");
	              return;
	          }
	          case FAILED_RELOAD: {
//	              event.getPlayer().kick(Component.text(String.format(Messages.CLIENT_FAILED_PACK, name)), Cause.RESOURCE_PACK_REJECTION);
	              future.complete(Messages.CLIENT_FAILED_PACK);
	//			log.log(java.util.logging.Level.WARNING, "Player " + event.getPlayer() + " Tried downloading Pack: '" + name + "', but failed to reload");
	          }
	          case DISCARDED:
	          case DECLINED: {
//	              event.getPlayer().kick(Component.text(String.format(Messages.CLIENT_DECLINED_PACK, event.getStatus())), Cause.RESOURCE_PACK_REJECTION);
	              future.complete(Messages.CLIENT_DECLINED_PACK);
//	              semaphore.release();
	              return;
	          }
	          case SUCCESSFULLY_LOADED: {
	        	  future.complete(null);
	              return;
	          }
	          case ACCEPTED: {
	              return;
	          }
	          case DOWNLOADED: {
	              return;
	          }
			}
    	};
    }

//    public void setBlockEnable(Player p, final boolean enable) {
//        var cp = ((CraftPlayer) p);
//        var con = cp.getHandle().connection.connection.channel;
//        var pipeline = con.pipeline();
//        var fc = pipeline.firstContext();
//        if (fc == null)
//            return;
//        fc.executor().execute(() -> {
//            if (enable) {
//                if (pipeline.get("input_blocker") == null)
//                    pipeline.addBefore("packet_handler", "input_blocker", inbound_channelhandler_block);
//            } else {
//                if (pipeline.get("input_blocker") != null)
//                    pipeline.remove(inbound_channelhandler_block);
//            }
//        });
//    }

//    public boolean unlimboPlayer(PlayerCommonConnection pl, tempPlayerDat dat, boolean isquit) {
////        var dtc = pl.getPersistentDataContainer();
////        if (dtc.has(LIMBO_DATA_LOCATION)) {
////            pl.teleport(dtc.get(LIMBO_DATA_LOCATION, LOCATION));
////            dtc.remove(LIMBO_DATA_LOCATION);
////        }
////        if (dtc.has(LIMBO_DATA_VELOCITY)) {
////            pl.setVelocity(dtc.get(LIMBO_DATA_VELOCITY, VECTOR));
////            dtc.remove(LIMBO_DATA_VELOCITY);
////        }
////        if (dtc.has(LIMBO_DATA_GAMEMODE)) {
////            pl.setGameMode(dtc.get(LIMBO_DATA_GAMEMODE, GAMEMODE));
////            dtc.remove(LIMBO_DATA_GAMEMODE);
////        }
////        if (dtc.has(LIMBO_DATA_INVISIBLE)) {
////            pl.setInvisible(dtc.get(LIMBO_DATA_INVISIBLE, PersistentDataType.BOOLEAN));
////            dtc.remove(LIMBO_DATA_INVISIBLE);
////        }
////        setBlockEnable(pl, false);
//        if (dat != null) {
//            pl.playerListName(dat.titlt);
//            if (dat.joinMessage != null && !isquit)
//                Bukkit.broadcast(dat.joinMessage);
//        }
//        return loadingPlayers.remove(pl) != null;
//    }

//    public void updatePackStatus(Player pl, tempPlayerDat amount) {
//        if (amount == null)
//            return;
//        float brightness = (float) amount.rp[0] / java_infos.length;
//        pl.playerListName(pl.name().color(TextColor.color(1 - brightness, brightness, 0.5f)));
//    }

    //Sends an information message to the (maybe not present) velocity proxy, telling what player will need to access what packs
    //The sent byte array will have following format:
    //[byte java_resourcepacks_count]+[java_resourcepacks_count times the mtchr of size RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE ]
    //+[byte bedrock_resourcepacks_count]+[bedrock_resourcepacks_count times the mtchr of size RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE ]
    //(if includeMapping=true)+[bedrock_packs_MAP]
    public void updateVelocityResourcepacks(PlayerCommonConnection p, boolean includeMapping) {
        var a = RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE * (java_infos.length + bedrock_infos.length);
        byte[] res = new byte[2 + a + (includeMapping ? bedrock_packs_MAP.length : 0)];
        int cntr = 0;
        res[0] = (byte) (java_infos.length);
        cntr++;
        for (RessourcepackInfoWrap javaInfo : java_infos) {
            System.arraycopy(javaInfo.getMatchr().getBytes(), 0, res, cntr, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
            cntr += RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
        }
        res[cntr] = (byte) (bedrock_infos.length);
        cntr++;
        for (RessourcepackInfoWrap bedrockInfo : bedrock_infos) {
            System.arraycopy(bedrockInfo.getMatchr().getBytes(), 0, res, cntr, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
            cntr += RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
        }
        if (includeMapping)
            System.arraycopy(bedrock_packs_MAP, 0, res, cntr, bedrock_packs_MAP.length);
        p.sendPluginMessage(this, RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER, res);
    }

    @EventHandler(ignoreCancelled = true)
    public void onWorldLoadEvent(WorldLoadEvent event) {
        if (isFirstLoad()) {
            try {
                reload();
            } catch (IOException e) {
                throw new RuntimeException(e);
            } //Try reload
            setLoad();
            loadRecipes();
        }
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
//	boolean onPrepareItemCraftEvent_c = false;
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

    //ITEM FIXING##########################################

    //Those two are, as for now, all subclasses of InventoryInteractEvent
    @EventHandler(ignoreCancelled = true)
    public void onInventoryClickEvent(InventoryClickEvent event) {
        if (!isManagerEnabled())
            return;
        sites.handleClick(event);
    }
    @EventHandler(ignoreCancelled = true)
    public void onInventoryDragEvent(InventoryDragEvent event) {
        if (!isManagerEnabled())
            return;
        sites.handleClick(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDropItemEvent(PlayerDropItemEvent event) {
        if (!isManagerEnabled())
            return;
        var p = event.getItemDrop().getItemStack();
        ItemStack a = fixItem(p, event.getPlayer());
        if (!a.equals(p))
            event.getItemDrop().setItemStack(a);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerInteractEvent(PlayerInteractEvent event) {
        if (!isManagerEnabled())
            return;
        var p = event.getPlayer().getEquipment().getItemInMainHand();
        ItemStack s = fixItem(p, event.getPlayer());
        if (!s.equals(p))
            event.getPlayer().getEquipment().setItemInMainHand(s);

    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerInventorySlotChangeEvent(PlayerInventorySlotChangeEvent event) {
        if (!isManagerEnabled())
            return;
        //		event.getPlayer().sendMessage(Component.text("test"));
        var p = event.getNewItemStack();
        ItemStack a = fixItem(p, event.getPlayer());
        if (!a.equals(p))
            event.getPlayer().getInventory().setItem(event.getSlot(), a);
    }

    //	@EventHandler
//	public void onPlayerItemDamageEvent(PlayerItemDamageEvent event) {
//		if(!isManagerEnabled())
//			return;
//		if (item_container.isItemIngredient(event.getItem())) {
//			event.setCancelled(true);
//		}
//	}
    @EventHandler(ignoreCancelled = true)
    public void onPlayerItemHeldEvent(PlayerItemHeldEvent event) {
        if (!isManagerEnabled())
            return;
        ItemStack c = event.getPlayer().getInventory().getItem(event.getNewSlot());
        ItemStack a = fixItem(c, event.getPlayer());
        if (a != c)
            event.getPlayer().getInventory().setItem(event.getNewSlot(), a);
    }

    //Old-school join event
//  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
//  public void onPlayerJoinEvent(PlayerJoinEvent event) {
//      if (!isManagerEnabled())
//          return;
//      var p = event.getPlayer();
//      sendRessourcePacksToPlayer(p, event.joinMessage());
//      updatePackStatus(p, loadingPlayers.get(p));
//      //First after loading resourcepacks!
//      event.joinMessage(null);
//  }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerConnectionInitialConfigureEvent(PlayerConnectionInitialConfigureEvent event) {
        if (!isManagerEnabled())
            return;
        final var connection = event.getConnection();
        sendRessourcePacksToPlayer(connection, null);
    }

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void onPlayerJoinEvent(PlayerJoinEvent event) {
	    if (!isManagerEnabled())
	        return;
	    if(isBedrockPlayer(event.getPlayer().getConnection()))
	    	Bukkit.getScheduler().runTaskLater(that, () -> GeyserConnectionUtilsImpl.sendResourcePacks2BedrockPlayer(event.getPlayer(), Bukkit.getPort(), bedrock_infos), 1);
	}
  
//    @EventHandler(ignoreCancelled = true)
//    public void onPlayerQuitEvent(PlayerQuitEvent event) {
//        if (!isManagerEnabled())
//            return;
//        var d = loadingPlayers.get(event.getPlayer());
//        if (isBedrockPlayer(event.getPlayer().getConnection())) {//Bedrock players get unlimboed by connecting a second time
//            if (d != null) //Block quit message if quitting while loading packs
//                event.quitMessage(null);
//            return;
//        }
//        else if (unlimboPlayer(event.getPlayer(), d, true)) //Java players get unlimboed on quit.
//            event.quitMessage(null);
//    }

//    @EventHandler(ignoreCancelled = true)
//    public void onPlayerResourcePackStatusEvent(PlayerResourcePackStatusEvent event) {
//        if (!isManagerEnabled())
//            return;
//        if (isBedrockPlayer(event.getPlayer().getConnection())) {
//            return;
//        }
//        var indx = loadingPlayers.get(event.getPlayer());
//        if (indx == null)
//            return;
//        String name = getPackName(event.getID(), getHost(event.getPlayer().getConnection()));
//        switch (event.getStatus()) {
//            case INVALID_URL: {
//                event.getPlayer().kick(Component.text(String.format(Messages.CLIENT_FAILED_URI_PACK, name)), Cause.RESOURCE_PACK_REJECTION);
////			log.log(java.util.logging.Level.WARNING, "Player " + event.getPlayer() + " Tried downloading Pack: '" + name + "', but failed due to an invalid URL");
//                return;
//            }
//            case FAILED_DOWNLOAD: {
//                event.getPlayer().kick(Component.text(String.format(Messages.CLIENT_FAILED_DOWNLOAD_PACK, name)), Cause.RESOURCE_PACK_REJECTION);
////			log.log(java.util.logging.Level.WARNING, "Player " + event.getPlayer() + " Tried downloading Pack: '" + name + "', but failed to download");
//                return;
//            }
//            case FAILED_RELOAD: {
//                event.getPlayer().kick(Component.text(String.format(Messages.CLIENT_FAILED_PACK, name)), Cause.RESOURCE_PACK_REJECTION);
////			log.log(java.util.logging.Level.WARNING, "Player " + event.getPlayer() + " Tried downloading Pack: '" + name + "', but failed to reload");
//            }
//            case DISCARDED:
//            case DECLINED: {
//                event.getPlayer().kick(Component.text(String.format(Messages.CLIENT_DECLINED_PACK, event.getStatus())), Cause.RESOURCE_PACK_REJECTION);
//                return;
//            }
//            case SUCCESSFULLY_LOADED: {
////                indx.rp--;
////                if (indx.rp == 0)
////                    unlimboPlayer(event.getPlayer(), indx, false);
////                else
////                    updatePackStatus(event.getPlayer(), indx);
//                return;
//            }
//            case ACCEPTED: {
//                return;
//            }
//            case DOWNLOADED: {
//                return;
//            }
//        }
//    }

    @Sharable
//    public static class ChannelInboundHandlerAdapter_BLOCK extends ChannelInboundHandlerAdapter {
//        @Override
//        public void channelRead(io.netty.channel.ChannelHandlerContext ctx, Object msg) throws Exception {
//            switch (msg) {
//                case ServerboundResourcePackPacket _:
//                case ServerboundClientTickEndPacket _:
//                case ServerboundKeepAlivePacket _:
//                    super.channelRead(ctx, msg);
//                    return;
//                default:
//                    break;
//            }
//            ReferenceCountUtil.release(msg);
//        }
//
//        ;
//    }

    public static class Messages {
    	//TODO remove system messages (eg. UNREGISTERED_NETTY_HANDLER)
        public static String CONFIG_LOAD_FAIL = "Failed to load config! %s";
        public static String MESSAGE_LOAD_FAIL = "Failed to load messages! %s";
        public static String PLAYER_DATA_DESERIALIZE_FAIL = "Failed to deserialize player data! %s";
        public static String PLAYER_DATA_SERIALIZE_FAIL = "Failed to serialize player data! %s";
        public static String INGAME_INVALID_ITEM = "Unknown custom item with tags %s!";
        public static String FAIL_UPLOAD_SCRIPT = "Failed to execute script '%s'! %s";
        public static String FAIL_LOAD_RESOURCEPACK = "Failed to load resourcepacks!";
        public static String PACK_LOAD_IOEXCEPTION = "Found .zip (%s) in resourcepacks-folder, but there was an exception while checking it! %s";
        public static String PACK_LOAD_MISSING_MCMETA = "Found .zip (%s) in resourcepacks-folder, but it is missing a pack.mcmeta!!";
        public static String PACK_LOAD_MISSING_IMAGE = "Found .zip (%s) in resourcepacks-folder, but it is missing a pack icon!";
        public static String PACK_LOAD_MISSING_MANIFEST = "Found .zip (%s) in resourcepacks-folder, but it is missing a manifest!";
        public static String CLIENT_DECLINED_PACK = "You need to allow the resourcepack to play on this server! (%s)\n Check the Server-info and set to either 'Prompt' or 'Enabled'.";
        public static String CLIENT_FAILED_PACK = "Failed to reload '%s'! Try rejoining, or report to admin.";
        public static String CLIENT_FAILED_URI_PACK = "Invalid uri '%s'! Try rejoining, or report to admin.";
        public static String CLIENT_FAILED_DOWNLOAD_PACK = "Failed to download '%s'! Try rejoining, or report to admin.";
        public static String FAIL_WRITE_DATAPACK = "Failed to write datapack! %s";
        public static String FAILED_LOAD_PACK_FROM_FILE = "Found file %s, but failed to load as a pack! %s";
        public static String FAILED_LOAD_PACK_FROM_FILE_ERROR = "Found file %s, but an error occured while loading! %s";
        public static String REGISTERED_NETTY_HANDLER = "Registered netty handler (hosting resourcepacks)!";
        public static String REGISTERED_COMMANDS = "Registered commands!";
        public static String UNREGISTERED_NETTY_HANDLER = "Unregistered netty handler!";
        public static String UNEXPECTED_FAILITURE = "Failed to load packs! All known collected errors: ";
        public static String LOADED_PACK = "Loaded pack '%s' with %s Errors!";
        public static String FAILED_MUTATE_MANIFEST = "Failed to update UUID of default pack! Manifest might be invalid. %s";
        public static String MISSING_DEPENDENCY = "Missing dependency '%s'! This pack will not be loaded!";
        public static String MISSING_DEPENDENCY_2 = "Missing dependencies! one of %s";
        public static String CLIENT_RELOADING_PACKS = "Reloading Resssources!";
        public static String COMMAND_FAILED_RELOAD = "Failed to reload custom packs! %s";
        public static String COMMAND_PLAYERS_ONLY = "Only players can execute this command!";
        public static String COMMAND_NO_ITEMS = "No items registered!";
        public static String RESOURCEPACK_PROMPT = "Download required resourcepacks";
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
