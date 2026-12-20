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
        }
    }
}
