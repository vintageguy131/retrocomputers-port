package net.dblsaiko.retrocomputers.item;

import net.dblsaiko.retrocomputers.core.DiskMedia;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

/** An item that can go into a disk drive. */
public interface DiskItem {
    DiskMedia media(ItemStack stack, MinecraftServer server);
}
