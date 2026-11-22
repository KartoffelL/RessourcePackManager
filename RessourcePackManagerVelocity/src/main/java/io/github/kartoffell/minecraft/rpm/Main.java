package io.github.kartoffell.minecraft.rpm;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.player.ServerResourcePackSendEvent;
import com.velocitypowered.api.event.player.configuration.PlayerEnterConfigurationEvent;
import com.velocitypowered.api.event.player.configuration.PlayerEnteredConfigurationEvent;
import com.velocitypowered.api.event.player.configuration.PlayerFinishConfigurationEvent;
import com.velocitypowered.api.event.player.configuration.PlayerFinishedConfigurationEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.proxy.protocol.VelocityConnectionEvent;
import com.velocitypowered.proxy.protocol.packet.PluginMessagePacket;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.epoll.EpollSocketChannel;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.proxy.ProxyConnectionEvent;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Namespaced;
import net.kyori.adventure.text.Component;
import org.checkerframework.checker.units.qual.A;
import org.slf4j.Logger;

import com.google.common.collect.Multimap;
import com.google.common.util.concurrent.Service.Listener;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.proxy.ListenerBoundEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.network.ListenerType;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.proxy.VelocityServer;
import com.velocitypowered.proxy.network.ConnectionManager;
import com.velocitypowered.proxy.network.Endpoint;

import io.netty.channel.Channel;

/**
 * Ressourcepackmanager for Velocity.
 */
public class Main extends Listener {

	/**
	 * Configuration class containing settings for velocity. Most things are configured on the backend.
	 */
	public static class Config {
		/**
		 * In seconds
		 */
		public double BASE_DOWNLOAD_TIME = RessourcepackConnectionUtil.BASE_DOWNLOAD_TIME; //Base Download time
		/**
		 * In seconds
		 */
		public double DOWNLOAD_TIME_PER_KB = RessourcepackConnectionUtil.DOWNLOAD_TIME_PER_KB; //Additional download time per kb

		/**
		 * How long the proxy will cache rps in minutes
		 */
		public int RESOURCEPACK_PROXY_CACHE_MINUTES = 60;

		/**
		 * How long rps will be downloadable after the backend send the rp requests to the clients
		 */
		public int RESOURCEPACK_AVAILABLE_TIME_SECONDS = 60;

		/**
		 * The main server geyser should support. May be blank
		 */
		public String MAIN_SERVER = "";

		/**
		 * true to host resourcepacks using the netty server
		 */
		public boolean HOST_RESOURCEPACKS = true;

		/**
		 * true to allow restarting the velocity server to properly reconfigure geyser mappings.
		 */
		public boolean ALLOW_SHUTDOWN_ON_RECONFIGURATION = true;
		/**
		 * Limits the values in the config.
		 */
		public void regenerate() {
			BASE_DOWNLOAD_TIME = Math.max(BASE_DOWNLOAD_TIME, 0);
			DOWNLOAD_TIME_PER_KB = Math.max(DOWNLOAD_TIME_PER_KB, 0);
			RESOURCEPACK_PROXY_CACHE_MINUTES = Math.max(RESOURCEPACK_PROXY_CACHE_MINUTES, 0);
			RESOURCEPACK_AVAILABLE_TIME_SECONDS = Math.max(RESOURCEPACK_AVAILABLE_TIME_SECONDS, 0);
		}
	}


	public static final MinecraftChannelIdentifier IDENTIFIER = MinecraftChannelIdentifier.from(RessourcepackConnectionUtil.CHANNEL_MESSAGE_ID_REGISTER);

	@SuppressWarnings("unchecked")
	public static <T> T getField(Object o, String name) { //Returns the value of a field by it's name
		try {
			var f = o.getClass().getDeclaredField(name);
			f.setAccessible(true);
			return (T) f.get(o);
		} catch (NoSuchFieldException | IllegalArgumentException | IllegalAccessException e) {
			throw new RuntimeException(e);
		}
	}
	
	public Config config = new Config();

	public final Logger logger;

	public static Main that;

	/**
	 * Accesspoint to geyser
	 */
	GeyserConnectionUtilsImpl GEYSER_UTILS;


