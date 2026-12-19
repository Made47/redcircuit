package pl.geesio.redcircuit.platform.recipe;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Zamiennik CraftingInput z 1.21: siatka rzemiosła poza menu. */
public class CraftingInput extends SimpleContainer implements CraftingContainer {
    private final int width, height;
    private final List<ItemStack> stacks = new java.util.ArrayList<>();

    private CraftingInput(int width, int height, List<ItemStack> items) {
        super(width * height);
        this.width = width;
        this.height = height;
        for (int i = 0; i < Math.min(items.size(), width * height); i++) setItem(i, items.get(i));
        for (int i = 0; i < width * height; i++) stacks.add(getItem(i));
    }

    public static CraftingInput of(int width, int height, List<ItemStack> items) {
        return new CraftingInput(width, height, items);
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    @Override
    public List<ItemStack> getItems() {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (int i = 0; i < getContainerSize(); i++) out.add(getItem(i));
        return out;
    }

    @Override
    public void fillStackedContents(StackedContents contents) {
        for (ItemStack stack : getItems()) contents.accountSimpleStack(stack);
    }
}
