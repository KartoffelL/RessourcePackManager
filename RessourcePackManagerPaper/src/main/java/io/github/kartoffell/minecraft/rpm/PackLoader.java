package io.github.kartoffell.minecraft.rpm;

import io.github.kartoffell.minecraft.rpm.packaccess.FolderPackAccess;
import io.github.kartoffell.minecraft.rpm.packaccess.PackAccess;
import io.github.kartoffell.minecraft.rpm.packaccess.ZipPackAccess;
import com.google.common.io.Files;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.checkerframework.checker.units.qual.N;

import java.io.File;
import java.io.FilenameFilter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Logger;

public class PackLoader {

    public static PackAccess getPackAccess(Path pt) throws Exception {
        var f = pt.toFile();
        String Dname = f.getName();
        PackAccess pacc = null;
        if (f.isDirectory())
            pacc = new FolderPackAccess(f);
        else if (f.isFile())
            if (f.getName().endsWith(".zip"))
                pacc = new ZipPackAccess(f);
        if (pacc == null)
            throw new NotAnPackException("File " + Dname + " Is not loadable as a pack");
        String prop = "pack.mcmeta";
        String name = null;
        String[] dependencies = new String[0];
        if (pacc.hasFile(prop)) {
            JsonElement ja = JsonParser.parseString(new String(pacc.getData(prop), StandardCharsets.UTF_8));
            if (ja.isJsonObject()) {
                var jd = ja.getAsJsonObject().get("rpm");
                if (jd instanceof JsonObject j) {
                    if (j.getAsJsonObject().has("namespace"))
                        if (j.getAsJsonObject().get("namespace").isJsonPrimitive())
                            name = j.getAsJsonObject().get("namespace").getAsString();
                    if (j.getAsJsonObject().has("dependencies")) {
                        JsonArray arr = j.getAsJsonObject().get("dependencies").getAsJsonArray();
                        dependencies = new String[arr.size()];
                        for (int i = 0; i < arr.size(); i++)
                            dependencies[i] = arr.get(i).getAsString();
                    }
                }
            }
        } else {
            throw new NotAnPackException("Found zip file named '" + Dname + "', but contains no '" + prop + "'! Ignoring!");
        }
        if (name == null) {
            throw new NotAnPackException("Pack inside '" + Dname + "' has no namespace defined in '" + prop + "'! Required for namespacing! Ignoring!");
        }
        if (NamespacedKey.fromString(name + ":test") == null) {
            throw new NotAnPackException("Pack inside '" + Dname + "' has invalid namespace defined in '" + prop + "'! Required for namespacing! Ignoring! '" + name + "'");
        }
        pacc.config(name, dependencies);
        return pacc;
    }

    public static void loadPack(PackAccess pacc, CustomItemContainer item_container, CustomSoundContainer sound_container, CustomArmorContainer armor_container, ConcurrentLinkedQueue<ParseError> errorCollector) {

        loadPackItems(pacc, item_container, pacc.getNamespace(), errorCollector);
        loadPackSounds(pacc, sound_container, pacc.getNamespace(), errorCollector);
        loadPackArmor(pacc, armor_container, pacc.getNamespace(), errorCollector);
    }

    public static void loadPackSounds(PackAccess pacc, CustomSoundContainer sound_container, String namespace, ConcurrentLinkedQueue<ParseError> errorCollector) {
        if (!pacc.hasFile("rpm/sounds"))
            return;
        @SuppressWarnings("unused")
        String[] sounds = pacc.listFilesRecur("rpm/sounds/", (a, b) -> b.endsWith(".ogg"));
        for (String sound : sounds) {
            String metaPath = new File(sound).getParent() + "/" + Files.getNameWithoutExtension(sound) + ".json";
            String djson = "";
            if (!pacc.hasFile(metaPath)) {
                JsonObject json = new JsonObject();
                json.addProperty("category", "master");
                djson = json.toString();
                if (pacc.canModify()) {
                    pacc.createNew(metaPath);
                    pacc.setData(metaPath, djson.getBytes(StandardCharsets.UTF_8));
                }
            } else
                djson = new String(pacc.getData(metaPath), StandardCharsets.UTF_8);
            String category = "master";
            try {
                JsonObject o = (JsonObject) JsonParser.parseString(djson);
                category = o.get("category").getAsString();
            } catch (Exception e) {
                errorCollector.add(new ParseError("Sound '" + sound + "' has invalid meta!", pacc, e));
            }
            sound_container.getSounds().add(new CustomSound(category, pacc.getData(sound), new NamespacedKey(namespace, Files.getNameWithoutExtension(sound))));
        }

    }

