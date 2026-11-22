package io.github.kartoffell.minecraft.rpm;

import io.github.kartoffell.minecraft.rpm.CustomItemContainer.NBTProcessor;
import io.github.kartoffell.minecraft.rpm.CustomRecipeData.CustomRecipeItemProcessor;
import io.github.kartoffell.minecraft.rpm.PackLoader.ParseError;
import io.github.kartoffell.minecraft.rpm.PackLoader.ParseError.RequiredItemMissingParseError;
import io.github.kartoffell.minecraft.rpm.packaccess.PackAccess;
import com.google.gson.*;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Item;
import org.bukkit.inventory.*;
import org.bukkit.inventory.RecipeChoice.ExactChoice;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.inventory.recipe.CookingBookCategory;
import org.bukkit.inventory.recipe.CraftingBookCategory;
import org.geysermc.geyser.api.util.CreativeCategory;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class CustomItem {

    public enum Bedrock_CreativeCategory {
        ALL("all", 0),
        CONSTRUCTION("construction", 1),
        NATURE("nature", 2),
        EQUIPMENT("equipment", 3),
        ITEMS("items", 4),
        ITEM_COMMAND_ONLY("item_command_only", 5),
        NONE("none", 6);

        private final String bedrockName;
        private final int id;

        Bedrock_CreativeCategory(String bedrockName, int id) {
            this.bedrockName = bedrockName;
            this.id = id;
        }

        /**
         * Gets the bedrock name (used in behavior packs) of the category.
         *
         * @return the name of the category
         */
        public String bedrockName() {
            return bedrockName;
        }

        /**
         * Gets the internal ID of the category.
         *
         * @return the ID of the category
         */
        public int id() {
            return id;
        }
    }

    //	public boolean isAttackCooldown() {
//		return attackCooldown;
//	}
//	public boolean isConsumeCooldown() {
//		return consumeCooldown;
//	}
//	public boolean isInteractCooldown() {
//		return interactCooldown;
//	}
//	public boolean isBreakCooldown() {
//		return breakCooldown;
//	}
    public static final String EMPTY_JSON = "{}";
    public static final char[] SHAPED_RECIPE_PRESET = new char[]{'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N'};
    public static final String DEFAULT_ITEM = "minecraft:knowledge_book";
    private NamespacedKey name;
    private volatile ItemStack item;
//    private volatile CUSTOM_ITEM_TYPE type = null;
    private volatile String bedrockCreativeGroup;
    private volatile Bedrock_CreativeCategory bedrockCreativeCategory; //Currently does nothing //TODO fix bedrock item summoning
    private volatile boolean isHandheld;
    //	private NamespacedKey[] recipes = new NamespacedKey[0];
//	private HashMap<Entity, Long> cooldown = new HashMap<>();
//	private long cooldownTime = 0;
//	private boolean consumeCooldown, interactCooldown, attackCooldown, breakCooldown;
    private byte[] imageFile, model, itemNBTFile, effectFile;
    private String jsonFile;
    private PackAccess access;
    private int index = 0;
    private volatile boolean valid = false, invalid = false;
    private JsonObject json;
    private CustomItemContainer container;
    private PackAccess pack;
    private Material mat;
    private CustomItemEffect effect;
//	private boolean inheritRecipes = false;
    private CustomRecipeData[] recipess;
    private String nbtString;

    public CustomItem(Material mat, PackAccess pack, NamespacedKey name, String jf, byte[] imgF, byte[] model, byte[] itemNBTFile, byte[] effectFile, PackAccess access, CustomItemContainer container) throws ParseError, RuntimeException {
        super();
        this.pack = pack;
        this.name = name;
        this.jsonFile = jf;
        this.imageFile = imgF;
        this.itemNBTFile = itemNBTFile;
        this.model = model;
        this.access = access;
        this.container = container;
        this.effectFile = effectFile;
        if (this.imageFile == null)
            throw new ParseError("No Image file found for item '" + name + "'!", pack, null);
        this.mat = mat;
        { //Preparing json
            JsonElement jsono;
            if (!access.hasFile(jsonFile) && access.canModify()) {
                access.createNew(jsonFile);
                access.setData(jsonFile, EMPTY_JSON.getBytes(StandardCharsets.UTF_8));
                jsono = new JsonObject();
            } else
                jsono = JsonParser.parseString(new String(access.getData(jsonFile), StandardCharsets.UTF_8));
            if (!jsono.isJsonObject())
                jsono = new JsonObject();
            json = jsono.getAsJsonObject();
        }
        //Static parsing of the item and basic settings.
//        var typp = get(json, "itemType", CUSTOM_ITEM_TYPE.MUTABLE.toString(), false);
//        {
//            CUSTOM_ITEM_TYPE r;
//            try {
//                r = CUSTOM_ITEM_TYPE.valueOf(typp.toUpperCase());
//            } catch (Exception e) {
//                throw new ParseError("Item type invalid! allowed are " + Arrays.toString(CUSTOM_ITEM_TYPE.values()) + "! found: '" + typp + "'", access, e);
//            }
//            this.setCIType(r);
//        }
        final var categ = get(json, "creativeCategory", Bedrock_CreativeCategory.ITEMS.name(), false);
        try {
            bedrockCreativeCategory = Bedrock_CreativeCategory.valueOf(categ);
        } catch (Exception e) {
            throw new ParseError("Item creative category invalid! allowed are " + Arrays.toString(Bedrock_CreativeCategory.values()) + "! found: '" + categ + "'", access, e);
        }
        bedrockCreativeGroup = get(json, "creativeGroup", "minecraft:itemGroup.name.miscFood", false);
        if(json.has("handheld")) {
            isHandheld = get(json, "handheld", false, false);
        } else { //Rough approximation
            isHandheld = displayHandHeld(mat);
        }
//		inheritRecipes = get(json, "inheriteRecipes", true);
//		if(json.has("cooldown")) {
//			this.cooldownTime = getIntValueOrDefault(json, "cooldown", 0);
//			String cdt = getStringValueOrDefault(json, "cooldownTypes", "n");
//			this.consumeCooldown = cdt.contains("c");
//			this.attackCooldown = cdt.contains("a");
//			this.interactCooldown = cdt.contains("i");
//			this.breakCooldown = cdt.contains("b");
//		}
    }

    public static boolean displayHandHeld(Material material) {
        //TODO add api for that
        final var name = material.name();
        return name.contains("PICKAXE") ||
                name.contains("AXE") ||
                name.contains("SHOVEL") ||
                name.contains("HOE") ||
                name.contains("SWORD") ||
                name.contains("SPEAR") ||
                name.contains("MACE") ||
                name.contains("SHEARS") ||
                name.contains("FISHING_ROD");
    }

    @NotNull
    private static TrimPattern getTrimPattern(@NotNull String key) {
        return RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN).getOrThrow(NamespacedKey.minecraft(key));
    }

    public static CraftingBookCategory getCraftingBookCategory(JsonObject o) {
        String categorya = get(o, "craftingCategory", "MISC", false);
        CraftingBookCategory category = categorya.equalsIgnoreCase("misc") ? CraftingBookCategory.MISC :
                categorya.equalsIgnoreCase("redstone") ? CraftingBookCategory.REDSTONE :
                        categorya.equalsIgnoreCase("EQUIPMENT") ? CraftingBookCategory.EQUIPMENT :
                                categorya.equalsIgnoreCase("BUILDING") ? CraftingBookCategory.BUILDING : null;
        if (category == null) {
            category = CraftingBookCategory.MISC;
            o.addProperty("category", "MISC");
        }
        return category;
    }

    public static CookingBookCategory getCookingBookCategory(JsonObject o) {
        String categorya = get(o, "cookingCategory", "MISC", false);
        CookingBookCategory category = categorya.equalsIgnoreCase("misc") ? CookingBookCategory.MISC :
                categorya.equalsIgnoreCase("food") ? CookingBookCategory.FOOD :
                        categorya.equalsIgnoreCase("BLOCKS") ? CookingBookCategory.BLOCKS : null;
        if (category == null) {
            category = CookingBookCategory.MISC;
            o.addProperty("category", "MISC");
        }
        return category;
    }

    //
    @SuppressWarnings("unchecked")
    public static <T> T get(JsonObject parent, String name, T def, boolean required) {
        if (def == null)
            throw new IllegalArgumentException("Default value can't be null!");
        if (!parent.has(name))
            if (required)
                throw new IllegalStateException("Property '" + name + "' (Object) not found! Maybe " + findSimilar(parent, name) + " ?");
            else
                return def;
        var ob = parent.get(name);
        if (def instanceof JsonElement) {
            if (ob.getClass() != def.getClass())
                throw new IllegalStateException(String.format("Property '%s' (%s) is not of type %s!", name, parent.get(name), def.getClass()));
            return (T) ob;
        }
        if (!(ob instanceof JsonPrimitive pr))
            throw new IllegalStateException(String.format("Property '%s' (%s) is not of type JsonPrimitive needed for %s!", name, parent.get(name), def.getClass()));
        if (def instanceof String)
            return (T) pr.getAsString();
        var num = pr.getAsNumber();
        return (T) num;
    }

    /// /			parent.addProperty(name, def);
