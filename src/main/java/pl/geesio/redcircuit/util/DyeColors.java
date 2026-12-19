package pl.geesio.redcircuit.util;

import net.minecraft.world.item.DyeColor;

/** Kolory tekstu barwników (od 26.4 gra nie udostępnia już DyeColor#getTextColor po stronie wspólnej). */
public final class DyeColors {
    private static final int[] TEXT = {
            0xFFFFFF, 0xFF681F, 0xFF00FF, 0x9AC0CD, 0xFFFF00, 0xBFFF00, 0xFF69B4, 0x808080,
            0xD3D3D3, 0x00FFFF, 0xA020F0, 0x0000FF, 0x8B4513, 0x00FF00, 0xFF0000, 0x000000
    };

    private DyeColors() {}

    public static int text(DyeColor color) {
        return TEXT[color.getId()];
    }
}
