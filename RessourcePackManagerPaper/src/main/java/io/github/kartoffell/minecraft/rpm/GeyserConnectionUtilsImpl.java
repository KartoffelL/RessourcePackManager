package io.github.kartoffell.minecraft.rpm;

import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.tag.Tag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.geysermc.api.Geyser;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineCustomItemsEvent;
import org.geysermc.geyser.api.item.custom.v2.CustomItemBedrockOptions;
import org.geysermc.geyser.api.item.custom.v2.CustomItemDefinition;
import org.geysermc.geyser.api.item.custom.v2.component.java.*;
import org.geysermc.geyser.api.pack.PackCodec;
import org.geysermc.geyser.api.pack.ResourcePack;
import org.geysermc.geyser.api.pack.option.ResourcePackOption;
import org.geysermc.geyser.api.predicate.MatchPredicate;
import org.geysermc.geyser.api.predicate.item.ItemMatchPredicate;
import org.geysermc.geyser.api.util.CreativeCategory;
import org.geysermc.geyser.api.util.Holders;
import org.geysermc.geyser.api.util.Identifier;

import java.io.File;
import java.util.Collection;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * This class is for connecting the paper rpm plugin to a local (paper) version of geyser.
 */
public class GeyserConnectionUtilsImpl extends GeyserConnectionUtils {

    //returns a list of packwraps, or null if the rpm is not enabled.
    private final Supplier<File[]> pack_provider;
    private final Supplier<CustomItemContainer> item_provider;

    public GeyserConnectionUtilsImpl(Supplier<File[]> provider, Supplier<CustomItemContainer> item_provider) {
        this.pack_provider = provider;
        this.item_provider = item_provider;
    }


    public boolean isGeyserPlayer(PlayerConfigurationConnection connection) {
        return Geyser.api().isBedrockPlayer(Objects.requireNonNull(connection.getProfile().getId()));
    }
    public boolean isGeyserPlayer(PlayerGameConnection connection) {
        return Geyser.api().isBedrockPlayer(connection.getPlayer().getUniqueId());
    }

//    private ResourcePack createOrGet(String host, RessourcepackInfoWrap inf) {
//        var key = inf.getMatchr();
//        if (!BEDROCK_PACK_CACHE.containsKey(key)) {
//            var a = inf.toRessourcepackInfo(host);
//            BEDROCK_PACK_CACHE.put(key, ResourcePack.create(PackCodec.url(a.uri().toString())));
//        }
//        return BEDROCK_PACK_CACHE.get(key);
//    }

    public String getPlayerName(Player p) {
        if (!check())
            return p.getName();
        var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
        if (con == null)
            return p.getName();
        return con.bedrockUsername();
    }

    public void reconnectPlayer(Player p) {
        if (!check())
            return;
//		p.getConnection().transfer(addr.getHostString(), addr.getPort());
        var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
        con.transfer(con.joinAddress(), con.joinPort());
//		p

    }

//    public void sendResourcePacks2BedrockPlayer(Player p, int PORT, RessourcepackInfoWrap... other) {
//        String key = getPlayerName(p);
//        if (!check()) {
//            return;
//        }
//        var con = GeyserApi.api().connectionByUuid(p.getUniqueId());
//        if (con == null)
//            return;
//        String host = String.format("%s:%s", con.joinAddress(), PORT);
//        for (var o : other)
//            PACKS_TO_SEND.put(key, createOrGet(host, o));
//        con.transfer(con.joinAddress(), con.joinPort()); // Make player rejoin
//    }

    public void reload() {

    }


