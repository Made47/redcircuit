package pl.geesio.redcircuit.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * Ulepszenie zbiornika na wzór Iron Chests: PPM na postawiony zbiornik danego poziomu zamienia go
 * w miejscu na wyższy poziom. Ciecz zostaje w środku.
 */
public class TankUpgradeItem extends Item {
    private final Supplier<? extends Block> from, to;

    public TankUpgradeItem(Supplier<? extends Block> from, Supplier<? extends Block> to, Properties properties) {
        super(properties);
        this.from = from;
        this.to = to;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (level.getBlockState(pos).getBlock() != from.get()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FluidTankBlockEntity old)) return InteractionResult.PASS;
        var fluid = old.getTank().getFluid().copy();
        BlockState next = to.get().defaultBlockState();
        level.setBlock(pos, next, Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank) {
            tank.getTank().setFluid(fluid);
            tank.setChanged();
            level.sendBlockUpdated(pos, next, next, Block.UPDATE_ALL);
            level.getLightEngine().checkBlock(pos);
        }
        Player player = ctx.getPlayer();
        if (player == null || !player.isCreative()) ctx.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