	/**
	 *
	 * @param data backed by a bytearray
	 * @param expireTime
	 */
	public record cachedResourcepack(ByteBuffer data, long expireTime) {
		cachedResourcepack(ByteBuffer data, int time) {
			this(data, System.currentTimeMillis()+time*60_000L);
		}
	}
	/**
	 * A cache of all resourcepacks.
	 */
	public final Map<String, cachedResourcepack> RESOURCEPACK_CACHE = new ConcurrentHashMap<>();

	public record allowedDownloadRedirect(ServerConnection connection, long expireTime) {
		allowedDownloadRedirect(ServerConnection connection, int time) {
			this(connection, System.currentTimeMillis()+time* 1000L);
		}
	}
	public final Map<String, allowedDownloadRedirect> TEMP_ALLOWED_REDIRECTS = new ConcurrentHashMap<>();

	public final ProxyServer server;
	/**
	 * A list of the server Channels of this Server.
	 */
	List<Channel> serverChannels = new ArrayList<>();

	ExecutorService service = Executors.newCachedThreadPool(Thread.ofVirtual().name("RessourcePackManager Pack downloader Thread").factory());

	Path dataDirectory;

	@Inject
	public Main(ProxyServer server, Logger logger, @DataDirectory Path dataDirectory) {
		this.server = server;
		this.logger = logger;
		dataDirectory = dataDirectory.toAbsolutePath();
		this.dataDirectory = dataDirectory;
		try {
			Files.createDirectories(dataDirectory);
			var confPath = Path.of(dataDirectory.toString(), "config.json");
			var messagesPath = Path.of(dataDirectory.toString(), "messages.json");
			config = new Config();
			try{
				final JsonObject element;
				if(Files.exists(confPath)) {
					element = JsonParser.parseString(Files.readString(confPath)).getAsJsonObject();
					if(element.has("BASE_DOWNLOAD_TIME"))
						config.BASE_DOWNLOAD_TIME = element.get("BASE_DOWNLOAD_TIME").getAsDouble();
					if(element.has("DOWNLOAD_TIME_PER_KB"))
						config.DOWNLOAD_TIME_PER_KB = element.get("DOWNLOAD_TIME_PER_KB").getAsDouble();
					if(element.has("RESOURCEPACK_PROXY_CACHE_MINUTES"))
						config.RESOURCEPACK_PROXY_CACHE_MINUTES = element.get("RESOURCEPACK_PROXY_CACHE_MINUTES").getAsInt();
					if(element.has("RESOURCEPACK_AVAILABLE_TIME_SECONDS"))
						config.RESOURCEPACK_AVAILABLE_TIME_SECONDS = element.get("RESOURCEPACK_AVAILABLE_TIME_SECONDS").getAsInt();
					if(element.has("HOST_RESOURCEPACKS"))
						config.HOST_RESOURCEPACKS = element.get("HOST_RESOURCEPACKS").getAsBoolean();
					if(element.has("MAIN_SERVER"))
						config.MAIN_SERVER = element.get("MAIN_SERVER").getAsString();
					if(element.has("ALLOW_SHUTDOWN_ON_RECONFIGURATION"))
						config.ALLOW_SHUTDOWN_ON_RECONFIGURATION = element.get("ALLOW_SHUTDOWN_ON_RECONFIGURATION").getAsBoolean();
				} else {
					config.regenerate();
					element = new JsonObject();
					Files.writeString(confPath, element.toString());
				}
			} catch(Exception e) {
				logger.warn("Failed to load config.json. Will use default configuration instead. " + e.getMessage());
			}
		} catch (IOException e) {
			logger.warn("Failed to load config! " + e.getMessage());
		}
		{ //Update fields
			RessourcepackConnectionUtil.BASE_DOWNLOAD_TIME = config.BASE_DOWNLOAD_TIME;
			RessourcepackConnectionUtil.DOWNLOAD_TIME_PER_KB = config.DOWNLOAD_TIME_PER_KB;
		}
		if(config.HOST_RESOURCEPACKS)
			logger.info("Allowing resourcepack file download redirects");
		else
			logger.info("Disabled resourcepack file download redirects");
	}

