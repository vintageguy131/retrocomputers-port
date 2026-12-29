package net.dblsaiko.retrocomputers;

import net.dblsaiko.retrocomputers.network.TerminalKeyPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(RetroComputers.MOD_ID)
public final class RetroComputers {
    public static final String MOD_ID = "retrocomputers";

    public RetroComputers(IEventBus modBus) {
        ModContent.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1")
                .playToServer(TerminalKeyPayload.TYPE, TerminalKeyPayload.STREAM_CODEC, TerminalKeyPayload::handle));
    }
}
