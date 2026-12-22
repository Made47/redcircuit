package pl.geesio.redcircuit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Elementy okien z jednej tekstury (textures/gui/widgets.png, baza 128x64).
 * Paczki zasobów mogą podać ją w wyższej rozdzielczości (2x, 4x, 32x) - UV są względne.
 */
public final class RcGui {
    public static final ResourceLocation TEX = new ResourceLocation("redcircuit", "textures/gui/widgets.png");
    private static final float TW = 128f, TH = 64f;

    private RcGui() {
    }

    public static void draw(int x, int y, int w, int h, int u, int v, int uw, int vh) {
        if (w <= 0 || h <= 0) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEX);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        float u0 = u / TW, u1 = (u + uw) / TW, v0 = v / TH, v1 = (v + vh) / TH;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + h, 0, u0, v1);
        t.addVertexWithUV(x + w, y + h, 0, u1, v1);
        t.addVertexWithUV(x + w, y, 0, u1, v0);
        t.addVertexWithUV(x, y, 0, u0, v0);
        t.draw();
        GL11.glDisable(GL11.GL_BLEND);
    }

    private static void nine(int x, int y, int w, int h, int u, int v, int s, int b) {
        int m = s - 2 * b, iw = w - 2 * b, ih = h - 2 * b;
        draw(x, y, b, b, u, v, b, b);
        draw(x + w - b, y, b, b, u + s - b, v, b, b);
        draw(x, y + h - b, b, b, u, v + s - b, b, b);
        draw(x + w - b, y + h - b, b, b, u + s - b, v + s - b, b, b);
        draw(x + b, y, iw, b, u + b, v, m, b);
        draw(x + b, y + h - b, iw, b, u + b, v + s - b, m, b);
        draw(x, y + b, b, ih, u, v + b, b, m);
        draw(x + w - b, y + b, b, ih, u + s - b, v + b, b, m);
        draw(x + b, y + b, iw, ih, u + b, v + b, m, m);
    }

    public static void panel(int x, int y, int w, int h) { nine(x, y, w, h, 0, 0, 16, 4); }

    public static void darkPanel(int x, int y, int w, int h) { nine(x, y, w, h, 16, 0, 16, 2); }

    public static void slot(int sx, int sy, int size) {
        if (size >= 26) draw(sx, sy, 26, 26, 50, 0, 26, 26);
        else draw(sx, sy, 18, 18, 32, 0, 18, 18);
    }

    public static void bar(int x, int y, int w, int h) { nine(x - 1, y - 1, w + 2, h + 2, 76, 0, 8, 2); }

    public static void energy(int x, int y, int w, int h, int fill) {
        if (fill <= 0) return;
        fill = Math.min(fill, h);
        draw(x, y + h - fill, w, fill, 84, 0, 8, 8);
    }

    public static void arrow(int x, int y, int p) {
        draw(x, y, 24, 16, 0, 26, 24, 16);
        p = Math.min(24, p);
        if (p > 0) draw(x, y, p, 16, 24, 26, p, 16);
    }

    public static void flame(int x, int y, int h) {
        draw(x, y, 14, 14, 48, 26, 14, 14);
        h = Math.min(14, h);
        if (h > 0) draw(x, y + 14 - h, 14, h, 62, 26 + 14 - h, 14, h);
    }

    public static void batteryIcon(int x, int y) { draw(x, y, 16, 16, 76, 26, 16, 16); }

    public static void bucketIcon(int x, int y, boolean full) { draw(x, y, 16, 16, full ? 108 : 92, 26, 16, 16); }
}
