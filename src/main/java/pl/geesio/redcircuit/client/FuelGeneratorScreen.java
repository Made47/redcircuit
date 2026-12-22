package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import pl.geesio.redcircuit.energy.FuelGeneratorMenu;

/** Ekran generatora na paliwo stałe: slot paliwa, płomień (pozostały czas) i pasek energii. */
public class FuelGeneratorScreen extends AbstractContainerScreen<FuelGeneratorMenu> {
    private static final int BG = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, DARK = 0xFF555555, SLOT = 0xFF8B8B8B;
    private static final int BAR_X = 120, BAR_Y = 17, BAR_W = 16, BAR_H = 52;
    private static final int FLAME_X = 81, FLAME_Y = 33, FLAME = 14;

    public FuelGeneratorScreen(FuelGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        RcGui.panel(g, x, y, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            RcGui.slot(g, sx, sy, 18);
        }

        // Płomień: tło (zgaszony) i wypełnienie od dołu wg pozostałego czasu spalania
        int fx = x + FLAME_X, fy = y + FLAME_Y;
        int h = Math.round(menu.getBurnFraction() * FLAME);
        RcGui.flame(g, fx, fy, h);

        RcGui.bar(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H);
        int eh = (int) ((long) menu.getEnergy() * BAR_H / Math.max(1, menu.getMaxEnergy()));
        RcGui.energy(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H, eh);
    }

    /** Prosty płomień z prostokątów (szerszy u dołu, węższy u góry). */
    private static void drawFlame(GuiGraphicsExtractor g, int x, int y, int size, int color) {
        for (int row = 0; row < size; row++) {
            float t = row / (float) (size - 1);              // 0 = góra, 1 = dół
            int half = Math.max(1, Math.round((size / 2f) * (0.25f + 0.75f * (float) Math.sin(t * Math.PI * 0.62))));
            int cx = x + size / 2;
            g.fill(cx - half, y + row, cx + half, y + row + 1, color);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        g.text(font, Component.translatable("gui.redcircuit.generating", menu.getRate()), 8, 22, 0xFF404040, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        if (rx >= BAR_X && rx < BAR_X + BAR_W && ry >= BAR_Y && ry < BAR_Y + BAR_H) {
            g.setTooltipForNextFrame(font, Component.translatable("message.redcircuit.energy", menu.getEnergy(), menu.getMaxEnergy()), mouseX, mouseY);
        }
    }
}
