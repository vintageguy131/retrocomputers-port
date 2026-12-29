package net.dblsaiko.retrocomputers.block;

import net.dblsaiko.retrocomputers.GameResources;
import net.dblsaiko.retrocomputers.ModContent;
import net.dblsaiko.retrocomputers.core.BusDevice;
import net.dblsaiko.retrocomputers.core.TerminalCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class TerminalBlockEntity extends DeviceBlockEntity {
    private final TerminalCore core = new TerminalCore(GameResources.charset());

    public TerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TERMINAL_ENTITY.get(), pos, state);
    }

    public TerminalCore core() {
        return core;
    }

    public void pushKey(int key) {
        if (core.pushKey(key)) setChanged();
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
        core.tick();
        if (!core.screenDirty) return false;
        core.screenDirty = false;
        // Send the new picture to everyone who can see the block.
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        return true;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        putBytes(output, "screen", core.screen);
        putBytes(output, "charset", core.charset);
        putBytes(output, "keys", core.keys);
        output.putInt("row", core.row);
        output.putInt("cursor_x", core.cursorX);
        output.putInt("cursor_y", core.cursorY);
        output.putInt("cursor_mode", core.cursorMode);
        output.putInt("key_start", core.keyStart);
        output.putInt("key_end", core.keyEnd);
        output.putInt("command", core.command);
        output.putInt("origin_x", core.originX);
        output.putInt("origin_y", core.originY);
        output.putInt("offset_x", core.offsetX);
        output.putInt("offset_y", core.offsetY);
        output.putInt("blit_width", core.blitWidth);
        output.putInt("blit_height", core.blitHeight);
        output.putInt("edit_char", core.editChar);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        readBytes(input, "screen", core.screen);
        readBytes(input, "charset", core.charset);
        readBytes(input, "keys", core.keys);
        core.row = load(input, "row", core.row, TerminalCore.HEIGHT);
        core.cursorX = load(input, "cursor_x", core.cursorX, TerminalCore.WIDTH);
        core.cursorY = load(input, "cursor_y", core.cursorY, TerminalCore.HEIGHT);
        core.cursorMode = load(input, "cursor_mode", core.cursorMode, 3);
        core.keyStart = load(input, "key_start", core.keyStart, 16);
        core.keyEnd = load(input, "key_end", core.keyEnd, 16);
        core.command = load(input, "command", core.command, 256);
        core.originX = load(input, "origin_x", core.originX, TerminalCore.WIDTH);
        core.originY = load(input, "origin_y", core.originY, TerminalCore.HEIGHT);
        core.offsetX = load(input, "offset_x", core.offsetX, TerminalCore.WIDTH);
        core.offsetY = load(input, "offset_y", core.offsetY, TerminalCore.HEIGHT);
        core.blitWidth = load(input, "blit_width", core.blitWidth, 256);
        core.blitHeight = load(input, "blit_height", core.blitHeight, 256);
        core.editChar = load(input, "edit_char", core.editChar, 256);
    }

    private static int load(ValueInput input, String name, int fallback, int bound) {
        return Math.floorMod(input.getIntOr(name, fallback), bound);
    }
}
