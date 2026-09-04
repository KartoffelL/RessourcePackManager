package io.github.kartoffell.minecraft.rpm.misc;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.NamespacedKey;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;

public class DataPackWriter {

    DataPackWriter() {

    }

    public static Builder builder(String worldName) {
        return new Builder(new File(worldName));
    }

    public static class Builder {
        private File world;
        private HashMap<String, byte[]> files = null;
        private HashMap<String, Builder> namespaces = null;
        private String namespace = null;

        private Builder(File worldFolder) {
            this.world = worldFolder;
            this.namespaces = new HashMap<>();
        }

        private Builder(String namespace) {
            this.namespace = namespace;
            this.files = new HashMap<>();
        }

        public Builder namespace(String namespace) {
            if (namespaces == null)
                throw new IllegalStateException("Can't define namespace in namespaced Builder! Use root builder instead");
            NamespacedKey.fromString(namespace);//Validate
            if (namespaces.containsKey(namespace))
                return namespaces.get(namespace);
            var res = new Builder(namespace);
            namespaces.put(namespace, res);
            return res;
        }

        void checkNamespace() {
            if (namespace == null)
                throw new IllegalStateException("First define a namespace!");
        }

        public Builder biome(String name, JsonBuilder builder) {
            checkNamespace();
            files.put("data/" + namespace + "/worldgen/biome/" + name + ".json", builder.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder copyBiome(String name, String src) {
            checkNamespace();
            var r = files.get("data/" + namespace + "/worldgen/biome/" + src + ".json");
            if (src == null)
                throw new IllegalArgumentException(src + " not defined yet!");
            files.put("data/" + namespace + "/worldgen/biome/" + name + ".json", r);
            return this;
        }

        public Builder dimensionType(String name, JsonBuilder builder) {
            checkNamespace();
            files.put("data/" + namespace + "/worldgen/dimension_type/" + name + ".json", builder.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder dimension(String name, JsonBuilder builder) {
            checkNamespace();
            files.put("data/" + namespace + "/worldgen/dimension/" + name + ".json", builder.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder structure_set(String name, JsonBuilder builder) {
            checkNamespace();
            files.put("data/" + namespace + "/worldgen/structure_set/" + name + ".json", builder.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder structure(String name, JsonBuilder builder) {
            checkNamespace();
            files.put("data/" + namespace + "/worldgen/structure/" + name + ".json", builder.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder structureFile(String name, byte[] nbt) {
            checkNamespace();
            files.put("data/" + namespace + "/structure/" + name + ".nbt", nbt);
            return this;
        }

        public Builder structurePool(String name, JsonBuilder json) {
            checkNamespace();
            files.put("data/" + namespace + "/worldgen/template_pool/" + name + ".json", json.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder placedFeature(String name, JsonBuilder json) {
            checkNamespace();
            files.put("data/" + namespace + "/worldgen/placed_feature/" + name + ".json", json.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder minecrafttagsworldgenbiomehasstructure(String name, JsonBuilder json) {
            checkNamespace();
            files.put("data/minecraft/tags/worldgen/biome/has_structure/" + name + ".json", json.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder lootable(String name, JsonBuilder json) {
            checkNamespace();
            files.put("data/" + namespace + "/loot_table/" + name + ".json", json.object.toString().getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder file(String name, String json) {
            checkNamespace();
            files.put("data/" + namespace + "/" + name, json.getBytes(StandardCharsets.UTF_8));
            return this;
        }

        public Builder file(String name, byte[] data) {
            checkNamespace();
            files.put("data/" + namespace + "/" + name, data);
            return this;
        }

        public Builder tag(String name, String json) {
            checkNamespace();
            files.put("data/" + namespace + "/tags/" + name, json.getBytes(StandardCharsets.UTF_8));
            return this;
        }

        @SuppressWarnings("unchecked")
        public Builder simpleStructure(String name, int spacing, int seperation, String[] biomes, byte[] variation, int heightOffset) {
            return this.simpleStructure(name, spacing, seperation, biomes, new Map.Entry[]{Map.entry(1, variation)}, heightOffset);
        }

        public Builder simpleStructure(String name, int spacing, int seperation, String[] biomes, Map.Entry<Integer, byte[]>[] variations, int heightOffset) {
            this.structure_set(name, JsonBuilder.create()
                            .withArrayJ("structures", JsonBuilder.create()
                                    .with("structure", namespace + ":" + name)
                                    .with("weight", 1))
                            .with("placement", JsonBuilder.create()
                                    .with("type", "minecraft:random_spread")
                                    .with("spacing", spacing)
                                    .with("separation", seperation)
                                    .with("salt", (name + namespace).hashCode())
                            )
                    )
                    .structure(name, JsonBuilder.create()
                            .with("type", "minecraft:jigsaw")
                            .withArrayS("biomes", biomes)
                            .with("step", "surface_structures")
                            .with("spawn_overrides", JsonBuilder.create())
                            .with("terrain_adaptation", "beard_thin")
                            .with("start_pool", namespace + ":" + name)
                            .with("size", 1)
                            .with("start_height", JsonBuilder.create().with("absolute", heightOffset))
                            .with("project_start_to_heightmap", "WORLD_SURFACE_WG")
                            .with("max_distance_from_center", 100)
                            .with("use_expansion_hack", true)
                    );
            var elements = new JsonBuilder[variations.length];
            for (int i = 0; i < variations.length; i++) {
                this.structureFile("v" + i + "_" + name, variations[i].getValue());
                elements[i] = JsonBuilder.create()
                        .with("weight", variations[i].getKey())
                        .with("element", JsonBuilder.create()
                                .with("element_type", "minecraft:single_pool_element")
                                .with("location", namespace + ":v" + i + "_" + name)
                                .with("projection", "rigid")
                                .with("processors", "minecraft:empty")
                        );
            }
            this.structurePool(name, JsonBuilder.create()
                            .with("name", namespace + ":" + name)
                            .with("fallback", "minecraft:empty")
                            .withArrayJ("elements", elements)
                    )
                    .minecrafttagsworldgenbiomehasstructure(name, JsonBuilder.create().withArrayS("values", biomes));
            return this;
        }

        void dltr(File f) {
            for (var d : f.listFiles())
                if (d.isDirectory())
                    dltr(d);
                else
                    d.delete();
            f.delete();
        }

        public void build() throws IOException {
            world.mkdir();
            File pckf = new File(world.getAbsolutePath() + "/g_en");
            if (pckf.exists())
                dltr(pckf);
            pckf.mkdir();
            pckf.deleteOnExit();
            String pth = pckf.getAbsolutePath() + "/";
            Files.writeString(Path.of(pth + "pack.mcmeta"), "{\"pack\":{\"pack_format\":81,\"description\":\"autogenerated pack\"}}", StandardOpenOption.WRITE, StandardOpenOption.CREATE);

            namespaces.forEach((_, d) -> {
                d.files.forEach((a, b) -> {
                    File f = new File(pth + "" + a);
                    f.getParentFile().mkdirs();
                    try {
                        Files.deleteIfExists(f.toPath());
                        Files.write(f.toPath(), b, StandardOpenOption.WRITE, StandardOpenOption.CREATE);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
            });

        }

        public int getSize() {
            return namespaces.size();
        }

        public int getFiles() {
            if (files == null) {
                int[] cntr = {0};
                namespaces.forEach((_, b) -> {
                    cntr[0] += b.getFiles();
                });
                return cntr[0];
            }
            return files.size();
        }

        public static class JsonBuilder {
            private JsonObject object = new JsonObject();

            private JsonBuilder() {

            }

            public static JsonBuilder create() {
                return new JsonBuilder();
            }

            public static JsonBuilder create(String json) {
                var res = new JsonBuilder();
                res.object = JsonParser.parseString(json).getAsJsonObject();
                return res;
            }

            public JsonBuilder with(String name, Number b) {
                object.addProperty(name, b);
                return this;
            }

            public JsonBuilder with(String name, String b) {
                object.addProperty(name, b);
                return this;
            }

            public JsonBuilder with(String name, Boolean b) {
                object.addProperty(name, b);
                return this;
            }

            public JsonBuilder with(String name, Character b) {
                object.addProperty(name, b);
                return this;
            }

            public JsonBuilder with(String name, JsonBuilder b) {
                object.add(name, b.object);
                return this;
            }

            public JsonBuilder withArrayN(String name, Number... b) {
                var arr = new JsonArray(b.length);
                for (int i = 0; i < b.length; i++)
                    arr.add(b[i]);
                object.add(name, arr);
                return this;
            }

            public JsonBuilder withArrayS(String name, String... b) {
                var arr = new JsonArray(b.length);
                for (int i = 0; i < b.length; i++)
                    arr.add(b[i]);
                object.add(name, arr);
                return this;
            }

            public JsonBuilder withArrayB(String name, Boolean... b) {
                var arr = new JsonArray(b.length);
                for (int i = 0; i < b.length; i++)
                    arr.add(b[i]);
                object.add(name, arr);
                return this;
            }

            public JsonBuilder withArrayC(String name, Character... b) {
                var arr = new JsonArray(b.length);
                for (int i = 0; i < b.length; i++)
                    arr.add(b[i]);
                object.add(name, arr);
                return this;
            }

            public JsonBuilder withArrayJ(String name, JsonBuilder... b) {
                var arr = new JsonArray(b.length);
                for (int i = 0; i < b.length; i++)
                    arr.add(b[i].object);
                object.add(name, arr);
                return this;
            }
        }
    }

    ;

}
