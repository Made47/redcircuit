package pl.geesio.redcircuit.fluid;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidContainerRegistry;

/** Okno zbiornika: dwa sloty na wiadra (jak w akumulatorze) + ekwipunek gracza. */
public class ContainerFluidTank extends Container {
    public static final int SLOT_X = 44, DRAIN_Y = 17, FILL_Y = 53;
    private final TileFluidTank te;

    public ContainerFluidTank(InventoryPlayer inv, TileFluidTank te) {
        this.te = te;
        addSlotToContainer(slot(TileFluidTank.DRAIN, SLOT_X, DRAIN_Y));
        addSlotToContainer(slot(TileFluidTank.FILL, SLOT_X, FILL_Y));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(inv, col, 8 + col * 18, 142));
    }

    private Slot slot(int index, int x, int y) {
        return new Slot(te, index, x, y) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return te.isItemValidForSlot(index, stack);
            }

            @Override
            public int getSlotStackLimit() {
                return 1;
            }
        };
    }

    public TileFluidTank tile() {
        return te;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return te.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!mergeItemStack(stack, 2, inventorySlots.size(), true)) return null;
        } else {
            int first = FluidContainerRegistry.isEmptyContainer(stack) ? TileFluidTank.DRAIN : TileFluidTank.FILL;
            if (!te.isItemValidForSlot(first, stack)) return null;
            Slot target = (Slot) inventorySlots.get(first);
            if (target.getHasStack()) return null;
            target.putStack(stack.splitStack(1));
        }
        if (stack.stackSize <= 0) slot.putStack(null);
        else slot.onSlotChanged();
        if (stack.stackSize == copy.stackSize) return null;
        slot.onPickupFromSlot(player, stack);
        return copy;
    }
}
