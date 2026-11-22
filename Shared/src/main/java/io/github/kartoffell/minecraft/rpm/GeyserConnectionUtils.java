package io.github.kartoffell.minecraft.rpm;

import org.geysermc.api.Geyser;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.event.EventRegistrar;
import org.geysermc.geyser.api.event.bedrock.SessionLoadResourcePacksEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineCustomItemsEvent;
import org.geysermc.geyser.api.item.custom.v2.CustomItemBedrockOptions;
import org.geysermc.geyser.api.item.custom.v2.CustomItemDefinition;
import org.geysermc.geyser.api.item.custom.v2.component.java.*;
import org.geysermc.geyser.api.pack.PackCodec;
import org.geysermc.geyser.api.pack.ResourcePack;
import org.geysermc.geyser.api.pack.option.ResourcePackOption;
import org.geysermc.geyser.api.util.CreativeCategory;
import org.geysermc.geyser.api.util.Holders;
import org.geysermc.geyser.api.util.Identifier;

import java.io.File;
import java.util.*;
import java.util.logging.Logger;

/**
 * Geyser Utilities. This houses common functionallity across paper and velocity concerning Bedrock players.
 */
public abstract class GeyserConnectionUtils {

//    public static boolean isBedrockPlayer(PlayerCommonConnection p) {
//        return Objects.requireNonNull(p.getClientBrandName()).equalsIgnoreCase("Geyser");
//    }

//    public static boolean isGeyserPlayerSafe(String brandname) {
//        if(brandname == null)
//            return false;
//        return brandname.equalsIgnoreCase("Geyser");
//    }


    private static byte available = 0;
//    protected static HashMap<String, ResourcePack> BEDROCK_PACK_CACHE = new HashMap<>();
//    protected static Multimap<String, CustomItemData> customItemGeyserMappings = LinkedHashMultimap.create();
//    protected static Multimap<String, ResourcePack> PACKS_TO_SEND = LinkedHashMultimap.create();
    protected RPMEventRegistrar registrar;

    protected List<Map.Entry<Identifier, CustomItemDefinition>> definitionList = new ArrayList<>();
    protected List<ResourcePack> bedrock_packs = new ArrayList<>();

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

//    public void clear() {
////        customItemGeyserMappings.clear();
////        PACKS_TO_SEND.clear();
////        BEDROCK_PACK_CACHE.clear();
//    }

    public boolean isBedrockPlayer(UUID java) {
        return GeyserApi.api().isBedrockPlayer(java);
    }

    /**
     * Gets called once on plugin init (either velocity or paper)
     *
     * Initializes geyser-specific events.
     */
    public void enable() {
        registrar = new RPMEventRegistrar();
        var eb = GeyserApi.api().eventBus();
        eb.subscribe(registrar, SessionLoadResourcePacksEvent.class, registrar::onSessionLoadResourcePacksEvent);
        eb.subscribe(registrar, GeyserDefineCustomItemsEvent.class, registrar::onGeyserDefineCustomItemsEvent);
    }

    public void disable() {

    }

    public abstract void reloadGeyser();

