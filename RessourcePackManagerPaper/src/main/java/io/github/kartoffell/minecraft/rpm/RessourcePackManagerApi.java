package Kartoffel.Licht.minecraft.ressourcepackmanager;

import Kartoffel.Licht.bonemealable.DataPackWriter;
import Kartoffel.Licht.ressourcepackmanager.PackAccess.PackAccess;

import java.io.IOException;
import java.util.HashMap;

interface RessourcePackManagerApi {

    static RessourcePackManagerApi instance = null;

    /**
     *
     * {@return the public api to interface with RessourcePackManager}
     *
     * @throws IllegalStateException
     */
    public static RessourcePackManagerApi api() throws IllegalStateException {
        if (instance == null)
            throw new IllegalStateException("Plugin not initialized yet! Wait until the plugin is loaded at STARTUP.");
        return instance;
    }

    /**
     * Adds the specified handler.
     *
     * @param handler the handler
     * @throws IllegalAccessException if the handler is already present.
     * @throws NullPointerException   if the handler is null;
     */
    public void addHandler(ContentHandler handler) throws NullPointerException, IllegalAccessException;

    /**
     * Removes the specified handler
     *
     * @param handler the handler
     * @throws NullPointerException if the handler is null;
     */
    public void removeHandler(ContentHandler handler) throws NullPointerException;

    /**
     * Adds the specified handler.
     *
     * @param handler the handler
     * @throws IllegalAccessException if the handler is already present.
     * @throws NullPointerException   if the handler is null;
     */
    public void addDiscoveryHandler(DiscoveryHandler handler) throws NullPointerException, IllegalAccessException;

    /**
     * Removes the specified handler
     *
     * @param handler the handler
     * @throws NullPointerException if the handler is null;
     */
    public void removeDiscoveryHandler(DiscoveryHandler handler) throws NullPointerException;

    /**
     * Reloads all packs.
     *
     * @throws IOException if any IO related exception occurs. Most internal exceptions will be caught though.
     */
    public void reload() throws IOException;

    /**
     * {@return if the plugin is functional}
     */
    public boolean isManagerEnabled();

    public static interface ContentHandler {
        /**
         * Gets called before the data is written and the server is reloaded. This function may alter any given arguments, which may or may not add new content, remove content or add new entries to the generated datapack.
         *
         * @param block_container currently non-functional custom block container
         * @param item_container  container for all custom items
         * @param sound_container container for all custom sounds
         * @param armor_container container for all custom armors
         * @param datapackWriter  the writer for the generated integrated datapack.
         * @apiNote the datapackWriter should only write data like custom advancements and loot tables.
         */
        public void handle(CustomBlockContainer block_container, CustomItemContainer item_container, CustomSoundContainer sound_container, CustomArmorContainer armor_container, DataPackWriter.Builder datapackWriter);
    }

    public static interface DiscoveryHandler {
        /**
         * Gets called when discovering packs.
         *
         * @param registrar the registrar
         */
        public void handle(PackRegistrar registrar);
    }

    public static class PackRegistrar {
        HashMap<String, PackAccess> accesss;

        PackRegistrar(HashMap<String, PackAccess> access) {
            this.accesss = access;
        }

        public boolean register(PackAccess access) throws NullPointerException {
            if (access == null)
                throw new NullPointerException("Access can't be null!");
            var key = access.getNamespace();
            if (accesss.containsKey(key))
                return false;
            accesss.put(key, access);
            return true;
        }

        public boolean isPresent(PackAccess access) throws NullPointerException {
            if (access == null)
                throw new NullPointerException("Access can't be null!");
            return accesss.containsValue(access);
        }

        public boolean isPresent(String namespace) throws NullPointerException {
            if (namespace == null)
                throw new NullPointerException("Namespace can't be null!");
            return accesss.containsKey(namespace);
        }

        public PackAccess remove(String namespace) throws NullPointerException {
            if (namespace == null)
                throw new NullPointerException("Namespace can't be null!");
            return accesss.remove(namespace);
        }

        public PackAccess get(String namespace) throws NullPointerException {
            if (namespace == null)
                throw new NullPointerException("Namespace can't be null!");
            return accesss.get(namespace);
        }
    }
}
