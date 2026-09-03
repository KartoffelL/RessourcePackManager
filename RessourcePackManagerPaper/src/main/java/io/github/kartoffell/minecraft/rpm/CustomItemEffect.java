package Kartoffel.Licht.minecraft.ressourcepackmanager;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.PaperCustomModelData;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.BiConsumer;

public class CustomItemEffect implements Listener {

    public static CustomItemEffect INSTANCE;
    public CustomItemContainer container;
    public HashMap<Integer, List<BiConsumer<Event, CustomItem>>> subscribed = new HashMap<>();

    public static int getkey(EventType e, EventLocation loc) {
        return ((e.ordinal() << 16) | loc.ordinal());
    }

    public void onEvent(EventType ev, Event e, ItemStack helmet, ItemStack chest, ItemStack leg, ItemStack boot, ItemStack main, ItemStack off) {
        if (container == null)
            return;
        {
            var item = getBy(helmet);
            if (item != null) {
                var d = subscribed.get(getkey(ev, EventLocation.HEAD));
                if (d != null) d.forEach((a) -> a.accept(e, item));
            }
        }
        {
            var item = getBy(chest);
            if (item != null) {
                var d = subscribed.get(getkey(ev, EventLocation.CHEST));
                if (d != null) d.forEach((a) -> a.accept(e, item));
            }
        }
        {
            var item = getBy(leg);
            if (item != null) {
                var d = subscribed.get(getkey(ev, EventLocation.LEG));
                if (d != null) d.forEach((a) -> a.accept(e, item));
            }
        }
        {
            var item = getBy(boot);
            if (item != null) {
                var d = subscribed.get(getkey(ev, EventLocation.FEET));
                if (d != null) d.forEach((a) -> a.accept(e, item));
            }
        }
        {
            var item = getBy(main);
            if (item != null) {
                var d = subscribed.get(getkey(ev, EventLocation.MAIN));
                if (d != null) d.forEach((a) -> a.accept(e, item));
            }
        }
        {
            var item = getBy(off);
            if (item != null) {
                var d = subscribed.get(getkey(ev, EventLocation.OFF));
                if (d != null) d.forEach((a) -> a.accept(e, item));
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPrePlayerAttackEntityEvent(PrePlayerAttackEntityEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_HIT_ENTITY, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of("player", (Supplier<?>)e::getPlayer, "attacked", (Supplier<?>)e::getAttacked)*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBlockBreakEvent(BlockBreakEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_BREAK_BLOCK, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBlockPlaceEvent(BlockPlaceEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_PLACE_BLOCK, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityDamageByEntityEvent(EntityDamageByEntityEvent e) {
        if (e.isCancelled())
            return;
        if (!(e.getEntity() instanceof Player p))
            return;
        final var equip = p.getEquipment();
        onEvent(EventType.PLAYER_RECIEVE_DAMAGE, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityDamageByBlockEvent(EntityDamageByBlockEvent e) {
        if (e.isCancelled())
            return;
        if (!(e.getEntity() instanceof Player p))
            return;
        final var equip = p.getEquipment();
        onEvent(EventType.PLAYER_RECIEVE_BLOCK_DAMAGE, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityDamageByBlockEvent(PlayerJumpEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_JUMP, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityDamageByBlockEvent(PlayerAttemptPickupItemEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_ATTEMPT_PICKUP_ITEM, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerInteractAtEntityEvent(PlayerInteractAtEntityEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_CLICK_ENTITY, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerMoveEvent(PlayerMoveEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_MOVE, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerBedEnterEvent(PlayerBedEnterEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_ENTER_BED, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerBedLeaveEvent(PlayerBedLeaveEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_BED_LEAVE, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerDropItemEvent(PlayerDropItemEvent e) {
        if (e.isCancelled())
            return;
        final var equip = e.getPlayer().getEquipment();
        onEvent(EventType.PLAYER_DROP_ITEM, e, equip.getHelmet(), equip.getChestplate(), equip.getLeggings(), equip.getBoots(), equip.getItemInMainHand(), equip.getItemInOffHand()
                /*Map.of()*/);
    }

    public CustomItem getBy(ItemStack item) {
        if (item == null)
            return null;
        CustomModelData d = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (d == null)  //Is custom item
            return null;
        if (!(d instanceof PaperCustomModelData pd))
            return null;
        List<String> s = pd.strings();
        if (s.size() < 2)
            return null;
        String[] name = s.get(0).split("/", 2);
        String governor = s.get(1);
        if (!governor.equals(CustomItemContainer.defaultGovenor))
            return null;
        CustomItem i = container.getCustomItemByNameOrNull(new NamespacedKey(name[0], name[1]));
        if (i == null)
            return null;
        return i;
    }

    public void registerThis(EventType et, EventLocation el, BiConsumer<Event, CustomItem> c) {
        int key = getkey(et, el);
        if (!INSTANCE.subscribed.containsKey(key))
            INSTANCE.subscribed.put(key, new ArrayList<>(5));
        INSTANCE.subscribed.get(key).add(c);
    }

    public void registerThis(int key, BiConsumer<Event, CustomItem> c) {
        if (!INSTANCE.subscribed.containsKey(key))
            INSTANCE.subscribed.put(key, new ArrayList<>(5));
        INSTANCE.subscribed.get(key).add(c);
    }

    public static enum EventType {
        PLAYER_BREAK_BLOCK(BlockBreakEvent.class),
        PLAYER_PLACE_BLOCK(BlockPlaceEvent.class),
        PLAYER_HIT_ENTITY(PrePlayerAttackEntityEvent.class),
        PLAYER_CLICK_ENTITY(PlayerInteractAtEntityEvent.class),
        PLAYER_RECIEVE_DAMAGE(EntityDamageByEntityEvent.class),
        PLAYER_RECIEVE_BLOCK_DAMAGE(EntityDamageByBlockEvent.class),
        PLAYER_JUMP(PlayerJumpEvent.class),
        PLAYER_ATTEMPT_PICKUP_ITEM(PlayerAttemptPickupItemEvent.class),
        PLAYER_DROP_ITEM(PlayerDropItemEvent.class),
        PLAYER_BED_LEAVE(PlayerBedLeaveEvent.class),
        PLAYER_MOVE(PlayerMoveEvent.class),
        PLAYER_ENTER_BED(PlayerBedEnterEvent.class);
        public Class<? extends Event> c;

        private EventType(Class<? extends Event> c) {
            this.c = c;
        }
    }

    public static enum EventLocation {
        HEAD,
        CHEST,
        LEG,
        FEET,
        MAIN,
        OFF
    }


}
