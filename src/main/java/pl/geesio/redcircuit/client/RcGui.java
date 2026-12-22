package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;


/**
 * Elementy okien z jednej tekstury (textures/gui/widgets.png, baza 128x64).
 * Paczki zasobów mogą podać ją w wyższej rozdzielczości (2x, 4x, 32x) - UV są względne.
 */
public final class RcGui {
    public static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath("redcircuit", "textures/gui/widgets.png");
    private static final int TW = 128, TH = 64;

    private RcGui() {
    }

    /** Wycinek atlasu (u, v, uw, vh) rozciągnięty na prostokąt (x, y, w, h). */
    public static void draw(GuiGraphics g, int x, int y, int w, int h, int u, int v, int uw, int vh) {
        if (w <= 0 || h <= 0) return;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();   // ikony pustych slotów są półprzezroczyste
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(TEX, x, y, w, h, (float) u, (float) v, uw, vh, TW, TH);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    /** 9-slice: kwadrat s x s w atlasie z ramką b. */
    private static void nine(GuiGraphics g, int x, int y, int w, int h, int u, int v, int s, int b) {
        int m = s - 2 * b, iw = w - 2 * b, ih = h - 2 * b;
        draw(g, x, y, b, b, u, v, b, b);
        draw(g, x + w - b, y, b, b, u + s - b, v, b, b);
        draw(g, x, y + h - b, b, b, u, v + s - b, b, b);
        draw(g, x + w - b, y + h - b, b, b, u + s - b, v + s - b, b, b);
        draw(g, x + b, y, iw, b, u + b, v, m, b);
        draw(g, x + b, y + h - b, iw, b, u + b, v + s - b, m, b);
        draw(g, x, y + b, b, ih, u, v + b, b, m);
        draw(g, x + w - b, y + b, b, ih, u + s - b, v + b, b, m);
        draw(g, x + b, y + b, iw, ih, u + b, v + b, m, m);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        nine(g, x, y, w, h, 0, 0, 16, 4);
    }

    public static void darkPanel(GuiGraphics g, int x, int y, int w, int h) {
        nine(g, x, y, w, h, 16, 0, 16, 2);
    }

    public static void slot(GuiGraphics g, int sx, int sy, int size) {
        if (size >= 26) draw(g, sx, sy, 26, 26, 50, 0, 26, 26);
        else draw(g, sx, sy, 18, 18, 32, 0, 18, 18);
    }

    /** Ramka paska (x, y, w, h = wnętrze). */
    public static void bar(GuiGraphics g, int x, int y, int w, int h) {
        nine(g, x - 1, y - 1, w + 2, h + 2, 76, 0, 8, 2);
    }

    /** Wypełnienie paska energii od dołu (fill pikseli). */
    public static void energy(GuiGraphics g, int x, int y, int w, int h, int fill) {
        if (fill <= 0) return;
        fill = Math.min(fill, h);
        draw(g, x, y + h - fill, w, fill, 84, 0, 8, 8);
    }

    /** Strzałka postępu 24x16, p = 0..24 pikseli wypełnienia. */
    public static void arrow(GuiGraphics g, int x, int y, int p) {
        draw(g, x, y, 24, 16, 0, 26, 24, 16);
        p = Math.min(24, p);
        if (p > 0) draw(g, x, y, p, 16, 24, 26, p, 16);
    }

    /** Płomień 14x14, h = 0..14 pikseli od dołu. */
    public static void flame(GuiGraphics g, int x, int y, int h) {
        draw(g, x, y, 14, 14, 48, 26, 14, 14);
        h = Math.min(14, h);
        if (h > 0) draw(g, x, y + 14 - h, 14, h, 62, 26 + 14 - h, 14, h);
    }

    public static void batteryIcon(GuiGraphics g, int x, int y) {
        draw(g, x, y, 16, 16, 76, 26, 16, 16);
    }

    public static void bucketIcon(GuiGraphics g, int x, int y, boolean full) {
        draw(g, x, y, 16, 16, full ? 108 : 92, 26, 16, 16);
    }

    public static void bolt(GuiGraphics g, int x, int y) {
        draw(g, x, y, 8, 12, 0, 42, 8, 12);
    }

    public static void crusher(GuiGraphics g, int x, int y) {
        draw(g, x, y, 16, 5, 8, 42, 16, 5);
    }

    public static void saw(GuiGraphics g, int x, int y) {
        draw(g, x, y, 11, 11, 24, 42, 11, 11);
    }
}
