package io.github.kartoffell.minecraft.rpm;

import org.geysermc.api.Geyser;
import org.geysermc.geyser.api.item.custom.v2.CustomItemDefinition;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import javax.lang.model.type.PrimitiveType;
import java.io.*;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class GeyserCustomItemMapping {

    String identifier;
    String custom_item_identifier;
    String minecraft_identifier;
    String rawName;

    //Bedrock options
    boolean allowOffhand;
    String icon;
    boolean displayHandheld;
    int protectionValue;
//    String creativeCategory; //Currently always ITEM_COMMAND_ONLY
    String creativeGroup;

    //Components

    private Float consumableSeconds;
    private String consumableAnimation;

    private String equippableSlot;

    private Integer foodNutrition;
    private Float foodSaturation;
    private Boolean foodCanAlwaysEat;

    private Integer maxDamage;
    private Integer maxStackSize;

    private Float useCooldownSeconds;
    private String useCooldownGroup;

    private Integer enchantable;

    private Float toolDefaultMiningSpeed;
    private Boolean toolCanDestroyBlocksInCreative;
//      "blocks" -> List<String>
//      "speed"  -> Float, or null
    private List<Map<String, Object>> toolRules;

    private List<String> repairableTypes;

    private Boolean enchantmentGlintOverride;

    private Float attackRangeHitboxMargin;
    private Float attackRangeMaxCreativeReach;
    private Float attackRangeMaxReach;
    private Float attackRangeMinCreativeReach;
    private Float attackRangeMinReach;

    private Integer kineticWeaponDelayTicks;
    private Integer kineticWeaponDismountMaxDurationTicks;
    private Float kineticWeaponDismountMinSpeed;
    private Float kineticWeaponDismountMinRelativeSpeed;

    private Boolean piercingWeapon;

    private Integer swingAnimationDuration;

    private Float useEffectsSpeedMultiplier;

    static Field[] fields;
    static {
        fields = GeyserCustomItemMapping.class.getDeclaredFields();
    }

//    static void main() throws IOException, IllegalAccessException {
//        final var test = new GeyserCustomItemMapping();
//        test.custom_item_identifier = "Hello World!";
//        test.protectionValue = 6514;
//        test.attackRangeMinCreativeReach = 55;
//
//        final var baos = new ByteArrayOutputStream();
//        final var dos = new DataOutputStream(baos);
//        IO.println(test);
//        serialize(dos, test);
//        IO.println("GENERATED " + baos.size() + " bytes");
//
//        final var bais = new ByteArrayInputStream(baos.toByteArray());
//        final var dis = new DataInputStream(bais);
//
//        final var test2 = new GeyserCustomItemMapping();
//        deserialize(dis, test2);
//        IO.println(test2);
//
//    }

    public GeyserCustomItemMapping serialize(DataOutputStream dos) {
        try {
            serialize(dos, this);
        } catch (IOException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
        return this;
    }
    public GeyserCustomItemMapping deserialize(DataInputStream dis) {
        try {
            deserialize(dis, this);
        } catch (IOException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
        return this;
    }

    public static void serialize(DataOutputStream dos, GeyserCustomItemMapping mappings) throws IllegalAccessException, IOException {
        for(final var f : fields) {
            final var type = f.getType();
            if (type.isPrimitive()) {
                if( byte.class ==type) {
                    PrimitiveType t;
                    dos.writeByte(f.getByte(mappings));
                }
                else if( char.class ==type) {
                    dos.writeChar(f.getChar(mappings));
                }
                else if( short.class ==type) {
                    dos.writeShort(f.getShort(mappings));
                }
                else if( int.class ==type) {
                    dos.writeInt(f.getInt(mappings));
                }
                else if( long.class ==type) {
                    dos.writeLong(f.getLong(mappings));
                }
                else if( double.class ==type) {
                    dos.writeDouble(f.getDouble(mappings));
                }
                else if( float.class ==type) {
                    dos.writeFloat(f.getFloat(mappings));
                }
                continue;
            }
            if( Byte.class ==type) {
                final var v = (Byte) f.get(mappings);
                if (v == null)
                    dos.writeBoolean(false);
                else {
                    dos.writeBoolean(true);
                    dos.writeByte(v);
                }
            }
            else if( Character.class ==type) {
                final var v = (Character) f.get(mappings);
                if (v == null)
                    dos.writeBoolean(false);
                else {
                    dos.writeBoolean(true);
                    dos.writeChar(v);
                }
            }
            else if( Short.class ==type) {
                final var v = (Short) f.get(mappings);
                if (v == null)
                    dos.writeBoolean(false);
                else {
                    dos.writeBoolean(true);
                    dos.writeShort(v);
                }
            }
            else if( Integer.class ==type) {
                final var v = (Integer) f.get(mappings);
                if (v == null)
                    dos.writeBoolean(false);
                else {
                    dos.writeBoolean(true);
                    dos.writeInt(v);
                }
            }
            else if( Long.class ==type) {
                final var v = (Long) f.get(mappings);
                if (v == null)
                    dos.writeBoolean(false);
                else {
                    dos.writeBoolean(true);
                    dos.writeLong(v);
                }
            }
            else if( Double.class ==type) {
                final var v = (Double) f.get(mappings);
                if (v == null)
                    dos.writeBoolean(false);
                else {
                    dos.writeBoolean(true);
                    dos.writeDouble(v);
                }
            }
            else if( Float.class ==type) {
                final var v = (Float) f.get(mappings);
                if (v == null)
                    dos.writeBoolean(false);
                else {
                    dos.writeBoolean(true);
                    dos.writeFloat(v);
                }
            } else if(type == String.class) {
                final var v = (String) f.get(mappings);
                if (v == null)
                    dos.writeBoolean(false);
                else {
                    dos.writeBoolean(true);
                    dos.writeUTF(v);
                }
            }
        }
    }

    public static void deserialize(DataInputStream dos, GeyserCustomItemMapping mappings) throws IOException, IllegalAccessException {
        for(final var f : fields) {
            final var type = f.getType();
            if (type.isPrimitive()) {
                if( byte.class ==type) {
                    PrimitiveType t;
                    f.setByte(mappings, dos.readByte());
                }
                else if( char.class ==type) {
                    f.setChar(mappings, dos.readChar());
                }
                else if( short.class ==type) {
                    f.setShort(mappings, dos.readShort());
                }
                else if( int.class ==type) {
                    f.setInt(mappings, dos.readInt());
                }
                else if( long.class ==type) {
                    f.setLong(mappings, dos.readLong());
                }
                else if( double.class ==type) {
                    f.setDouble(mappings, dos.readDouble());
                }
                else if( float.class ==type) {
                    f.setFloat(mappings, dos.readFloat());
                }
                continue;
            }
            if( Byte.class ==type) {
                final var v = (Byte) f.get(mappings);
                if(dos.readBoolean()) {
                    f.set(mappings, dos.readByte());
                }
            }
            else if( Character.class ==type) {
                final var v = (Character) f.get(mappings);
                if(dos.readBoolean()) {
                    f.set(mappings, dos.readChar());
                }
            }
            else if( Short.class ==type) {
                final var v = (Short) f.get(mappings);
                if(dos.readBoolean()) {
                    f.set(mappings, dos.readShort());
                }
            }
            else if( Integer.class ==type) {
                final var v = (Integer) f.get(mappings);
                if(dos.readBoolean()) {
                    f.set(mappings, dos.readInt());
                }
            }
            else if( Long.class ==type) {
                final var v = (Long) f.get(mappings);
                if(dos.readBoolean()) {
                    f.set(mappings, dos.readLong());
                }
            }
            else if( Double.class ==type) {
                final var v = (Double) f.get(mappings);
                if(dos.readBoolean()) {
                    f.set(mappings, dos.readDouble());
                }
            }
            else if( Float.class ==type) {
                final var v = (Float) f.get(mappings);
                if(dos.readBoolean()) {
                    f.set(mappings, dos.readFloat());
                }
            } else if(type == String.class) {
                final var v = (String) f.get(mappings);
                if(dos.readBoolean()) {
                    f.set(mappings, dos.readUTF());
                }
            }
        }
    }




    public @NonNull String identifier() {
        return identifier;
    }

    public @NonNull String custom_item_identifier() {
        return custom_item_identifier;
    }

    public @NonNull String minecraft_identifier() {
        return minecraft_identifier;
    }

    public @NonNull String rawName() {
        return rawName;
    }

    public boolean allowOffhand() {
        return allowOffhand;
    }

    public @NonNull String icon() {
        return icon;
    }

    public boolean displayHandheld() {
        return displayHandheld;
    }

    public int protectionValue() {
        return protectionValue;
    }

    public @Nullable String creativeGroup() {
        return creativeGroup;
    }

    public @Nullable Float consumableSeconds() {
        return consumableSeconds;
    }

    public @Nullable String consumableAnimation() {
        return consumableAnimation;
    }

    public @Nullable String equippableSlot() {
        return equippableSlot;
    }

    public @Nullable Integer foodNutrition() {
        return foodNutrition;
    }

    public @Nullable Float foodSaturation() {
        return foodSaturation;
    }

    public @Nullable Boolean foodCanAlwaysEat() {
        return foodCanAlwaysEat;
    }

    public @Nullable Integer maxDamage() {
        return maxDamage;
    }

    public @Nullable Integer maxStackSize() {
        return maxStackSize;
    }

    public @Nullable Float useCooldownSeconds() {
        return useCooldownSeconds;
    }

    public @Nullable String useCooldownGroup() {
        return useCooldownGroup;
    }

    public @Nullable Integer enchantable() {
        return enchantable;
    }

    public @Nullable Float toolDefaultMiningSpeed() {
        return toolDefaultMiningSpeed;
    }

    public @Nullable Boolean toolCanDestroyBlocksInCreative() {
        return toolCanDestroyBlocksInCreative;
    }

    public @Nullable List<Map<String, Object>> toolRules() {
        return toolRules;
    }

    public @Nullable List<String> repairableTypes() {
        return repairableTypes;
    }

    public @Nullable Boolean enchantmentGlintOverride() {
        return enchantmentGlintOverride;
    }

    public @Nullable Float attackRangeHitboxMargin() {
        return attackRangeHitboxMargin;
    }

    public @Nullable Float attackRangeMaxCreativeReach() {
        return attackRangeMaxCreativeReach;
    }

    public @Nullable Float attackRangeMaxReach() {
        return attackRangeMaxReach;
    }

    public @Nullable Float attackRangeMinCreativeReach() {
        return attackRangeMinCreativeReach;
    }

    public @Nullable Float attackRangeMinReach() {
        return attackRangeMinReach;
    }

    public @Nullable Integer kineticWeaponDelayTicks() {
        return kineticWeaponDelayTicks;
    }

    public @Nullable Integer kineticWeaponDismountMaxDurationTicks() {
        return kineticWeaponDismountMaxDurationTicks;
    }

    public @Nullable Float kineticWeaponDismountMinSpeed() {
        return kineticWeaponDismountMinSpeed;
    }

    public @Nullable Float kineticWeaponDismountMinRelativeSpeed() {
        return kineticWeaponDismountMinRelativeSpeed;
    }

    public @Nullable Boolean piercingWeapon() {
        return piercingWeapon;
    }

    public @Nullable Integer swingAnimationDuration() {
        return swingAnimationDuration;
    }

    public @Nullable Float useEffectsSpeedMultiplier() {
        return useEffectsSpeedMultiplier;
    }

    public GeyserCustomItemMapping custom_item_identifier(String custom_item_identifier) {
        this.custom_item_identifier = custom_item_identifier;
        return this;
    }

    public GeyserCustomItemMapping identifier(String identifier) {
        this.identifier = identifier;
        return this;
    }

    public GeyserCustomItemMapping minecraft_identifier(String minecraft_identifier) {
        this.minecraft_identifier = minecraft_identifier;
        return this;
    }

    public GeyserCustomItemMapping rawName(String rawName) {
        this.rawName = rawName;
        return this;
    }

    public GeyserCustomItemMapping allowOffhand(boolean allowOffhand) {
        this.allowOffhand = allowOffhand;
        return this;
    }

    public GeyserCustomItemMapping icon(String icon) {
        this.icon = icon;
        return this;
    }

    public GeyserCustomItemMapping displayHandheld(boolean displayHandheld) {
        this.displayHandheld = displayHandheld;
        return this;
    }

    public GeyserCustomItemMapping protectionValue(int protectionValue) {
        this.protectionValue = protectionValue;
        return this;
    }

    public GeyserCustomItemMapping creativeGroup(String creativeGroup) {
        this.creativeGroup = creativeGroup;
        return this;
    }

    public GeyserCustomItemMapping consumableSeconds(Float consumableSeconds) {
        this.consumableSeconds = consumableSeconds;
        return this;
    }

    public GeyserCustomItemMapping consumableAnimation(String consumableAnimation) {
        this.consumableAnimation = consumableAnimation;
        return this;
    }

    public GeyserCustomItemMapping equippableSlot(String equippableSlot) {
        this.equippableSlot = equippableSlot;
        return this;
    }

    public GeyserCustomItemMapping foodNutrition(Integer foodNutrition) {
        this.foodNutrition = foodNutrition;
        return this;
    }

    public GeyserCustomItemMapping foodSaturation(Float foodSaturation) {
        this.foodSaturation = foodSaturation;
        return this;
    }

    public GeyserCustomItemMapping foodCanAlwaysEat(Boolean foodCanAlwaysEat) {
        this.foodCanAlwaysEat = foodCanAlwaysEat;
        return this;
    }

    public GeyserCustomItemMapping maxDamage(Integer maxDamage) {
        this.maxDamage = maxDamage;
        return this;
    }

    public GeyserCustomItemMapping maxStackSize(Integer maxStackSize) {
        this.maxStackSize = maxStackSize;
        return this;
    }

    public GeyserCustomItemMapping useCooldownSeconds(Float useCooldownSeconds) {
        this.useCooldownSeconds = useCooldownSeconds;
        return this;
    }

    public GeyserCustomItemMapping useCooldownGroup(String useCooldownGroup) {
        this.useCooldownGroup = useCooldownGroup;
        return this;
    }

    public GeyserCustomItemMapping enchantable(Integer enchantable) {
        this.enchantable = enchantable;
        return this;
    }

    public GeyserCustomItemMapping toolDefaultMiningSpeed(Float toolDefaultMiningSpeed) {
        this.toolDefaultMiningSpeed = toolDefaultMiningSpeed;
        return this;
    }

    public GeyserCustomItemMapping toolCanDestroyBlocksInCreative(Boolean toolCanDestroyBlocksInCreative) {
        this.toolCanDestroyBlocksInCreative = toolCanDestroyBlocksInCreative;
        return this;
    }

    public GeyserCustomItemMapping toolRules(List<Map<String, Object>> toolRules) {
        this.toolRules = toolRules;
        return this;
    }

    public GeyserCustomItemMapping repairableTypes(List<String> repairableTypes) {
        this.repairableTypes = repairableTypes;
        return this;
    }

    public GeyserCustomItemMapping enchantmentGlintOverride(Boolean enchantmentGlintOverride) {
        this.enchantmentGlintOverride = enchantmentGlintOverride;
        return this;
    }

    public GeyserCustomItemMapping attackRangeHitboxMargin(Float attackRangeHitboxMargin) {
        this.attackRangeHitboxMargin = attackRangeHitboxMargin;
        return this;
    }

    public GeyserCustomItemMapping attackRangeMaxCreativeReach(Float attackRangeMaxCreativeReach) {
        this.attackRangeMaxCreativeReach = attackRangeMaxCreativeReach;
        return this;
    }

    public GeyserCustomItemMapping attackRangeMaxReach(Float attackRangeMaxReach) {
        this.attackRangeMaxReach = attackRangeMaxReach;
        return this;
    }

    public GeyserCustomItemMapping attackRangeMinCreativeReach(Float attackRangeMinCreativeReach) {
        this.attackRangeMinCreativeReach = attackRangeMinCreativeReach;
        return this;
    }

    public GeyserCustomItemMapping attackRangeMinReach(Float attackRangeMinReach) {
        this.attackRangeMinReach = attackRangeMinReach;
        return this;
    }

    public GeyserCustomItemMapping kineticWeaponDelayTicks(Integer kineticWeaponDelayTicks) {
        this.kineticWeaponDelayTicks = kineticWeaponDelayTicks;
        return this;
    }

    public GeyserCustomItemMapping kineticWeaponDismountMaxDurationTicks(Integer kineticWeaponDismountMaxDurationTicks) {
        this.kineticWeaponDismountMaxDurationTicks = kineticWeaponDismountMaxDurationTicks;
        return this;
    }

    public GeyserCustomItemMapping kineticWeaponDismountMinSpeed(Float kineticWeaponDismountMinSpeed) {
        this.kineticWeaponDismountMinSpeed = kineticWeaponDismountMinSpeed;
        return this;
    }

    public GeyserCustomItemMapping kineticWeaponDismountMinRelativeSpeed(Float kineticWeaponDismountMinRelativeSpeed) {
        this.kineticWeaponDismountMinRelativeSpeed = kineticWeaponDismountMinRelativeSpeed;
        return this;
    }

    public GeyserCustomItemMapping piercingWeapon(Boolean piercingWeapon) {
        this.piercingWeapon = piercingWeapon;
        return this;
    }

    public GeyserCustomItemMapping swingAnimationDuration(Integer swingAnimationDuration) {
        this.swingAnimationDuration = swingAnimationDuration;
        return this;
    }

    public GeyserCustomItemMapping useEffectsSpeedMultiplier(Float useEffectsSpeedMultiplier) {
        this.useEffectsSpeedMultiplier = useEffectsSpeedMultiplier;
        return this;
    }

    @Override
    public String toString() {
        return "GeyserCustomItemMapping{" +
                "identifier='" + identifier + '\'' +
                ", custom_item_identifier='" + custom_item_identifier + '\'' +
                ", minecraft_identifier='" + minecraft_identifier + '\'' +
                ", rawName='" + rawName + '\'' +
                ", allowOffhand=" + allowOffhand +
                ", icon='" + icon + '\'' +
                ", displayHandheld=" + displayHandheld +
                ", protectionValue=" + protectionValue +
                ", creativeGroup='" + creativeGroup + '\'' +
                ", consumableSeconds=" + consumableSeconds +
                ", consumableAnimation='" + consumableAnimation + '\'' +
                ", equippableSlot='" + equippableSlot + '\'' +
                ", foodNutrition=" + foodNutrition +
                ", foodSaturation=" + foodSaturation +
                ", foodCanAlwaysEat=" + foodCanAlwaysEat +
                ", maxDamage=" + maxDamage +
                ", maxStackSize=" + maxStackSize +
                ", useCooldownSeconds=" + useCooldownSeconds +
                ", useCooldownGroup='" + useCooldownGroup + '\'' +
                ", enchantable=" + enchantable +
                ", toolDefaultMiningSpeed=" + toolDefaultMiningSpeed +
                ", toolCanDestroyBlocksInCreative=" + toolCanDestroyBlocksInCreative +
                ", toolRules=" + toolRules +
                ", repairableTypes=" + repairableTypes +
                ", enchantmentGlintOverride=" + enchantmentGlintOverride +
                ", attackRangeHitboxMargin=" + attackRangeHitboxMargin +
                ", attackRangeMaxCreativeReach=" + attackRangeMaxCreativeReach +
                ", attackRangeMaxReach=" + attackRangeMaxReach +
                ", attackRangeMinCreativeReach=" + attackRangeMinCreativeReach +
                ", attackRangeMinReach=" + attackRangeMinReach +
                ", kineticWeaponDelayTicks=" + kineticWeaponDelayTicks +
                ", kineticWeaponDismountMaxDurationTicks=" + kineticWeaponDismountMaxDurationTicks +
                ", kineticWeaponDismountMinSpeed=" + kineticWeaponDismountMinSpeed +
                ", kineticWeaponDismountMinRelativeSpeed=" + kineticWeaponDismountMinRelativeSpeed +
                ", piercingWeapon=" + piercingWeapon +
                ", swingAnimationDuration=" + swingAnimationDuration +
                ", useEffectsSpeedMultiplier=" + useEffectsSpeedMultiplier +
                '}';
    }
}
