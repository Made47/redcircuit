package pl.geesio.redcircuit.platform.cap;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.geesio.redcircuit.RedCircuit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/**
 * Warstwa zgodności: API capability w stylu NeoForge 1.21 (rejestracja na typ bloku/przedmiotu,
 * zapytania po pozycji) zbudowane na capability z Forge 1.20.1 (LazyOptional).
 */
public final class Capabilities {
    private Capabilities() {}

    static final List<BlockCapability<?>> ALL_BLOCK = new ArrayList<>();
    static final List<ItemCapability<?>> ALL_ITEM = new ArrayList<>();
    private static final ResourceLocation KEY = new ResourceLocation(RedCircuit.MODID, "capabilities");

    public static final class ItemHandler {
        public static final BlockCapability<IItemHandler> BLOCK = new BlockCapability<>(ForgeCapabilities.ITEM_HANDLER);
    }

    public static final class EnergyStorage {
        public static final BlockCapability<IEnergyStorage> BLOCK = new BlockCapability<>(ForgeCapabilities.ENERGY);
        public static final ItemCapability<IEnergyStorage> ITEM = new ItemCapability<>(ForgeCapabilities.ENERGY);
    }

    public static final class FluidHandler {
        public static final BlockCapability<IFluidHandler> BLOCK = new BlockCapability<>(ForgeCapabilities.FLUID_HANDLER);
    }

    /** Tworzy capability bloku dla obcego Capability (np. peryferia CC: Tweaked). */
    public static <T> BlockCapability<T> block(Capability<T> capability) {
        for (BlockCapability<?> bc : ALL_BLOCK) {
            if (bc.capability == capability) {
                @SuppressWarnings("unchecked") BlockCapability<T> found = (BlockCapability<T>) bc;
                return found;
            }
        }
        return new BlockCapability<>(capability);
    }

    /** Podpinane do MinecraftForge.EVENT_BUS. */
    public static void attachBlockEntity(AttachCapabilitiesEvent<BlockEntity> event) {
        BlockEntity be = event.getObject();
        boolean ours = false;
        for (BlockCapability<?> bc : ALL_BLOCK) {
            if (bc.blockEntities.containsKey(be.getType())) { ours = true; break; }
        }
        if (!ours) return;
        event.addCapability(KEY, new ICapabilityProvider() {
            @Override
            public <X> @NotNull LazyOptional<X> getCapability(@NotNull Capability<X> cap, @Nullable Direction side) {
                for (BlockCapability<?> bc : ALL_BLOCK) {
                    if (bc.capability != cap) continue;
                    BiFunction<BlockEntity, Direction, ?> provider = bc.blockEntities.get(be.getType());
                    if (provider == null) continue;
                    Object value = provider.apply(be, side);
                    if (value != null) return LazyOptional.of(() -> value).cast();
                }
                return LazyOptional.empty();
            }
        });
    }

    /** Podpinane do MinecraftForge.EVENT_BUS. */
    public static void attachItemStack(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        boolean ours = false;
        for (ItemCapability<?> ic : ALL_ITEM) {
            if (ic.items.containsKey(stack.getItem())) { ours = true; break; }
        }
        if (!ours) return;
        event.addCapability(KEY, new ICapabilityProvider() {
            @Override
            public <X> @NotNull LazyOptional<X> getCapability(@NotNull Capability<X> cap, @Nullable Direction side) {
                for (ItemCapability<?> ic : ALL_ITEM) {
                    if (ic.capability != cap) continue;
                    BiFunction<ItemStack, Void, ?> provider = ic.items.get(stack.getItem());
                    if (provider == null) continue;
                    Object value = provider.apply(stack, null);
                    if (value != null) return LazyOptional.of(() -> value).cast();
                }
                return LazyOptional.empty();
            }
        });
    }
}