	public void periodicCacheClear() {
		{	//Removes TEMP_ALLOWED_REDIRECTS that are older than 20s!
			List<String> toRemove = new ArrayList<>();
			TEMP_ALLOWED_REDIRECTS.forEach((a, b)->{
				if(System.currentTimeMillis()-b.expireTime > 0)
					toRemove.add(a);
			});
			toRemove.forEach(TEMP_ALLOWED_REDIRECTS::remove);
		}
		{	//Removes RESOURCEPACK_CACHE that are older than 2mins!
			List<String> toRemove = new ArrayList<>();
			RESOURCEPACK_CACHE.forEach((a, b)->{
				if(System.currentTimeMillis()-b.expireTime > 0)
					toRemove.add(a);
			});
			toRemove.forEach(RESOURCEPACK_CACHE::remove);
		}
//		if(GEYSER_UTILS != null)
//			GEYSER_UTILS.periodicCacheClear();

	}

	@Subscribe
	public void onListenerBoundEvent(ListenerBoundEvent event) {
		if(!config.HOST_RESOURCEPACKS)
			return;
		final var serv = (VelocityServer)server;
		ConnectionManager cm = getField(serv, "cm");
		Multimap<InetSocketAddress, Endpoint> endpoints = getField(cm, "endpoints");
		//For every Channel we register an handler to catch http-requests.
		//If PACK_OWNERS contains the given resourcepack, we check the cache and download the pack from the server if required.
		endpoints.forEach((_, b)->{ //Check for new channels!
			if(b.getType() == ListenerType.MINECRAFT) {
				var c = b.getChannel();
				if(!serverChannels.contains(c)) {
					serverChannels.add(c);
					var p = c.pipeline();
					//Add an HTML-catcher at the first of the pipeline.
					p.addFirst(RessourcepackConnectionUtil.HANDLER_NAME, new RessourcepackConnectionUtil((name)->{
						var server = TEMP_ALLOWED_REDIRECTS.get(name);
						if(server == null) {
							return null;
						}
						var address = server.connection.getServerInfo().getAddress();
						final var uri_string = getUriString(address.getHostString(), address.getPort(), name);
						final var rp = getResourcePack(uri_string, name);
						if(rp != null)
							return rp.data;
						return null; //Generally should never reach here, since it indicates some kind of internal error
					}));
				}
			}
		});
	}

	public cachedResourcepack getResourcePack(String name) {
		return getResourcePack(null, name);
	}

	//Synchronized to make sure that no rp is downloading while eg. the same one is requested.
	private final Map<String, Object> locks = new ConcurrentHashMap<>();
	public cachedResourcepack getResourcePack(String downloadURL, String name) {
		synchronized (locks) {
			if(!locks.containsKey(name))
				locks.put(name, new Object()); //Populate locks with unique objects with unique identities.
		}
		synchronized (locks.get(name)) {
			if (!RESOURCEPACK_CACHE.containsKey(name) && downloadURL != null) {
				try { //Download pack from backend server to proxy. We use an insecure connection.
					var url = new URI(downloadURL).toURL();
					logger.info("Downloading '{}'!", url);
					var connection = url.openConnection();
					var stream = connection.getInputStream();
					int length = Integer.parseInt(connection.getHeaderField(com.google.common.net.HttpHeaders.CONTENT_LENGTH));
					var file = stream.readNBytes(length); //Read length bytes.
					stream.close();
					final var cach = new cachedResourcepack(ByteBuffer.wrap(file), config.RESOURCEPACK_PROXY_CACHE_MINUTES);
					logger.info("Downloaded '{}' ({} bytes)! Cached until {}!", url, length, new Date(cach.expireTime));
					RESOURCEPACK_CACHE.put(name, cach);
				} catch (Exception e) {
					logger.warn("Failed to download and redirect the pack! {}", e.getMessage());
				}
			}
		}
		return RESOURCEPACK_CACHE.get(name);
	}
	public static String getUriString(String hostString, int port, String name) {
		return String.format("http://%s:%s/%s", hostString, port, name);
	}

