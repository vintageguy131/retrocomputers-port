package net.dblsaiko.retrocomputers.core;

/** Something the computer can talk to over its 256-byte bus window. */
public interface BusDevice {
    /** @param at offset in the window, 0-255. @return byte value 0-255 */
    int read(int at);

    /** @param at offset in the window, 0-255. @param data byte value 0-255 */
    void store(int at, int data);
}
