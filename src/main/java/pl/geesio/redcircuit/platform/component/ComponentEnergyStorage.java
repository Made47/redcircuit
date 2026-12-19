package pl.geesio.redcircuit.platform.component;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.energy.IEnergyStorage;

/** Magazyn energii przedmiotu zapisywany w NBT (zamiennik ComponentEnergyStorage z NeoForge). */
public class ComponentEnergyStorage implements IEnergyStorage {
    protected final ItemStack stack;
    protected final NbtComponent<Integer> component;
    protected final int capacity, maxReceive, maxExtract;

    public ComponentEnergyStorage(ItemStack stack, NbtComponent<Integer> component, int capacity, int maxReceive, int maxExtract) {
        this.stack = stack;
        this.component = component;
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
    }

    @Override
    public int receiveEnergy(int max, boolean simulate) {
        if (!canReceive()) return 0;
        int stored = getEnergyStored();
        int received = Math.min(capacity - stored, Math.min(maxReceive, max));
        if (!simulate && received > 0) component.set(stack, stored + received);
        return received;
    }

    @Override
    public int extractEnergy(int max, boolean simulate) {
        if (!canExtract()) return 0;
        int stored = getEnergyStored();
        int extracted = Math.min(stored, Math.min(maxExtract, max));
        if (!simulate && extracted > 0) component.set(stack, stored - extracted);
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return Math.max(0, Math.min(capacity, component.getOrDefault(stack, 0)));
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity;
    }

    @Override
    public boolean canExtract() {
        return maxExtract > 0;
    }

    @Override
    public boolean canReceive() {
        return maxReceive > 0;
    }
}
