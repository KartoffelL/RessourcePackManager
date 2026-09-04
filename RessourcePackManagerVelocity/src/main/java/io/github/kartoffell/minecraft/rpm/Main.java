package io.github.kartoffell.minecraft.rpm;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import com.velocitypowered.api.event.player.ServerResourcePackSendEvent;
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
		 * true to host resourcepacks using the netty server
		 */
		public boolean HOST_RESOURCEPACKS = true;
		/**
		 * Limits the values in the config.
		 */
		public void regenerate() {
			BASE_DOWNLOAD_TIME = Math.max(BASE_DOWNLOAD_TIME, 0);
			DOWNLOAD_TIME_PER_KB = Math.max(DOWNLOAD_TIME_PER_KB, 0);
		}
	}
	/**
	 * Configuration class containing the messages that may be send to the player/ logged in console.
	 */
	public static class Messages {

		public String DOWNLOADING_PACK = "Downloading '%s' (%s)!";
		public String FAILED_INTERNAL_PACK_DOWNLOAD = "Failed to download and redirect the pack! %s";
		public String PLUGIN_LOADED = "Loaded RessourcePackManager for Velocity!";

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
	
	private Messages messages = new Messages();

	public final Logger logger;

	/**
	 * Accesspoint to geyser
	 */
	GeyserConnectionUtilsImpl GEYSER_UTILS;


	public record cachedResourcepack(ByteBuffer data, long startTimeMilli) {
		cachedResourcepack(ByteBuffer data) {
			this(data, System.currentTimeMillis());
		}
	}
	/**
	 * A cache of all resourcepacks. This cache currently never gets cleared.
	 */
	public final Map<String, cachedResourcepack> RESOURCEPACK_CACHE = new ConcurrentHashMap<>();

//	/**
//	 * A Map of valid resourcepacks. When a player connects to a backend-server, it sends a list of randomly generated
//	 * pack names that shall be assigned to that backend.
//	 */
//	public final Map<String, RegisteredServer> PENDING_RESOURCEPACKS = new ConcurrentHashMap<>();

	public record allowedDownloadRedirect(ServerConnection connection, long startTimeMilli) {
		allowedDownloadRedirect(ServerConnection connection) {
			this(connection, System.currentTimeMillis());
		}
	}
	public final Map<String, allowedDownloadRedirect> TEMP_ALLOWED_REDIRECTS = new ConcurrentHashMap<>();

	public final ProxyServer server;
	/**
	 * A list of the server Channels of this Server.
	 */
	List<Channel> serverChannels = new ArrayList<>();
	
	@Inject
	public Main(ProxyServer server, Logger logger, @DataDirectory Path dataDirectory) {
		this.server = server;
		this.logger = logger;
		dataDirectory = dataDirectory.toAbsolutePath();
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
				} else {
					config.regenerate();
					element = new JsonObject();
					element.addProperty("BASE_DOWNLOAD_TIME", config.BASE_DOWNLOAD_TIME);
					element.addProperty("DOWNLOAD_TIME_PER_KB", config.DOWNLOAD_TIME_PER_KB);
					Files.writeString(confPath, element.toString());
				}
			} catch(Exception e) {
				logger.warn("Failed to load config.json. Will use default configuration instead. " + e.getMessage());
			}
			messages = new Messages();
			try{
				final JsonObject element;
				if(Files.exists(messagesPath)) {
					element = JsonParser.parseString(Files.readString(messagesPath)).getAsJsonObject();
					if(element.has("DOWNLOADING_PACK"))
						messages.DOWNLOADING_PACK = element.get("DOWNLOADING_PACK").getAsString();
					if(element.has("FAILED_INTERNAL_PACK_DOWNLOAD"))
						messages.FAILED_INTERNAL_PACK_DOWNLOAD = element.get("FAILED_INTERNAL_PACK_DOWNLOAD").getAsString();
					if(element.has("PLUGIN_LOADED"))
						messages.PLUGIN_LOADED = element.get("PLUGIN_LOADED").getAsString();
				} else {
					config.regenerate();
					element = new JsonObject();
					element.addProperty("DOWNLOADING_PACK", messages.DOWNLOADING_PACK);
					element.addProperty("FAILED_INTERNAL_PACK_DOWNLOAD", messages.FAILED_INTERNAL_PACK_DOWNLOAD);
					element.addProperty("PLUGIN_LOADED", messages.PLUGIN_LOADED);
					Files.writeString(messagesPath, element.toString());
				}
			} catch(Exception e) {
				logger.warn("Failed to load messages.json. Will use default messages instead. " + e.getMessage());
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
				if(System.currentTimeMillis()-b.startTimeMilli > 20_000)
					toRemove.add(a);
			});
			toRemove.forEach(TEMP_ALLOWED_REDIRECTS::remove);
		}
		{	//Removes TEMP_ALLOWED_REDIRECTS that are older than 2mins!
			List<String> toRemove = new ArrayList<>();
			RESOURCEPACK_CACHE.forEach((a, b)->{
				if(System.currentTimeMillis()-b.startTimeMilli > 60_000*2)
					toRemove.add(a);
			});
			toRemove.forEach(RESOURCEPACK_CACHE::remove);
		}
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
						//If pack is not in cache, download it from backend server first.
						if(!RESOURCEPACK_CACHE.containsKey(name)) {
							var address = server.connection.getServerInfo().getAddress();
							final var uri_string = String.format("http://%s:%s/%s", address.getHostString(), address.getPort(), name);
							try { //Download pack from backend server to proxy. We use an insecure connection.
								var url = new URI(uri_string).toURL();
								var connection = url.openConnection();
								var stream = connection.getInputStream();
								int length = Integer.parseInt(connection.getHeaderField(com.google.common.net.HttpHeaders.CONTENT_LENGTH));
								logger.info(String.format(messages.DOWNLOADING_PACK, url, length));
								var file = stream.readNBytes(length); //Read length bytes.
								stream.close();
								RESOURCEPACK_CACHE.put(name, new cachedResourcepack(ByteBuffer.wrap(file)));
							} catch (Exception e) {
								logger.warn(String.format(messages.FAILED_INTERNAL_PACK_DOWNLOAD, e));
							}
						}
						return RESOURCEPACK_CACHE.get(name).data;
					}));
					
				}
			}
		});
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
		logger.info("Got rp request: " + host + " " + url);
		logger.info(host.getPort() + " -> " + url.getPort());
		logger.info(host.getHostString() + " -> " + url.getHost());
		if(host.getPort() != url.getPort())
			return;
		if(!host.getHostString().equals(url.getHost()))
			return;
		//Now we know for sure that the rp in question is a self-hosted one!
		final var str = url.getFile();
		TEMP_ALLOWED_REDIRECTS.put(str.startsWith("/") ? str.substring(1) : str, new allowedDownloadRedirect(connection));
	}



	//Plugin messages are received from a backend to send resource pack names and geyser bedrock mappings.
	//[byte java_resourcepacks_count]+[java_resourcepacks_count times the mtchr of size RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE ]
	//+[byte bedrock_resourcepacks_count]+[bedrock_resourcepacks_count times the mtchr of size RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE ]
	//(if includeMapping=true)+[bedrock_packs_MAP]
	@Subscribe
	public void onPluginMessageFromBackend(PluginMessageEvent event) {
//		if (!IDENTIFIER.equals(event.getIdentifier())) {
//			return;
//		}
//		// only attempt parsing the data if the source is a backend server
//		if (!(event.getSource() instanceof ServerConnection connection)) {
//			return;
//		}
//		event.setResult(PluginMessageEvent.ForwardResult.handled());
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




	@Subscribe
	public void onProxyInitialization(ProxyInitializeEvent event) {
		// Do some operation demanding access to the Velocity API here.
		// For instance, we could register an event:
		server.getChannelRegistrar().register(IDENTIFIER);
		if(GeyserConnectionUtils.check())
			GEYSER_UTILS = new GeyserConnectionUtilsImpl();
		server.getScheduler().buildTask(this, this::periodicCacheClear)
				.repeat(10, TimeUnit.SECONDS)
				.schedule();
		logger.info(String.format(messages.PLUGIN_LOADED));
	}



}