    public double getArmorProtection(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return 0.0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasAttributeModifiers()) {
            Collection<AttributeModifier> modifiers = meta.getAttributeModifiers(Attribute.ARMOR);
            if (modifiers != null && !modifiers.isEmpty()) {
                return modifiers.stream()
                        .mapToDouble(AttributeModifier::getAmount)
                        .sum();
            }
        }
        final var defaultModifiers = item.getType().getDefaultAttributeModifiers();
        return defaultModifiers.get(Attribute.ARMOR).stream()
                .mapToDouble(AttributeModifier::getAmount)
                .sum();
    }

    @Override
    public void onGeyserDefineCustomItemsEvent(GeyserDefineCustomItemsEvent event) {
        final var serirializer = LegacyComponentSerializer.legacySection();
        item_provider.get().getParsedItems().forEach((identifier, item)->{
            final var custom_item_identifier = Identifier.of(identifier.namespace(), identifier.getKey());
            Bukkit.broadcast(Component.text("CUSTOM ITEM IDENTIFIER: " + identifier + " with dataName " + item.getDataName()));
            final var minecraft_identifier = Identifier.of(item.getMat().name().toLowerCase());
            final var bukkit_item = item.getItem();
            try{
                final int protectionValue = (int) getArmorProtection(bukkit_item);
                final var rawName = serirializer.serialize(bukkit_item.displayName());
                final var builder = CustomItemDefinition.builder(custom_item_identifier, custom_item_identifier)
                        .displayName(rawName)
//                        .predicate(ItemMatchPredicate.customModelData(0, item.getDataName())
//                                .and(ItemMatchPredicate.customModelData(1, CustomItemContainer.defaultGovenor)))
//                        .predicate((a)->{
//                            Bukkit.broadcast(Component.text("Predicate: " + a.customModelDataString(0) + " " + a.customModelDataString(1)));
//                            Bukkit.broadcast(Component.text(a.count() + " " + item.getDataName()));
//                            if(!CustomItemContainer.defaultGovenor.equals(a.customModelDataString(1)))
//                                return false;
//                            return item.getDataName().equals(a.customModelDataString(0));
//                        })
                        .bedrockOptions(CustomItemBedrockOptions.builder()
                                .allowOffhand(true)
                                .icon(custom_item_identifier.toString())
                                .displayHandheld(item.isHandheld())
                                .protectionValue(protectionValue)
                                .creativeCategory(Objects.requireNonNull(CreativeCategory.fromName(item.getBedrockCreativeCategory().bedrockName())))
                                .creativeGroup(item.getBedrockCreativeGroup())
                        );
                if (bukkit_item.hasData(DataComponentTypes.CONSUMABLE)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.CONSUMABLE);
                    assert dataComponent != null;
                    final var animation = switch (dataComponent.animation()) {
                        case NONE -> JavaConsumable.Animation.NONE;
                        case EAT -> JavaConsumable.Animation.EAT;
                        case DRINK -> JavaConsumable.Animation.DRINK;
                        case BLOCK -> JavaConsumable.Animation.BLOCK;
                        case BOW -> JavaConsumable.Animation.BOW;
                        case SPEAR -> JavaConsumable.Animation.SPEAR;
                        case TRIDENT -> null;
                        case CROSSBOW -> JavaConsumable.Animation.CROSSBOW;
                        case SPYGLASS -> JavaConsumable.Animation.SPYGLASS;
                        case BRUSH -> JavaConsumable.Animation.BRUSH;
                        case TOOT_HORN -> null;
                        case BUNDLE -> null;
                    };
                    if(animation != null)
                        builder.component(JavaItemDataComponents.CONSUMABLE,
                                JavaConsumable.builder()
                                        .consumeSeconds(Math.max(dataComponent.consumeSeconds(), 0.01f))
                                        .animation(animation)
                                        .build());
                } else
                    builder.removeComponent(JavaItemDataComponents.CONSUMABLE);

                if (bukkit_item.hasData(DataComponentTypes.EQUIPPABLE)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.EQUIPPABLE);
                    assert dataComponent != null;
                    final var slot = switch (dataComponent.slot()) {
                        case HEAD -> JavaEquippable.EquipmentSlot.HEAD;
                        case CHEST -> JavaEquippable.EquipmentSlot.CHEST;
                        case LEGS -> JavaEquippable.EquipmentSlot.LEGS;
                        case HAND -> null;
                        case OFF_HAND -> null;
                        case FEET -> JavaEquippable.EquipmentSlot.FEET;
                        case BODY -> JavaEquippable.EquipmentSlot.BODY;
                        case SADDLE -> JavaEquippable.EquipmentSlot.SADDLE;
                    };
                    if(slot != null)
                        builder.component(JavaItemDataComponents.EQUIPPABLE,
                                JavaEquippable.builder()
                                        .slot(slot)
                                        .build());
                }
                else
                    builder.removeComponent(JavaItemDataComponents.EQUIPPABLE);

                if (bukkit_item.hasData(DataComponentTypes.FOOD)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.FOOD);
                    assert dataComponent != null;

                    builder.component(JavaItemDataComponents.FOOD,
                            JavaFoodProperties.builder()
                                    .canAlwaysEat(dataComponent.canAlwaysEat())
                                    .nutrition(dataComponent.nutrition())
                                    .saturation(dataComponent.saturation())
                                    .build());
                } else
                    builder.removeComponent(JavaItemDataComponents.FOOD);

                if (bukkit_item.hasData(DataComponentTypes.MAX_DAMAGE)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.MAX_DAMAGE);
                    assert dataComponent != null;
                    builder.component(
                            JavaItemDataComponents.MAX_DAMAGE,
                            dataComponent
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.MAX_DAMAGE);

                if (bukkit_item.hasData(DataComponentTypes.MAX_STACK_SIZE)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.MAX_STACK_SIZE);
                    assert dataComponent != null;
                    builder.component(
                            JavaItemDataComponents.MAX_STACK_SIZE,
                            dataComponent
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.MAX_STACK_SIZE);

                if (bukkit_item.hasData(DataComponentTypes.USE_COOLDOWN)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.USE_COOLDOWN);
                    assert dataComponent != null;
                    final var group = dataComponent.cooldownGroup();
                    final var cooldnBuilder =  JavaUseCooldown.builder()
                            .seconds(Math.max(dataComponent.seconds(), 0.01f));
                    if(group != null)
                        cooldnBuilder.cooldownGroup(
                            Identifier.of(group.namespace(), group.value()));

                    builder.component(JavaItemDataComponents.USE_COOLDOWN,
                           cooldnBuilder
                                    .build());
                } else
                    builder.removeComponent(JavaItemDataComponents.USE_COOLDOWN);

                if (bukkit_item.hasData(DataComponentTypes.ENCHANTABLE)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.ENCHANTABLE);
                    assert dataComponent != null;
                    builder.component(
                            JavaItemDataComponents.ENCHANTABLE,
                            dataComponent.value()
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.ENCHANTABLE);

                if (bukkit_item.hasData(DataComponentTypes.TOOL)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.TOOL);
                    assert dataComponent != null;

                    final var toolBuilder = JavaTool.builder()
                            .defaultMiningSpeed(dataComponent.defaultMiningSpeed())
                            .canDestroyBlocksInCreative(dataComponent.canDestroyBlocksInCreative());

                    for (final var rule : dataComponent.rules()) {
                        final var blocks = rule.blocks();
                        final var toolBuilderD = JavaTool.Rule.builder()
                                .blocks(toGeyserHolders(blocks));
                        final var speed = rule.speed();
                        if(speed != null)
                            toolBuilderD.speed(Math.max(speed, 0.01f));
                        /*
                         * Paper's Tool.Rule uses RegistryKeySet<BlockType>, while Geyser's
                         * JavaTool.Rule uses Holders.
                         *
                         * See the helper below for converting the RegistryKeySet.
                         */
                        toolBuilder.rule(
                                toolBuilderD
                                        .build()
                        );
                    }

                    builder.component(
                            JavaItemDataComponents.TOOL,
                            toolBuilder.build()
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.TOOL);

                if (bukkit_item.hasData(DataComponentTypes.REPAIRABLE)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.REPAIRABLE);
                    assert dataComponent != null;

                    builder.component(
                            JavaItemDataComponents.REPAIRABLE,
                            JavaRepairable.of(toGeyserHolders(dataComponent.types()))
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.REPAIRABLE);

                if (bukkit_item.hasData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
                    assert dataComponent != null;

                    builder.component(
                            JavaItemDataComponents.ENCHANTMENT_GLINT_OVERRIDE,
                            dataComponent  //Boolean value
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.ENCHANTMENT_GLINT_OVERRIDE);

                if (bukkit_item.hasData(DataComponentTypes.ATTACK_RANGE)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.ATTACK_RANGE);
                    assert dataComponent != null;

                    builder.component(JavaItemDataComponents.ATTACK_RANGE,
                            JavaAttackRange.builder()
                                    .hitboxMargin(dataComponent.hitboxMargin())
                                    .maxCreativeReach(dataComponent.maxCreativeReach())
                                    .maxReach(dataComponent.maxReach())
                                    .minCreativeReach(dataComponent.minCreativeReach())
                                    .minReach(dataComponent.minReach())
                                    .build());
                } else
                    builder.removeComponent(JavaItemDataComponents.ATTACK_RANGE);

                if (bukkit_item.hasData(DataComponentTypes.KINETIC_WEAPON)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.KINETIC_WEAPON);
                    assert dataComponent != null;

                    final var kineticBuilder = JavaKineticWeapon.builder()
                            .delayTicks(dataComponent.delayTicks());

                    final var dismountConditions = dataComponent.dismountConditions();

                    if (dismountConditions != null) {
                        kineticBuilder.dismountConditions(
                                JavaKineticWeapon.condition(
                                        dismountConditions.maxDurationTicks(),
                                        dismountConditions.minSpeed(),
                                        dismountConditions.minRelativeSpeed()
                                )
                        );
                    }

                    builder.component(
                            JavaItemDataComponents.KINETIC_WEAPON,
                            kineticBuilder.build()
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.KINETIC_WEAPON);

                if (bukkit_item.hasData(DataComponentTypes.PIERCING_WEAPON)) {
                    /*
                     * JavaPiercingWeapon is currently a marker component in Geyser V2.
                     *
                     * Paper's additional properties (dismounts, dealsKnockback,
                     * sound and hitSound) do not exist in JavaPiercingWeapon.
                     */
                    builder.component(
                            JavaItemDataComponents.PIERCING_WEAPON,
                            JavaPiercingWeapon.instance()
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.PIERCING_WEAPON);

                if (bukkit_item.hasData(DataComponentTypes.SWING_ANIMATION)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.SWING_ANIMATION);
                    assert dataComponent != null;

                    builder.component(
                            JavaItemDataComponents.SWING_ANIMATION,
                            JavaSwingAnimation.of(dataComponent.duration())
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.SWING_ANIMATION);

                if (bukkit_item.hasData(DataComponentTypes.USE_EFFECTS)) {
                    final var dataComponent = bukkit_item.getData(DataComponentTypes.USE_EFFECTS);
                    assert dataComponent != null;

                    builder.component(
                            JavaItemDataComponents.USE_EFFECTS,
                            JavaUseEffects.of(dataComponent.speedMultiplier())
                    );
                } else
                    builder.removeComponent(JavaItemDataComponents.USE_EFFECTS);
                event.register(minecraft_identifier, builder.build());
            } catch (Exception e) {
                Main.that.log.warning(String.format("Failed to create bedrock mapping for custom item %s! %s", item.getDataName(), e));
            }
        });

