package pl.geesio.redcircuit.platform.component;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.fluids.FluidStack;

/** Niezmienna zawartość cieczy (zamiennik SimpleFluidContent z NeoForge 1.21). */
public final class SimpleFluidContent {
    public static final SimpleFluidContent EMPTY = new SimpleFluidContent(FluidStack.EMPTY);

    private final FluidStack fluid;

    private SimpleFluidContent(FluidStack fluid) {
        this.fluid = fluid;
    }

    public static SimpleFluidContent copyOf(FluidStack stack) {
        return stack.isEmpty() ? EMPTY : new SimpleFluidContent(stack.copy());
    }

    public FluidStack copy() {
        return fluid.copy();
    }

    public boolean isEmpty() {
        return fluid.isEmpty();
    }

    public int getAmount() {
        return fluid.getAmount();
    }

    public CompoundTag save() {
        return fluid.writeToNBT(new CompoundTag());
    }

    public static SimpleFluidContent load(CompoundTag tag) {
        return copyOf(FluidStack.loadFluidStackFromNBT(tag));
    }
}
