package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import pl.geesio.redcircuit.energy.ElectricFurnaceMenu;

public class ElectricFurnaceScreen extends AbstractContainerScreen<ElectricFurnaceMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/container/furnace.png");

    private static final int BAR_X = 32, BAR_Y = 17, BAR_W = 12, BAR_H = 52;

    public ElectricFurnaceScreen(ElectricFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        RcGui.panel(g, x, y, imageWidth, imageHeight);
        for (net.minecraft.world.inventory.Slot s : menu.slots) RcGui.slot(g, x + s.x - 1, y + s.y - 1, 18);

        // Zakryj płomień; slot paliwa z tła służy teraz jako slot baterii.
        if (!menu.getSlot(2).hasItem()) drawBatteryIcon(g, x + 56, y + 53);
        RcGui.bar(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H);
        int max = Math.max(1, menu.getMaxEnergy());
        int h = (int) ((long) menu.getEnergy() * BAR_H / max);
        RcGui.energy(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H, h);

        // Postęp przetapiania - pasek pod strzałką.
        int maxP = Math.max(1, menu.getMaxProgress());
        int w = menu.getProgress() * 22 / maxP;
        RcGui.arrow(g, x + 79, y + 34, w * 24 / 22);
    }

    /** Szary zarys baterii w pustym slocie. */
    static void drawBatteryIcon(GuiGraphics g, int sx, int sy) {
        RcGui.batteryIcon(g, sx, sy);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);   // w 1.20.1 gra nie rysuje tła sama
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        if (rx >= BAR_X && rx < BAR_X + BAR_W && ry >= BAR_Y && ry < BAR_Y + BAR_H) {
            g.renderTooltip(font, Component.translatable("message.redcircuit.energy",
                    menu.getEnergy(), menu.getMaxEnergy()), mouseX, mouseY);
        }
    }
}
