package Kartoffel.Licht.minecraft.ressourcepackmanager;

import org.bukkit.entity.Player;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.pack.PackCodec;
import org.geysermc.geyser.api.pack.ResourcePack;

public class GeyserConnectionUtilsImpl extends GeyserConnectionUtils {


    private static ResourcePack createOrGet(String host, RessourcepackInfoWrap inf) {
        var key = inf.getMatchr();
        if (!BEDROCK_PACK_CACHE.containsKey(key)) {
            var a = inf.toRessourcepackInfo(host);
            BEDROCK_PACK_CACHE.put(key, ResourcePack.create(PackCodec.url(a.uri().toString())));
        }
        return BEDROCK_PACK_CACHE.get(key);
    }

    public static String getPlayerName(Player p) {
        if (!check())
            return p.getName();
        var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
        if (con == null)
            return p.getName();
        return con.bedrockUsername();
    }

    public static void reconnectPlayer(Player p) {
        if (!check())
            return;
//		p.getConnection().transfer(addr.getHostString(), addr.getPort());
        var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
        con.transfer(con.joinAddress(), con.joinPort());
//		p

    }

    public static void sendResourcePacks2BedrockPlayer(Player p, int PORT, RessourcepackInfoWrap... other) {
        String key = getPlayerName(p);
        if (!check()) {
            return;
        }
        var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
        if (con == null)
            return;
        String host = String.format("%s:%s", con.joinAddress(), PORT);
        for (var o : other)
            PACKS_TO_SEND.put(key, createOrGet(host, o));
        con.transfer(con.joinAddress(), con.joinPort()); // Make player rejoin
    }


}
