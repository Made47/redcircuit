package pl.geesio.redcircuit.platform.recipe;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** Zamiennik SingleRecipeInput z 1.21: jednoslotowe wejście receptury. */
public class SingleRecipeInput extends SimpleContainer {
    public SingleRecipeInput(ItemStack stack) {
        super(stack);
    }

    public ItemStack item() {
        return getItem(0);
    }

    public int size() {
        return getContainerSize();
    }
}
