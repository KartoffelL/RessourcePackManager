package Kartoffel.Licht.minecraft.ressourcepackmanager;

import org.bukkit.NamespacedKey;

public class CustomSound {

    private String category;
    private byte[] ogg;
    private NamespacedKey name;

    public CustomSound(String category, byte[] ogg, NamespacedKey name) {
        super();
        this.category = category;
        this.ogg = ogg;
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public byte[] getOgg() {
        return ogg;
    }

    public void setOgg(byte[] ogg) {
        this.ogg = ogg;
    }

    public NamespacedKey getName() {
        return name;
    }

    public String getDataName() {
        return name.asString().replace(':', '/');
    }

    public int getSortAlphabeticalScore() {
        String dn = name.getKey();
        return dn.isEmpty() ? 0 : Character.toLowerCase(dn.charAt(0)) * 2 + (Character.isUpperCase(dn.charAt(0)) ? 1 : 0) + name.namespace().charAt(0) * 256 * 2;
    }


}
