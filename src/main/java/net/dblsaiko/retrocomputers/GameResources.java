package net.dblsaiko.retrocomputers;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/** The boot ROM, font and disk images shipped inside the mod. */
public final class GameResources {
    private static final byte[] BOOTLOADER = read("bootldr.bin");
    private static final byte[] CHARSET = read("charset.bin");

    private GameResources() {
    }

    public static byte[] bootloader() {
        return BOOTLOADER.clone();
    }

    public static byte[] charset() {
        return CHARSET.clone();
    }

    public static byte[] disk(String name) {
        return read("disks/" + name + ".img");
    }

    private static byte[] read(String path) {
        String full = "/data/retrocomputers/" + path;
        try (InputStream in = GameResources.class.getResourceAsStream(full)) {
            if (in == null) throw new IllegalStateException("Missing from the mod file: " + full);
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
