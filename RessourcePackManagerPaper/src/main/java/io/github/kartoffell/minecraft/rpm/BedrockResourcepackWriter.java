package io.github.kartoffell.minecraft.rpm;

import com.google.common.io.Files;
import com.google.gson.*;
import org.bukkit.NamespacedKey;

import javax.xml.stream.events.Namespace;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class BedrockResourcepackWriter {


    private ZipOutputStream zos;
    private JsonObject texture_data_w;
    private JsonObject texture_data;
    private JsonObject sound_definitions_w;
    private JsonObject sound_definitions;
    public BedrockResourcepackWriter(File file, byte[] manifest, byte[] iconPng) throws IOException {
        this.zos = new ZipOutputStream(new FileOutputStream(file));
        zos.putNextEntry(new ZipEntry("pack.png"));
        zos.write(iconPng);
        zos.closeEntry();
        zos.putNextEntry(new ZipEntry("manifest.json"));
        zos.write(manifest);
        zos.closeEntry();
        texture_data_w = new JsonObject();
        texture_data_w.addProperty("resource_pack_name", "Custom Items");
        texture_data_w.addProperty("texture_name", "atlas.items");
        texture_data = new JsonObject();
        sound_definitions_w = new JsonObject();
        sound_definitions_w.addProperty("format_version", "1.20.20");
        sound_definitions = new JsonObject();
    }

    public static void writeDefaultManifest(File f) throws IOException {
        JsonObject json = new JsonObject();
        {
            json.addProperty("format_version", 2);
            JsonObject header = new JsonObject();
            {
                header.addProperty("name", "Custom Items");
                header.addProperty("description", "Custom Items");
                header.addProperty("uuid", UUID.randomUUID().toString());
                JsonArray version = new JsonArray();
                {
                    version.add(1);
                    version.add(0);
                    version.add(0);
                }
                header.add("version", version);
                JsonArray minEngineVersion = new JsonArray();
                {
                    minEngineVersion.add(1);
                    minEngineVersion.add(21);
                    minEngineVersion.add(0);
                }
                header.add("min_engine_version", minEngineVersion);
            }
            json.add("header", header);
            JsonArray modules = new JsonArray();
            JsonObject module = new JsonObject();
            {
                module.addProperty("type", "resources");
                module.addProperty("uuid", UUID.randomUUID().toString());
                JsonArray version = new JsonArray();
                {
                    version.add(1);
                    version.add(0);
                    version.add(0);
                }
                module.add("version", version);
            }
            modules.add(module);
            json.add("modules", modules);

        }
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(new Gson().toJson(json).getBytes(StandardCharsets.UTF_8));
        fos.flush();
        fos.close();
    }

    public static boolean randomizeUUIDs(File manifest) throws JsonSyntaxException, IOException {
        JsonElement man = JsonParser.parseString(Files.asCharSource(manifest, StandardCharsets.UTF_8).read());
        man.getAsJsonObject().get("header").getAsJsonObject().addProperty("uuid", UUID.randomUUID().toString());
        man.getAsJsonObject().get("modules").getAsJsonArray().forEach((m) -> m.getAsJsonObject().addProperty("uuid", UUID.randomUUID().toString()));
        Files.asCharSink(manifest, StandardCharsets.UTF_8).write(man.toString());
        return true;
    }

    public void addCustomItemTexture(int index, NamespacedKey name, byte[] png) throws IOException {
        JsonObject sitem = new JsonObject();
        JsonArray textures = new JsonArray();
        textures.add("textures/items/" + name.namespace()+"/"+name.getKey());
        sitem.add("textures", textures);
        texture_data.add(name.toString(), sitem);
        zos.putNextEntry(new ZipEntry("textures/items/" + name.namespace() + "/" + name.getKey() + ".png"));
        zos.write(png);
        zos.closeEntry();
    }

    public void addCustomArmor(NamespacedKey key, byte[] data) throws IOException {
        //key.getNamespace() is the pack namespace, key.getKey() returns %s-%s (eg. rube-humanoid) where the second %s is a valid java slot.
        final var bedr = bedrockArmorName(key);
        if(bedr == null)
            return;
        zos.putNextEntry(new ZipEntry("textures/models/equipment/%s/%s.png".formatted(key.getNamespace(), key.getKey())));
        zos.write(data);
        zos.closeEntry();


        zos.putNextEntry(new ZipEntry("attachables/%s_%s.json"
                .formatted(key.namespace(), bedr)));
        zos.write("""
        {
          "format_version": "1.10.0",
          "minecraft:attachable": {
            "description": {
              "identifier": "%s:%s",
              "materials": {
                "default": "armor"
              },
              "textures": {
                "default": "textures/entity/equipment/%s/%s"
              },
              "geometry": {
                "default": "geometry.humanoid.armor"
              },
              "render_controllers": [
                "controller.render.armor"
              ]
            }
          }
        }
        """.formatted(
                key.namespace(),
                bedr,
                key.namespace(),
                bedr
        ).getBytes());
        zos.closeEntry();
    }

    //TODO add support for more equipments
    private static String bedrockArmorName(NamespacedKey key) {
        String name = key.getKey();

        if (name.endsWith("-humanoid")) {
            return name.substring(0, name.length() - "-humanoid".length());
        }

        if (name.endsWith("-humanoid_leggings")) {
            return name.substring(0, name.length() - "-humanoid_leggings".length())
                    + "_leggings";
        }
        return null;
    }

    public void close() throws IOException {
        texture_data_w.add("texture_data", texture_data);
        zos.putNextEntry(new ZipEntry("textures/item_texture.json"));
        zos.write(texture_data_w.toString().getBytes());
        zos.closeEntry();

        sound_definitions_w.add("sound_definitions", sound_definitions);
        zos.putNextEntry(new ZipEntry("sounds/sound_definitions.json"));
        zos.write(sound_definitions_w.toString().getBytes());
        zos.closeEntry();

        zos.flush();
        zos.close();
    }

    public void addCustomSound(NamespacedKey identifier, String name, String category, byte[] ogg) throws IOException {
        String path = "sounds/" + name;
        zos.putNextEntry(new ZipEntry(path + ".ogg"));
        zos.write(ogg);
        zos.closeEntry();

        JsonObject json = new JsonObject();
        json.addProperty("category", category);
        JsonArray b = new JsonArray();
        b.add(path);
        json.add("sounds", b);
        sound_definitions.add(identifier.toString(), json);
    }

}