//			throw new IllegalStateException("Property '"+name+"' ("+parent.get(name)+") is not a Boolean!");
//		return parent.get(name).getAsJsonPrimitive().getAsBoolean();
//	}
    @SuppressWarnings("unused")
    private static String findSimilar(JsonObject o, String name) {
        List<String> l = new ArrayList<>();
        o.asMap().forEach((a, b) -> {
            if (a.toUpperCase().contains(name.toUpperCase()) || name.toUpperCase().contains(a.toUpperCase())) {
                l.add(a);
            }
        });
        return l.size() == 0 ? "" : " [Similar: " + l.toString() + "]";
    }

    public static String getDefaultItem() {
        return DEFAULT_ITEM;
    }

    public static String getEmptyJson() {
        return EMPTY_JSON;
    }

    public void checkInvalidity() {
        if (isInvalid())
            throw new RequiredItemMissingParseError("Required Item " + getDataName() + " is invalid!");
    }

    void applyModel(int index) {
        //RPM uses item models instead of custom model data.
//        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA,
//                CustomModelData.customModelData().addFloat((float) index).addStrings(List.of(getDataName(), CustomItemContainer.defaultGovenor)));
        item.setData(DataComponentTypes.ITEM_MODEL, name);
        this.index = index;
    }

    //	public void cooldown(Entity p) {
