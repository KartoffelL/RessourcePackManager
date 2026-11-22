package io.github.kartoffell.minecraft.rpm;

import io.github.kartoffell.minecraft.rpm.PackLoader.ParseError;
import io.github.kartoffell.minecraft.rpm.packaccess.PackAccess;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.*;
import java.util.logging.Logger;

public class CustomItemContainer {

    public static String defaultNameSpace = "dev";
    public static String defaultGovenor = "rpm";
//    private short currentSessionUpdateFixerUUID = 0;
//    private NamespacedKey updateFixerKey = new NamespacedKey("resourcepackmng", "updatefixer"); //Sometimes custom items marked as Ingredient or Product get updated (exluding some aspects, eg. count/enchantments).
//    //	private NamespacedKey lockedKey = new NamespacedKey("resourcepackmng", "locked"); //Ingredient items are always locked and updated
//    private NamespacedKey blockerKey = new NamespacedKey("resourcepackmng", "blocker"); //Blocked items, that have been removed from the game. Are made useless
    private Map<NamespacedKey, CustomRecipeData> recipes;
    private Map<NamespacedKey, CustomItem> parsedItems = new HashMap<>();
    private final List<GeyserCustomItemMapping> geyserCustomItemMappings = new ArrayList<>();
    private byte[] geyserCustomItemMappings_serialized = null;

    public CustomItemContainer(short id) {
//        this.currentSessionUpdateFixerUUID = id;
    }

    public static boolean isCustomItem(ItemStack item) {
        if (item == null)
            return false;
        io.papermc.paper.datacomponent.item.@Nullable CustomModelData d = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (d == null) //Is custom item
            return false;
        List<String> s = d.strings();
        if (s.size() < 2)
            return false;
        String governor = s.get(1);
        return governor.equals(CustomItemContainer.defaultGovenor);
    }

//    public static ItemStack generateSterileItem(Material m) {
//        ItemStack item = new ItemStack(m);
//        Set<DataComponentType> types = item.getDataTypes();
//        for (DataComponentType type : types)
//            item.unsetData(type);
//        return item;
//    }
//
//    public short getCurrentSessionUpdateFixerUUID() {
//        return currentSessionUpdateFixerUUID;
//    }

    public NBTProcessor getNBTProcessor() {
        return (a, b) -> {
//			getCustomItemByNameOrNull(blockerKey)
            int d = 0;
            boolean flip = false;
            StringBuffer res = new StringBuffer();
            StringBuffer sb = new StringBuffer();
            int flloc = 0;
            for (int i = 0; i < a.length(); i++) {
                if (a.charAt(i) == '§')
                    d++;
                else
                    d = 0;
                if (d == 2) {
                    flip = !flip;
                    flloc = i;
                    if (flip)
                        res.delete(res.length() - 1, res.length()); //Delete last two characters
                }
                if (flip) {
                    sb.append(a.charAt(i));
                } else {
                    if (!sb.isEmpty()) {
                        String repl = sb.toString().trim();
                        repl = repl.substring(1, repl.length() - 1);
                        var str = repl.split(";");
                        repl = str[0];
                        final String type = str.length == 1 ? "key" : str[1];
                        final NamespacedKey key = repl.contains(":") ? NamespacedKey.fromString(repl) : new NamespacedKey(b.getNamespace(), repl);
                        if (key == null)
                            throw new ParseError("Failed to process NBT! Invalid custom item name '" + repl + "'! @ position " + flloc + " of NBT.", b, new NullPointerException());
                        var itm = parsedItems.get(key);
                        if (itm == null)
                            throw new ParseError("Failed to process NBT! No custom item '" + key + "' found! @ position " + flloc + " of NBT.", b, new NullPointerException());
                        res.append(switch (type) {
                            case "key":
                                yield itm.getType().key();
                            case "components":
                                yield "\"minecraft:custom_model_data\":{strings:[\"" + itm.getDataName() + "\",\"" + defaultGovenor + "\",\"u\"]}";
                            default:
                                throw new ParseError("Failed to process NBT! No type '" + type + "' found! @ position " + flloc + " of NBT.", b, null);
                        });
//						res.append(itm.getType().key()+"[custom_model_data={strings:[\""+itm.getDataName()+"\",\""+defaultGovenor+"\",\"u\"]}]");
                        sb = new StringBuffer();
                    } else
                        res.append(a.charAt(i));
                }
            }
            if (flip)
                throw new ParseError("Unterminated @ " + flloc + "!", b, null);
//			System.out.println(res.toString().trim());
            return res.toString().trim();
        };
    }

//    public void applyUpdateFixer(ItemStack i/*, boolean lock*/) {
//        ItemMeta im = i.getItemMeta();
//        PersistentDataContainer c2 = im.getPersistentDataContainer();
//        c2.set(updateFixerKey, PersistentDataType.SHORT, currentSessionUpdateFixerUUID);
////		im.getPersistentDataContainer().set(lockedKey, PersistentDataType.BOOLEAN, lock);
//        i.setItemMeta(im);
//    }

