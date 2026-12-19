package pl.geesio.redcircuit.platform.cap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

/** Odpowiednik BlockCapability z NeoForge: zapytanie o capability bloku po pozycji. */
public final class BlockCapability<T> {
    @FunctionalInterface
    public interface BlockProvider<T> {
        @Nullable T get(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity be, @Nullable Direction side);
    }

    final Capability<T> capability;
    final Map<BlockEntityType<?>, BiFunction<BlockEntity, Direction, T>> blockEntities = new HashMap<>();
    final Map<Block, BlockProvider<T>> blocks = new HashMap<>();

    BlockCapability(Capability<T> capability) {
        this.capability = capability;
        Capabilities.ALL_BLOCK.add(this);
    }

    public Capability<T> forge() {
        return capability;
    }

    @Nullable
    public T get(Level level, BlockPos pos, @Nullable Direction side) {
        if (!level.isLoaded(pos)) return null;
        return get(level, pos, level.getBlockState(pos), level.getBlockEntity(pos), side);
    }

    @Nullable
    public T get(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity be, @Nullable Direction side) {
        BlockProvider<T> provider = blocks.get(state.getBlock());
        if (provider != null) return provider.get(level, pos, state, be, side);
        if (be == null) return null;
        return be.getCapability(capability, side).resolve().orElse(null);
    }
}
