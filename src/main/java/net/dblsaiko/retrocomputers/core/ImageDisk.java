package net.dblsaiko.retrocomputers.core;

import java.util.Arrays;

/** A read-only system disk backed by one of the bundled images. */
public record ImageDisk(byte[] image) implements DiskMedia {
    @Override
    public String label() {
        return "System Disk";
    }

    @Override
    public void setLabel(String label) {
    }

    @Override
    public String serial() {
        return "00000000-0000-0000-0000-000000000000";
    }

    @Override
    public byte[] read(int sector) {
        if (image.length < (sector + 1) * SECTOR_SIZE) return null;
        return Arrays.copyOfRange(image, sector * SECTOR_SIZE, (sector + 1) * SECTOR_SIZE);
    }

    @Override
    public boolean write(int sector, byte[] data) {
        return image.length >= (sector + 1) * SECTOR_SIZE; // accepted and discarded
    }
}