    public synchronized void reload(List<GeyserCustomItemMapping> datas, File[] bedrock_packs, boolean reloadGeyser) {
        definitionList.clear();
        this.bedrock_packs.clear();
        for(final var data : datas)
            registerData(data);
        for(final var pack : bedrock_packs)
            this.bedrock_packs.add(ResourcePack.create(PackCodec.path(pack.toPath())));
        if(reloadGeyser)
            reloadGeyser();
    }
    public void registerData(GeyserCustomItemMapping data) {
        {
            final var custom_item_identifier = data.custom_item_identifier;
//            Bukkit.broadcast(Component.text("CUSTOM ITEM IDENTIFIER: " + identifier + " with dataName " + item.getDataName()));
            final var minecraft_identifier = data.minecraft_identifier;
            {
                final int protectionValue = data.protectionValue();
                final var rawName = data.rawName();
//                Logger.getAnonymousLogger().info("Mapping custom item " + custom_item_identifier + " to " + minecraft_identifier);
                //Bedrock item identifier is the same as the java item model identifier
                final var builder = CustomItemDefinition.builder(Identifier.of(custom_item_identifier), Identifier.of(custom_item_identifier))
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
                                        .icon(custom_item_identifier)
                                        .displayHandheld(data.displayHandheld())
                                        .protectionValue(protectionValue)
//                            .creativeCategory(Objects.requireNonNull(CreativeCategory.fromName(item.getBedrockCreativeCategory().bedrockName())))
                                        .creativeCategory(CreativeCategory.ITEM_COMMAND_ONLY)
                                        .creativeGroup(data.creativeGroup())
                        );

                if (data.consumableSeconds() != null) {
                    final var animation = switch (data.consumableAnimation()) {
                        case "NONE" -> JavaConsumable.Animation.NONE;
                        case "EAT" -> JavaConsumable.Animation.EAT;
                        case "DRINK" -> JavaConsumable.Animation.DRINK;
                        case "BLOCK" -> JavaConsumable.Animation.BLOCK;
                        case "BOW" -> JavaConsumable.Animation.BOW;
                        case "SPEAR" -> JavaConsumable.Animation.SPEAR;
                        case "TRIDENT" -> null;
                        case "CROSSBOW" -> JavaConsumable.Animation.CROSSBOW;
                        case "SPYGLASS" -> JavaConsumable.Animation.SPYGLASS;
                        case "BRUSH" -> JavaConsumable.Animation.BRUSH;
                        case "TOOT_HORN" -> null;
                        case "BUNDLE" -> null;
                        default -> null;
                    };

                    if (animation != null) {
                        builder.component(
                                JavaItemDataComponents.CONSUMABLE,
                                JavaConsumable.builder()
                                        .consumeSeconds(Math.max(data.consumableSeconds(), 0.01f))
                                        .animation(animation)
                                        .build()
                        );
                    } else {
                        builder.removeComponent(JavaItemDataComponents.CONSUMABLE);
                    }
                } else {
                    builder.removeComponent(JavaItemDataComponents.CONSUMABLE);
                }

                if (data.equippableSlot() != null) {
                    final var slot = switch (data.equippableSlot()) {
                        case "HEAD" -> JavaEquippable.EquipmentSlot.HEAD;
                        case "CHEST" -> JavaEquippable.EquipmentSlot.CHEST;
                        case "LEGS" -> JavaEquippable.EquipmentSlot.LEGS;
                        case "HAND", "OFF_HAND" -> null;
                        case "FEET" -> JavaEquippable.EquipmentSlot.FEET;
                        case "BODY" -> JavaEquippable.EquipmentSlot.BODY;
                        case "SADDLE" -> JavaEquippable.EquipmentSlot.SADDLE;
                        default -> null;
                    };

                    if (slot != null) {
                        builder.component(
                                JavaItemDataComponents.EQUIPPABLE,
                                JavaEquippable.builder()
                                        .slot(slot)
                                        .build()
                        );
                    } else {
                        builder.removeComponent(JavaItemDataComponents.EQUIPPABLE);
                    }
                } else {
                    builder.removeComponent(JavaItemDataComponents.EQUIPPABLE);
                }

                if (data.foodNutrition() != null) {
                    final var buil = JavaFoodProperties.builder();
                    if(data.foodCanAlwaysEat() != null)
                        buil.canAlwaysEat(data.foodCanAlwaysEat());
                    if(data.foodNutrition() != null)
                        buil.nutrition(data.foodNutrition());
                    if(data.foodSaturation() != null)
                        buil.saturation(data.foodSaturation());
                    builder.component(
                            JavaItemDataComponents.FOOD,
                            buil.build()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.FOOD);
                }

                if (data.maxDamage() != null) {
                    builder.component(
                            JavaItemDataComponents.MAX_DAMAGE,
                            data.maxDamage()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.MAX_DAMAGE);
                }

                if (data.maxStackSize() != null) {
                    builder.component(
                            JavaItemDataComponents.MAX_STACK_SIZE,
                            data.maxStackSize()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.MAX_STACK_SIZE);
                }

                if (data.useCooldownSeconds() != null) {
                    final var cooldownBuilder = JavaUseCooldown.builder()
                            .seconds(Math.max(data.useCooldownSeconds(), 0.01f));

                    if (data.useCooldownGroup() != null) {
                        final var group = Identifier.of(data.useCooldownGroup());
                        cooldownBuilder.cooldownGroup(group);
                    }

                    builder.component(
                            JavaItemDataComponents.USE_COOLDOWN,
                            cooldownBuilder.build()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.USE_COOLDOWN);
                }

                if (data.enchantable() != null) {
                    builder.component(
                            JavaItemDataComponents.ENCHANTABLE,
                            data.enchantable()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.ENCHANTABLE);
                }

                if (data.toolDefaultMiningSpeed() != null) {
                    final var toolBuilder = JavaTool.builder()
                            .defaultMiningSpeed(data.toolDefaultMiningSpeed());
                    if(data.toolCanDestroyBlocksInCreative() != null)
                        toolBuilder.canDestroyBlocksInCreative(data.toolCanDestroyBlocksInCreative());

                    if(data.toolRules() != null)
                        for (final var rule : data.toolRules()) {
                            @SuppressWarnings("unchecked") final var blocks = (List<String>) rule.get("blocks");
                            if(blocks.isEmpty())
                                continue;

                            final var ruleBuilder = JavaTool.Rule.builder()
                                    .blocks(toGeyserHolders(blocks));

                            final var speed = (Float) rule.get("speed");

                            if (speed != null) {
                                ruleBuilder.speed(Math.max(speed, 0.01f));
                            } else {
                                ruleBuilder.speed(data.toolDefaultMiningSpeed());
                            }

                            toolBuilder.rule(ruleBuilder.build());
                        }

                    builder.component(
                            JavaItemDataComponents.TOOL,
                            toolBuilder.build()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.TOOL);
                }

                if (data.repairableTypes() != null) {
                    builder.component(
                            JavaItemDataComponents.REPAIRABLE,
                            JavaRepairable.of(toGeyserHolders(data.repairableTypes()))
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.REPAIRABLE);
                }

                if (data.enchantmentGlintOverride() != null) {
                    builder.component(
                            JavaItemDataComponents.ENCHANTMENT_GLINT_OVERRIDE,
                            data.enchantmentGlintOverride()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.ENCHANTMENT_GLINT_OVERRIDE);
                }

                if (data.attackRangeMinReach() != null) {
                    final var buil = JavaAttackRange.builder();
                    if(data.attackRangeHitboxMargin() != null)
                        buil.hitboxMargin(data.attackRangeHitboxMargin());
                    if(data.attackRangeMaxCreativeReach() != null)
                        buil.maxCreativeReach(data.attackRangeMaxCreativeReach());
                    if(data.attackRangeMaxReach() != null)
                        buil.maxReach(data.attackRangeMaxReach());
                    if(data.attackRangeMinCreativeReach() != null)
                        buil.minCreativeReach(data.attackRangeMinCreativeReach());
                    if(data.attackRangeMinReach() != null)
                        buil.minReach(data.attackRangeMinReach());
                    builder.component(
                            JavaItemDataComponents.ATTACK_RANGE,
                            buil.build()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.ATTACK_RANGE);
                }

                if (data.kineticWeaponDelayTicks() != null) {
                    final var kineticBuilder = JavaKineticWeapon.builder()
                            .delayTicks(data.kineticWeaponDelayTicks());

                    if (data.kineticWeaponDismountMaxDurationTicks() != null) {
                        kineticBuilder.dismountConditions(
                                JavaKineticWeapon.condition(
                                        data.kineticWeaponDismountMaxDurationTicks(),
                                        data.kineticWeaponDismountMinSpeed(),
                                        data.kineticWeaponDismountMinRelativeSpeed()
                                )
                        );
                    }

                    builder.component(
                            JavaItemDataComponents.KINETIC_WEAPON,
                            kineticBuilder.build()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.KINETIC_WEAPON);
                }

                if (Boolean.TRUE.equals(data.piercingWeapon())) {
                    builder.component(
                            JavaItemDataComponents.PIERCING_WEAPON,
                            JavaPiercingWeapon.instance()
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.PIERCING_WEAPON);
                }

                if (data.swingAnimationDuration() != null) {
                    builder.component(
                            JavaItemDataComponents.SWING_ANIMATION,
                            JavaSwingAnimation.of(data.swingAnimationDuration())
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.SWING_ANIMATION);
                }

                if (data.useEffectsSpeedMultiplier() != null) {
                    builder.component(
                            JavaItemDataComponents.USE_EFFECTS,
                            JavaUseEffects.of(data.useEffectsSpeedMultiplier())
                    );
                } else {
                    builder.removeComponent(JavaItemDataComponents.USE_EFFECTS);
                }
                definitionList.add(Map.entry(Identifier.of(minecraft_identifier), builder.build()));
            }
        }
    }
    private static Holders toGeyserHolders(List<String> list) {
        return Holders.of(
                list.stream()
                        .map(Identifier::of)
                        .toList()
        );
    }



