package pl.geesio.redcircuit.wire;

import net.minecraft.world.level.ScheduledTickAccess;

import net.minecraft.util.RandomSource;

import net.minecraft.world.level.LevelReader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import pl.geesio.redcircuit.util.CableBlock;

/**
 * Przewód w obudowie (Encased): biegnie środkiem bloku jak rura, w twardej obudowie.
 * Łączy się z przewodami tego samego rodzaju - także z przewodami przyklejonymi do ścian.
 */
public abstract class EncasedWireBlock extends CableBlock {

    /**
     * Obok leży przewód na ziemi: przewód w obudowie schodzi do ziemi (tylko wygląd).
     * Jedna właściwość zamiast czterech, żeby nie mnożyć liczby stanów bloku.
     * Ramię w stronę takiego przewodu jest wtedy wyłączone w stanie, a połączenie logiczne daje {@link #linksTo}.
     */
    public static final BooleanProperty GROUND = BooleanProperty.create("ground");

    protected EncasedWireBlock(Properties properties, double thicknessPx) {
        super(properties, thicknessPx);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(GROUND);
    }

    @Override
    protected BlockState disconnected(BlockState state) {
        return super.disconnected(state).setValue(GROUND, false);
    }

    private static boolean groundWire(BlockState neighbor) {
        return neighbor.getBlock() instanceof FaceWireBlock && FaceWireBlock.hasFace(neighbor, Direction.DOWN);
    }

    private BlockState withGround(net.minecraft.world.level.BlockGetter level, BlockPos pos, BlockState state) {
        boolean any = false;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (!isConnected(state, dir)) continue;
            if (groundWire(level.getBlockState(pos.relative(dir)))) {
                state = state.setValue(prop(dir), false);
                any = true;
            }
        }
        return state.setValue(GROUND, any);
    }

    /** Połączenie logiczne w kierunku {@code dir} (także z przewodem leżącym obok na ziemi). */
    public boolean linksTo(LevelAccessor level, BlockPos pos, BlockState state, Direction dir) {
        if (isConnected(state, dir)) return true;
        if (!state.getValue(GROUND) || dir.getAxis().isVertical()) return false;
        BlockPos np = pos.relative(dir);
        BlockState ns = level.getBlockState(np);
        return groundWire(ns) && canConnectTo(level, pos, state, dir, np, ns);
    }

    @Override
    public BlockState computeConnections(LevelAccessor level, BlockPos pos, BlockState state) {
        return withGround(level, pos, super.computeConnections(level, pos, state));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        for (Direction d : Direction.values()) {
            BlockPos np = pos.relative(d);
            state = state.setValue(prop(d), canConnectTo(level, pos, state, d, np, level.getBlockState(np)));
        }
        return withGround(level, pos, state);
    }

    /** Rodzaj przewodu wg {@link WireTypes}. */
    public abstract int wireType();

    /** Połączenie z urządzeniem niebędącym przewodem. */
    protected boolean connectsToDevice(LevelReader level, BlockPos pos, Direction dir, BlockPos neighborPos, BlockState neighbor) {
        return false;
    }

    @Override
    protected boolean canConnectTo(LevelReader level, BlockPos pos, BlockState self, Direction dir, BlockPos neighborPos, BlockState neighbor) {
        Block b = neighbor.getBlock();
        Integer t = WireTypes.typeOf(b);
        if (t != null) {
            if (!WireTypes.compatible(wireType(), t)) return false;
            if (b instanceof FaceWireBlock) {
                // Przewód na ścianie łączy się z nami, jeśli leży na ścianie prostopadłej do kierunku połączenia
                for (Direction side : Direction.values()) {
                    if (side.getAxis() != dir.getAxis() && FaceWireBlock.hasFace(neighbor, side)) return true;
                }
                return false;
            }
            return true;
        }
        if (PartWires.isHost(level, neighborPos)) {
            // Przewody-części CB Multipart na ścianach prostopadłych do połączenia
            for (Direction side : Direction.values()) {
                if (side.getAxis() == dir.getAxis()) continue;
                Integer pt = PartWires.wireAt(level, neighborPos, side);
                if (pt != null && WireTypes.compatible(wireType(), pt)) return true;
            }
        }
        if (b instanceof CableBlock) return false;
        return connectsToDevice(level, pos, dir, neighborPos, neighbor);
    }

    protected void onNetworkChanged(Level level, BlockPos pos) {}

    protected void onNetworkRemoved(Level level, BlockPos pos) {}

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) onNetworkChanged(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        onNetworkRemoved(level, pos);
    }
}