    public static void loadPackArmor(PackAccess pacc, CustomArmorContainer armor_container, String namespace, ConcurrentLinkedQueue<ParseError> errorCollector) {
        if (!pacc.hasFile("rpm/armor"))
            return;
        String[] armor = pacc.listFilesRecur("rpm/armor/", new FilenameFilter() {

            @Override
            public boolean accept(File dir, String name) {
                return name.endsWith(".png");
            }
        });
        outr:
        for (String s : armor) {
            String name = Files.getNameWithoutExtension(s);
            var d = name.split("-");
            if (d.length != 2) {
                errorCollector.add(new ParseError("Armor name '" + name + "' is invalid!", pacc, new IllegalStateException()));
                continue outr;
            }
            switch (d[1].toLowerCase()) {
                case "camel_saddle":
                    break;
                case "donkey_saddle":
                    break;
                case "horse_body":
                    break;
                case "horse_saddle":
                    break;
                case "humanoid":
                    break;
                case "humanoid_leggings":
                    break;
                case "llama_body":
                    break;
                case "mule_saddle":
                    break;
                case "pig_saddle":
                    break;
                case "skeleton_horse_saddle":
                    break;
                case "strider_saddle":
                    break;
                case "wings":
                    break;
                case "wolf_body":
                    break;
                case "zombie_horse_saddle":
                    break;
                case "camel_husk_saddle":
                    break;
                case "happy_ghast_body":
                    break;
                case "nautilus_body":
                    break;
                case "nautilus_saddle":
                    break;
                default: {
                    errorCollector.add(new ParseError("Armor type '" + d[1] + "' not known!", pacc, new IllegalStateException()));
                    continue outr;
                }
            }
            armor_container.getArmors().add(Map.entry(new NamespacedKey(namespace, name), pacc.getData(s)));
        }
    }

    public static void loadPackItems(PackAccess pacc, CustomItemContainer item_container, String namespace, ConcurrentLinkedQueue<ParseError> errorCollector) {
//        Logger.getAnonymousLogger().info(""+pacc.hasFile("rpm/items"));
        if (!pacc.hasFile("rpm/items"))
            return;
        HashMap<Material, String> valid = new HashMap<>();
        {
            String[] items = pacc.listDirectories("rpm/items/");
//            Logger.getAnonymousLogger().info("asd "+Arrays.toString(items));
            for (String i : items) {
                String name = Files.getNameWithoutExtension(i).toUpperCase();
                Material m = Material.getMaterial(name);
                if (m == null) {
                    errorCollector.add(new ParseError("No material '" + name + "' found of Folder '" + i + "'", pacc, null));
                } else if (valid.containsKey(m)) {
                    errorCollector.add(new ParseError("Duplicate entry for Material " + m + "(" + i + ") Found: '" + valid.get(m) + "' ", pacc, null));
                } else {
                    valid.put(m, i);
                }
            }
        }
        valid.forEach((a, b) -> {
            String[] customItems = pacc.listFilesRecur("rpm/items/"+b, new FilenameFilter() {

                @Override
                public boolean accept(File pathname, String name) {
                    return name.endsWith(".json") && !name.endsWith("model.json");
                }
            });
            outr:
            for (String ci_json : customItems) {
                String name = Files.getNameWithoutExtension(ci_json);
                NamespacedKey nameKey = Util.getDefaultNameSpace(name, namespace);
//                                Logger.getAnonymousLogger().info(ci_json);
                String base = ci_json.substring(0, ci_json.lastIndexOf('.'));
                try {
//					String ci_item = base+".item";
//					if(!pacc.hasFile(ci_item)) {
//						if(pacc.canModify())  {
//							pacc.createNew(ci_item);
//							pacc.setData(ci_item, "[]".getBytes(StandardCharsets.UTF_8));
//						} else {
//							errorCollector.add(new ParseError("Can't parse item " + base + " because file '"+ci_item+"' not found!", pacc, null));
//							continue outr;
//						}
//					} else
                    if (item_container.getParsedItems().containsKey(nameKey)) {
//						log.warning("Duplicate entry for Item '"+nameKey+"' found! ("+base+")");
                        errorCollector.add(new ParseError("Duplicate entry for Item '" + nameKey + "' found! (" + base + ")", pacc, null));
                        continue outr;
                    }
                    item_container.getParsedItems().put(nameKey, new CustomItem(a, pacc, nameKey, ci_json,
                            pacc.getData(base + ".png"), pacc.getData(base + "_model.json"), pacc.getData(base + ".item"), pacc.getData(base + ".effects"), pacc, item_container));
                } catch (ParseError e) {
//					log.warning("Failed to register Item '" + name + "'! ("+base+")");
                    errorCollector.add(e);
//					e.printStackTrace();
                    continue;
                } catch (RuntimeException e) {
                    errorCollector.add(new ParseError("Error with item '" + name + "': " + e.getMessage(), pacc, e));
                }

            }
        });

    }

