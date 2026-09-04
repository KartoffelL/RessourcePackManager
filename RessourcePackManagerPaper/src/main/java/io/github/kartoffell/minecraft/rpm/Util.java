package io.github.kartoffell.minecraft.rpm;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslationArgument;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.*;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class Util {


    public static NamespacedKey EMPTY_KEY = NamespacedKey.fromString("nothingtobeseem");

    public static int getWidth(byte[] data) {
        if (data.length < 24) {
            throw new IllegalArgumentException("Not enough data for PNG header");
        }
        // Check PNG signature (first 8 bytes)
        byte[] signature = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
        for (int i = 0; i < signature.length; i++) {
            if (data[i] != signature[i]) {
                throw new IllegalArgumentException("Not a PNG file");
            }
        }
        // Read width at offset 16 (big-endian)
        return ByteBuffer.wrap(data, 16, 4).order(ByteOrder.BIG_ENDIAN).getInt();
    }

    public static String hashFile(File f) throws FileNotFoundException, IOException, NoSuchAlgorithmException {
        final var md = MessageDigest.getInstance("MD");
        try (final var in = new DigestInputStream(new FileInputStream(f), md)) {
            in.readAllBytes();
        }
        final var b = md.digest();
        StringBuilder result = new StringBuilder();
        for (byte value : b) {
            result.append(Integer.toString((value & 0xff) + 0x100, 16).substring(1));
        }
        return result.toString();
    }

    public static NamespacedKey getDefaultNameSpace(String name, String defNamespace) {
        return name.contains(":") ? NamespacedKey.fromString(name) : NamespacedKey.fromString(defNamespace + ":" + name);
    }

    public static byte[] getResourceOrThrow(String name) {
        try (var is = Main.class.getResourceAsStream(name)) {
            return is.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Default resource " + name + " not found!");
        }
    }

    private static String g(Component c) {
        String r = "";
        if (c instanceof TextComponent)
            r += ((TextComponent) c).content();
        if (c instanceof net.kyori.adventure.text.TranslatableComponent) {
            for (TranslationArgument c2 : ((net.kyori.adventure.text.TranslatableComponent) c).arguments()) {
                if (c2.value() instanceof Component)
                    r += g((Component) c2.value());
            }
        }
        for (Component c2 : c.children())
            r += g(c2);
        return r;
    }

    public static String getText(ComponentLike l) {
        return g(l.asComponent());
    }

    public static NamespacedKey getKey(Recipe r) {
        return switch (r) {
            case ShapedRecipe re -> re.getKey();
            case ShapelessRecipe re -> re.getKey();
            case FurnaceRecipe re -> re.getKey();
            case BlastingRecipe re -> re.getKey();
            case SmokingRecipe re -> re.getKey();
            case CampfireRecipe re -> re.getKey();
            case StonecuttingRecipe re -> re.getKey();
            case SmithingTransformRecipe re -> re.getKey();
            case SmithingTrimRecipe re -> re.getKey();
            case ComplexRecipe re -> re.getKey();
            default -> null;
        };
    }

}