    //	public boolean isLocked(ItemStack item) {
//	    if (item == null || !item.hasItemMeta()) return false;
//	    Boolean locked = item.getItemMeta().getPersistentDataContainer()
//	        .get(lockedKey, PersistentDataType.BOOLEAN);
//	    return locked != null && locked;
//	}
//    public boolean isItemUptoDate(ItemStack i) {
//        ItemMeta im = i.getItemMeta();
//        PersistentDataContainer c2 = im.getPersistentDataContainer();
//        if (!c2.has(updateFixerKey))
//            return false;
//        if (c2.get(updateFixerKey, PersistentDataType.SHORT) != currentSessionUpdateFixerUUID)
//            return false;
//        return true;
//    }

//    @Deprecated
//    public boolean isItemIngredient(ItemStack i) {
//        if (i == null)
//            return false;
//        var ci = getCustomItem(i);
//        if (ci == null)
//            return false;
//        return ci.getCIType() == CUSTOM_ITEM_TYPE.INGREDIENT;
//    }

//    public boolean isBlocker(ItemStack i) {
//        ItemMeta im = i.getItemMeta();
//        PersistentDataContainer c2 = im.getPersistentDataContainer();
//        if (!c2.has(blockerKey))
//            return false;
//        return c2.get(blockerKey, PersistentDataType.BOOLEAN);
//    }

    public CustomItem getCustomItem(ItemStack item) {
        if (item == null)
            return null;
        io.papermc.paper.datacomponent.item.@Nullable CustomModelData d = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (d == null) //Is custom item
            return null;
        List<String> s = d.strings();
        if (s.size() < 2)
            return null;
        String[] name = s.get(0).split("/", 2);
        String governor = s.get(1);
        if (!governor.equals(CustomItemContainer.defaultGovenor))
            return null;
        return parsedItems.get(new NamespacedKey(name[0], name[1]));
    }

