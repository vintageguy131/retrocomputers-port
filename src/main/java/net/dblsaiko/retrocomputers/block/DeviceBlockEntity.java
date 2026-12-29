package net.dblsaiko.retrocomputers.block;

import com.mojang.serialization.Codec;
import java.nio.ByteBuffer;
import net.dblsaiko.retrocomputers.core.BusDevice;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A block that sits on the bus. */
public abstract class DeviceBlockEntity extends BlockEntity implements BusDevice {
    private boolean written;

    protected DeviceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The number programs use to address this device. */
    public abstract int busId();

    protected abstract void setBusId(int id);

    /** The logic behind this block. */
    protected abstract BusDevice device();

    /** Run one game tick. @return true if anything needs saving */
    protected abstract boolean update(ServerLevel level);

    public final void tickServer(ServerLevel level) {
        boolean changed = update(level);
        if (changed || written) {
            written = false;
            setChanged();
        }
    }

    @Override
    public int read(int at) {
        return device().read(at);
    }

    @Override
    public void store(int at, int data) {
        device().store(at, data);
        written = true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("bus_id", busId());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        setBusId(input.getIntOr("bus_id", busId()));
    }

    protected static void putBytes(ValueOutput output, String name, byte[] bytes) {
        output.store(name, Codec.BYTE_BUFFER, ByteBuffer.wrap(bytes.clone()));
    }

    /** Fill {@code into} from saved data, leaving it alone if nothing was saved. */
    protected static void readBytes(ValueInput input, String name, byte[] into) {
        input.read(name, Codec.BYTE_BUFFER).ifPresent(buffer -> {
            ByteBuffer copy = buffer.duplicate();
            copy.get(into, 0, Math.min(into.length, copy.remaining()));
        });
    }
}
