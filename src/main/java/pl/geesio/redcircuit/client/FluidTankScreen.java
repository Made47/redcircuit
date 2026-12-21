package pl.geesio.redcircuit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import pl.geesio.redcircuit.fluid.FluidTankBlock;
import pl.geesio.redcircuit.fluid.FluidTankBlockEntity;
import pl.geesio.redcircuit.platform.fluids.FluidStack;

/**
 * Okno zbiornika na ciecz (PPM pustą ręką): wskaźnik z cieczą, nazwa, ilość i wypełnienie.
 * Dane czyta na żywo z bloku po stronie klienta (zbiornik wysyła swój stan przy każdej zmianie).
 */
public class FluidTankScreen extends Screen {
    private static final int W = 210, H = 96;
    private static final int GX = 12, GY = 24, GW = 34, GH = 62;
    private static final int TX = 58;
    private final BlockPos pos;

    private FluidTankScreen(Component title, BlockPos pos) {
        super(title);
        this.pos = pos;
    }

    public static void open(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        mc.gui.setScreen(new FluidTankScreen(mc.level.getBlockState(pos).getBlock().getName(), pos.immutable()));
    }

    private FluidTankBlockEntity tank() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        if (mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return null;
        return mc.level.getBlockEntity(pos) instanceof FluidTankBlockEntity be ? be : null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        draw(g, mouseX, mouseY);
    }

    private void draw(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        FluidTankBlockEntity be = tank();
        if (be == null) {
            onClose();
            return;
        }
        int x = (width - W) / 2, y = (height - H) / 2;
        // panel w stylu bloków: grafit z kolorowym paskiem rodziny cieczy
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF000000);
        g.fill(x, y, x + W, y + H, 0xFF3A3B41);
        g.fill(x, y, x + W, y + 1, 0xFF5A5C64);
        g.fill(x, y + 17, x + W, y + 19, 0xFF2F8FD8);
        for (int[] r : new int[][]{{4, 4}, {W - 6, 4}, {4, H - 6}, {W - 6, H - 6}}) {
            g.fill(x + r[0], y + r[1], x + r[0] + 2, y + r[1] + 2, 0xFF6E7079);
        }
        g.centeredText(font, title, x + W / 2, y + 6, 0xFFFFFFFF);

        var fs = be.getTank().getFluid();
        long cap = FluidTankBlockEntity.capacityOf(be.getBlockState());
        long amount = fs.isEmpty() ? 0 : fs.getAmount();
        int gx = x + GX, gy = y + GY;
        g.fill(gx - 2, gy - 2, gx + GW + 2, gy + GH + 2, 0xFF1C1D21);
        g.fill(gx - 1, gy - 1, gx + GW + 1, gy + GH + 1, 0xFF8C6A2E);
        g.fill(gx, gy, gx + GW, gy + GH, 0xFF15161A);
        int h = amount <= 0 ? 0 : (int) Math.max(1, amount * GH / Math.max(1, cap));
        int color = 0xFF2F8FD8;
        if (h > 0) color = drawFluid(g, be, fs, gx, gy + GH - h, GW, h);
        // podziałka i odblask szkła
        for (int i = 1; i < 8; i++) {
            int ly = gy + GH - i * GH / 8;
            g.fill(gx, ly, gx + (i % 2 == 0 ? 10 : 5), ly + 1, 0xC0D8DCE4);
        }
        g.fill(gx + GW - 5, gy + 2, gx + GW - 3, gy + GH - 2, 0x30FFFFFF);

        int tx = x + TX;
        g.text(font, FluidTankBlock.fluidName(fs), tx, y + 26, 0xFFFFFFFF);
        g.text(font, Component.translatable("gui.redcircuit.tank.amount", fmt(amount), fmt(cap)), tx, y + 40, 0xFFC8CBD2);
        g.text(font, Component.translatable("gui.redcircuit.tank.buckets", fmt(amount / 1000) + (amount % 1000 >= 100 ? "," + (amount % 1000) / 100 : "")), tx, y + 52, 0xFFC8CBD2);
        long pct = cap <= 0 ? 0 : amount * 100 / cap;
        g.text(font, Component.translatable("gui.redcircuit.tank.fill", pct), tx, y + 64, 0xFFC8CBD2);
        int bw = W - TX - 12;
        g.fill(tx, y + 75, tx + bw, y + 80, 0xFF15161A);
        int fw = (int) (amount * bw / Math.max(1, cap));
        if (fw > 0) g.fill(tx, y + 75, tx + fw, y + 80, color | 0xFF000000);
        g.text(font, Component.translatable("gui.redcircuit.tank.hint"), tx, y + 84, 0xFF8E929B);

        if (mouseX >= gx && mouseX < gx + GW && mouseY >= gy && mouseY < gy + GH) {
            List<Component> tip = new ArrayList<>();
            tip.add(FluidTankBlock.fluidName(fs));
            tip.add(Component.translatable("gui.redcircuit.tank.amount", fmt(amount), fmt(cap)));
            g.setComponentTooltipForNextFrame(font, tip, mouseX, mouseY);
        }
    }

    /** Rysuje ciecz kafelkami 16x16 od dołu, przycięte do prostokąta. Zwraca kolor cieczy. */
    private int drawFluid(GuiGraphicsExtractor g, FluidTankBlockEntity be, FluidStack fs, int x, int y, int w, int h) {
        TextureAtlasSprite sprite = null;
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fs.getFluid().defaultFluidState());
        sprite = model.stillMaterial().sprite();
        FluidVariant variant = fs.toVariant();
        int color = be.getLevel() instanceof BlockAndTintGetter tintGetter
        ? FluidVariantRendering.getColor(variant, tintGetter, be.getBlockPos())
        : FluidVariantRendering.getColor(variant);
        if ((color >>> 24) == 0) color |= 0xFF000000;
        if (sprite == null) return 0xFF2F8FD8;
        if ((color >>> 24) == 0) color |= 0xFF000000;
        g.enableScissor(x, y, x + w, y + h);
        
        for (int ty = y + h; ty > y; ty -= 16) {
            for (int tx = x; tx < x + w; tx += 16) {
                g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, tx, ty - 16, 16, 16, color);
            }
        }
        
        g.disableScissor();
        return color;
    }

    /** 12500 -> "12 500" */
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
    public boolean isPauseScreen() {
        return false;
    }
}
