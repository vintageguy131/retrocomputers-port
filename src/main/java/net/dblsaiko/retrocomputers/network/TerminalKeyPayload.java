package net.dblsaiko.retrocomputers.network;

import net.dblsaiko.retrocomputers.RetroComputers;
import net.dblsaiko.retrocomputers.block.TerminalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** One key typed at a terminal, sent from the player to the server. */
public record TerminalKeyPayload(BlockPos pos, int key) implements CustomPacketPayload {
    public static final Type<TerminalKeyPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(RetroComputers.MOD_ID, "terminal_key"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalKeyPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, TerminalKeyPayload::pos,
            ByteBufCodecs.VAR_INT, TerminalKeyPayload::key,
            TerminalKeyPayload::new);

    @Override
    public Type<TerminalKeyPayload> type() {
        return TYPE;
    }

    public static void handle(TerminalKeyPayload payload, IPayloadContext context) {
        Player player = context.player();
        Level level = player.level();
        // Only accept typing for a terminal the player is actually standing at.
        if (!level.isLoaded(payload.pos) || !player.isWithinBlockInteractionRange(payload.pos, 5.0)) return;
        if (level.getBlockEntity(payload.pos) instanceof TerminalBlockEntity terminal) {
            terminal.pushKey(payload.key & 0xFF);
        }
    }
}
