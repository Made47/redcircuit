package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;
import pl.geesio.redcircuit.fluid.ContainerFluidTank;
import pl.geesio.redcircuit.fluid.TileFluidTank;

import java.util.Collections;

/** Okno zbiornika w stylu akumulatora: sloty na wiadra, strzałki i wskaźnik cieczy. */
public class GuiFluidTank extends GuiContainer {
    private static final int BG = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, DARK = 0xFF555555, SLOT = 0xFF8B8B8B;
    private static final int BAR_X = 80, BAR_Y = 17, BAR_W = 20, BAR_H = 52;
    private final TileFluidTank te;

    public GuiFluidTank(InventoryPlayer inv, TileFluidTank te) {
        super(new ContainerFluidTank(inv, te));
        this.te = te;
        xSize = 176;
        ySize = 166;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(te.getInventoryName());
        fontRendererObj.drawString(title, (xSize - fontRendererObj.getStringWidth(title)) / 2, 6, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, ySize - 96 + 2, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("gui.redcircuit.tank.to_bucket"), 104, 21, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("gui.redcircuit.tank.to_tank"), 104, 57, 0x404040);
        fontRendererObj.drawString(fmt(te.tank.getFluidAmount()) + " mB", 104, 39, 0x2A5FD0);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        int rx = mouseX - guiLeft, ry = mouseY - guiTop;
        if (rx >= BAR_X && rx < BAR_X + BAR_W && ry >= BAR_Y && ry < BAR_Y + BAR_H) {
            FluidStack fs = te.tank.getFluid();
            String name = fs == null || fs.amount <= 0 ? StatCollector.translateToLocal("message.redcircuit.pump_empty") : fs.getLocalizedName();
            drawHoveringText(Collections.singletonList(StatCollector.translateToLocalFormatted("message.redcircuit.pipe",
                    name, fmt(te.tank.getFluidAmount()), fmt(te.tank.getCapacity()))), mouseX, mouseY, fontRendererObj);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        drawRect(x, y, x + xSize, y + ySize, 0xFF000000);
        drawRect(x + 1, y + 1, x + xSize - 1, y + ySize - 1, LIGHT);
        drawRect(x + 3, y + 3, x + xSize - 1, y + ySize - 1, DARK);
        drawRect(x + 3, y + 3, x + xSize - 3, y + ySize - 3, BG);
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = (Slot) inventorySlots.inventorySlots.get(i);
            int sx = x + slot.xDisplayPosition - 1, sy = y + slot.yDisplayPosition - 1;
            drawRect(sx, sy, sx + 18, sy + 18, DARK);
            drawRect(sx + 1, sy + 1, sx + 18, sy + 18, LIGHT);
            drawRect(sx + 1, sy + 1, sx + 17, sy + 17, SLOT);
            if (i < 2 && !slot.getHasStack()) drawBucketIcon(x + slot.xDisplayPosition, y + slot.yDisplayPosition, i == 1);
        }
        arrow(x + 64, y + 21, false);
        arrow(x + 64, y + 57, true);
        drawRect(x + BAR_X - 1, y + BAR_Y - 1, x + BAR_X + BAR_W + 1, y + BAR_Y + BAR_H + 1, 0xFF373737);
        drawRect(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_W, y + BAR_Y + BAR_H, 0xFF1A1A2E);
        FluidStack fs = te.tank.getFluid();
        int amount = te.tank.getFluidAmount(), cap = Math.max(1, te.tank.getCapacity());
        int h = amount <= 0 ? 0 : Math.max(1, (int) ((long) amount * BAR_H / cap));
        if (h > 0 && fs != null && fs.getFluid() != null) drawFluid(fs, x + BAR_X, y + BAR_Y + BAR_H - h, BAR_W, h);
        for (int i = 1; i < 4; i++) {
            int ly = y + BAR_Y + BAR_H - i * BAR_H / 4;
            drawRect(x + BAR_X, ly, x + BAR_X + (i == 2 ? 8 : 4), ly + 1, 0xFF8B8B8B);
        }
    }

    private void arrow(int ax, int ay, boolean right) {
        int c = 0xFF555555;
        drawRect(ax + 3, ay + 3, ax + 11, ay + 5, c);
        for (int i = 0; i < 4; i++) {
            int px = right ? ax + 11 + i : ax + 3 - i;
            drawRect(px, ay + i, px + 1, ay + 8 - i, c);
        }
    }

    private void drawBucketIcon(int sx, int sy, boolean full) {
        int c = 0x60000000;
        drawRect(sx + 4, sy + 2, sx + 12, sy + 3, c);
        drawRect(sx + 3, sy + 3, sx + 4, sy + 5, c);
        drawRect(sx + 12, sy + 3, sx + 13, sy + 5, c);
        drawRect(sx + 2, sy + 5, sx + 14, sy + 7, c);
        drawRect(sx + 3, sy + 7, sx + 13, sy + 12, c);
        drawRect(sx + 4, sy + 12, sx + 12, sy + 14, c);
        if (full) drawRect(sx + 4, sy + 6, sx + 12, sy + 8, 0x503F76E4);
        drawRect(sx + 5, sy + 8, sx + 6, sy + 12, 0x30FFFFFF);
    }

    /** Ciecz kafelkami 16x16 od dołu (górne kafelki przycięte). */
    private void drawFluid(FluidStack fs, int x, int y, int w, int h) {
        IIcon icon = fs.getFluid().getStillIcon();
        if (icon == null) icon = fs.getFluid().getIcon(fs);
        if (icon == null) return;
        int color = fs.getFluid().getColor(fs);
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F, 1F);
        Tessellator tes = Tessellator.instance;
        tes.startDrawingQuads();
        for (int ty = y + h; ty > y; ty -= 16) {
            int th = Math.min(16, ty - y);
            for (int tx = x; tx < x + w; tx += 16) {
                int tw = Math.min(16, x + w - tx);
                double u0 = icon.getMinU(), u1 = icon.getInterpolatedU(tw);
                double v0 = icon.getInterpolatedV(16 - th), v1 = icon.getMaxV();
                tes.addVertexWithUV(tx, ty, zLevel, u0, v1);
                tes.addVertexWithUV(tx + tw, ty, zLevel, u1, v1);
                tes.addVertexWithUV(tx + tw, ty - th, zLevel, u1, v0);
                tes.addVertexWithUV(tx, ty - th, zLevel, u0, v0);
            }
        }
        tes.draw();
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    private static String fmt(long v) {
        String s = Long.toString(v);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) b.append(' ');
            b.append(s.charAt(i));
        }
        return b.toString();
    }
}
