package net.dblsaiko.retrocomputers.item;

import net.dblsaiko.retrocomputers.GameResources;
import net.dblsaiko.retrocomputers.core.DiskMedia;
import net.dblsaiko.retrocomputers.core.ImageDisk;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A read-only disk with software that ships with the mod. */
public final class SystemDiskItem extends Item implements DiskItem {
    private final DiskMedia media;

    public SystemDiskItem(Properties properties, String image) {
        super(properties);
        this.media = new ImageDisk(GameResources.disk(image));
    }

    @Override
    public DiskMedia media(ItemStack stack, MinecraftServer server) {
        return media;
    }
}