//    public void injectMappings(byte[] dat, int offset) {
//        if (!check())
//            return;
////
////        //TODO
////        {
////            ByteBuffer bb = ByteBuffer.wrap(dat, offset, dat.length - offset);
////            int itms = bb.getShort();
////            for (int i = 0; i < itms; i++) {
////                var keySize = bb.getShort();
////                String key = new String(dat, bb.position(), keySize);
////                bb.position(bb.position() + keySize);
////                int amount = bb.getShort();
////                for (int k = 0; k < amount; k++) {
////                    var itemSize = bb.getShort();
////                    String name = new String(dat, bb.position(), itemSize);
////                    bb.position(bb.position() + itemSize);
////                    int index = bb.getInt();
////                    int size = bb.getInt();
////                    int category = bb.get();
////                    //TODO switch to customItemDefinition (similar to java: uses keys instead of integer indices)
////                    CustomItemOptions itemOptions = CustomItemOptions.builder().customModelData(index).build();
////                    CustomItemData data = CustomItemData.builder().name(name).customItemOptions(itemOptions)
////                            .creativeCategory(category).textureSize(size).build();
//////                    final var data = CustomItemDefinition.builder(Identifier., null)
////                    var col = customItemGeyserMappings.get(key);
////                    customItemGeyserMappings.removeAll(key);
////                    customItemGeyserMappings.putAll(key, col.parallelStream()
////                            .filter((d) -> d.customItemOptions().customModelData().getAsInt() != index).toList());
////                    customItemGeyserMappings.put(key, data);
////                }
////            }
////        }
////        ItemRegistryPopulator.populate(); // invokes onGeyserDefineCustomItemsEvent
//    }

