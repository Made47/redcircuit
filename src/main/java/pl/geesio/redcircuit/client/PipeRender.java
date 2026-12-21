package pl.geesio.redcircuit.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

/**
 * Rysowanie rur bez ścian wewnątrz: ramiona bez ścian czołowych, a środek tylko od stron,
 * w które nic nie jest podłączone. Dzięki temu w przezroczystych rurach nie widać przegródek.
 */
public final class PipeRender {
    private static final float[] SHADE = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};

    private PipeRender() {}

    /** Krawędzie tekstury (wiersz 5, wiersz 10, kolumna 5, kolumna 10) -> strona świata, wg UV RenderBlocks. */
    private static final int[][] EDGES = {
            {2, 3, 4, 5}, {2, 3, 4, 5}, {1, 0, 5, 4}, {1, 0, 4, 5}, {1, 0, 2, 3}, {1, 0, 3, 2},
    };

    /**
     * Tekstury ścian środka z 16 wariantów: krawędź tylko od strony bez połączenia.
     * 0..5 - strona zewnętrzna, 6..11 - wewnętrzna (dla N/S/W/E odbita w poziomie).
     */
    public static IIcon[] maskIcons(IIcon[] masks, boolean[] c) {
        IIcon[] out = new IIcon[12];
        for (int s = 0; s < 6; s++) {
            int m = 0;
            for (int i = 0; i < 4; i++) if (!c[EDGES[s][i]]) m |= 1 << i;
            out[s] = masks[m];
            int inner = s < 2 ? m : (m & 3) | ((m >> 2 & 1) << 3) | ((m >> 3 & 1) << 2);
            out[s + 6] = masks[inner];
        }
        return out;
    }

    /** Nakładka (np. farba) na ściany środka od stron bez połączenia, minimalnie nad powierzchnią. */
    public static void renderOverlay(IBlockAccess world, int x, int y, int z, Block block, RenderBlocks rb,
                                     float[] box, boolean[] connected, IIcon icon) {
        float e = 0.02F;
        float[] b = {box[0] - e, box[1] - e, box[2] - e, box[3] + e, box[4] + e, box[5] + e};
        rb.setRenderBounds(b[0] / 16.0, b[1] / 16.0, b[2] / 16.0, b[3] / 16.0, b[4] / 16.0, b[5] / 16.0);
        rb.enableAO = false;
        Tessellator t = Tessellator.instance;
        t.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        for (int side = 0; side < 6; side++) {
            if (connected[side]) continue;
            float s = SHADE[side];
            t.setColorOpaque_F(s, s, s);
            switch (side) {
                case 0 -> rb.renderFaceYNeg(block, x, y, z, icon);
                case 1 -> rb.renderFaceYPos(block, x, y, z, icon);
                case 2 -> rb.renderFaceZNeg(block, x, y, z, icon);
                case 3 -> rb.renderFaceZPos(block, x, y, z, icon);
                case 4 -> rb.renderFaceXNeg(block, x, y, z, icon);
                default -> rb.renderFaceXPos(block, x, y, z, icon);
            }
        }
    }

    /**
     * @param box       prostopadłościan w pikselach
     * @param center    czy to środek rury
     * @param connected połączenia wg ForgeDirection (0..5), używane dla środka
     * @param icons     tekstury ścian środka wg strony (może być null - wtedy tekstura bloku)
     */
    public static void renderBox(IBlockAccess world, int x, int y, int z, Block block, RenderBlocks rb,
                                 float[] box, boolean center, boolean[] connected, IIcon[] icons) {
        rb.setRenderBounds(box[0] / 16.0, box[1] / 16.0, box[2] / 16.0, box[3] / 16.0, box[4] / 16.0, box[5] / 16.0);
        rb.enableAO = false;
        Tessellator t = Tessellator.instance;
        t.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        int c = block.colorMultiplier(world, x, y, z);
        float r = (c >> 16 & 255) / 255F, g = (c >> 8 & 255) / 255F, b = (c & 255) / 255F;
        int armAxis = -1;
        if (!center) {
            for (int i = 0; i < 3; i++) {
                if (box[i] <= 0 || box[i + 3] >= 16) armAxis = i;
            }
        }
        for (int side = 0; side < 6; side++) {
            int axis = side < 2 ? 1 : (side < 4 ? 2 : 0);
            if (center ? connected[side] : axis == armAxis) continue;
            float s = SHADE[side];
            t.setColorOpaque_F(r * s, g * s, b * s);
            IIcon icon = center && icons != null ? icons[side] : rb.getBlockIcon(block, world, x, y, z, side);
            switch (side) {
                case 0 -> rb.renderFaceYNeg(block, x, y, z, icon);
                case 1 -> rb.renderFaceYPos(block, x, y, z, icon);
                case 2 -> rb.renderFaceZNeg(block, x, y, z, icon);
                case 3 -> rb.renderFaceZPos(block, x, y, z, icon);
                case 4 -> rb.renderFaceXNeg(block, x, y, z, icon);
                default -> rb.renderFaceXPos(block, x, y, z, icon);
            }
            // Strona wewnętrzna tej samej ściany - widoczna przez szkło z drugiej strony rury
            if (center && icons != null && icons.length >= 12) icon = icons[side + 6];
            float si = SHADE[side ^ 1];
            t.setColorOpaque_F(r * si, g * si, b * si);
            double x0 = rb.renderMinX, x1 = rb.renderMaxX, y0 = rb.renderMinY, y1 = rb.renderMaxY, z0 = rb.renderMinZ, z1 = rb.renderMaxZ;
            switch (side) {
                case 0 -> { rb.renderMaxY = y0; rb.renderFaceYPos(block, x, y, z, icon); }
                case 1 -> { rb.renderMinY = y1; rb.renderFaceYNeg(block, x, y, z, icon); }
                case 2 -> { rb.renderMaxZ = z0; rb.renderFaceZPos(block, x, y, z, icon); }
                case 3 -> { rb.renderMinZ = z1; rb.renderFaceZNeg(block, x, y, z, icon); }
                case 4 -> { rb.renderMaxX = x0; rb.renderFaceXPos(block, x, y, z, icon); }
                default -> { rb.renderMinX = x1; rb.renderFaceXNeg(block, x, y, z, icon); }
            }
            rb.setRenderBounds(x0, y0, z0, x1, y1, z1);
        }
    }
}
