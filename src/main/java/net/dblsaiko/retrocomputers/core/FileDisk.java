package net.dblsaiko.retrocomputers.core;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A writable floppy disk whose sectors live in one file. */
public final class FileDisk implements DiskMedia {
    private final Path file;
    private final String serial;
    private final Supplier<String> label;
    private final Consumer<String> rename;

    public FileDisk(Path file, String serial, Supplier<String> label, Consumer<String> rename) {
        this.file = file;
        this.serial = serial;
        this.label = label;
        this.rename = rename;
    }

    @Override
    public String label() {
        return label.get();
    }

    @Override
    public void setLabel(String name) {
        rename.accept(name);
    }

    @Override
    public String serial() {
        return serial;
    }

    @Override
    public byte[] read(int sector) {
        if (sector < 0 || sector >= SECTORS || !Files.isRegularFile(file)) return null;
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
            if (raf.length() < (sector + 1L) * SECTOR_SIZE) return null;
            byte[] data = new byte[SECTOR_SIZE];
            raf.seek((long) sector * SECTOR_SIZE);
            raf.readFully(data);
            return data;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public boolean write(int sector, byte[] data) {
        if (sector < 0 || sector >= SECTORS) return false;
        try {
            Files.createDirectories(file.getParent());
            try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "rw")) {
                raf.seek((long) sector * SECTOR_SIZE);
                raf.write(data, 0, SECTOR_SIZE);
                trim(raf);
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Blank sectors at the end of a disk count as never written. */
    private static void trim(RandomAccessFile raf) throws IOException {
        long length = raf.length();
        byte[] data = new byte[SECTOR_SIZE];
        while (length >= SECTOR_SIZE) {
            raf.seek(length - SECTOR_SIZE);
            raf.readFully(data);
            if (!isBlank(data)) break;
            length -= SECTOR_SIZE;
        }
        raf.setLength(length);
    }

    private static boolean isBlank(byte[] data) {
        for (byte b : data) {
            if (b != 0) return false;
        }
        return true;
    }
}
