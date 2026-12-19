package pl.geesio.redcircuit.platform.cap;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

/** Odpowiednik ItemCapability z NeoForge. */
public final class ItemCapability<T> {
    final Capability<T> capability;
    final Map<Item, BiFunction<ItemStack, Void, T>> items = new HashMap<>();

    ItemCapability(Capability<T> capability) {
        this.capability = capability;
        Capabilities.ALL_ITEM.add(this);
    }

    @Nullable
    public T get(ItemStack stack) {
        if (stack.isEmpty()) return null;
        BiFunction<ItemStack, Void, T> provider = items.get(stack.getItem());
        if (provider != null) return provider.apply(stack, null);
        return stack.getCapability(capability).resolve().orElse(null);
    }
}