//		cooldown.put(p, System.currentTimeMillis());
//	}
//	public long remainingCooldown(Entity p) {
//		if(!cooldown.containsKey(p))
//			return -1;
//		return cooldown.get(p)-System.currentTimeMillis()+cooldownTime;
//	}
    public NamespacedKey getName() {
        return name;
    }

    public int getSortAlphabeticalScore() {
        String dn = Util.getText(item.displayName());
        return dn.isEmpty() ? 0 : Character.toLowerCase(dn.charAt(0)) * 2 + (Character.isUpperCase(dn.charAt(0)) ? 1 : 0) + name.namespace().charAt(0) * 256 * 2;
    }

    public String getDataName() {
        return name.asString().replace(':', '/');
    }

//    public CUSTOM_ITEM_TYPE getCIType() {
//        return type;
//    }
//
//    //	public long getCooldownTime() {
////		return cooldownTime;
////	}
//    public void setCIType(CUSTOM_ITEM_TYPE type) {
//        this.type = type;
//    }

    public CustomRecipeData[] getRecipes() {
        return recipess;
    }

    public void unregister() {
        if (!isValid())
            return;
//		for(NamespacedKey r : recipes) //Don't remove recipes
//			if(r != null)
//				Bukkit.removeRecipe(r);
    }
