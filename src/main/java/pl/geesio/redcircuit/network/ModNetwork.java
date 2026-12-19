package pl.geesio.redcircuit.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import pl.geesio.redcircuit.RedCircuit;

import java.util.Optional;
import java.util.function.Supplier;
import pl.geesio.redcircuit.gate.GateBlock;

public final class ModNetwork {
    private ModNetwork() {}

    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RedCircuit.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.registerMessage(0, GateConfigPayload.class, GateConfigPayload::encode, GateConfigPayload::decode,
                ModNetwork::handleGateConfig, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, FrequencyPayload.class, FrequencyPayload::encode, FrequencyPayload::decode,
                ModNetwork::handleFrequency, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    private static void handleFrequency(FrequencyPayload msg, Supplier<NetworkEvent.Context> ctxs) {
        NetworkEvent.Context ctx = ctxs.get();
        ctx.setPacketHandled(true);
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            int freq = pl.geesio.redcircuit.wireless.WirelessNetwork.clampFreq(msg.frequency());
            if (msg.target() == 0) {
                Level level = player.level();
                if (!level.isLoaded(msg.pos()) || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(msg.pos())) > 64.0) return;
                if (level.getBlockState(msg.pos()).getBlock() instanceof pl.geesio.redcircuit.wireless.WirelessBlock block) {
                    block.applyFrequency(level, msg.pos(), freq);
                }
            } else {
                var hand = msg.target() == 1 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND;
                var stack = player.getItemInHand(hand);
                if (stack.getItem() instanceof pl.geesio.redcircuit.wireless.WirelessRemoteItem) {
                    pl.geesio.redcircuit.registry.ModDataComponents.FREQUENCY.set(stack, freq);
                }
            }
        });
    }

    private static void handleGateConfig(GateConfigPayload msg, Supplier<NetworkEvent.Context> ctxs) {
        NetworkEvent.Context ctx = ctxs.get();
        ctx.setPacketHandled(true);
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            Level level = player.level();
            if (!level.isLoaded(msg.pos()) || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(msg.pos())) > 64.0) return;
            if (level.getBlockState(msg.pos()).getBlock() instanceof GateBlock gate && gate.configurable()) {
                gate.applySettings(level, msg.pos(), msg.interval(), msg.max(), msg.resetCount(), msg.muted(), msg.mirrored(),
                        msg.disabled(), msg.quiet());
            }
        });
    }
}