    @SuppressWarnings("unused")
    public void unregister() {
        parsedItems.forEach((a, b) -> b.unregister());
    }

//    public ItemStack generateBlocked(ItemStack item, String message) {
//        ItemStack nw = CustomItemContainer.generateSterileItem(Material.BARRIER);
//        ItemMeta im = nw.getItemMeta();
//        PersistentDataContainer c2 = im.getPersistentDataContainer();
//        c2.set(updateFixerKey, PersistentDataType.SHORT, currentSessionUpdateFixerUUID);
//        c2.set(blockerKey, PersistentDataType.BOOLEAN, true);
//        im.addAttributeModifier(Attribute.BLOCK_INTERACTION_RANGE, new AttributeModifier(updateFixerKey, -1, Operation.ADD_SCALAR, EquipmentSlotGroup.ANY));
//        im.addAttributeModifier(Attribute.ENTITY_INTERACTION_RANGE, new AttributeModifier(updateFixerKey, -1, Operation.ADD_SCALAR, EquipmentSlotGroup.ANY));
//        nw.setItemMeta(im);
//        nw.setData(DataComponentTypes.ITEM_MODEL, Material.BARRIER.getDefaultData(DataComponentTypes.ITEM_MODEL));
//        if (item.hasData(DataComponentTypes.CUSTOM_NAME))
//            nw.setData(DataComponentTypes.CUSTOM_NAME, item.getData(DataComponentTypes.CUSTOM_NAME));
//        if (item.hasData(DataComponentTypes.MAX_STACK_SIZE))
//            nw.setData(DataComponentTypes.MAX_STACK_SIZE, item.getData(DataComponentTypes.MAX_STACK_SIZE));
//        if (item.hasData(DataComponentTypes.ITEM_NAME))
//            nw.setData(DataComponentTypes.ITEM_NAME, item.getData(DataComponentTypes.ITEM_NAME));
//        if (item.hasData(DataComponentTypes.CUSTOM_MODEL_DATA))
//            nw.setData(DataComponentTypes.CUSTOM_MODEL_DATA, item.getData(DataComponentTypes.CUSTOM_MODEL_DATA));
//        {
//            var lines = item.getDataOrDefault(DataComponentTypes.LORE, ItemLore.lore().build());
//            var bld = ItemLore.lore();
//            bld.addLines(lines.lines());
//            bld.addLine(Component.text(message).color(TextColor.color(1.0f, 0.2f, 0.2f)));
//            nw.setData(DataComponentTypes.LORE, bld.build());
//        }
//        nw.setAmount(item.getAmount());
//        return nw;
//    }

    public Map<NamespacedKey, CustomItem> getParsedItems() {
        return parsedItems;
    }

    public List<GeyserCustomItemMapping> getGeyserCustomItemMappings() {
        return geyserCustomItemMappings;
    }
    public byte[] getSerializedGeyserCustomItemMappings() {
        return geyserCustomItemMappings_serialized;
    }

    public void setParsedItems(Map<NamespacedKey, CustomItem> parsedItems) {
        this.parsedItems = parsedItems;
    }

//    /**
//     * -
//     *
//     * @param name      the name of the item (with namespace!).
//     * @param namespace the default namespace. This would be the replacement if the namespace in name is 'dev'
//     * @param disallow  the {@link CUSTOM_ITEM_TYPE} to disallow. It would throw an error in that case.
//     * @return the stack
//     * @throws error when not found.
//     */
    @Deprecated
    public ItemStack getItemByNameReq(String name, String dnamespace, boolean dummy) {
        ItemStack result = null;
        NamespacedKey nsk = NamespacedKey.fromString(name);
        if (nsk == null)
            throw new IllegalArgumentException("Name '" + name + "' is invalid!");
        if (nsk.namespace().equals(defaultNameSpace)) //If the namespace is 'dev', make it to the pack local one.
            nsk = NamespacedKey.fromString(dnamespace + ':' + nsk.getKey());
        if (nsk == null)
            throw new IllegalArgumentException("Invalid name '" + name + "'!");
        c:
        if (nsk.namespace().equals("minecraft")) {
            Material m = Material.getMaterial(nsk.getKey().toUpperCase());
            if (m == null) { //if not found, it might be a pack-local resource.
                CustomItem ci = parsedItems.get(new NamespacedKey(dnamespace, nsk.getKey()));
                if (ci != null) {
//                    if (ci.getCIType() != require && require != null)
//                        throw new IllegalArgumentException("Custom Item " + ci.getDataName() + " is defined as a " + ci.getCIType() + ", but a " + require + " is required here!");
                    ci.checkInvalidity();
                    result = dummy ? ci.generateDummyItem() : ci.getItem();
                    break c;
                }
                throw new IllegalArgumentException("No minecraft material '" + name + "' found!");
            }
            result = new ItemStack(m); //Is minecraft material
        } else {
            CustomItem ci = parsedItems.get(nsk);
            if (ci == null)
                throw new IllegalArgumentException("No custom item '" + name + "' found!");
//            if (ci.getCIType() != require && require != null)
//                throw new IllegalArgumentException("Custom Item " + ci.getDataName() + " is defined as a " + ci.getCIType() + ", but a " + require + " is required here!");
            ci.checkInvalidity();
            result = dummy ? ci.generateDummyItem() : ci.getItem();
        }
        return result;
    }

//    /**
//     * -
//     *
//     * @param name      the name of the item (with namespace!)
//     * @param namespace the default namespace. This would be the replacement if the namespace in name is 'dev'
//     * @return the stack
//     * @throws error when not found.
//     */
    public ItemStack getItemByName(String name, String dnamespace) {
        return getItemByNameReq(name, dnamespace, false);
    }

//    /**
//     * -
//     *
//     * @param name      the name of the item (with namespace!)
//     * @param namespace the default namespace. This would be the replacement if the namespace in name is 'dev'
//     * @return the stack
//     * @throws error when not found.
//     */
    public ItemStack getItemByNameDummy(String name, String dnamespace) {
        return getItemByNameReq(name, dnamespace, true);
    }

