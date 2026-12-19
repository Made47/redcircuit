package pl.geesio.redcircuit.platform.component;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

/** Zamiennik komponentu danych z 1.20.5+: wartość trzymana w tagu NBT przedmiotu. */
public final class NbtComponent<T> {
    @FunctionalInterface
    public interface Writer<T> {
        void write(CompoundTag tag, String key, T value);
    }

    private final String key;
    private final BiFunction<CompoundTag, String, T> reader;
    private final Writer<T> writer;

    public NbtComponent(String key, BiFunction<CompoundTag, String, T> reader, Writer<T> writer) {
        this.key = key;
        this.reader = reader;
        this.writer = writer;
    }

    public static NbtComponent<Integer> ofInt(String key) {
        return new NbtComponent<>(key, CompoundTag::getInt, CompoundTag::putInt);
    }

    public static NbtComponent<Boolean> ofBool(String key) {
        return new NbtComponent<>(key, CompoundTag::getBoolean, CompoundTag::putBoolean);
    }

    public String key() {
        return key;
    }

    public boolean has(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(key);
    }

    @Nullable
    public T get(ItemStack stack) {
        return has(stack) ? reader.apply(stack.getTag(), key) : null;
    }

    public T getOrDefault(ItemStack stack, T fallback) {
        T value = get(stack);
        return value != null ? value : fallback;
    }

    public void set(ItemStack stack, @Nullable T value) {
        if (value == null) {
            remove(stack);
            return;
        }
        writer.write(stack.getOrCreateTag(), key, value);
    }

    public void remove(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(key);
            if (tag.isEmpty()) stack.setTag(null);
        }
    }
}
