package pl.geesio.redcircuit.platform.fluids;


/** Niezmienna zawartość płynu w komponencie danych przedmiotu (jak SimpleFluidContent z NeoForge). */
public final class SimpleFluidContent {
    public static final SimpleFluidContent EMPTY = new SimpleFluidContent(FluidStack.EMPTY);


    private final FluidStack fluid;

    private SimpleFluidContent(FluidStack fluid) {
        this.fluid = fluid;
    }

    public static SimpleFluidContent copyOf(FluidStack fluid) {
        return fluid.isEmpty() ? EMPTY : new SimpleFluidContent(fluid.copy());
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

    public net.minecraft.nbt.CompoundTag save() {
        return fluid.writeToNBT(new net.minecraft.nbt.CompoundTag());
    }

    public static SimpleFluidContent load(net.minecraft.nbt.CompoundTag tag) {
        return copyOf(FluidStack.loadFluidStackFromNBT(tag));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SimpleFluidContent other && FluidStack.matches(fluid, other.fluid);
    }

    @Override
    public int hashCode() {
        return fluid.getFluid().hashCode() * 31 + fluid.getAmount();
    }
}
