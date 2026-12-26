package net.dblsaiko.retrocomputers.core;

import java.util.Arrays;

/** 80x50 character terminal with its keyboard buffer and blitter. */
public final class TerminalCore implements BusDevice {
    public static final int WIDTH = 80, HEIGHT = 50;

    public final byte[] screen = new byte[WIDTH * HEIGHT];
    public final byte[] charset;
    private final byte[] defaultCharset;
    public final byte[] keys = new byte[16];
    public int busId = 1;

    public int row, cursorX, cursorY, cursorMode = 2, keyStart, keyEnd;
    public int command, originX, originY, offsetX, offsetY, blitWidth, blitHeight, editChar;

    /** Set when something visible changed; the caller clears it after syncing. */
    public boolean screenDirty = true;

    public TerminalCore(byte[] defaultCharset) {
        this.defaultCharset = defaultCharset.clone();
        this.charset = defaultCharset.clone();
        Arrays.fill(screen, (byte) 0x20);
    }

    public boolean pushKey(int key) {
        if ((keyEnd + 1) % 16 == keyStart) return false;
        keys[keyEnd] = (byte) key;
        keyEnd = (keyEnd + 1) % 16;
        return true;
    }

    /** Run a pending blitter command (same rules as RetroComputers 3.0.2). */
    public void tick() {
        if (command == 0) return;
        int w = Math.min(blitWidth, WIDTH - offsetX);
        int h = Math.min(blitHeight, HEIGHT - offsetY);
        switch (command) {
            case 1, 2, 3 -> {
                for (int i = 0; i < h; i++) {
                    for (int j = 0; j < w; j++) {
                        int dest = offsetX + j + WIDTH * (offsetY + i);
                        if (command == 1) {
                            screen[dest] = (byte) originX; // fill character
                        } else if (command == 2) {
                            screen[dest] ^= (byte) 0x80; // invert
                        } else if (originX + j < WIDTH && originY + i < HEIGHT) {
                            screen[dest] = screen[originX + j + WIDTH * (originY + i)];
                        }
                    }
                }
                screenDirty = true;
            }
            case 4 -> {
                System.arraycopy(defaultCharset, 0, charset, 0, charset.length);
                screenDirty = true;
            }
            default -> {
            }
        }
        command = 0;
    }

    @Override
    public int read(int at) {
        if (at >= 0x10 && at <= 0x5F) return screen[row * WIDTH + at - 0x10] & 0xFF;
        if (at >= 0x60 && at <= 0x67) return charset[editChar * 8 + at - 0x60] & 0xFF;
        return 0xFF & switch (at) {
            case 0x00 -> row;
            case 0x01 -> cursorX;
            case 0x02 -> cursorY;
            case 0x03 -> cursorMode;
            case 0x04 -> keyStart;
            case 0x05 -> keyEnd;
            case 0x06 -> keys[keyStart];
            case 0x07 -> command;
            case 0x08 -> originX;
            case 0x09 -> originY;
            case 0x0A -> offsetX;
            case 0x0B -> offsetY;
            case 0x0C -> blitWidth;
            case 0x0D -> blitHeight;
            case 0x0E -> editChar;
            default -> 0;
        };
    }

    @Override
    public void store(int at, int data) {
        data &= 0xFF;
        if (at >= 0x10 && at <= 0x5F) {
            screen[row * WIDTH + at - 0x10] = (byte) data;
            screenDirty = true;
            return;
        }
        if (at >= 0x60 && at <= 0x67) {
            charset[editChar * 8 + at - 0x60] = (byte) data;
            screenDirty = true;
            return;
        }
        switch (at) {
            case 0x00 -> row = data % HEIGHT;
            case 0x01 -> cursorX = data % WIDTH;
            case 0x02 -> cursorY = data % HEIGHT;
            case 0x03 -> cursorMode = data % 3;
            case 0x04 -> keyStart = data % 16;
            case 0x05 -> keyEnd = data % 16;
            case 0x06 -> keys[keyStart] = (byte) data;
            case 0x07 -> command = data;
            case 0x08 -> originX = data % WIDTH;
            case 0x09 -> originY = data % HEIGHT;
            case 0x0A -> offsetX = data % WIDTH;
            case 0x0B -> offsetY = data % HEIGHT;
            case 0x0C -> blitWidth = data;
            case 0x0D -> blitHeight = data;
            case 0x0E -> editChar = data;
            default -> {
            }
        }
        if (at >= 0x01 && at <= 0x03) screenDirty = true;
    }
}
