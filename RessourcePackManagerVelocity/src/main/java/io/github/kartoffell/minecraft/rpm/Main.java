package Kartoffel.Licht.minecraft.ressourcepackmanager;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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
import com.velocitypowered.api.proxy.server.RegisteredServer;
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

		public String CONFIG_LOAD_FAIL = "Failed to load config! %s";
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

	public Map<String, ByteBuffer> PACK_CACHE = new ConcurrentHashMap<>();

	public Map<String, RegisteredServer> PACK_OWNERS = new HashMap<>();

	public final ProxyServer server;
	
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
				logger.warn("Failed to load config.json. Will use default configuration instead. ");
				e.printStackTrace();
			}
			messages = new Messages();
			try{
				final JsonObject element;
				if(Files.exists(messagesPath)) {
					element = JsonParser.parseString(Files.readString(messagesPath)).getAsJsonObject();
					if(element.has("CONFIG_LOAD_FAIL"))
						messages.CONFIG_LOAD_FAIL = element.get("CONFIG_LOAD_FAIL").getAsString();
					if(element.has("DOWNLOADING_PACK"))
						messages.DOWNLOADING_PACK = element.get("DOWNLOADING_PACK").getAsString();
					if(element.has("FAILED_INTERNAL_PACK_DOWNLOAD"))
						messages.FAILED_INTERNAL_PACK_DOWNLOAD = element.get("FAILED_INTERNAL_PACK_DOWNLOAD").getAsString();
					if(element.has("PLUGIN_LOADED"))
						messages.PLUGIN_LOADED = element.get("PLUGIN_LOADED").getAsString();
				} else {
					config.regenerate();
					element = new JsonObject();
					element.addProperty("CONFIG_LOAD_FAIL", messages.CONFIG_LOAD_FAIL);
					element.addProperty("DOWNLOADING_PACK", messages.DOWNLOADING_PACK);
					element.addProperty("FAILED_INTERNAL_PACK_DOWNLOAD", messages.FAILED_INTERNAL_PACK_DOWNLOAD);
					element.addProperty("PLUGIN_LOADED", messages.PLUGIN_LOADED);
					Files.writeString(messagesPath, element.toString());
				}
			} catch(Exception e) {
				logger.warn("Failed to load messages.json. Will use default configuration instead.");
				e.printStackTrace();
			}
		} catch (IOException e) {
			logger.warn(String.format(messages.CONFIG_LOAD_FAIL, e));
			e.printStackTrace();
		}
		{ //Update fields
			RessourcepackConnectionUtil.BASE_DOWNLOAD_TIME = config.BASE_DOWNLOAD_TIME;
			RessourcepackConnectionUtil.DOWNLOAD_TIME_PER_KB = config.DOWNLOAD_TIME_PER_KB;
		}
	}

	@Subscribe
	public void onListenerBoundEvent(ListenerBoundEvent event) {
		var serv = (VelocityServer)server;
		ConnectionManager cm = getField(serv, "cm");
		Multimap<InetSocketAddress, Endpoint> endpoints = getField(cm, "endpoints");
		endpoints.forEach((asd, b)->{ //Check for new channels!
			if(b.getType() == ListenerType.MINECRAFT) {
				var c = b.getChannel();
				if(!serverChannels.contains(c)) {
					serverChannels.add(c);
					var p = c.pipeline();
					p.addFirst(RessourcepackConnectionUtil.HANDLER_NAME, new RessourcepackConnectionUtil((a)->{
						var server = PACK_OWNERS.get(a);
						if(server == null) {
							return null;
						}
						synchronized (PACK_CACHE) { //Synchronize, since another thread might be already downloading that file
							if(!PACK_CACHE.containsKey(a)) {
								try {
									var address = server.getServerInfo().getAddress();
									var url = new URI(String.format("http://%s:%s/%s", address.getHostString(), address.getPort(), a)).toURL();
									var connection = url.openConnection();
									var stream = connection.getInputStream();
									int length = Integer.parseInt(connection.getHeaderField(com.google.common.net.HttpHeaders.CONTENT_LENGTH));
									logger.info(String.format(messages.DOWNLOADING_PACK, url.toString(), length));
									var file = stream.readNBytes(length); //Read length bytes.
									stream.close();
									PACK_CACHE.put(a, ByteBuffer.wrap(file));
								} catch (Exception e) {
									logger.warn(String.format(messages.FAILED_INTERNAL_PACK_DOWNLOAD, e));
								}
							}
							return PACK_CACHE.get(a);
						}
					}));
					
				}
			}
		});
	}

	@Subscribe
	public void onPluginMessageFromBackend(PluginMessageEvent event) {
		if (!IDENTIFIER.equals(event.getIdentifier())) {
			return;
		}
		event.setResult(PluginMessageEvent.ForwardResult.handled());
		// only attempt parsing the data if the source is a backend server
		if (!(event.getSource() instanceof ServerConnection connection)) {
			return;
		}
		var owner = connection.getServer();
		System.out.println("Got plugin message! " + owner);
		{ //Remove all old entries
			List<String> toRemove = new ArrayList<>();
			PACK_OWNERS.forEach((a, b)->{
				if(b == owner) {
					toRemove.add(a);
				}
			});
			for(var d : toRemove) {
				PACK_OWNERS.remove(d);
			}
		}
		var data = event.getData();
		int cntr = 0;
		int amount = Byte.toUnsignedInt(data[cntr]);
		cntr++;
		String[] packs = new String[amount];
		for(int i = 0; i < amount; i++) { //Add new entries
			var st = new String(data, cntr, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
			PACK_OWNERS.put(st, owner);
			packs[i] = st;
			cntr += RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
		}
		amount = Byte.toUnsignedInt(data[cntr]);
		cntr++;
		String[] packsB = new String[amount];
		for(int i = 0; i < amount; i++) { //Add new entries
			var st = new String(data, cntr, RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE);
			PACK_OWNERS.put(st, owner);
			packsB[i] = st;
			cntr += RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE;
		}
		if(cntr != data.length) {
			GeyserConnectionUtils.injectMappings(data, cntr);
		}

		{
			GeyserConnectionUtilsImpl.sendResourcePacks2BedrockPlayer(connection.getPlayer(), server.getBoundAddress().getPort(), packsB);
		}
	}




	@Subscribe
	public void onProxyInitialization(ProxyInitializeEvent event) {
		// Do some operation demanding access to the Velocity API here.
		// For instance, we could register an event:
		server.getChannelRegistrar().register(IDENTIFIER);
		GeyserConnectionUtils.init(true, this);
		logger.info(String.format(messages.PLUGIN_LOADED));
	}



}
