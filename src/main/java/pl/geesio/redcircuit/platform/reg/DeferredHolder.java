package pl.geesio.redcircuit.platform.reg;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** Odpowiednik DeferredHolder z NeoForge zbudowany na RegistryObject z Forge 1.20.1. */
public class DeferredHolder<R, T extends R> implements Supplier<T> {
    protected final RegistryObject<T> object;

    public DeferredHolder(RegistryObject<T> object) {
        this.object = object;
    }

    @Override
    public T get() {
        return object.get();
    }

    public T value() {
        return object.get();
    }

    public ResourceLocation getId() {
        return object.getId();
    }

    @SuppressWarnings("unchecked")
    public ResourceKey<R> getKey() {
        return (ResourceKey<R>) object.getKey();
    }

    public boolean isBound() {
        return object.isPresent();
    }

    public RegistryObject<T> unwrap() {
        return object;
    }
}
