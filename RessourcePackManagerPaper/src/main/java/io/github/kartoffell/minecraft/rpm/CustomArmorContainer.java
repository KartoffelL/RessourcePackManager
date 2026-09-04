package io.github.kartoffell.minecraft.rpm;

import org.bukkit.NamespacedKey;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CustomArmorContainer {

    private List<Map.Entry<NamespacedKey, byte[]>> sounds = new ArrayList<>();

    public List<Map.Entry<NamespacedKey, byte[]>> getArmors() {
        return sounds;
    }

    public void unregister() {
        // TODO Auto-generated method stub

    }

}
