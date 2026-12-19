package pl.geesio.redcircuit.worldgen;

import net.minecraftforge.common.world.BiomeModifier;
import pl.geesio.redcircuit.platform.reg.DeferredHolder;
import pl.geesio.redcircuit.platform.reg.DeferredRegister;
import pl.geesio.redcircuit.RedCircuit;

public final class ModWorldgen {
    private ModWorldgen() {}

    public static final DeferredRegister<com.mojang.serialization.Codec<? extends BiomeModifier>> BIOME_MODIFIERS =
            DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, RedCircuit.MODID);

    public static final DeferredHolder<com.mojang.serialization.Codec<? extends BiomeModifier>, com.mojang.serialization.Codec<? extends BiomeModifier>> CONFIGURED_ORE =
            BIOME_MODIFIERS.register("configured_ore", () -> ConfiguredOreModifier.CODEC);
}
