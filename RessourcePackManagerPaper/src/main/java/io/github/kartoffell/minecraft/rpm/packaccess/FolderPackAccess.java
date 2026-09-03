package Kartoffel.Licht.ressourcepackmanager.PackAccess;

import com.google.common.io.Files;

import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FolderPackAccess extends PackAccess {

    private File src;

    public FolderPackAccess(File src) {
        this.src = src;
    }

    public static File[] listFilesSD(File base, FilenameFilter f) {
        List<File> fs = new ArrayList<>();
        a(base, f, fs);
        return (File[]) fs.toArray(new File[fs.size()]);
    }

    private static void a(File base, FilenameFilter f, List<File> col) {
        File[] fs = base.listFiles();
        for (File a : fs) {
            if (f.accept(a, a.getName()))
                col.add(a);
            if (a.isDirectory())
                a(a, f, col);
        }
    }

    public File getsubFile(String file) {
        return new File(src.getAbsolutePath() + "/" + file);
    }

    @Override
    public byte[] getData(String file) {
        try {
            File f = getsubFile(file);
            return f.exists() ? Files.toByteArray(f) : null;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public boolean hasFile(String file) {
        return getsubFile(file).exists();
    }

    @Override
    public boolean canModify() {
        return true;
    }

    @Override
    public void createNew(String file) {
        try {
            getsubFile(file).createNewFile();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void setData(String file, byte[] data) {
        try {
            Files.write(data, getsubFile(file));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public String[] listFilesRecur(String dir, FilenameFilter filtr) {
        File[] f = listFilesSD(getsubFile(dir), filtr);
        String[] s = new String[f.length];
        for (int i = 0; i < f.length; i++)
            s[i] = f[i].getAbsolutePath().substring(src.getAbsolutePath().length());
        return s;
    }

    @Override
    public String[] listDirectories(String dir) {
        File[] f = getsubFile(dir).listFiles((ff) -> ff.isDirectory());
        String[] s = new String[f.length];
        for (int i = 0; i < f.length; i++)
            s[i] = f[i].getAbsolutePath().substring(src.getAbsolutePath().length());
        return s;
    }

}
