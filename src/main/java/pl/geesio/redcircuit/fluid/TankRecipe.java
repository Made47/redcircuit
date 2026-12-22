package pl.geesio.redcircuit.fluid;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** Receptura wyższego zbiornika: ciecz z użytego zbiornika przechodzi do nowego. */
public class TankRecipe extends ShapedOreRecipe {
    public TankRecipe(ItemStack result, Object... recipe) {
        super(result, recipe);
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack out = super.getCraftingResult(inv);
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack in = inv.getStackInSlot(i);
            if (in != null && in.getItem() instanceof ItemBlockFluidTank && in.hasTagCompound()) {
                out.setTagCompound((NBTTagCompound) in.getTagCompound().copy());
            }
        }
        return out;
    }
}
