package net.dblsaiko.retrocomputers.item;

import java.util.UUID;
import net.dblsaiko.retrocomputers.core.DiskMedia;
import net.dblsaiko.retrocomputers.core.FileDisk;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.LevelResource;

/** A writable floppy disk. Its contents are kept in the world's rcdisks folder. */
public final class UserDiskItem extends Item implements DiskItem {
    public UserDiskItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        String name = data(stack).getStringOr("disk_name", "");
        return name.isEmpty() ? super.getName(stack) : Component.literal(name);
    }

    @Override
    public DiskMedia media(ItemStack stack, MinecraftServer server) {
        String id = id(stack);
        return new FileDisk(server.getWorldPath(LevelResource.ROOT).resolve("rcdisks").resolve(id), id,
                () -> data(stack).getStringOr("disk_name", "Disk"),
                name -> CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString("disk_name", name)));
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    /** The disk's own id, made the first time it is needed. Parsing it also keeps it safe to use as a file name. */
    private static String id(ItemStack stack) {
        try {
            return UUID.fromString(data(stack).getStringOr("uuid", "")).toString();
        } catch (IllegalArgumentException e) {
            String fresh = UUID.randomUUID().toString();
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString("uuid", fresh));
            return fresh;
        }
    }
}
