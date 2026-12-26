package net.dblsaiko.retrocomputers.core;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Disk drive: a sector buffer, a sector number and a command register. */
public final class DiskDriveCore implements BusDevice {
    public final byte[] buffer = new byte[DiskMedia.SECTOR_SIZE];
    public int busId = 2;
    public int sector;
    public int command;

    /** Carry out a pending command. @param disk inserted disk, or null. @return true if state changed */
    public boolean tick(DiskMedia disk) {
        if (command == 0) return false;
        boolean ok = command == 0xFF || run(disk);
        command = ok ? 0 : 0xFF;
        return true;
    }

    private boolean run(DiskMedia disk) {
        if (command == 6) {
            Arrays.fill(buffer, (byte) 0);
            return true;
        }
        if (disk == null) return false;
        switch (command) {
            case 1 -> putString(disk.label());
            case 2 -> {
                int len = 0;
                while (len < buffer.length && buffer[len] != 0) len++;
                disk.setLabel(new String(buffer, 0, len, StandardCharsets.US_ASCII));
            }
            case 3 -> putString(disk.serial());
            case 4 -> {
                byte[] data = sector < DiskMedia.SECTORS ? disk.read(sector) : null;
                if (data == null) return false;
                System.arraycopy(data, 0, buffer, 0, buffer.length);
            }
            case 5 -> {
                return sector < DiskMedia.SECTORS && disk.write(sector, buffer.clone());
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void putString(String s) {
        byte[] bytes = s.getBytes(StandardCharsets.US_ASCII);
        int len = Math.min(bytes.length, 126);
        System.arraycopy(bytes, 0, buffer, 0, len);
        buffer[len] = 0;
    }

    @Override
    public int read(int at) {
        if (at < 0x80) return buffer[at] & 0xFF;
        return switch (at) {
            case 0x80 -> sector & 0xFF;
            case 0x81 -> (sector >> 8) & 0xFF;
            case 0x82 -> command;
            default -> 0;
        };
    }

    @Override
    public void store(int at, int data) {
        data &= 0xFF;
        if (at < 0x80) {
            buffer[at] = (byte) data;
            return;
        }
        switch (at) {
            case 0x80 -> sector = (sector & 0xFF00) | data;
            case 0x81 -> sector = (sector & 0x00FF) | (data << 8);
            case 0x82 -> command = data;
            default -> {
            }
        }
    }
}
