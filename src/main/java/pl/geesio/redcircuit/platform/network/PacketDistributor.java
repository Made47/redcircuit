package pl.geesio.redcircuit.platform.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;

/** Wysyłanie pakietów z klienta. Tylko po stronie klienta. */
public final class PacketDistributor {
    private PacketDistributor() {}

    public static void sendToServer(ResourceLocation id, Consumer<FriendlyByteBuf> writer) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        writer.accept(buf);
        ClientPlayNetworking.send(id, buf);
    }
}
