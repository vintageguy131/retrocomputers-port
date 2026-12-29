package net.dblsaiko.retrocomputers.block;

import net.dblsaiko.retrocomputers.ModContent;
import net.dblsaiko.retrocomputers.core.BusDevice;
import net.dblsaiko.retrocomputers.core.DiskDriveCore;
import net.dblsaiko.retrocomputers.core.DiskMedia;
import net.dblsaiko.retrocomputers.item.DiskItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class DiskDriveBlockEntity extends DeviceBlockEntity {
    private final DiskDriveCore core = new DiskDriveCore();
    private ItemStack disk = ItemStack.EMPTY;

    public DiskDriveBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DISK_DRIVE_ENTITY.get(), pos, state);
    }

    public void insert(ItemStack stack) {
        disk = stack;
        showDisk(true);
        setChanged();
    }

    /** Throw the disk out of the front of the drive. */
    public void eject() {
        if (!disk.isEmpty()) {
            Direction facing = getBlockState().getValue(DeviceBlock.FACING);
            ItemEntity item = new ItemEntity(level,
                    worldPosition.getX() + 0.5 + facing.getStepX() * 0.75,
                    worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5 + facing.getStepZ() * 0.75,
                    disk);
            item.setDeltaMovement(facing.getStepX() * 0.1, 0, facing.getStepZ() * 0.1);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
            disk = ItemStack.EMPTY;
        }
        showDisk(false);
        setChanged();
    }

    private void showDisk(boolean present) {
        level.setBlock(worldPosition, getBlockState().setValue(DiskDriveBlock.HAS_DISK, present), Block.UPDATE_ALL);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !disk.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), disk);
            disk = ItemStack.EMPTY;
        }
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
        if (core.command == 0) return false;
        DiskMedia media = disk.getItem() instanceof DiskItem item ? item.media(disk, level.getServer()) : null;
        return core.tick(media);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("disk", ItemStack.OPTIONAL_CODEC, disk);
        putBytes(output, "buffer", core.buffer);
        output.putInt("sector", core.sector);
        output.putInt("command", core.command);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        disk = input.read("disk", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        readBytes(input, "buffer", core.buffer);
        core.sector = input.getIntOr("sector", 0) & 0xFFFF;
        core.command = input.getIntOr("command", 0) & 0xFF;
    }
}
