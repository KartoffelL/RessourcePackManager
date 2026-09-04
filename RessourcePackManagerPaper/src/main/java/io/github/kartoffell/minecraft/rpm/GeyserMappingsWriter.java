//package io.github.kartoffell.minecraft.rpm;
//
//import com.google.common.io.Files;
//import com.google.gson.JsonArray;
//import com.google.gson.JsonObject;
//import org.bukkit.Material;
//
//import java.io.File;
//import java.io.IOException;
//import java.util.HashMap;
//
//public class GeyserMappingsWriter {
//
//    private File file;
//    private HashMap<Material, JsonArray> itms = new HashMap<>();
//    private JsonObject json;
//    private JsonObject sitems;
//
//    public GeyserMappingsWriter(File f) {
//        this.file = f;
//        json = new JsonObject();
//        sitems = new JsonObject();
//        json.addProperty("format_version", 1);
//        json.add("items", sitems);
//    }
//
//
//    public void addMapping(Material baseItem, String name, int index, int imageSize, int category) { //Mappings
//        if (!itms.containsKey(baseItem)) {
//            JsonArray a = new JsonArray();
//            itms.put(baseItem, a);
//            sitems.add(baseItem.getKey().asString(), a);
//        }
//        JsonArray arr = itms.get(baseItem);
//
//        JsonObject a = new JsonObject();
//        {
//            a.addProperty("name", name);
//            a.addProperty("custom_model_data", index);
//            a.addProperty("allow_offhand", true);
//            a.addProperty("texture_size", imageSize);
//            a.addProperty("creative_category", category);
//        }
//        arr.add(a);
//    }
//
//    public void close() throws IOException {
//        Files.write(json.toString().getBytes(), file);
//    }
//
//}
