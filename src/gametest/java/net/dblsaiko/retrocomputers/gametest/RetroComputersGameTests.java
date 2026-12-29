package net.dblsaiko.retrocomputers.gametest;

import java.util.Arrays;
import java.util.function.Consumer;
import net.dblsaiko.retrocomputers.ModContent;
import net.dblsaiko.retrocomputers.RetroComputers;
import net.dblsaiko.retrocomputers.block.ComputerBlockEntity;
import net.dblsaiko.retrocomputers.block.DiskDriveBlock;
import net.dblsaiko.retrocomputers.block.DiskDriveBlockEntity;
import net.dblsaiko.retrocomputers.block.TerminalBlockEntity;
import net.dblsaiko.retrocomputers.core.DiskMedia;
import net.dblsaiko.retrocomputers.core.TerminalCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Runs on a real server in development only; none of this is in the released jar. */
@Mod(RetroComputers.MOD_ID)
public final class RetroComputersGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, RetroComputers.MOD_ID);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BOOT =
            FUNCTIONS.register("boot_forth", () -> RetroComputersGameTests::bootForth);

    private static final BlockPos COMPUTER = new BlockPos(0, 1, 0);
    private static final BlockPos TERMINAL = new BlockPos(1, 1, 0);
    // Two blocks from the computer, so it is only reachable through the terminal.
    private static final BlockPos DRIVE = new BlockPos(2, 1, 0);

    public RetroComputersGameTests(IEventBus modBus) {
        FUNCTIONS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var environment = event.registerEnvironment(id("default"));
            event.registerTest(id("boot_forth"), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, BOOT.getId()),
                    new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 600, 0, true)));
        });
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(RetroComputers.MOD_ID, path);
    }

    private static void bootForth(GameTestHelper helper) {
        helper.setBlock(COMPUTER, ModContent.COMPUTER.get());
        helper.setBlock(TERMINAL, ModContent.TERMINAL.get());
        helper.setBlock(DRIVE, ModContent.DISK_DRIVE.get());

        helper.runAtTickTime(5, () -> {
            drive(helper).insert(new ItemStack(ModContent.SYSTEM_DISKS.get(1).get())); // FORTH boot disk
            helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(DRIVE))
                    .getValue(DiskDriveBlock.HAS_DISK), "drive does not show its disk");
            helper.assertTrue(computer(helper).togglePower(), "computer did not start");
        });

        // Save and reload all three, as leaving and rejoining the world would.
        helper.runAtTickTime(200, () -> {
            reload(helper, COMPUTER);
            reload(helper, TERMINAL);
            reload(helper, DRIVE);
            helper.assertTrue(computer(helper).isRunning(), "computer forgot it was running");
        });

        String typed = "2 3 + .\r";
        for (int i = 0; i < typed.length(); i++) {
            int key = typed.charAt(i);
            helper.runAtTickTime(220 + i * 4, () -> terminal(helper).pushKey(key));
        }

        helper.runAtTickTime(340, () -> {
            String screen = text(terminal(helper).core());
            System.out.println("--- terminal screen ---\n" + screen + "-----------------------");
            helper.assertTrue(screen.matches("(?s).*2 3 \\+ \\.\\s+5.*"), "FORTH did not answer 5");
            checkDrops(helper);
            checkRecipes(helper);
            checkFloppy(helper);
            drive(helper).eject();
            helper.assertTrue(!helper.getLevel().getBlockState(helper.absolutePos(DRIVE))
                    .getValue(DiskDriveBlock.HAS_DISK), "drive still shows a disk");
            helper.succeed();
        });
    }

    private static ComputerBlockEntity computer(GameTestHelper helper) {
        return helper.getBlockEntity(COMPUTER, ComputerBlockEntity.class);
    }

    private static TerminalBlockEntity terminal(GameTestHelper helper) {
        return helper.getBlockEntity(TERMINAL, TerminalBlockEntity.class);
    }

    private static DiskDriveBlockEntity drive(GameTestHelper helper) {
        return helper.getBlockEntity(DRIVE, DiskDriveBlockEntity.class);
    }

    private static void reload(GameTestHelper helper, BlockPos relative) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(relative);
        CompoundTag saved = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
        level.removeBlockEntity(pos);
        BlockEntity loaded = BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess());
        helper.assertTrue(loaded != null, "could not reload " + relative);
        level.setBlockEntity(loaded);
    }

    private static void checkDrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos relative : new BlockPos[]{COMPUTER, TERMINAL, DRIVE}) {
            BlockPos pos = helper.absolutePos(relative);
            var state = level.getBlockState(pos);
            var drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY);
            helper.assertTrue(drops.size() == 1 && drops.get(0).getItem() == state.getBlock().asItem(),
                    "wrong drops for " + state.getBlock());
        }
    }

    private static void checkRecipes(GameTestHelper helper) {
        for (String name : new String[]{"computer", "terminal", "disk_drive", "user_disk",
                "disk_minforth", "disk_forth", "disk_extforth"}) {
            helper.assertTrue(helper.getLevel().recipeAccess()
                    .byKey(ResourceKey.create(Registries.RECIPE, id(name))).isPresent(), "missing recipe " + name);
        }
    }

    private static void checkFloppy(GameTestHelper helper) {
        ItemStack floppy = new ItemStack(ModContent.USER_DISK.get());
        DiskMedia media = ModContent.USER_DISK.get().media(floppy, helper.getLevel().getServer());
        byte[] data = new byte[DiskMedia.SECTOR_SIZE];
        data[0] = 42;
        helper.assertTrue(media.write(0, data) && Arrays.equals(media.read(0), data), "floppy lost its data");
        media.setLabel("notes");
        helper.assertTrue(floppy.getHoverName().getString().equals("notes"), "floppy label not shown");
    }

    private static String text(TerminalCore terminal) {
        StringBuilder out = new StringBuilder();
        for (int y = 0; y < TerminalCore.HEIGHT; y++) {
            StringBuilder line = new StringBuilder();
            for (int x = 0; x < TerminalCore.WIDTH; x++) {
                int c = terminal.screen[x + y * TerminalCore.WIDTH] & 0x7F;
                line.append(c >= 32 && c < 127 ? (char) c : ' ');
            }
            String s = line.toString().stripTrailing();
            if (!s.isEmpty()) out.append(s).append('\n');
        }
        return out.toString();
    }
}
