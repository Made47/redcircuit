package pl.geesio.redcircuit.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Klient -> serwer: nowa częstotliwość. {@code target} 0 = blok na pozycji {@code pos},
 * 1 = pilot w głównej ręce, 2 = pilot w drugiej ręce.
 */
public record FrequencyPayload(int target, BlockPos pos, int frequency) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(target);
        buf.writeBlockPos(pos);
        buf.writeVarInt(frequency);
    }

    public static FrequencyPayload decode(FriendlyByteBuf buf) {
        return new FrequencyPayload(buf.readVarInt(), buf.readBlockPos(), buf.readVarInt());
    }
}
