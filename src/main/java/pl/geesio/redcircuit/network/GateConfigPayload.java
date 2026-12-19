package pl.geesio.redcircuit.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/** Klient -> serwer: nowe ustawienia bramki z okna ustawień. */
public record GateConfigPayload(BlockPos pos, int interval, int max, boolean resetCount, boolean muted, boolean mirrored,
                                int disabled, boolean quiet) {
    private static final int RESET = 1, MUTED = 2, MIRRORED = 4, QUIET = 8;

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(interval);
        buf.writeVarInt(max);
        buf.writeVarInt(disabled);
        buf.writeByte((resetCount ? RESET : 0) | (muted ? MUTED : 0) | (mirrored ? MIRRORED : 0) | (quiet ? QUIET : 0));
    }

    public static GateConfigPayload decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int interval = buf.readVarInt();
        int max = buf.readVarInt();
        int disabled = buf.readVarInt();
        int flags = buf.readByte();
        return new GateConfigPayload(pos, interval, max, (flags & RESET) != 0, (flags & MUTED) != 0,
                (flags & MIRRORED) != 0, disabled, (flags & QUIET) != 0);
    }
}