	//Assume this event is fired for each resourcepack
	@Subscribe
	public void onServerResourcePackSendEvent(ServerResourcePackSendEvent event) {
		final var info = event.getReceivedResourcePack();
		final var connection = event.getServerConnection();
		final URL url;
		try {
			url = URI.create(info.getUrl()).toURL();
		} catch (MalformedURLException e) {
			logger.warn("Server " + event.getServerConnection().getServerInfo() + " sent invalid URL in resourcepack send event: " + info.getUrl());
			return;
		}
		final var host = connection.getPlayer().getVirtualHost()
				.orElseThrow(()->new IllegalArgumentException(String.format("Player %s does not have virtual host!", connection.getPlayer())));
//		logger.info("Got rp request: " + host + " " + url);
//		logger.info(host.getPort() + " -> " + url.getPort());
//		logger.info(host.getHostString() + " -> " + url.getHost());
		if(host.getPort() != url.getPort())
			return;
		if(!host.getHostString().equals(url.getHost()))
			return;
		//Now we know for sure that the rp in question is a self-hosted one!
		final var str = url.getFile();
		final var name = str.substring(1);
		TEMP_ALLOWED_REDIRECTS.put(name, new allowedDownloadRedirect(connection, config.RESOURCEPACK_AVAILABLE_TIME_SECONDS));
		final var address = event.getServerConnection().getServer().getServerInfo().getAddress();
		//Pre-download them
		service.submit(()->{
			final var uri_string = getUriString(address.getHostString(), address.getPort(), name);
			getResourcePack(uri_string, name);
		});
		//Geyser players need some extra functionallity
//		if(GEYSER_UTILS != null) { //if geyser is locally installed and player is geyser player
//			if(GEYSER_UTILS.isBedrockPlayer(event.getServerConnection().getPlayer().getUniqueId())) {
//				GEYSER_UTILS.bedrockPlayerRPPackEvent(info, connection);
////				if(!GEYSER_UTILS.bedrockPlayerRPPackEvent(info, connection))
////					event.setResult(ResultedEvent.GenericResult.denied());
//			}
//		}
	}

//	@Subscribe
//	public void onPlayerEnteredConfigurationEvent(PlayerEnteredConfigurationEvent event) {
//		a:
//		if(GEYSER_UTILS != null) { //if geyser is locally installed and player is geyser player
//			sendPluginMessage(event.server());
////			if(GEYSER_UTILS.isBedrockPlayer(event.player().getUniqueId())) {
////				//send request that this player is geyser player!
////				sendPluginMessage(event.server());
////			}
//		}
//	}

//	@Subscribe
//	public void onPlayerFinishConfigurationEvent(PlayerFinishConfigurationEvent event) {
////		//This will reach after all rps have been sent, and before player logs on.
////		if(GEYSER_UTILS != null) { //if geyser is locally installed and player is geyser player
////			if(GEYSER_UTILS.isBedrockPlayer(event.player().getUniqueId())) {
////				if(GEYSER_UTILS.verifyBedrockPlayer(event.player())) { //If we need to reconnect the player
//////					final var server = event.server().getServer(); //Guaranteed to be available
//////					event.player().createConnectionRequest(server)
//////							.connectWithIndication();
//////					event.player().disconnect(Component.text("Configuration complete. Please reconnect!"));
////				}
////			}
////		}
//	}

//	@Subscribe
//	public void onPlayerFinishedConfigurationEvent(PlayerFinishedConfigurationEvent event) {
//		logger.info("onPlayerFinishedConfigurationEvent ");
//	}

//	public void sendPluginMessage(ServerConnection connection) {
//		logger.info("{}", connection.sendPluginMessage(IDENTIFIER, new byte[1]));
//		logger.info("Sent plugin message ");
//	}

