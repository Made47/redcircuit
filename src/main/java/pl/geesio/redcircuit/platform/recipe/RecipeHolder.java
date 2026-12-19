package pl.geesio.redcircuit.platform.recipe;

import net.minecraft.resources.ResourceLocation;

/** Zamiennik RecipeHolder z 1.20.2+: receptura razem z jej identyfikatorem. */
public record RecipeHolder<T>(ResourceLocation id, T value) {
}
