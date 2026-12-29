package net.dblsaiko.retrocomputers.block;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class TerminalBlock extends DeviceBlock {
    /** Set by the client side of the mod; a dedicated server never opens screens. */
    public static Consumer<TerminalBlockEntity> screenOpener = terminal -> {
    };

    public TerminalBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TerminalBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() && level.getBlockEntity(pos) instanceof TerminalBlockEntity terminal) {
            screenOpener.accept(terminal);
        }
        return InteractionResult.SUCCESS;
    }
}
