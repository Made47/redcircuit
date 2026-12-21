package pl.geesio.redcircuit.client;

import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;
import pl.geesio.redcircuit.fluid.TileFluidTank;

import java.util.ArrayList;
import java.util.List;

/** Okno zbiornika na ciecz (PPM pustą ręką): wskaźnik z cieczą, nazwa, ilość i wypełnienie. */
public class GuiFluidTank extends GuiScreen {
    private static final int W = 210, H = 96;
    private static final int GX = 12, GY = 24, GW = 34, GH = 62;
    private static final int TX = 58;
    private final int bx, by, bz;

    public GuiFluidTank(int x, int y, int z) {
        bx = x;
        by = y;
        bz = z;
    }

    private TileFluidTank tank() {
        if (mc.theWorld == null || mc.thePlayer == null) return null;
        if (mc.thePlayer.getDistanceSq(bx + 0.5, by + 0.5, bz + 0.5) > 64) return null;
        TileEntity te = mc.theWorld.getTileEntity(bx, by, bz);
        return te instanceof TileFluidTank t ? t : null;
    }

    private static String name(FluidStack fs) {
        return fs == null || fs.amount <= 0 ? StatCollector.translateToLocal("message.redcircuit.pump_empty") : fs.getLocalizedName();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        TileFluidTank t = tank();
        if (t == null) {
            mc.displayGuiScreen(null);
            return;
        }
        drawDefaultBackground();
        int x = (width - W) / 2, y = (height - H) / 2;
        drawRect(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF000000);
        drawRect(x, y, x + W, y + H, 0xFF3A3B41);
        drawRect(x, y, x + W, y + 1, 0xFF5A5C64);
        drawRect(x, y + 17, x + W, y + 19, 0xFF2F8FD8);
        int[][] rivets = {{4, 4}, {W - 6, 4}, {4, H - 6}, {W - 6, H - 6}};
        for (int[] r : rivets) drawRect(x + r[0], y + r[1], x + r[0] + 2, y + r[1] + 2, 0xFF6E7079);
        Block block = mc.theWorld.getBlock(bx, by, bz);
        drawCenteredString(fontRendererObj, block.getLocalizedName(), x + W / 2, y + 6, 0xFFFFFF);

        FluidStack fs = t.tank.getFluid();
        long cap = t.tank.getCapacity();
        long amount = fs == null ? 0 : fs.amount;
        int gx = x + GX, gy = y + GY;
        drawRect(gx - 2, gy - 2, gx + GW + 2, gy + GH + 2, 0xFF1C1D21);
        drawRect(gx - 1, gy - 1, gx + GW + 1, gy + GH + 1, 0xFF8C6A2E);
        drawRect(gx, gy, gx + GW, gy + GH, 0xFF15161A);
        int h = amount <= 0 ? 0 : (int) Math.max(1, amount * GH / Math.max(1, cap));
        int color = 0x2F8FD8;
        if (h > 0 && fs.getFluid() != null) color = drawFluid(fs, gx, gy + GH - h, GW, h);
        for (int i = 1; i < 8; i++) {
            int ly = gy + GH - i * GH / 8;
            drawRect(gx, ly, gx + (i % 2 == 0 ? 10 : 5), ly + 1, 0xC0D8DCE4);
        }
        drawRect(gx + GW - 5, gy + 2, gx + GW - 3, gy + GH - 2, 0x30FFFFFF);

        int tx = x + TX;
        fontRendererObj.drawString(name(fs), tx, y + 26, 0xFFFFFF);
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.redcircuit.tank.amount", fmt(amount), fmt(cap)), tx, y + 40, 0xC8CBD2);
        String buckets = fmt(amount / 1000) + (amount % 1000 >= 100 ? "," + (amount % 1000) / 100 : "");
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.redcircuit.tank.buckets", buckets), tx, y + 52, 0xC8CBD2);
        long pct = cap <= 0 ? 0 : amount * 100 / cap;
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.redcircuit.tank.fill", pct), tx, y + 64, 0xC8CBD2);
        int bw = W - TX - 12;
        drawRect(tx, y + 75, tx + bw, y + 80, 0xFF15161A);
        int fw = (int) (amount * bw / Math.max(1, cap));
        if (fw > 0) drawRect(tx, y + 75, tx + fw, y + 80, 0xFF000000 | color);
        fontRendererObj.drawString(StatCollector.translateToLocal("gui.redcircuit.tank.hint"), tx, y + 84, 0x8E929B);

        super.drawScreen(mouseX, mouseY, partialTicks);
        if (mouseX >= gx && mouseX < gx + GW && mouseY >= gy && mouseY < gy + GH) {
            List<String> tip = new ArrayList<>();
            tip.add(name(fs));
            tip.add(StatCollector.translateToLocalFormatted("gui.redcircuit.tank.amount", fmt(amount), fmt(cap)));
            drawHoveringText(tip, mouseX, mouseY, fontRendererObj);
        }
    }

    /** Ciecz kafelkami 16x16 od dołu (górny kafelek przycięty). Zwraca kolor cieczy. */
    private int drawFluid(FluidStack fs, int x, int y, int w, int h) {
        IIcon icon = fs.getFluid().getStillIcon();
        if (icon == null) icon = fs.getFluid().getIcon(fs);
        int color = fs.getFluid().getColor(fs) & 0xFFFFFF;
        if (icon == null) return color;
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
        return color;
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

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