    public CustomItem getCustomItemByNameOrNull(NamespacedKey nsk) {
        if (nsk == null)
            throw new NullPointerException("key cannot be null!");
        CustomItem ci = parsedItems.get(nsk);
        return ci;
    }

    //	private int index = 0;
    public void indexify() {
//		parsedItems.forEach((a, b)-> { //legacy chronological indexing
//			index++;
//			b.applyModel(index);
//		});
        parsedItems.forEach((_, b) -> { //New random-value indexing
            b.applyModel(Math.abs(b.getDataName().hashCode()));
        });
    }

    public void recipify() {
        Map<NamespacedKey, CustomRecipeData> r = new HashMap<>();
        parsedItems.forEach((_, b) -> { //New random-value indexing
            var re = b.getRecipes();
            for (CustomRecipeData customRecipeData : re) r.put(customRecipeData.key(), customRecipeData);
        });
        this.recipes = Collections.unmodifiableMap(r);
    }

    public void geyserfy() {
        geyserCustomItemMappings.clear();
        final var serirializer = LegacyComponentSerializer.legacySection();
        parsedItems.forEach((identifier, item)->{
            geyserCustomItemMappings.add(GeyserCustomItemMapper.map(identifier, item, serirializer));
        });
        final var baos = new ByteArrayOutputStream();
        final var dos = new DataOutputStream(baos);
        for(final var itm : geyserCustomItemMappings)
            itm.serialize(dos);
        geyserCustomItemMappings_serialized = baos.toByteArray();
    }

    public Map<NamespacedKey, CustomRecipeData> getRecipes() {
        return recipes;
    }

    public interface NBTProcessor {
        public String parse(String raw, PackAccess access) throws ParseError;
    }
//	@SuppressWarnings("unchecked")
//	public Recipe getCraftingRecipe(@Nullable ItemStack @NotNull [] grid, World world) {
//		var level = ((CraftWorld)world).getHandle();
//		var vals = recipes.entrySet();
//		List<net.minecraft.world.item.ItemStack> itms = new ArrayList<>();
//		for(var d : grid)
//			if(d == null)
//				itms.add(net.minecraft.world.item.ItemStack.EMPTY);
//			else
//				itms.add(((CraftItemStack)d).handle);
//		var input = CraftingInput.of(3, 3, itms);
//		for(var v : vals) {
//			var reci = v.getValue();
//			var key = v.getKey();
//			if(reci instanceof ShapelessRecipe) { //Should be a shapeless recipe
//				net.minecraft.world.item.crafting.Recipe<CraftingInput> recipe = (net.minecraft.world.item.crafting.Recipe<CraftingInput>) MinecraftServer.getServer().getRecipeManager().recipes.byKey.get(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(key.getNamespace(), key.getKey()))).value();
//				if(recipe.matches(input, level))
//					return reci;
//			} else if(reci instanceof ShapedRecipe) {
//				net.minecraft.world.item.crafting.Recipe<CraftingInput> recipe = (net.minecraft.world.item.crafting.Recipe<CraftingInput>) MinecraftServer.getServer().getRecipeManager().recipes.byKey.get(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(key.getNamespace(), key.getKey()))).value();
//				if(recipe.matches(input, level))
//					return reci;
//			}
//		}
//		return null; //nothing found
//	}

}
