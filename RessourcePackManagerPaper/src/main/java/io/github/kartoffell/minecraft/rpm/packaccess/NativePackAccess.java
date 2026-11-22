package io.github.kartoffell.minecraft.rpm.packaccess;

import io.github.kartoffell.minecraft.rpm.Main;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jspecify.annotations.NonNull;

import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.logging.Logger;

public class NativePackAccess extends PackAccess{

    private final PackResources resource;
    private final node root;

    private record node(String name, IoSupplier<InputStream> data, List<node> children) {
        public boolean isDirectory() {
            return data == null;
        }
        public void insert(String[] path, int indx, IoSupplier<InputStream> data) {
            if(indx+1 == path.length) { //Next one is node
                children.addFirst(new node(path[indx], data, new ArrayList<>(4)));
//                Logger.getAnonymousLogger().info("ADDED FILE " + path[indx-1] + " " + Arrays.toString(path) + " " + data);
                return;
            }
            node c = null;
            for (node child : children) {
               if(child.name.equalsIgnoreCase(path[indx])) {
                   c = child;
                   break;
               }
            }
            if(c == null) {
                c = new node(path[indx], null, new ArrayList<>(4));
                children.addLast(c);
            }
            c.insert(path, indx+1, data);
        }
        private node getNode(String[] path, int indx, boolean allowDirs) {
//            Logger.getAnonymousLogger().info(Arrays.toString(path) + " " + indx + " and now within " + name);
            if(path[indx].isBlank())
                indx++;
            for (node child : children) {
                if(child.name.equalsIgnoreCase(path[indx])) {
                    indx++;
                    if(path.length == indx) {
                        if((allowDirs||!child.isDirectory()))
                            return child;
                    } else
                        return child.getNode(path, indx, allowDirs);
                }
            }
//            Logger.getAnonymousLogger().info("Child not found " + path[indx] + " " + Arrays.toString(path) + " " +  children);
            return null;
        }
        public node getNode(String path, boolean a) {
            return getNode(path.split("/"), 1, a);
        }
        public byte[] getData(String path) {
            var n = getNode(path.split("/"), 1, false);
            if(n == null)
                return null;
            if(n.isDirectory())
                throw new IllegalArgumentException("Path " + path + " is not a file! " + n);
            try {
                return n.data.get().readAllBytes();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        public void forEach(String path, BiConsumer<String, node> consumer) {
            for (node child : children) {
                consumer.accept(path+'/'+child.name, child);
                child.forEach(path+'/'+child.name, consumer);
            }
        }

        @Override
        public @NonNull String toString() {
            var sb = new StringBuilder();
            sb.append(name).append(" ").append(isDirectory()).append('\n');
            for (node child : children) {
                sb.append("--")
                        .append(child.toString().replace("\n", "\n--"))
                        .append('\n');
            }
            return sb.toString();
        }
    }

    public NativePackAccess(String namespace, PackResources resource) {
        this.resource = resource;
        //TODO add dependency system...
        root = new node("rpm", null, new ArrayList<>(1));
        resource.listResources(PackType.SERVER_DATA, namespace, "rpm", (a, b)->{
//            Logger.getAnonymousLogger().info("Resource " + a + " " + a.getPath());
              root.insert(a.getPath().split("/"), 1, b);
        });
        config(namespace, new String[0]);
//        Logger.getAnonymousLogger().info(root.toString());
    }


    @Override
    public String[] listFilesRecur(String dir, FilenameFilter filtr) {
        dir = clean(dir);
        if(dir.startsWith("/"))
            dir = dir.substring(1);
        if(dir.endsWith("/"))
            dir = dir.substring(0, dir.length()-1);
        final var nod = root.getNode(dir, true);
        if(nod == null)
            throw new IllegalStateException("Node not found! " + dir);
        var l = new ArrayList<String>();
        nod.forEach(dir, (p, n)->{
            if(n.isDirectory())
                return;
            if(filtr.accept(null, n.name))
                l.add(p);
        });
        return l.toArray(String[]::new);
    }

    @Override
    public String[] listDirectories(String dir) {
        dir = clean(dir);
        var n = root.getNode(dir, true);
        if(n == null)
            throw new IllegalStateException("Node not found! " + dir);
        var l = new ArrayList<String>();
        for (node child : n.children) {
            if(child.isDirectory())
                l.add(child.name);
        }
        return l.toArray(String[]::new);
    }

    @Override
    public byte[] getData(String file) {
        file = clean(file);
        var r =  root.getData(file);
//        if(r == null)
//            Logger.getAnonymousLogger().info("Not found " + file);
        return r;
    }

    @Override
    public boolean hasFile(String file) {
        file = clean(file);
//        Logger.getAnonymousLogger().info(file);
        return root.getNode(file, true) != null;
    }

    private String clean(String s) {
        return s.replace('\\', '/');
    }



    @Override
    public boolean canModify() {
        return false;
    }

    @Override
    public void createNew(String file) {

    }

    @Override
    public void setData(String file, byte[] data) {

    }
}
