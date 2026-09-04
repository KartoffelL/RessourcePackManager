package io.github.kartoffell.minecraft.rpm;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import org.geysermc.api.Geyser;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.event.EventRegistrar;
import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineCustomItemsEvent;
import org.geysermc.geyser.api.item.custom.CustomItemData;
import org.geysermc.geyser.api.item.custom.CustomItemOptions;
import org.geysermc.geyser.api.pack.ResourcePack;
import org.geysermc.geyser.api.pack.option.ResourcePackOption;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.UUID;

/**
 * Geyser Utilities
 */
public class GeyserConnectionUtils {

    protected static byte available = 0;
    protected static HashMap<String, ResourcePack> BEDROCK_PACK_CACHE = new HashMap<>();
    protected static Multimap<String, CustomItemData> customItemGeyserMappings = LinkedHashMultimap.create();
    protected static Multimap<String, ResourcePack> PACKS_TO_SEND = LinkedHashMultimap.create();
    protected static reg registrar;

    protected static boolean check() {
        if (available == 0)
            try {
                Geyser.api();
                available = 1;
            } catch (NoClassDefFoundError e) { // If geyser is not installed
                available = -1;
            }
        return available == 1;
    }

    public static void clear() {
        customItemGeyserMappings.clear();
        PACKS_TO_SEND.clear();
        BEDROCK_PACK_CACHE.clear();
    }

    public static boolean init(boolean available, Object ower) {
        if (!available)
            GeyserConnectionUtils.available = -1;
        if (!check())
            return false;
        registrar = new reg();
        var eb = GeyserApi.api().eventBus();
        eb.subscribe(registrar, SessionLoadResourcePacksEvent.class, registrar::onSessionLoadResourcePacksEvent);
        eb.subscribe(registrar, GeyserDefineCustomItemsEvent.class, registrar::onGeyserDefineCustomItemsEvent);
        return true;
    }

    public static void injectMappings(byte[] dat, int offset) {
        if (!check())
            return;

        //TODO
        {
            ByteBuffer bb = ByteBuffer.wrap(dat, offset, dat.length - offset);
            int itms = bb.getShort();
            for (int i = 0; i < itms; i++) {
                var keySize = bb.getShort();
                String key = new String(dat, bb.position(), keySize);
                bb.position(bb.position() + keySize);
                int amount = bb.getShort();
                for (int k = 0; k < amount; k++) {
                    var itemSize = bb.getShort();
                    String name = new String(dat, bb.position(), itemSize);
                    bb.position(bb.position() + itemSize);
                    int index = bb.getInt();
                    int size = bb.getInt();
                    int category = bb.get();
                    //TODO switch to customItemDefinition (similar to java: uses keys instead of integer indices)
                    CustomItemOptions itemOptions = CustomItemOptions.builder().customModelData(index).build();
                    CustomItemData data = CustomItemData.builder().name(name).customItemOptions(itemOptions)
                            .creativeCategory(category).textureSize(size).build();
//                    final var data = CustomItemDefinition.builder(Identifier., null)
                    var col = customItemGeyserMappings.get(key);
                    customItemGeyserMappings.removeAll(key);
                    customItemGeyserMappings.putAll(key, col.parallelStream()
                            .filter((d) -> d.customItemOptions().customModelData().getAsInt() != index).toList());
                    customItemGeyserMappings.put(key, data);
                }
            }
        }
//        ItemRegistryPopulator.populate(); // invokes onGeyserDefineCustomItemsEvent
    }

    public static boolean isGeyserPlayer(UUID uuid) {
        if (!check())
            return false;
        return Geyser.api().connectionByUuid(uuid) != null;
    }

    public static boolean isGeyserPlayerLoading(UUID uuid) {
        if (!check())
            return false;
        return PACKS_TO_SEND.containsKey(uuid);
    }

    public static void onGeyserDefineCustomItemsEvent(GeyserDefineCustomItemsEvent event) {
        if (customItemGeyserMappings == null)
            return;
        customItemGeyserMappings.forEach((a, b) -> {
            event.register(a, b);
        });
    }

    public static void onSessionLoadResourcePacksEvent(SessionLoadResourcePacksEvent event) {
        String key = event.connection().bedrockUsername();
        PACKS_TO_SEND.get(key).forEach((a) -> {
            event.register(a, new ResourcePackOption[0]);
        });
        PACKS_TO_SEND.removeAll(key);
    }

    public static void uninit() {
        if (!check())
            return;
        var eb = GeyserApi.api().eventBus();
        eb.unregisterAll(registrar);
    }

    static class reg implements EventRegistrar {

        public void onGeyserDefineCustomItemsEvent(GeyserDefineCustomItemsEvent e) {
            GeyserConnectionUtils.onGeyserDefineCustomItemsEvent(e);
        }

        public void onSessionLoadResourcePacksEvent(SessionLoadResourcePacksEvent e) {
            GeyserConnectionUtils.onSessionLoadResourcePacksEvent(e);
        }
    }

}
