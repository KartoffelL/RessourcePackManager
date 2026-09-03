package Kartoffel.Licht.ressourcepackmanager.PackAccess;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ZipPackAccess extends PackAccess {

    private List<ZipEntry> entries = new ArrayList<>();
    private File f;

    public ZipPackAccess(File f) throws IOException {
        ZipInputStream zsis = new ZipInputStream(new FileInputStream(f));
        ZipEntry e = zsis.getNextEntry();
        while (e != null) {
            if (e.getName().endsWith("/")) {//Ignoring folder additions
                e = zsis.getNextEntry();
                continue;
            }
            entries.add(e); //names eg. test/mc.txt
            e = zsis.getNextEntry();
        }
        zsis.close();
        this.f = f;
        List<ZipEntry> folders = new ArrayList<ZipEntry>();
        for (ZipEntry entry : entries) {
            String[] c = entry.getName().split("/");
            for (int i = 1; i < c.length; i++) {
                String nm = "";
                for (int l = 0; l < i; l++)
                    nm += c[l] + "/";
                boolean a = false;
                for (ZipEntry d : folders) {
                    if (d.getName().equals(nm)) {
                        a = true;
                        break;
                    }
                }
                if (a)
                    continue;
                folders.add(new ZipEntry(nm));
            }
        }
        entries.addAll(folders);
    }

    private static String normLink(String a) {
        return a.replace('\\', '/').replaceAll("\\\\", "/");
    }

    @Override
    public String[] listFilesRecur(String dirsa, FilenameFilter filtr) {
        String dirs = normLink(dirsa);
        String dir = dirs.endsWith("/") ? dirs : (dirs + "/");
        List<String> res = new ArrayList<String>();
        String[] c = dir.split("/");
        entries:
        for (ZipEntry e : entries) {
            String[] a = e.getName().split("/");
            if (e.getName().endsWith("/")) //folder then (we need files)
                continue;
            int id = e.getName().lastIndexOf('/');
            String name = id == -1 ? e.getName() : e.getName().substring(id);
            if (!filtr.accept(null, name))
                continue entries;
//			if(a.length != c.length+1) //Since its all levels below dirs, we don't want to exclude them.
//				continue;
            for (int i = 0; i < c.length; i++) {
                if (!c[i].equals(a[i]))
                    continue entries;
            }
            res.add(e.getName());
        }
        return res.toArray(String[]::new);
    }

    @Override
    public String[] listDirectories(String dirsa) {
        String dirs = normLink(dirsa);
        String dir = dirs.endsWith("/") ? dirs : (dirs + "/");
        List<String> res = new ArrayList<String>();
        String[] c = dir.split("/");
        entries:
        for (ZipEntry e : entries) {
            String[] a = e.getName().split("/");
            if (!e.getName().endsWith("/")) //Not folder then
                continue;
            if (a.length != c.length + 1) //Not next level
                continue;
            for (int i = 0; i < c.length; i++) {
                if (!c[i].equals(a[i]))
                    continue entries;
            }
            res.add(e.getName());
        }
        return res.toArray(String[]::new);
    }

    @Override
    public byte[] getData(String filea) {
        String file = normLink(filea);
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(f))) {
            ZipEntry e = zis.getNextEntry();
            while (e != null) {
                if (e.getName().equals(file))
                    return zis.readAllBytes();
                e = zis.getNextEntry();
            }
            zis.close();
        } catch (FileNotFoundException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean hasFile(String filea) {
        String file = normLink(filea);
        String[] c = file.split("/");
        out:
        for (ZipEntry e : entries) {
            String[] a = e.getName().split("/");
            if (a.length < c.length)
                continue;
            for (int i = 0; i < c.length; i++) {
                if (!c[i].equals(a[i]))
                    continue out;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean canModify() {
        return false;
    }

    @Override
    public void createNew(String file) {
        throw new RuntimeException("Can't modify!");
    }

    @Override
    public void setData(String file, byte[] data) {
        throw new RuntimeException("Can't modify!");
    }

}
