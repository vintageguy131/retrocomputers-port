package net.dblsaiko.retrocomputers.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Right-click switches it on or off; sneak and right-click restarts it. */
public final class ComputerBlock extends DeviceBlock {
    public ComputerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ComputerBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ComputerBlockEntity computer) {
            String result;
            if (player.isShiftKeyDown()) {
                computer.reboot();
                result = "restarted";
            } else {
                result = computer.togglePower() ? "started" : "stopped";
            }
            player.sendOverlayMessage(Component.translatable("message.retrocomputers.computer_" + result));
        }
        return InteractionResult.SUCCESS;
    }
}
