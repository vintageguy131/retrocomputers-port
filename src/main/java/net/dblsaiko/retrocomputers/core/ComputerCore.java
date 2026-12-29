package net.dblsaiko.retrocomputers.core;

import java.util.Arrays;
import java.util.function.IntFunction;

/** The computer block without any Minecraft code: processor, RAM and bus. */
public final class ComputerCore implements CpuHost, BusDevice {
    public static final int RAM_BANK = 8192;
    /** 100,000 instructions per second at 20 ticks per second, as in the original. */
    public static final int INSTRUCTIONS_PER_TICK = 100_000 / 20;

    public final byte[] memory = new byte[RAM_BANK];
    public final Cpu cpu;
    public int busId = 0;

    private final IntFunction<BusDevice> network;
    private final byte[] bootloader;
    private int targetBus;
    private BusDevice cachedBus;
    private boolean allowWrite = true;
    /** Start of the area other computers may access over the bus. */
    private int writePos;

    public ComputerCore(byte[] bootloader, IntFunction<BusDevice> network) {
        this.network = network;
        this.bootloader = bootloader.clone();
        setDefaultIds();
        this.cpu = new Cpu(this, this.bootloader);
    }

    private void setDefaultIds() {
        memory[0] = 2; // boot disk drive's bus id
        memory[1] = 1; // terminal's bus id
    }

    /** Clear the RAM and start over from the boot loader. */
    public void coldBoot() {
        Arrays.fill(memory, (byte) 0);
        setDefaultIds();
        targetBus = 0;
        cachedBus = null;
        allowWrite = true;
        cpu.coldBoot(bootloader);
    }

    public boolean allowWrite() {
        return allowWrite;
    }

    /** Put back the bus settings from a saved game. */
    public void restoreBus(int target, boolean allow) {
        targetBus = target & 0xFF;
        cachedBus = null;
        allowWrite = allow;
    }

    /** Run one game tick. @return true if anything executed */
    public boolean tick() {
        cpu.timeout = false;
        cachedBus = null;
        int count = 0;
        while (count < INSTRUCTIONS_PER_TICK && cpu.running && !cpu.timeout) {
            cpu.next();
            count++;
        }
        return count > 0;
    }

    @Override
    public int targetBus() {
        return targetBus;
    }

    @Override
    public void setTargetBus(int id) {
        if (id != targetBus) cachedBus = null;
        targetBus = id & 0xFF;
    }

    @Override
    public BusDevice bus() {
        if (cachedBus == null) cachedBus = network.apply(targetBus);
        return cachedBus;
    }

    @Override
    public void setAllowWrite(boolean allow) {
        allowWrite = allow;
    }

    @Override
    public int memRead(int addr) {
        return addr < memory.length ? memory[addr] & 0xFF : 0;
    }

    @Override
    public void memStore(int addr, int data) {
        if (addr < memory.length) memory[addr] = (byte) data;
    }

    @Override
    public int read(int at) {
        return allowWrite ? memRead((at + writePos) & 0xFFFF) : 0;
    }

    @Override
    public void store(int at, int data) {
        if (allowWrite) memStore((at + writePos) & 0xFFFF, data);
    }
}