//	private static Gson g = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Returns a copy
     *
     * @return
     */
    public ItemStack getItem() {
        checkInvalidity();
        if (item == null)
            throw new RequiredItemMissingParseError("Required Item Object '" + getDataName() + "' is corrupted!");
        return item.clone();
    }
    /**
     * Returns a copy
     *
     * @return
     */
    public ItemStack getItem(String datacomponents) {
        var res = getItem();
        var tm = Bukkit.getItemFactory().createItemStack("air"+datacomponents);
        var comp = tm.getDataTypes();
        Bukkit.broadcast(Component.text(comp.toString()));
        for (DataComponentType c : comp) {
           if(c instanceof DataComponentType.Valued vv) {
               var v = tm.getData(vv);
               res.setData(vv, v);
           } else if(c instanceof DataComponentType.NonValued vv) {
               res.setData(vv);
           }
        }
        return item.clone();
    }

    public Material getType() {
        return mat;
    }

    public int getIndex() {
        return index;
    }

    public byte[] getImageFile() {
        return imageFile;
    }

    public String getJsonFile() {
        return jsonFile;
    }

    public PackAccess getAccess() {
        return access;
    }

    public byte[] getModelFile() {
        return model;
    }

//	public static ItemStack getItemFromNBT(String s) {
//		String material = s.split("\\[")[0];
//		NamespacedKey key = NamespacedKey.fromString(material);
//		if(key == null)
//			throw new IllegalStateException("Invalid key '"+material+"'! (Did you include any upper-case letters or spaces?)");
//		Material mat = Material.getMaterial(key.getKey().toUpperCase());
//		if(mat == null) {
//			Main.that.getLogger().log(java.util.logging.Level.WARNING, "Material: " + material + " not found!");
//		}
//		ItemStack res = Bukkit.getItemFactory().createItemStack(s);
//		return res;
//	}

    public ItemStack generateDummyItem() {
        checkInvalidity();
        ItemStack nw = new ItemStack(mat);
        Set<DataComponentType> types = nw.getDataTypes();
        for (DataComponentType type : types)
            nw.unsetData(type);
        nw.setData(DataComponentTypes.ITEM_MODEL, new NamespacedKey("minecraft", getDataName()));
        nw.setData(DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addFloat((float) index).addStrings(List.of(getDataName(), CustomItemContainer.defaultGovenor)));
        return nw;
    }

    public void parseItem(NBTProcessor nbtProcessor) throws ParseError {
        checkInvalidity();
        String nbt = itemNBTFile == null ? "[]" : new String(itemNBTFile, StandardCharsets.UTF_8);
        ItemStack res = null;
        try {
            res = Bukkit.getItemFactory().createItemStack(mat.getKey().asString() + (nbtString = nbtProcessor.parse(nbt, access)));
        } catch (IllegalArgumentException e) {
            throw new ParseError("Failed to parse Item nbt '" + name + "'!", this.pack, e);
        }
//        if (res == null)
//            throw new ParseError("Failed to parse Item nbt '" + name + "'!", this.pack, new NullPointerException());
        this.item = res;
        itemNBTFile = null;
//        container.applyUpdateFixer(item/*, type == CUSTOM_ITEM_TYPE.INGREDIENT*/); //fix bug where crafting with custom items does not work, since the update fixer is not set in recipes!
    }

    public void parseItemRecipies() throws ParseError { //PackAccess pacc, String file, CustomItem item, CustomItemContainer container, String dnamespace
        checkInvalidity();
        CustomRecipeData[] resres = null;
        NamespacedKey[] keys = null;
        JsonArray array = json.get("recipes").getAsJsonArray();
        resres = new CustomRecipeData[array.size()];
        keys = new NamespacedKey[array.size()];
        for (int i = 0; i < array.size(); i++) {
            try {
                JsonObject o = array.get(i).getAsJsonObject();
                String type = get(o, "type", (String) "", true);
                String group = get(o, "group", this.getDataName(), false); //auto generated group
//				String name = getStringValueOrDefault(o, "key", "minecraft:testrecipe");
                String name = String.format("%s_%s", this.name.getKey(), i); //auto generated name
                String result = get(o, "result", this.name.toString(), false); //auto generated result
                int resultCount = get(o, "count", (Number) 1, false).intValue(); //auto generated result
                ItemStack resultS = container.getItemByName(result, this.name.namespace());
                resultS.setAmount(resultCount);
                JsonArray items = o.get("items").getAsJsonArray(); //String array
                RecipeChoice[] choices = new RecipeChoice[items.size()];
//				CustomRecipeItemProcessor[] processors = new CustomRecipeItemProcessor[items.size()];
                var processors = new ArrayList<>();
                for (int l = 0; l < items.size(); l++) {//Recipes only contain exact choices
                    var elm = items.get(l);
                    try {
                        if (elm instanceof JsonObject obj) {
                            choices[l] = parseItemChoice(obj.get("items"));
                            if (obj.has("damage")) {
                                processors.add(CustomRecipeItemProcessor.DAMAGE(obj.get("damage").getAsInt(), choices[l]));
                            }
                            if (obj.has("keep")) {
                                if (obj.get("keep").getAsBoolean())
                                    processors.add(CustomRecipeItemProcessor.KEEP(choices[l]));
                            }
                        } else
                            choices[l] = parseItemChoice(elm);
                    } catch (Exception e) {
                        throw new IllegalStateException(String.format("Failed to parse recipe item #%s: %s! Got %s, but need either string or string array!", i, e.getMessage(), elm));
                    }
//					if(elm.isJsonPrimitive()) {
//						choises[l] = RecipeChoice.empty();
//						continue;
//					}
//					if(!elm.isJsonObject())
//						throw new IllegalStateException("Item entry has to be either an item entry or any primitive (then marked as 'Empty')");
//					JsonObject s = getAsArray(items, l);
//					String ttttt = getAsString(s, "type", "material");
//					JsonArray itemArray = getAsArray(s, "items");
//					if(itemArray.size() == 0)
//						throw new IllegalStateException("Ingredient requires at least one item!");
//					ItemStack[] res = new ItemStack[itemArray.size()];
//					for(int k = 0; k < itemArray.size(); k++) {
//						String dad = getAsString(itemArray, k, DEFAULT_ITEM);
//						res[k] = container.getItemByNameReq(dad, this.name.namespace(), CUSTOM_ITEM_TYPE.INGREDIENT); //Disallow mutables since exact recipes requires it!
//					}
//					if(ttttt.equalsIgnoreCase("exact")) {
//						choises[l] = new ExactChoice(res);
//					} else if(ttttt.equalsIgnoreCase("material")) {
//						Material[] mats = new Material[res.length];
//						for(int k = 0; k < mats.length; k++)
//							mats[k] = res[k].getType();
//						choises[l] = new MaterialChoice(mats);
//					} else {
//						throw new RuntimeException("No Ingredient type '"+ttttt+"' found!");
//					}
                }
                var processorsL = processors.toArray(CustomRecipeItemProcessor[]::new);
                NamespacedKey key = Util.getDefaultNameSpace(name, this.name.namespace());
                keys[i] = key;
                switch (type) {
                    case "shapeless": {
                        if (choices.length < 1)
                            throw new IllegalStateException("Shapeless recipe needs at least 1 Item! [input]");
                        ShapelessRecipe recipe = new ShapelessRecipe(key, resultS);
                        recipe.setCategory(getCraftingBookCategory(o));
                        recipe.setGroup(group);
                        for (RecipeChoice s : choices)
                            recipe.addIngredient(s);
                        resres[i] = new CustomRecipeData(recipe, key, processorsL);
                        break;
                    }
                    case "shaped": {
                        if (choices.length < 1)
                            throw new IllegalStateException("Shaped recipe needs at least 1 Item! [input]");
                        ShapedRecipe recipe = new ShapedRecipe(key, resultS);
                        String[] shape = get(o, "shape", "adad", true).split(";");
                        recipe.shape(shape);
                        int index = 0;
                        for (RecipeChoice s : choices) {
                            recipe.setIngredient(SHAPED_RECIPE_PRESET[index], s);
                            index++;
                        }
                        recipe.setCategory(getCraftingBookCategory(o));
                        recipe.setGroup(group);

                        resres[i] = new CustomRecipeData(recipe, key, processorsL);
                        break;
                    }
//				case "smoking": {
//					if(choices.length < 1)
//						throw new IllegalStateException("Smoking recipe needs at least 1 Item! [input]");
//					int exp = get(o, "experience", 15, false);
//					int time = get(o, "cookingTime", 20*5, false);
//					var recipe = new org.bukkit.inventory.SmokingRecipe(key, resultS, choices[0], exp, time);
//					recipe.setCategory(getCookingBookCategory(o));
//					recipe.setGroup(group);
//
//					resres[i] = recipe;
//					break;
//				} case "furnace": {
//					if(choices.length < 1)
//						throw new IllegalStateException("Furnace recipe needs at least 1 Item! [input]");
//					int exp = get(o, "experience", 15, false);
//					int time = get(o, "cookingTime", 20*5, false);
//					var recipe = new org.bukkit.inventory.FurnaceRecipe(key, resultS, choices[0], exp, time);
//					recipe.setCategory(getCookingBookCategory(o));
//					recipe.setGroup(group);
//
//					resres[i] = recipe;
//					break;
//				} case "blasting": {
//					if(choices.length < 1)
//						throw new IllegalStateException("Blasting recipe needs at least 1 Item! [input]");
//					float experience = get(o, "experience", 2f, false);
//					int cookingTime = get(o, "cookingTime", 2, false);
//					var recipe = new BlastingRecipe(key, resultS, choices[0], experience, cookingTime);
//					recipe.setCategory(getCookingBookCategory(o));
//					recipe.setGroup(group);
//
//					resres[i] = recipe;
//					break;
//				}
//				case "transmute": {
//					if(choices.length < 2)
//						throw new IllegalStateException("Transmute recipe needs at least 2 Item! [input, material]");
//					var recipe = new TransmuteRecipe(key, resultS.getType(), choices[0], choices[1]);
//					recipe.setCategory(getCraftingBookCategory(o));
//					recipe.setGroup(group);
//
//					resres[i] = recipe;
//					break;
//				} case "stonecutting": {
//					if(choices.length < 1)
//						throw new IllegalStateException("Stonecutting recipe needs at least 1 Item! [input]");
//					var recipe = new StonecuttingRecipe(key, resultS, choices[0]);
//					recipe.setGroup(group);
//					//No category
//
//					resres[i] = recipe;
//					break;
//				}  case "smithingtrim": {
//					if(choices.length < 3)
//						throw new IllegalStateException("Smithingtrim recipe needs at least 3 Item! [template, base, addition]");
//					var trimPattern = get(o, "trimPattern", "BOLT").toLowerCase();
//					var recipe = new SmithingTrimRecipe(key, choices[0], choices[1], choices[2], getTrimPattern(trimPattern));
//
//					resres[i] = recipe;
//					break;
//				} case "smithingtransform": {
//					if(choices.length < 3)
//						throw new IllegalStateException("Smithingtransform recipe needs at least 3 Item! [template, base, addition]");
//					var recipe = new SmithingTransformRecipe(key, resultS, choices[0], choices[1], choices[2]);
//
//					resres[i] = recipe;
//					break;
//				} case "merchant": {
//					if(choices.length < 1)
//						throw new IllegalStateException("Merchant recipe needs at least 1 Item! [input]");
//					int uses = get(o, "uses", 2);
//					int maxUses = get(o, "maxUses", 2);
//					boolean experienceReward = get(o, "experienceReward", true);
//					int villagerExperience = get(o, "villagerExperience", 2);
//					float priceMultiplier = get(o, "priceMultiplier", 2f);
//					int demand = get(o, "demand", 2);
//					int specialPrice = get(o, "specialPrice", 2);
//					boolean ignoreDiscounts = get(o, "ignoreDiscounts", false);
//					var recipe = new MerchantRecipe(resultS, uses, maxUses, experienceReward, villagerExperience, priceMultiplier, demand, specialPrice, ignoreDiscounts);
//
//					resres[i] = recipe;
//					break;
//				} case "campfire": {
//					if(choices.length < 1)
//						throw new IllegalStateException("Campfire recipe needs at least 1 Item! [input]");
//					float experience = get(o, "experience", 2f);
//					int cookingTime = get(o, "cookingTime", 2);
//					var recipe = new CampfireRecipe(key, resultS, choices[0], experience, cookingTime);
//					recipe.setCategory(getCookingBookCategory(o));
//					recipe.setGroup(group);
//					resres[i] = recipe;
//					break;
//				}
                    default: { //Invalid value
                        throw new IllegalArgumentException("No recipe-type '" + type + "' found!");
                    }
                }
            } catch (Exception e) { //Recipe errors
//				e.printStackTrace();
                throw new ParseError("Tried to parse Recipe #" + i + " of item (" + this.getName() + "), but an error occured: " + e.getMessage(), access, e);
            }
        }
//		Files.writeString(file.toPath(), g.toJson(json)); //nope >:)
        this.recipess = resres;
        this.makeValid(); //yaaay, completed last step!
    }
