package net.dblsaiko.retrocomputers;

import java.util.List;
import net.dblsaiko.retrocomputers.block.ComputerBlock;
import net.dblsaiko.retrocomputers.block.ComputerBlockEntity;
import net.dblsaiko.retrocomputers.block.DiskDriveBlock;
import net.dblsaiko.retrocomputers.block.DiskDriveBlockEntity;
import net.dblsaiko.retrocomputers.block.TerminalBlock;
import net.dblsaiko.retrocomputers.block.TerminalBlockEntity;
import net.dblsaiko.retrocomputers.item.SystemDiskItem;
import net.dblsaiko.retrocomputers.item.UserDiskItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every block, item and block entity the mod adds. */
public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RetroComputers.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RetroComputers.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RetroComputers.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RetroComputers.MOD_ID);

    public static final DeferredBlock<ComputerBlock> COMPUTER =
            BLOCKS.registerBlock("computer", ComputerBlock::new, ModContent::machine);
    public static final DeferredBlock<TerminalBlock> TERMINAL =
            BLOCKS.registerBlock("terminal", TerminalBlock::new, ModContent::machine);
    public static final DeferredBlock<DiskDriveBlock> DISK_DRIVE =
            BLOCKS.registerBlock("disk_drive", DiskDriveBlock::new, ModContent::machine);

    public static final DeferredItem<BlockItem> COMPUTER_ITEM = ITEMS.registerSimpleBlockItem(COMPUTER);
    public static final DeferredItem<BlockItem> TERMINAL_ITEM = ITEMS.registerSimpleBlockItem(TERMINAL);
    public static final DeferredItem<BlockItem> DISK_DRIVE_ITEM = ITEMS.registerSimpleBlockItem(DISK_DRIVE);

    public static final DeferredItem<UserDiskItem> USER_DISK =
            ITEMS.registerItem("user_disk", UserDiskItem::new, p -> p.stacksTo(1));
    public static final List<DeferredItem<SystemDiskItem>> SYSTEM_DISKS = List.of(
            systemDisk("minforth"),
            systemDisk("forth"),
            systemDisk("extforth"),
            systemDisk("decompiler"),
            systemDisk("radio"),
            systemDisk("sortron"),
            systemDisk("retinal"));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ComputerBlockEntity>> COMPUTER_ENTITY =
            BLOCK_ENTITIES.register("computer", () -> new BlockEntityType<>(ComputerBlockEntity::new, COMPUTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TerminalBlockEntity>> TERMINAL_ENTITY =
            BLOCK_ENTITIES.register("terminal", () -> new BlockEntityType<>(TerminalBlockEntity::new, TERMINAL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DiskDriveBlockEntity>> DISK_DRIVE_ENTITY =
            BLOCK_ENTITIES.register("disk_drive", () -> new BlockEntityType<>(DiskDriveBlockEntity::new, DISK_DRIVE.get()));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.retrocomputers"))
                .icon(() -> new ItemStack(COMPUTER_ITEM.get()))
                .displayItems((parameters, output) -> {
                    output.accept(COMPUTER_ITEM.get());
                    output.accept(TERMINAL_ITEM.get());
                    output.accept(DISK_DRIVE_ITEM.get());
                    output.accept(USER_DISK.get());
                    SYSTEM_DISKS.forEach(disk -> output.accept(disk.get()));
                })
                .build());
    }

    private ModContent() {
    }

    private static BlockBehaviour.Properties machine(BlockBehaviour.Properties properties) {
        return properties.strength(2.0f);
    }

    private static DeferredItem<SystemDiskItem> systemDisk(String image) {
        return ITEMS.registerItem("disk_" + image, p -> new SystemDiskItem(p, image), p -> p.stacksTo(1));
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
    }
}