	//Plugin messages are received from a backend to set resource pack names and geyser bedrock mappings.
	//+[byte bedrock_resourcepacks_count]+[bedrock_resourcepacks_count times the mtchr of size RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE ]
	//->remaining are serialized bedrock mappings
	private long last = System.currentTimeMillis();
	@Subscribe
	public void onPluginMessageEvent (PluginMessageEvent event) throws IOException {
//        logger.info("Recieved plugin message: {}", event.getIdentifier());
//		logger.info(new String(event.getData()));
		if(GEYSER_UTILS == null)
			return;
		if (!IDENTIFIER.equals(event.getIdentifier())) {
			return;
		}
		// only attempt parsing the data if the source is a backend server
		if (!(event.getSource() instanceof ServerConnection connection)) {
			return;
		}
		if(!config.MAIN_SERVER.isBlank())
			if(!config.MAIN_SERVER.equalsIgnoreCase(connection.getServerInfo().getName()))
				return;
		event.setResult(PluginMessageEvent.ForwardResult.handled());
		if(Long.compareUnsigned(System.currentTimeMillis()-last, 1000) < 0)
			return; //Too quickly
		last = System.currentTimeMillis();
		GEYSER_UTILS.configure(event.getData(), connection.getServerInfo().getAddress());
		logger.info("Configured Geyser support to server {}({})", connection.getServerInfo().getName(), connection.getServerInfo().getAddress());
//		var owner = connection.getServer();
//		{ //Remove all old entries of that server
//			List<String> toRemove = new ArrayList<>();
//			PENDING_RESOURCEPACKS.forEach((a, b)->{
//				if(b == owner) {
//					toRemove.add(a);
//				}
//			});
//			for(var d : toRemove) {
//				PENDING_RESOURCEPACKS.remove(d);
//			}
//		}
//		//Decode data
//		var data = event.getData();
//		int cntr = 0;
//		int amount = Byte.toUnsignedInt(data[cntr]);
//		cntr++;
////		String[] java_resourcepacks = new String[amount];
//		for(int i = 0; i < amount; i++) { //Add new entries
//			var st = new String(data, cntr, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
//			PENDING_RESOURCEPACKS.put(st, owner);
////			java_resourcepacks[i] = st;
//			cntr += RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
//		}
//		amount = Byte.toUnsignedInt(data[cntr]);
//		cntr++;
//		String[] bedrock_resourcepacks = new String[amount];
//		for(int i = 0; i < amount; i++) { //Add new entries
//			var st = new String(data, cntr, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
//			PENDING_RESOURCEPACKS.put(st, owner);
//			bedrock_resourcepacks[i] = st;
//			cntr += RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
//		}
//		boolean includeMappings = cntr != data.length;
//		if(includeMappings) {
//			GeyserConnectionUtils.injectMappings(data, cntr);
//		}
//		//Does nothing if the player is not a bedrock player
//		GeyserConnectionUtilsImpl.sendResourcePacks2BedrockPlayer(connection.getPlayer(), server.getBoundAddress().getPort(), bedrock_resourcepacks);
	}


//	@Subscribe
//	public void onConnectionEvent(PlayerFinishedConfigurationEvent event) {
//		event.server().get
//	}


	@Subscribe
	public void onProxyInitializeEvent(ProxyInitializeEvent event) throws IOException {
		that = this;
		logger.info("Loading RessourcePackManager for Velocity!");
		if (GeyserConnectionUtils.check()) {
			final var packd = dataDirectory.resolve("geyserPacks");
			Files.createDirectories(packd);//Create dirs
			GEYSER_UTILS = new GeyserConnectionUtilsImpl(dataDirectory.resolve("geyserMappings"), dataDirectory.resolve("geyserHost"),
					packd);
			GEYSER_UTILS.enable();
			if(config.MAIN_SERVER.isBlank())
				logger.info("Geyser detected. It is expected that this proxy will ever connect to only one server. Check config to set main server");
			else
				logger.info("Geyser detected. Geyser will support server {}!", config.MAIN_SERVER);
		}
		server.getScheduler().buildTask(this, this::periodicCacheClear)
				.repeat(10, TimeUnit.SECONDS)
				.schedule();
		server.getChannelRegistrar().register(IDENTIFIER);
//        logger.info(" K {}", IDENTIFIER);
	}

	@Subscribe
	public void onProxyShutdownEvent(ProxyShutdownEvent event) {
		service.close();
	}


}
