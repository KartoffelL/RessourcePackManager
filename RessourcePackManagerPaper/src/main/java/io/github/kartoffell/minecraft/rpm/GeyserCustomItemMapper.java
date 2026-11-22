package io.github.kartoffell.minecraft.rpm;

import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.serializer.ComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.logging.Logger;

public class GeyserCustomItemMapper {


    public static GeyserCustomItemMapping map(NamespacedKey identifier, CustomItem item, ComponentSerializer<Component, TextComponent, String> serializer) {
        final var data = new GeyserCustomItemMapping();
//            Bukkit.broadcast(Component.text("CUSTOM ITEM IDENTIFIER: " + identifier + " with dataName " + item.getDataName()));
        data.minecraft_identifier = item.getMat().name().toLowerCase();
        final var bukkit_item = item.getItem();
        data.rawName = serializer.serialize(bukkit_item.displayName());
        data.allowOffhand = true;
        data.custom_item_identifier = identifier.toString();
        if(data.custom_item_identifier.startsWith("minecraft:")) {
            throw new IllegalArgumentException("Identifier " + identifier + " Cannot use minecraft namespace!");
        }
        data.icon = data.custom_item_identifier;
        data.displayHandheld = item.isHandheld();
        data.protectionValue = (int) getArmorProtection(bukkit_item);
//        .creativeCategory(CreativeCategory.ITEM_COMMAND_ONLY)
        data.creativeGroup(item.getBedrockCreativeGroup());
        if (bukkit_item.hasData(DataComponentTypes.CONSUMABLE)) {
            final var value = bukkit_item.getData(DataComponentTypes.CONSUMABLE);
            assert value != null;

            data.consumableSeconds(value.consumeSeconds());
            data.consumableAnimation(value.animation().name());
        } else {
            data.consumableSeconds(null);
            data.consumableAnimation(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.EQUIPPABLE)) {
            final var value = bukkit_item.getData(DataComponentTypes.EQUIPPABLE);
            assert value != null;

            data.equippableSlot(value.slot().name());
        } else {
            data.equippableSlot(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.FOOD)) {
            final var value = bukkit_item.getData(DataComponentTypes.FOOD);
            assert value != null;

            data.foodCanAlwaysEat(value.canAlwaysEat());
            data.foodNutrition(value.nutrition());
            data.foodSaturation(value.saturation());
        } else {
            data.foodCanAlwaysEat(null);
            data.foodNutrition(null);
            data.foodSaturation(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.MAX_DAMAGE)) {
            data.maxDamage(bukkit_item.getData(DataComponentTypes.MAX_DAMAGE));
        } else {
            data.maxDamage(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.MAX_STACK_SIZE)) {
            data.maxStackSize(bukkit_item.getData(DataComponentTypes.MAX_STACK_SIZE));
        } else {
            data.maxStackSize(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.USE_COOLDOWN)) {
            final var value = bukkit_item.getData(DataComponentTypes.USE_COOLDOWN);
            assert value != null;

            data.useCooldownSeconds(value.seconds());
            data.useCooldownGroup(
                    value.cooldownGroup() == null
                            ? null
                            : value.cooldownGroup().namespace()
                            + ":"
                            + value.cooldownGroup().value()
            );
        } else {
            data.useCooldownSeconds(null);
            data.useCooldownGroup(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.ENCHANTABLE)) {
            final var value = bukkit_item.getData(DataComponentTypes.ENCHANTABLE);
            assert value != null;

            data.enchantable(value.value());
        } else {
            data.enchantable(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.TOOL)) {
            final var value = bukkit_item.getData(DataComponentTypes.TOOL);
            assert value != null;

            data.toolDefaultMiningSpeed(value.defaultMiningSpeed());
            data.toolCanDestroyBlocksInCreative(value.canDestroyBlocksInCreative());

            final var rules = new ArrayList<Map<String, Object>>();

            for (final var rule : value.rules()) {
                final var ruleData = new HashMap<String, Object>();

                final var blockKeys = new ArrayList<String>();

                /*
                 * RegistryKeySet<BlockType> must be flattened to registry-key strings.
                 *
                 * Replace the body of this loop with the appropriate Paper registry
                 * iteration/accessor for the exact Paper version you compile against.
                 */
                for (final var block : rule.blocks()) {
                    blockKeys.add(
                            block.key().namespace()
                                    + ":"
                                    + block.key().value()
                    );
                }

                ruleData.put("blocks", blockKeys);
                ruleData.put("speed", rule.speed());

                rules.add(ruleData);
            }

            data.toolRules(rules);
        } else {
            data.toolDefaultMiningSpeed(null);
            data.toolCanDestroyBlocksInCreative(null);
            data.toolRules(List.of());
        }

        if (bukkit_item.hasData(DataComponentTypes.REPAIRABLE)) {
            final var value = bukkit_item.getData(DataComponentTypes.REPAIRABLE);
            assert value != null;

            final var types = new ArrayList<String>();

            for (final var type : value.types()) {
                types.add(
                        type.key().namespace()
                                + ":"
                                + type.key().value()
                );
            }

            data.repairableTypes(types);
        } else {
            data.repairableTypes(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE)) {
            data.enchantmentGlintOverride(
                    bukkit_item.getData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE)
            );
        } else {
            data.enchantmentGlintOverride(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.ATTACK_RANGE)) {
            final var value = bukkit_item.getData(DataComponentTypes.ATTACK_RANGE);
            assert value != null;

            data.attackRangeHitboxMargin(value.hitboxMargin());
            data.attackRangeMaxCreativeReach(value.maxCreativeReach());
            data.attackRangeMaxReach(value.maxReach());
            data.attackRangeMinCreativeReach(value.minCreativeReach());
            data.attackRangeMinReach(value.minReach());
        } else {
            data.attackRangeHitboxMargin(null);
            data.attackRangeMaxCreativeReach(null);
            data.attackRangeMaxReach(null);
            data.attackRangeMinCreativeReach(null);
            data.attackRangeMinReach(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.KINETIC_WEAPON)) {
            final var value = bukkit_item.getData(DataComponentTypes.KINETIC_WEAPON);
            assert value != null;

            data.kineticWeaponDelayTicks(value.delayTicks());

            final var dismount = value.dismountConditions();

            if (dismount != null) {
                data.kineticWeaponDismountMaxDurationTicks(
                        dismount.maxDurationTicks()
                );
                data.kineticWeaponDismountMinSpeed(
                        dismount.minSpeed()
                );
                data.kineticWeaponDismountMinRelativeSpeed(
                        dismount.minRelativeSpeed()
                );
            } else {
                data.kineticWeaponDismountMaxDurationTicks(null);
                data.kineticWeaponDismountMinSpeed(null);
                data.kineticWeaponDismountMinRelativeSpeed(null);
            }
        } else {
            data.kineticWeaponDelayTicks(null);
            data.kineticWeaponDismountMaxDurationTicks(null);
            data.kineticWeaponDismountMinSpeed(null);
            data.kineticWeaponDismountMinRelativeSpeed(null);
        }

        data.piercingWeapon(
                bukkit_item.hasData(DataComponentTypes.PIERCING_WEAPON)
        );

        if (bukkit_item.hasData(DataComponentTypes.ATTACK_ANIMATION)) {
            final var value = bukkit_item.getData(DataComponentTypes.ATTACK_ANIMATION);
            assert value != null;
            data.swingAnimationDuration(value.duration());
        } else {
            data.swingAnimationDuration(null);
        }

        if (bukkit_item.hasData(DataComponentTypes.USE_EFFECTS)) {
            final var value = bukkit_item.getData(DataComponentTypes.USE_EFFECTS);
            assert value != null;

            data.useEffectsSpeedMultiplier(value.speedMultiplier());
        } else {
            data.useEffectsSpeedMultiplier(null);
        }
        return data;
    }

    public static double getArmorProtection(ItemStack item) {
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

}
