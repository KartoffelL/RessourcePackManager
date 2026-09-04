package io.github.kartoffell.minecraft.rpm;

import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineCustomItemsEvent;
import org.geysermc.geyser.api.pack.PackCodec;
import org.geysermc.geyser.api.pack.ResourcePack;

import com.velocitypowered.api.proxy.Player;

public class GeyserConnectionUtilsImpl extends GeyserConnectionUtils{
    @Override
    public void onGeyserDefineCustomItemsEvent(GeyserDefineCustomItemsEvent event) {

    }

    @Override
    public void onSessionLoadResourcePacksEvent(SessionLoadResourcePacksEvent event) {

    }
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
//	public static void reconnectBedrockPlayer(Player p) {
//		if(!check())
//			return;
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