    public static class ParseError extends Exception {
        private static final long serialVersionUID = 8274380267801154421L;

        public String message;
        PackAccess pack;
        Exception exception;

        public ParseError(String message, PackAccess pack, Exception exception) {
            super();
            if (pack == null)
                throw new NullPointerException("Pack can't be null!");
            this.message = message;
            this.pack = pack;
            this.exception = exception;
        }

        public static class RequiredItemMissingParseError extends IllegalStateException {
            private static final long serialVersionUID = 4226045104211662890L;

            public RequiredItemMissingParseError(String msg) {
                super(msg);
            }

        }

    }

    public static record errorHandler(ConcurrentHashMap<PackAccess, ConcurrentLinkedQueue<ParseError>> error) {
        public errorHandler() {
            this(new ConcurrentHashMap<>());
        }

        public ConcurrentLinkedQueue<ParseError> of(PackAccess name) {
            if (name == null)
                throw new NullPointerException("Packaccess can't be null!");
            if (!error.containsKey(name))
                error.put(name, new ConcurrentLinkedQueue<>());
            return error.get(name);
        }

        public void print(Logger log) {
            if (count() == 0)
                return;
            int[] index = {0};
            boolean[] hasDterr = {false};
            error.forEach((a, b) -> {
                var name = a.getDescriptiveName();
                log.warning("'" + name + "' created " + b.size() + " errors!");
                int index0 = 0;
                int max = b.size();
                for (var d : b) {
                    log.warning("[" + name + "] (" + index[0] + ";" + index0 + "/" + max + ") " + d.message + (d.exception != null ? (" (" + d.exception.getClass().getSimpleName()/*+(d.exception.getMessage()==d.message ? "": ": "+d.exception.getLocalizedMessage())*/ + ")") : "(No Exception)"));
                    index[0]++;
                    index0++;
                    if (d.exception instanceof ParseError.RequiredItemMissingParseError)
                        hasDterr[0] = true;
                }
            });
            if (hasDterr[0]) {
                log.warning("Copy of error list without dependency tree pollution!");
                error.forEach((a, b) -> {
                    var name = a.getDescriptiveName();
                    log.warning("'" + name + "' created " + b.size() + " errors!");
                    int index0 = 0;
                    int max = b.size();
                    for (var d : b) {
                        if (d.exception instanceof ParseError.RequiredItemMissingParseError)
                            continue;
                        log.warning("[" + name + "] (" + index[0] + ";" + index0 + "/" + max + ") " + d.message + (d.exception != null ? (" (" + d.exception.getClass().getSimpleName()/*+(d.exception.getMessage()==d.message ? "": ": "+d.exception.getLocalizedMessage())*/ + ")") : "(No Exception)"));
                        index[0]++;
                        index0++;
                    }
                });
            }
        }

        public int count() {
            int[] res = {0};
            error.forEach((_, b) -> res[0] += b.size());
            return res[0];
        }
    }

    public static class NotAnPackException extends Exception {
        private static final long serialVersionUID = 5421642955527103676L;
        String msg;

        public NotAnPackException(String msg) {
            this.msg = msg;
        }

        @Override
        public String getMessage() {
            return msg;
        }
    }

}
