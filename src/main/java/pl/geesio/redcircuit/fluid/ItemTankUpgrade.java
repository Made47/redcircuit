package pl.geesio.redcircuit.fluid;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import pl.geesio.redcircuit.RCTab;
import pl.geesio.redcircuit.RedCircuit;
import pl.geesio.redcircuit.block.ModBlocks;

/**
 * Ulepszenie zbiornika na wzór Iron Chests: PPM na postawiony zbiornik danego poziomu zamienia go
 * w miejscu na wyższy poziom. Ciecz zostaje w środku.
 */
public class ItemTankUpgrade extends Item {
    private final int from;

    /** @param from indeks zbiornika źródłowego w {@link ModBlocks#fluidTanks} */
    public ItemTankUpgrade(String name, int from) {
        this.from = from;
        setUnlocalizedName(RedCircuit.MODID + "." + name);
        setTextureName(RedCircuit.MODID + ":" + name);
        setCreativeTab(RCTab.TAB);
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) {
        Block src = ModBlocks.fluidTanks[from], dst = ModBlocks.fluidTanks[from + 1];
        if (world.getBlock(x, y, z) != src) return false;
        if (world.isRemote) return false;   // true na kliencie blokuje wysłanie kliknięcia do serwera
        TileFluidTank old = BlockFluidTank.tile(world, x, y, z);
        FluidStack fluid = old == null || old.tank.getFluid() == null ? null : old.tank.getFluid().copy();
        if (old != null) old.noDrop = true;
        world.setBlock(x, y, z, dst, 0, 3);
        TileFluidTank tank = BlockFluidTank.tile(world, x, y, z);
        if (tank != null && fluid != null) {
            tank.tank.setCapacity(((BlockFluidTank) dst).capacity);
            tank.tank.setFluid(fluid);
            tank.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }
}
