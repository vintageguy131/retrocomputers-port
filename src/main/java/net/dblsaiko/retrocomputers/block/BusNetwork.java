package net.dblsaiko.retrocomputers.block;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.dblsaiko.retrocomputers.core.BusDevice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Finds devices among the blocks touching a computer, directly or through each other. */
final class BusNetwork {
    private static final int LIMIT = 256;

    private BusNetwork() {
    }

    static BusDevice find(Level level, BlockPos start, int busId) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && seen.size() <= LIMIT) {
            BlockPos pos = queue.remove();
            if (!(level.getBlockEntity(pos) instanceof DeviceBlockEntity device)) continue;
            if (device.busId() == busId) return device;
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (level.isLoaded(next) && seen.add(next)) queue.add(next);
            }
        }
        return null;
    }
}
