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

    /** Połączenie z przewodem leżącym na ziemi obok: przewód w obudowie schodzi do ziemi (tylko wygląd). */
    public static final BooleanProperty GROUND_NORTH = BooleanProperty.create("ground_north");
    public static final BooleanProperty GROUND_SOUTH = BooleanProperty.create("ground_south");
    public static final BooleanProperty GROUND_EAST = BooleanProperty.create("ground_east");
    public static final BooleanProperty GROUND_WEST = BooleanProperty.create("ground_west");

    protected EncasedWireBlock(Properties properties, double thicknessPx) {
        super(properties, thicknessPx);
    }

    public static BooleanProperty groundProp(Direction dir) {
        return switch (dir) {
            case NORTH -> GROUND_NORTH;
            case SOUTH -> GROUND_SOUTH;
            case EAST -> GROUND_EAST;
            case WEST -> GROUND_WEST;
            default -> null;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(GROUND_NORTH, GROUND_SOUTH, GROUND_EAST, GROUND_WEST);
    }

    @Override
    protected BlockState disconnected(BlockState state) {
        return super.disconnected(state).setValue(GROUND_NORTH, false).setValue(GROUND_SOUTH, false)
                .setValue(GROUND_EAST, false).setValue(GROUND_WEST, false);
    }

    private BlockState withGround(BlockState state, Direction dir, BlockState neighbor) {
        BooleanProperty p = groundProp(dir);
        if (p == null) return state;
        boolean g = isConnected(state, dir) && neighbor.getBlock() instanceof FaceWireBlock
                && FaceWireBlock.hasFace(neighbor, Direction.DOWN);
        return state.setValue(p, g);
    }

    @Override
    public BlockState computeConnections(LevelAccessor level, BlockPos pos, BlockState state) {
        state = super.computeConnections(level, pos, state);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            state = withGround(state, dir, level.getBlockState(pos.relative(dir)));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return withGround(super.updateShape(state, level, ticks, pos, dir, neighborPos, neighbor, random), dir, neighbor);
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
