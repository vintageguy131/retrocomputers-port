package net.dblsaiko.retrocomputers.client;

import net.dblsaiko.retrocomputers.RetroComputers;
import net.dblsaiko.retrocomputers.block.TerminalBlock;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = RetroComputers.MOD_ID, dist = Dist.CLIENT)
public final class RetroComputersClient {
    public RetroComputersClient() {
        TerminalBlock.screenOpener = terminal -> Minecraft.getInstance().gui.setScreen(new TerminalScreen(terminal));
    }
}
