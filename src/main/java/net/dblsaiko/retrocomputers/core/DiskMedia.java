package net.dblsaiko.retrocomputers.core;

/** A floppy disk of 128-byte sectors. */
public interface DiskMedia {
    int SECTOR_SIZE = 128;
    int SECTORS = 2048;

    String label();

    void setLabel(String label);

    String serial();

    /** @return the sector's 128 bytes, or null if it holds nothing */
    byte[] read(int sector);

    /** @return false if the sector cannot be written */
    boolean write(int sector, byte[] data);
}
