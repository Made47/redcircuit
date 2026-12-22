package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import pl.geesio.redcircuit.energy.ChargerMenu;

/** Ekran ładowarki: 4 sloty i pasek energii. */
public class ChargerScreen extends AbstractContainerScreen<ChargerMenu> {
    private static final int BG = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, DARK = 0xFF555555, SLOT = 0xFF8B8B8B;
    private static final int BAR_X = 120, BAR_Y = 17, BAR_W = 16, BAR_H = 52;

    public ChargerScreen(ChargerMenu menu, Inventory inventory, Component title) {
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
        for (int i = 0; i < 4; i++) {
            if (!menu.getSlot(i).hasItem()) {
                ElectricFurnaceScreen.drawBatteryIcon(g, x + menu.getSlot(i).x, y + menu.getSlot(i).y);
            }
        }
        // błyskawica nad slotami
        int bx = x + 64, by = y + 18;
        RcGui.bolt(g, bx, by);

        RcGui.bar(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H);
        int h = (int) ((long) menu.getEnergy() * BAR_H / Math.max(1, menu.getMaxEnergy()));
        RcGui.energy(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H, h);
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
