package pl.geesio.redcircuit.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import pl.geesio.redcircuit.gate.GateBlock;

public final class ModNetwork {
    private ModNetwork() {}

    public static final net.minecraft.resources.ResourceLocation GATE_CONFIG =
            new net.minecraft.resources.ResourceLocation(pl.geesio.redcircuit.RedCircuit.MODID, "gate_config");
    public static final net.minecraft.resources.ResourceLocation FREQUENCY =
            new net.minecraft.resources.ResourceLocation(pl.geesio.redcircuit.RedCircuit.MODID, "frequency");

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(GATE_CONFIG, (server, player, handler, buf, sender) -> {
            GateConfigPayload msg = GateConfigPayload.decode(buf);
            server.execute(() -> handleGateConfig(msg, player));
        });
        ServerPlayNetworking.registerGlobalReceiver(FREQUENCY, (server, player, handler, buf, sender) -> {
            FrequencyPayload msg = FrequencyPayload.decode(buf);
            server.execute(() -> handleFrequency(msg, player));
        });
    }

    /** Tylko po stronie klienta. */
    public static void sendToServer(Object msg) {
        if (msg instanceof GateConfigPayload g) pl.geesio.redcircuit.platform.network.PacketDistributor.sendToServer(GATE_CONFIG, g::encode);
        else if (msg instanceof FrequencyPayload f) pl.geesio.redcircuit.platform.network.PacketDistributor.sendToServer(FREQUENCY, f::encode);
    }

    private static void handleFrequency(FrequencyPayload msg, ServerPlayer player) {
        {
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
        }
    }

    private static void handleGateConfig(GateConfigPayload msg, ServerPlayer player) {
        {
            Level level = player.level();
            if (!level.isLoaded(msg.pos()) || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(msg.pos())) > 64.0) return;
            if (level.getBlockState(msg.pos()).getBlock() instanceof GateBlock gate && gate.configurable()) {
                gate.applySettings(level, msg.pos(), msg.interval(), msg.max(), msg.resetCount(), msg.muted(), msg.mirrored(),
                        msg.disabled(), msg.quiet());
            }
        }
    }
}