//
//        //TODO
//        {
//            ByteBuffer bb = ByteBuffer.wrap(dat, offset, dat.length - offset);
//            int itms = bb.getShort();
//            for (int i = 0; i < itms; i++) {
//                var keySize = bb.getShort();
//                String key = new String(dat, bb.position(), keySize);
//                bb.position(bb.position() + keySize);
//                int amount = bb.getShort();
//                for (int k = 0; k < amount; k++) {
//                    var itemSize = bb.getShort();
//                    String name = new String(dat, bb.position(), itemSize);
//                    bb.position(bb.position() + itemSize);
//                    int index = bb.getInt();
//                    int size = bb.getInt();
//                    int category = bb.get();
//                    //TODO switch to customItemDefinition (similar to java: uses keys instead of integer indices)
//                    CustomItemOptions itemOptions = CustomItemOptions.builder().customModelData(index).build();
//                    CustomItemData data = CustomItemData.builder().name(name).customItemOptions(itemOptions)
//                            .creativeCategory(category).textureSize(size).build();
////                    final var data = CustomItemDefinition.builder(Identifier., null)
//                    var col = customItemGeyserMappings.get(key);
//                    customItemGeyserMappings.removeAll(key);
//                    customItemGeyserMappings.putAll(key, col.parallelStream()
//                            .filter((d) -> d.customItemOptions().customModelData().getAsInt() != index).toList());
//                    customItemGeyserMappings.put(key, data);
//                }
//            }
//        }
//        ItemRegistryPopulator.populate(); // invokes onGeyserDefineCustomItemsEvent


    }


    private static <T extends Keyed> Holders toGeyserHolders(
            RegistryKeySet<T> keySet
    ) {
        if (keySet instanceof Tag<T> tag) {
            final var tagKey = tag.tagKey().key();

            return Holders.ofTag(
                    Identifier.of(
                            tagKey.namespace(),
                            tagKey.value()
                    )
            );
        }

        return Holders.of(
                keySet.values().stream()
                        .map(TypedKey::key)
                        .map(key -> Identifier.of(
                                key.namespace(),
                                key.value()
                        ))
                        .toList()
        );
    }

    @Override
    public void onSessionLoadResourcePacksEvent(SessionLoadResourcePacksEvent event) {
        for (final var pack : pack_provider.get()) {
            event.register(ResourcePack.create(PackCodec.path(pack.toPath())), new ResourcePackOption[0]);
            Bukkit.broadcast(Component.text("Send pack " + pack.toPath()));
        }
    }
}