//	public static JsonObject getAsObject(JsonArray parent, int index) {
//		if(!parent.get(index).isJsonObject())
////			parent.set(index, new JsonObject());
//			throw new IllegalStateException("Property #"+index+" ("+parent.get(index)+") is not an Object!");
//		return parent.get(index).getAsJsonObject();
//	}
//	public static String getAsString(JsonArray parent, int index, String def) {
//		if(!parent.get(index).isJsonPrimitive())
//			return def;
////			parent.set(index, new JsonPrimitive(def));
////			throw new IllegalStateException("Property #"+index+" ("+parent.get(index)+") is not a String!");
//		return parent.get(index).getAsJsonPrimitive().getAsString();
//	}
//	public static String getAsString(JsonObject parent, String name, String def) {
//		if(!parent.has(name))
//			return def;
////			parent.addProperty(name, def);
////			throw new IllegalStateException("Property '"+name+"' (String) not found!" + findSimilar(parent, name));
//		if(!parent.get(name).isJsonPrimitive())
////			parent.add(name, new JsonPrimitive(def));
//			throw new IllegalStateException("Property '"+name+"' ("+parent.get(name)+") is not a String!");
//		return parent.get(name).getAsJsonPrimitive().getAsString();
//	}
//	public static JsonArray getAsArray(JsonObject parent, String name) {
//		if(!parent.has(name))
////			parent.add(name, new JsonArray());
//			throw new IllegalStateException("Property '"+name+"' (Array) not found!" + findSimilar(parent, name));
//		if(!parent.get(name).isJsonArray())
////			parent.add(name, new JsonArray());
//			throw new IllegalStateException("Property '"+name+"' ("+parent.get(name)+") is not an Array!");
//		return parent.get(name).getAsJsonArray();
//	}
//	public static JsonArray getAsArray(JsonArray parent, int index) {
//		if(!parent.has(name))
////			parent.add(name, new JsonArray());
//			throw new IllegalStateException("Property '"+name+"' (Array) not found!" + findSimilar(parent, name));
//		if(!parent.get(name).isJsonArray())
////			parent.add(name, new JsonArray());
//			throw new IllegalStateException("Property '"+name+"' ("+parent.get(name)+") is not an Array!");
//		return parent.get(name).getAsJsonArray();
//	}
//	public static String getStringValueOrDefault(JsonObject parent, String name, String def) {
//		if(!parent.has(name))
//			return def;
////			parent.addProperty(name, def);
////			throw new IllegalStateException("Property '"+name+"' (String) not found!" + findSimilar(parent, name));
//		if(!parent.get(name).isJsonPrimitive())
////			parent.addProperty(name, def);
//			throw new IllegalStateException("Property '"+name+"' ("+parent.get(name)+") is not a String!");
//		return parent.get(name).getAsJsonPrimitive().getAsString();
//	}
//	public static int getIntValueOrDefault(JsonObject parent, String name, int def) {
//		if(!parent.has(name))
//			return def;
////			parent.addProperty(name, def);
////			throw new IllegalStateException("Property '"+name+"' (Int) not found!" + findSimilar(parent, name));
//		if(!parent.get(name).isJsonPrimitive())
////			parent.addProperty(name, def);
//			throw new IllegalStateException("Property '"+name+"' ("+parent.get(name)+") is not an Int!");
//		return parent.get(name).getAsJsonPrimitive().getAsInt();
//	}
//	public static float getFloatValueOrDefault(JsonObject parent, String name, float def) {
//		if(!parent.has(name))
//			return def;
////			parent.addProperty(name, def);
////			throw new IllegalStateException("Property '"+name+"' (Float) not found!" + findSimilar(parent, name));
//		if(!parent.get(name).isJsonPrimitive())
////			parent.addProperty(name, def);
//			throw new IllegalStateException("Property '"+name+"' ("+parent.get(name)+") is not a Float!");
//		return parent.get(name).getAsJsonPrimitive().getAsFloat();
//	}
//	public static boolean getBooleanValueOrDefault(JsonObject parent, String name, boolean def) {
//		if(!parent.has(name))
//			return def;
////			parent.addProperty(name, def);
////			throw new IllegalStateException("Property '"+name+"' (Boolean) not found!" + findSimilar(parent, name));
//		if(!parent.get(name).isJsonPrimitive())

    public RecipeChoice parseItemChoice(JsonElement elm) {
        //TODO there are multiple choises now. Implement more expressive recipes?
        final ItemStack[] stck;
        final CustomItem[] stckR;
        if (elm instanceof JsonArray ar) {
            if(ar.isEmpty())
                throw new IllegalStateException("Item array cannot be empty!");
            stck = new ItemStack[ar.size()];
            stckR = new CustomItem[ar.size()];
            for (int k = 0; k < ar.size(); k++) {
                var str = ar.get(k).getAsString();
                stck[k] = container.getItemByName(str, this.name.namespace());
                stckR[k] = container.getCustomItem(stck[k]);
            }
        } else {
            var str = elm.getAsString();
            stck = new ItemStack[1];
            stckR = new CustomItem[1];
            stck[0] = container.getItemByName(str, this.name.namespace());
            stckR[0] = container.getCustomItem(stck[0]);
        }
        return RecipeChoice.predicateChoice((itm)->{
            final var c = container.getCustomItem(itm);
            for(int i = 0; i < stck.length; i++){
                final var co = stckR[i];
                if((c == null) != (co == null))
                    continue; //One is custom item while the other isin't
                if(c==null) { //Both vanilla items
                    return itm.getType() == stck[i].getType();
                }
                return c.getName().equals(co.getName());
            }
            return false;
        }, stck[0]);
    }

    public void parseItemEffect() throws ParseError {
        checkInvalidity();
        if (effectFile == null)
            return;
        String s = new String(effectFile, StandardCharsets.UTF_8);
        effectFile = null;
        effect = CustomItemEffectParser.parse(s, access, this); //parse
    }

    private void makeValid() {
        this.valid = true;
    }

    public boolean isValid() {
        return valid;
    }

    public void makeInalid() {
        this.invalid = true;
    }

    public boolean isInvalid() {
        return invalid;
    }

    //	/**
