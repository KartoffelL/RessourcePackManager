package Kartoffel.Licht.minecraft.ressourcepackmanager;

import net.kyori.adventure.resource.ResourcePackInfo;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.UUID;

public class RessourcepackInfoWrap {


    private UUID id;
    private String hash, name, matchr;


    public RessourcepackInfoWrap(UUID id, String hash, String name, String matchr) {
        super();
        this.id = id;
        this.hash = hash;
        this.name = name;
        this.matchr = matchr;
    }

    public String getHash() {
        return hash;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ResourcePackInfo toRessourcepackInfo(String host) {
        final URI uri = URI.create(String.format("http://%s/%s", host, matchr));
        return ResourcePackInfo.resourcePackInfo(id, uri, host);
    }

    public String getMatchr() {
        return matchr;
    }

}
