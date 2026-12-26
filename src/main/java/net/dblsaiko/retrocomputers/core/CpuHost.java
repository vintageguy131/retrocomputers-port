package net.dblsaiko.retrocomputers.core;

/** What the processor needs from the machine around it. */
public interface CpuHost {
    int targetBus();

    void setTargetBus(int id);

    /** @return the device with the target bus id, or null if none is connected */
    BusDevice bus();

    void setAllowWrite(boolean allow);

    int memRead(int addr);

    void memStore(int addr, int data);
}
