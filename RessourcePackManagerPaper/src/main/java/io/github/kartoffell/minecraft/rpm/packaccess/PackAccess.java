package Kartoffel.Licht.ressourcepackmanager.PackAccess;

import java.io.FilenameFilter;

public abstract class PackAccess {

    private String namespace;
    private String[] dependencies;
    public PackAccess() {

    }

    public void config(String nameSpace, String[] dependencies) {
        this.namespace = nameSpace;
        this.dependencies = dependencies;
    }

    public String getNamespace() {
        return namespace;
    }

    public String getDescriptiveName() {
        return "Pack " + namespace;
    }

    public String[] getDependencies() {
        return dependencies;
    }

    /**
     * The file itself might be null
     *
     * @param filtr
     * @return
     */
    public abstract String[] listFilesRecur(String dir, FilenameFilter filtr);

    public abstract String[] listDirectories(String dir);

    public abstract byte[] getData(String file);

    public abstract boolean hasFile(String file);

    public abstract boolean canModify();

    public abstract void createNew(String file);

    public abstract void setData(String file, byte[] data);

}