//    public static boolean isGeyserPlayer(UUID uuid) {
//        if (!check())
//            return false;
//        return Geyser.api().connectionByUuid(uuid) != null;
//    }
//
//    public static boolean isGeyserPlayerLoading(UUID uuid) {
//        if (!check())
//            return false;
//        return PACKS_TO_SEND.containsKey(uuid);
//    }
//

    public void onGeyserDefineCustomItemsEvent(GeyserDefineCustomItemsEvent event) {
        for (Map.Entry<Identifier, CustomItemDefinition> e : definitionList) {
            event.register(e.getKey(), e.getValue());
        }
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
//    {
//        if (customItemGeyserMappings == null)
//            return;
//        customItemGeyserMappings.forEach((a, b) -> {
//            event.register(a, b);
//        });
//    }

    public void onSessionLoadResourcePacksEvent(SessionLoadResourcePacksEvent event) {
        if(bedrock_packs == null)
            return;
        for (final var pack : bedrock_packs) {
            event.register(pack, new ResourcePackOption[0]);
            //            Bukkit.broadcast(Component.text("Send pack " + pack.toPath()));
        }
    }
//    {
//        event.connection().
//        String key = event.connection().bedrockUsername();
//        PACKS_TO_SEND.get(key).forEach((a) -> {
//            event.register(a, new ResourcePackOption[0]);
//        });
//        PACKS_TO_SEND.removeAll(key);
//    }
//
//    public static void uninit() {
//        if (!check())
//            return;
//        var eb = GeyserApi.api().eventBus();
//        eb.unregisterAll(registrar);
//    }
//


    public List<Map.Entry<Identifier, CustomItemDefinition>> definitionList() {
        return definitionList;
    }

    public List<ResourcePack> bedrock_packs() {
        return bedrock_packs;
    }

    protected class RPMEventRegistrar implements EventRegistrar {

        public void onGeyserDefineCustomItemsEvent(GeyserDefineCustomItemsEvent e) {
            GeyserConnectionUtils.this.onGeyserDefineCustomItemsEvent(e);
        }

        public void onSessionLoadResourcePacksEvent(SessionLoadResourcePacksEvent e) {
            GeyserConnectionUtils.this.onSessionLoadResourcePacksEvent(e);
        }
    }

}
