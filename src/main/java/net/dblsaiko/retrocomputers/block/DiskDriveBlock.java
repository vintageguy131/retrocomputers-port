package net.dblsaiko.retrocomputers.block;

import net.dblsaiko.retrocomputers.item.DiskItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Right-click with a disk to insert it; right-click a full drive to eject. */
public final class DiskDriveBlock extends DeviceBlock {
    public static final BooleanProperty HAS_DISK = BooleanProperty.create("has_disk");

    public DiskDriveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HAS_DISK, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HAS_DISK);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DiskDriveBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(HAS_DISK)) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DiskDriveBlockEntity drive) drive.eject();
            return InteractionResult.SUCCESS;
        }
        if (stack.getItem() instanceof DiskItem) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DiskDriveBlockEntity drive) {
                drive.insert(stack.split(1));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
}
