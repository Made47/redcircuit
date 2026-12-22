package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import pl.geesio.redcircuit.alloy.AlloyFurnaceMenu;

/** Ekran pieca do stopów - tło rysowane w kodzie. */
public class AlloyFurnaceScreen extends AbstractContainerScreen<AlloyFurnaceMenu> {
    private static final int BG = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, DARK = 0xFF555555, SLOT = 0xFF8B8B8B;
    private static final int BAR_X = 9, BAR_Y = 36, BAR_W = 14, BAR_H = 14;   // płomień
    private static final int EBAR_X = 10, EBAR_Y = 17, EBAR_W = 12, EBAR_H = 32; // energia (pod nim slot baterii)

    public AlloyFurnaceScreen(AlloyFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        RcGui.panel(g, x, y, imageWidth, imageHeight);

        for (Slot slot : menu.slots) {
            boolean big = slot.x == AlloyFurnaceMenu.OUT_X && slot.y == AlloyFurnaceMenu.OUT_Y;
            int sx = x + slot.x - (big ? 5 : 1), sy = y + slot.y - (big ? 5 : 1);
            int size = big ? 26 : 18;
            RcGui.slot(g, sx, sy, size);
        }

        if (menu.isElectric()) {
            // Pasek energii
            RcGui.bar(g, x + EBAR_X, y + EBAR_Y, EBAR_W, EBAR_H);
            int h = (int) ((long) menu.power() * EBAR_H / Math.max(1, menu.powerMax()));
            RcGui.energy(g, x + EBAR_X, y + EBAR_Y, EBAR_W, EBAR_H, h);
            if (!menu.getSlot(10).hasItem()) {
                ElectricFurnaceScreen.drawBatteryIcon(g, x + AlloyFurnaceMenu.FUEL_X, y + AlloyFurnaceMenu.FUEL_Y);
            }
        } else {
            // Płomień: wysokość = pozostałe paliwo
            int h = (int) ((long) menu.power() * BAR_H / Math.max(1, menu.powerMax()));
            RcGui.flame(g, x + BAR_X, y + BAR_Y, h);
        }

        // Strzałka postępu
        int ax = x + 90, ay = y + 35, aw = 24;
        RcGui.arrow(g, ax, ay, menu.progress() * aw / Math.max(1, menu.cookTime()));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        if (menu.isElectric()) {
            int rx = mouseX - leftPos, ry = mouseY - topPos;
            if (rx >= EBAR_X && rx < EBAR_X + EBAR_W && ry >= EBAR_Y && ry < EBAR_Y + EBAR_H) {
                g.setTooltipForNextFrame(font, Component.translatable("message.redcircuit.energy", menu.power(), menu.powerMax()), mouseX, mouseY);
            }
        }
    }
}
