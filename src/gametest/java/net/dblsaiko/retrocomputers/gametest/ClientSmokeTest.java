package net.dblsaiko.retrocomputers.gametest;

import net.dblsaiko.retrocomputers.ModContent;
import net.dblsaiko.retrocomputers.RetroComputers;
import net.dblsaiko.retrocomputers.block.ComputerBlockEntity;
import net.dblsaiko.retrocomputers.block.DeviceBlock;
import net.dblsaiko.retrocomputers.block.DiskDriveBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Drives a real client so screenshots can be taken. Only active with -Dretrocomputers.smoke=true. */
@Mod(value = RetroComputers.MOD_ID, dist = Dist.CLIENT)
public final class ClientSmokeTest {
    private int stage;
    private int ticks;
    private volatile BlockPos terminal;

    public ClientSmokeTest() {
        if (Boolean.getBoolean("retrocomputers.smoke")) {
            NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick());
        }
    }

    private void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ticks++;
        switch (stage) {
            case 0 -> {
                if (ticks % 100 == 0) log("waiting, screen=" + minecraft.gui.screen());
                if (minecraft.gui.screen() instanceof TitleScreen && ticks > 100) {
                    createWorld(minecraft);
                    next();
                }
            }
            case 1 -> {
                if (ticks % 100 == 0) log("loading, screen=" + minecraft.gui.screen());
                if (minecraft.player != null && minecraft.gui.screen() == null && ticks > 200) {
                    place(minecraft.getSingleplayerServer());
                    next();
                }
            }
            case 2 -> {
                if (ticks == 100) log("blocks");
                if (ticks > 400) {
                    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(terminal), Direction.NORTH, terminal, false);
                    minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, hit);
                    next();
                }
            }
            case 3 -> {
                if (ticks == 60) log("screen " + minecraft.gui.screen());
                if (ticks > 700) {
                    log("done, screen=" + minecraft.gui.screen());
                    minecraft.stop();
                    next();
                }
            }
            default -> {
            }
        }
    }

    private void next() {
        stage++;
        ticks = 0;
    }

    private static void log(String message) {
        System.out.println("SMOKE " + message);
    }

    private static void createWorld(Minecraft minecraft) {
        LevelSettings settings = new LevelSettings("smoke", GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel("smoke", settings, new WorldOptions(1L, false, false),
                WorldPresets::createTestWorldDimensions, minecraft.gui.screen());
    }

    private void place(MinecraftServer server) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            ServerLevel level = player.level();
            BlockPos origin = player.blockPosition();
            // Looking south, so +x is on the player's left. Fronts face north, back towards the player.
            BlockPos computer = origin.offset(1, 0, 3);
            BlockPos screen = origin.offset(0, 0, 3);
            BlockPos drive = origin.offset(-1, 0, 3);
            set(level, computer, ModContent.COMPUTER.get(), Direction.NORTH);
            set(level, screen, ModContent.TERMINAL.get(), Direction.NORTH);
            set(level, drive, ModContent.DISK_DRIVE.get(), Direction.NORTH);
            // A second set turned round, to show the backs and sides.
            set(level, origin.offset(3, 0, 4), ModContent.COMPUTER.get(), Direction.SOUTH);
            set(level, origin.offset(-3, 0, 4), ModContent.TERMINAL.get(), Direction.EAST);
            set(level, origin.offset(-3, 1, 4), ModContent.DISK_DRIVE.get(), Direction.SOUTH);

            ((DiskDriveBlockEntity) level.getBlockEntity(drive)).insert(new ItemStack(ModContent.SYSTEM_DISKS.get(1).get()));
            ((ComputerBlockEntity) level.getBlockEntity(computer)).togglePower();

            ItemStack[] hotbar = {new ItemStack(ModContent.COMPUTER_ITEM.get()), new ItemStack(ModContent.TERMINAL_ITEM.get()),
                    new ItemStack(ModContent.DISK_DRIVE_ITEM.get()), new ItemStack(ModContent.USER_DISK.get()),
                    new ItemStack(ModContent.SYSTEM_DISKS.get(1).get()), new ItemStack(ModContent.SYSTEM_DISKS.get(3).get())};
            for (int i = 0; i < hotbar.length; i++) player.getInventory().setItem(i, hotbar[i]);
            player.connection.teleport(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.2, 0f, 25f);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            terminal = screen;
        });
    }

    private static void set(ServerLevel level, BlockPos pos, Block block, Direction facing) {
        level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(DeviceBlock.FACING, facing));
    }
}
