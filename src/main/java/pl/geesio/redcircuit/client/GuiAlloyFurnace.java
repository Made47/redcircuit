package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;
import pl.geesio.redcircuit.alloy.ContainerAlloyFurnace;
import pl.geesio.redcircuit.alloy.TileAlloyFurnace;

/** Ekran pieca do stopów - tło rysowane w kodzie (bez pliku tekstury), jak w wersji 1.21. */
public class GuiAlloyFurnace extends GuiContainer {
    private static final int BG = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, DARK = 0xFF555555, SLOT = 0xFF8B8B8B;
    private static final int BAR_X = 9, BAR_Y = 36, BAR_W = 14, BAR_H = 14;
    private static final int EBAR_X = 10, EBAR_Y = 17, EBAR_W = 12, EBAR_H = 32;

    private final TileAlloyFurnace furnace;

    public GuiAlloyFurnace(InventoryPlayer inv, TileAlloyFurnace furnace) {
        super(new ContainerAlloyFurnace(inv, furnace));
        this.furnace = furnace;
        xSize = 176;
        ySize = 166;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(furnace.getInventoryName());
        fontRendererObj.drawString(title, (xSize - fontRendererObj.getStringWidth(title)) / 2, 6, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, ySize - 96 + 2, 0x404040);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        int rx = mouseX - guiLeft, ry = mouseY - guiTop;
        if (furnace.electric && rx >= EBAR_X && rx < EBAR_X + EBAR_W && ry >= EBAR_Y && ry < EBAR_Y + EBAR_H) {
            drawHoveringText(java.util.Collections.singletonList(StatCollector.translateToLocalFormatted("message.redcircuit.energy",
                    furnace.clientEnergy, TileAlloyFurnace.ENERGY_CAPACITY)), mouseX, mouseY, fontRendererObj);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        RcGui.panel(x, y, xSize, ySize);

        for (Object o : inventorySlots.inventorySlots) {
            Slot slot = (Slot) o;
            boolean big = slot.xDisplayPosition == ContainerAlloyFurnace.OUT_X && slot.yDisplayPosition == ContainerAlloyFurnace.OUT_Y;
            int sx = x + slot.xDisplayPosition - (big ? 5 : 1), sy = y + slot.yDisplayPosition - (big ? 5 : 1);
            int size = big ? 26 : 18;
            RcGui.slot(sx, sy, size);
        }

        if (furnace.electric) {
            // Pasek energii nad slotem baterii
            RcGui.bar(x + EBAR_X, y + EBAR_Y, EBAR_W, EBAR_H);
            int eh = (int) ((long) furnace.clientEnergy * EBAR_H / TileAlloyFurnace.ENERGY_CAPACITY);
            RcGui.energy(x + EBAR_X, y + EBAR_Y, EBAR_W, EBAR_H, eh);
            if (furnace.getStackInSlot(TileAlloyFurnace.FUEL) == null) {
                GuiEnergyMachine.drawBatteryIcon(x + ContainerAlloyFurnace.FUEL_X, y + ContainerAlloyFurnace.FUEL_Y);
            }
        } else {
        // Płomień: wysokość = pozostałe paliwo
                int h = (int) ((long) furnace.burnTime * BAR_H / Math.max(1, furnace.burnTotal));
        RcGui.flame(x + BAR_X, y + BAR_Y, furnace.burnTime > 0 ? h : 0);
        }

        // Strzałka postępu
        int ax = x + 90, ay = y + 35, aw = 24;
        RcGui.arrow(ax, ay, furnace.progress * aw / Math.max(1, furnace.cookTime));
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