//	 * Only blocks crafting and furnace recipes!!
//	 * @return
//	 */
//	public boolean shouldInheritRecipes() {
//		return inheritRecipes;
//	}
    public CustomItemContainer getContainer() {
        return container;
    }

    //	public HashMap<Entity, Long> getCooldown() {
//		return cooldown;
//	}
    public JsonObject getJson() {
        return json;
    }

    public byte[] getModel() {
        return model;
    }

    public PackAccess getPack() {
        return pack;
    }

    public Material getMat() {
        return mat;
    }

    @Override
    public String toString() {
        return "[" + name + " (" + item.getType() + ")]";
    }

    public CustomItemEffect getEffect() {
        return effect;
    }

    public String getNbtString() {
        return nbtString;
    }

    public Bedrock_CreativeCategory getBedrockCreativeCategory() {
        return bedrockCreativeCategory;
    }

    public String getBedrockCreativeGroup() {
        return bedrockCreativeGroup;
    }

    public boolean isHandheld() {
        return isHandheld;
    }

    /**
     * In the future, custom items will be freely usable in recipes, since handling those will be managed by the manager.
     * -> The future is now. All custom items will be mutable from now on.
     */
//    @Deprecated
//    public static enum CUSTOM_ITEM_TYPE {
////        PRODUCT("product"), //A product can't be used in crafting. Products will only keep in-game changable components (enchantments, damage, custom name...)
//        MUTABLE("mutable"); //Mutables can't be used in crafting. They will not be updated and keep all modifications afterwards. (experimental)
////        INGREDIENT("ingredient"); //Ingredients can be used in crafting. They should not be mutable and may be updated to be sure
//        public final String a;
//
//        CUSTOM_ITEM_TYPE(String a) {
//            this.a = a;
//        }
//    }

}
