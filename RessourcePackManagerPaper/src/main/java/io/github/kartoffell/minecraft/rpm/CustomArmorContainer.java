package io.github.kartoffell.minecraft.rpm;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CustomArmorContainer {

    private List<Map.Entry<String, byte[]>> sounds = new ArrayList<>();

    public List<Map.Entry<String, byte[]>> getArmors() {
        return sounds;
    }

    public void unregister() {
        // TODO Auto-generated method stub

    }

}
