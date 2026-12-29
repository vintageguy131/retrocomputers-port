package net.dblsaiko.retrocomputers.block;

import com.mojang.serialization.Codec;
import java.nio.ByteBuffer;
import net.dblsaiko.retrocomputers.GameResources;
import net.dblsaiko.retrocomputers.ModContent;
import net.dblsaiko.retrocomputers.core.BusDevice;
import net.dblsaiko.retrocomputers.core.ComputerCore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ComputerBlockEntity extends DeviceBlockEntity {
    private final ComputerCore core = new ComputerCore(GameResources.bootloader(),
            id -> level == null ? null : BusNetwork.find(level, worldPosition, id));

    public ComputerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.COMPUTER_ENTITY.get(), pos, state);
    }

    /** @return true if the computer is now running */
    public boolean togglePower() {
        core.cpu.running = !core.cpu.running;
        setChanged();
        return core.cpu.running;
    }

    public void reboot() {
        core.coldBoot();
        core.cpu.running = true;
        setChanged();
    }

    public boolean isRunning() {
        return core.cpu.running;
    }

    @Override
    public int busId() {
        return core.busId;
    }

    @Override
    protected void setBusId(int id) {
        core.busId = id & 0xFF;
    }

    @Override
    protected BusDevice device() {
        return core;
    }

    @Override
    protected boolean update(ServerLevel level) {
        return core.tick();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        putBytes(output, "memory", core.memory);
        putBytes(output, "cpu", core.cpu.save());
        output.putInt("target_bus", core.targetBus());
        output.putBoolean("allow_write", core.allowWrite());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        readBytes(input, "memory", core.memory);
        input.read("cpu", Codec.BYTE_BUFFER).ifPresent(buffer -> {
            ByteBuffer copy = buffer.duplicate();
            byte[] saved = new byte[copy.remaining()];
            copy.get(saved);
            core.cpu.load(saved);
        });
        core.restoreBus(input.getIntOr("target_bus", 0), input.getBooleanOr("allow_write", true));
    }
}
