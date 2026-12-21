package pl.geesio.redcircuit.client;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;
import pl.geesio.redcircuit.fluid.TileFluidPipe;
import pl.geesio.redcircuit.fluid.BlockFluidPipe;
import net.minecraftforge.common.util.ForgeDirection;

/** Rysuje ciecz w przezroczystej rurze (środek i ramiona do połączeń, poziom zależny od wypełnienia). */
public class RenderFluidPipe extends TileEntitySpecialRenderer {
    private static final double A = 5.5 / 16, B = 10.5 / 16;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTick) {
        if (!(te instanceof TileFluidPipe pipe)) return;
        FluidStack fs = pipe.tank.getFluid();
        if (fs == null || fs.amount <= 0 || fs.getFluid() == null) return;
        IIcon icon = fs.getFluid().getStillIcon();
        if (icon == null) icon = fs.getFluid().getIcon(fs);
        if (icon == null) return;
        int color = fs.getFluid().getColor(fs);
        boolean[] c = new boolean[6];
        for (int s = 0; s < 6; s++) c[s] = BlockFluidPipe.connects(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord, ForgeDirection.getOrientation(s));
        boolean vertical = c[0] || c[1];
        double top = vertical ? B : A + (B - A) * Math.max(0.1, Math.min(1, pipe.fill()));

        bindTexture(TextureMap.locationBlocksTexture);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        boolean glow = fs.getFluid().getLuminosity(fs) > 0;
        if (glow) GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F, 1F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        if (glow) t.setBrightness(0xF000F0);
        int skip = 0;
        for (int s = 0; s < 6; s++) if (c[s]) skip |= 1 << s;
        box(t, icon, A, A, A, B, top, B, skip);
        for (int s = 0; s < 6; s++) {
            if (!c[s]) continue;
            int sk = (1 << s) | (1 << (s ^ 1));
            double h = s < 2 ? B : top;
            switch (s) {
                case 0 -> box(t, icon, A, 0, A, B, A, B, sk);
                case 1 -> box(t, icon, A, B, A, B, 1, B, sk);
                case 2 -> box(t, icon, A, A, 0, B, h, A, sk);
                case 3 -> box(t, icon, A, A, B, B, h, 1, sk);
                case 4 -> box(t, icon, 0, A, A, A, h, B, sk);
                default -> box(t, icon, B, A, A, 1, h, B, sk);
            }
        }
        t.draw();
        if (glow) GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    /** Prostopadłościan; bit s w skip pomija ścianę strony s (ForgeDirection). UV wg położenia. */
    private static void box(Tessellator t, IIcon i, double x0, double y0, double z0, double x1, double y1, double z1, int skip) {
        if ((skip & 2) == 0) {
            t.setNormal(0, 1, 0);
            t.addVertexWithUV(x0, y1, z0, i.getInterpolatedU(x0 * 16), i.getInterpolatedV(z0 * 16));
            t.addVertexWithUV(x0, y1, z1, i.getInterpolatedU(x0 * 16), i.getInterpolatedV(z1 * 16));
            t.addVertexWithUV(x1, y1, z1, i.getInterpolatedU(x1 * 16), i.getInterpolatedV(z1 * 16));
            t.addVertexWithUV(x1, y1, z0, i.getInterpolatedU(x1 * 16), i.getInterpolatedV(z0 * 16));
        }
        if ((skip & 1) == 0) {
            t.setNormal(0, -1, 0);
            t.addVertexWithUV(x0, y0, z1, i.getInterpolatedU(x0 * 16), i.getInterpolatedV(z1 * 16));
            t.addVertexWithUV(x0, y0, z0, i.getInterpolatedU(x0 * 16), i.getInterpolatedV(z0 * 16));
            t.addVertexWithUV(x1, y0, z0, i.getInterpolatedU(x1 * 16), i.getInterpolatedV(z0 * 16));
            t.addVertexWithUV(x1, y0, z1, i.getInterpolatedU(x1 * 16), i.getInterpolatedV(z1 * 16));
        }
        double va = i.getInterpolatedV(16 - y1 * 16), vb = i.getInterpolatedV(16 - y0 * 16);
        if ((skip & 4) == 0) {
            t.setNormal(0, 0, -1);
            t.addVertexWithUV(x1, y1, z0, i.getInterpolatedU(x1 * 16), va);
            t.addVertexWithUV(x1, y0, z0, i.getInterpolatedU(x1 * 16), vb);
            t.addVertexWithUV(x0, y0, z0, i.getInterpolatedU(x0 * 16), vb);
            t.addVertexWithUV(x0, y1, z0, i.getInterpolatedU(x0 * 16), va);
        }
        if ((skip & 8) == 0) {
            t.setNormal(0, 0, 1);
            t.addVertexWithUV(x0, y1, z1, i.getInterpolatedU(x0 * 16), va);
            t.addVertexWithUV(x0, y0, z1, i.getInterpolatedU(x0 * 16), vb);
            t.addVertexWithUV(x1, y0, z1, i.getInterpolatedU(x1 * 16), vb);
            t.addVertexWithUV(x1, y1, z1, i.getInterpolatedU(x1 * 16), va);
        }
        if ((skip & 16) == 0) {
            t.setNormal(-1, 0, 0);
            t.addVertexWithUV(x0, y1, z0, i.getInterpolatedU(z0 * 16), va);
            t.addVertexWithUV(x0, y0, z0, i.getInterpolatedU(z0 * 16), vb);
            t.addVertexWithUV(x0, y0, z1, i.getInterpolatedU(z1 * 16), vb);
            t.addVertexWithUV(x0, y1, z1, i.getInterpolatedU(z1 * 16), va);
        }
        if ((skip & 32) == 0) {
            t.setNormal(1, 0, 0);
            t.addVertexWithUV(x1, y1, z1, i.getInterpolatedU(z1 * 16), va);
            t.addVertexWithUV(x1, y0, z1, i.getInterpolatedU(z1 * 16), vb);
            t.addVertexWithUV(x1, y0, z0, i.getInterpolatedU(z0 * 16), vb);
            t.addVertexWithUV(x1, y1, z0, i.getInterpolatedU(z0 * 16), va);
        }
    }
}
