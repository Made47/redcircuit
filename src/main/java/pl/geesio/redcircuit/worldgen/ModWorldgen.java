package pl.geesio.redcircuit.worldgen;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import pl.geesio.redcircuit.RedCircuit;
import pl.geesio.redcircuit.config.RedCircuitConfig;

/**
 * Rudy w Overworldzie (Fabric Biome API zamiast modyfikatorów biomów NeoForge).
 * Cechy (configured/placed feature) są w data/redcircuit/worldgen; rudę można wyłączyć w konfiguracji.
 */
public final class ModWorldgen {
    private ModWorldgen() {}

    public static void register() {
        for (String ore : RedCircuitConfig.ORES) {
            if (!RedCircuitConfig.oreEnabled(ore)) continue;
            var key = ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.fromNamespaceAndPath(RedCircuit.MODID, ore + "_ore"));
            BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_OVERWORLD),
                    GenerationStep.Decoration.UNDERGROUND_ORES, key);
            if (!RedCircuitConfig.yieldsToOtherMods(ore)) continue;
            // Na końcu, gdy wszystkie mody dodały już swoje rudy: wycofaj naszą z biomów, które mają cudzą.
            BiomeModifications.create(ResourceLocation.fromNamespaceAndPath(RedCircuit.MODID, "yield_" + ore)).add(ModificationPhase.POST_PROCESSING,
                    BiomeSelectors.tag(BiomeTags.IS_OVERWORLD), (selection, modification) -> {
                        for (var step : selection.getBiome().getGenerationSettings().features()) {
                            if (!OtherModOres.anyGenerates(step, ore)) continue;
                            modification.getGenerationSettings().removeFeature(GenerationStep.Decoration.UNDERGROUND_ORES, key);
                            return;
                        }
                    });
        }
    }
}
