package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;
import pl.geesio.redcircuit.energy.ContainerEnergyMachine;
import pl.geesio.redcircuit.energy.GuiLayout;
import pl.geesio.redcircuit.energy.TileEnergyInv;

import java.util.Collections;

/** Okno maszyny energii - tło rysowane w kodzie (jak w wersji 1.21): sloty, pasek energii, postęp, płomień. */
public class GuiEnergyMachine extends GuiContainer {
    private static final int BG = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, DARK = 0xFF555555, SLOT = 0xFF8B8B8B;

    private final TileEnergyInv te;

    public GuiEnergyMachine(InventoryPlayer inv, TileEnergyInv te) {
        super(new ContainerEnergyMachine(inv, te));
        this.te = te;
        xSize = 176;
        ySize = 166;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(te.getInventoryName());
        fontRendererObj.drawString(title, (xSize - fontRendererObj.getStringWidth(title)) / 2, 6, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, ySize - 96 + 2, 0x404040);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        int[] b = te.layout().energyBar;
        if (b == null) return;
        int rx = mouseX - guiLeft, ry = mouseY - guiTop;
        if (rx >= b[0] && rx < b[0] + b[2] && ry >= b[1] && ry < b[1] + b[3]) {
            drawHoveringText(Collections.singletonList(StatCollector.translateToLocalFormatted("message.redcircuit.energy",
                    te.shown(TileEnergyInv.F_ENERGY), te.shown(TileEnergyInv.F_CAPACITY))), mouseX, mouseY, fontRendererObj);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        GuiLayout layout = te.layout();
        RcGui.panel(x, y, xSize, ySize);

        int machineSlots = layout.slots.size();
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = (Slot) inventorySlots.inventorySlots.get(i);
            boolean big = i < machineSlots && layout.slots.get(i).kind == GuiLayout.Kind.OUTPUT;
            int sx = x + slot.xDisplayPosition - (big ? 5 : 1), sy = y + slot.yDisplayPosition - (big ? 5 : 1);
            int size = big ? 26 : 18;
            RcGui.slot(sx, sy, size);
            if (i < machineSlots && layout.slots.get(i).kind == GuiLayout.Kind.BATTERY && !slot.getHasStack()) {
                drawBatteryIcon(x + slot.xDisplayPosition, y + slot.yDisplayPosition);
            }
        }

        if (layout.energyBar != null) {
            int[] b = layout.energyBar;
            RcGui.bar(x + b[0], y + b[1], b[2], b[3]);
            int h = (int) ((long) te.shown(TileEnergyInv.F_ENERGY) * b[3] / Math.max(1, te.shown(TileEnergyInv.F_CAPACITY)));
            RcGui.energy(x + b[0], y + b[1], b[2], b[3], h);
        }

        if (layout.flame != null) {
            int fx = x + layout.flame[0], fy = y + layout.flame[1], f = 14;
                        int burn = te.shown(TileEnergyInv.F_BURN), total = Math.max(1, te.shown(TileEnergyInv.F_BURN_TOTAL));
            int h = burn > 0 ? Math.max(1, (int) ((long) burn * f / total)) : 0;
            RcGui.flame(fx, fy, h);
        }

        if (layout.arrow != null) {
            int ax = x + layout.arrow[0], ay = y + layout.arrow[1], aw = 24;
            RcGui.arrow(ax, ay, te.shown(TileEnergyInv.F_PROGRESS) * aw / Math.max(1, te.shown(TileEnergyInv.F_MAX_PROGRESS)));
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Szary zarys baterii w pustym slocie. */
    static void drawBatteryIcon(int sx, int sy) {
        RcGui.batteryIcon(sx, sy);
    }
}
