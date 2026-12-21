package pl.geesio.redcircuit.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import pl.geesio.redcircuit.fluid.FluidTankMenu;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import pl.geesio.redcircuit.platform.fluids.FluidStack;
import pl.geesio.redcircuit.fluid.FluidTankBlockEntity;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.level.material.Fluid;
import pl.geesio.redcircuit.fluid.FluidTankBlock;

/** Ekran akumulatora: slot ładowania (góra), rozładowania (dół) i pasek energii. */
public class FluidTankScreen extends AbstractContainerScreen<FluidTankMenu> {
    private static final int BG = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, DARK = 0xFF555555, SLOT = 0xFF8B8B8B;
    private static final int BAR_X = 80, BAR_Y = 17, BAR_W = 20, BAR_H = 52;

    public FluidTankScreen(FluidTankMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF000000);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, LIGHT);
        g.fill(x + 3, y + 3, x + imageWidth - 1, y + imageHeight - 1, DARK);
        g.fill(x + 3, y + 3, x + imageWidth - 3, y + imageHeight - 3, BG);

        for (Slot slot : menu.slots) {
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, DARK);
            g.fill(sx + 1, sy + 1, sx + 18, sy + 18, LIGHT);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, SLOT);
        }
        for (int i = 0; i < 2; i++) {
            if (!menu.getSlot(i).hasItem()) {
                drawBucketIcon(g, i == 1, x + menu.getSlot(i).x, y + menu.getSlot(i).y);
            }
        }

        // Strzałki: zbiornik -> wiadro (góra), wiadro -> zbiornik (dół)
        arrow(g, x + 64, y + 21, false);
        arrow(g, x + 64, y + 57, true);

        g.fill(x + BAR_X - 1, y + BAR_Y - 1, x + BAR_X + BAR_W + 1, y + BAR_Y + BAR_H + 1, 0xFF373737);
        g.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_W, y + BAR_Y + BAR_H, 0xFF1A1A2E);
        drawGauge(g, x + BAR_X, y + BAR_Y);
    }

    /** Mała strzałka: w lewo (do baterii) albo w prawo (do akumulatora). */
    private static void arrow(GuiGraphicsExtractor g, int ax, int ay, boolean right) {
        int c = 0xFF555555;
        g.fill(ax + 3, ay + 3, ax + 11, ay + 5, c);
        for (int i = 0; i < 4; i++) {
            int px = right ? ax + 11 + i : ax + 3 - i;
            g.fill(px, ay + i, px + 1, ay + 8 - i, c);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        g.text(font, Component.translatable("gui.redcircuit.tank.to_bucket"), 104, 21, 0xFF404040, false);
        g.text(font, Component.translatable("gui.redcircuit.tank.to_tank"), 104, 57, 0xFF404040, false);
        String fe = fmt(menu.getAmount()) + " mB";
        g.text(font, fe, 104, 39, 0xFF2A5FD0, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        if (rx >= BAR_X && rx < BAR_X + BAR_W && ry >= BAR_Y && ry < BAR_Y + BAR_H) {
            g.setTooltipForNextFrame(font, Component.translatable("message.redcircuit.pipe", FluidTankBlock.fluidName(fluidStack()), fmt(menu.getAmount()), fmt(menu.getCapacity())), mouseX, mouseY);
        }
    }

    @Nullable
    private FluidStack fluidStack() {
        Fluid f = menu.getFluid();
        return f == null ? FluidStack.EMPTY : new FluidStack(f, menu.getAmount());
    }

    /** Ciecz w pasku: tekstura cieczy kafelkami od dołu, podziałka co 1/4. */
    private void drawGauge(GuiGraphicsExtractor g, int bx, int by) {
        int h = (int) ((long) menu.getAmount() * BAR_H / menu.getCapacity());
        if (menu.getAmount() > 0) h = Math.max(1, h);
        FluidStack fs = fluidStack();
        if (h > 0 && !fs.isEmpty()) drawFluid(g, fs, bx, by + BAR_H - h, BAR_W, h);
        for (int i = 1; i < 4; i++) {
            int ly = by + BAR_H - i * BAR_H / 4;
            g.fill(bx, ly, bx + (i == 2 ? 8 : 4), ly + 1, 0xFF8B8B8B);
        }
    }

    private void drawFluid(GuiGraphicsExtractor g, FluidStack fs, int x, int y, int w, int h) {
        TextureAtlasSprite sprite = null;
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fs.getFluid().defaultFluidState());
        sprite = model.stillMaterial().sprite();
        FluidVariant variant = fs.toVariant();
        int color = Minecraft.getInstance().level instanceof BlockAndTintGetter tintGetter
        ? FluidVariantRendering.getColor(variant, tintGetter, Minecraft.getInstance().player.blockPosition())
        : FluidVariantRendering.getColor(variant);
        if ((color >>> 24) == 0) color |= 0xFF000000;
        if (sprite == null) return;
        if ((color >>> 24) == 0) color |= 0xFF000000;
        g.enableScissor(x, y, x + w, y + h);
        
        for (int ty = y + h; ty > y; ty -= 16) {
            for (int tx = x; tx < x + w; tx += 16) {
                g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, tx, ty - 16, 16, 16, color);
            }
        }
        
        g.disableScissor();
    }

    /** Szary zarys wiadra w pustym slocie (dolny slot: z cieczą). */
    private static void drawBucketIcon(GuiGraphicsExtractor g, boolean full, int sx, int sy) {
        int c = 0x60000000;
        g.fill(sx + 4, sy + 2, sx + 12, sy + 3, c);
        g.fill(sx + 3, sy + 3, sx + 4, sy + 5, c);
        g.fill(sx + 12, sy + 3, sx + 13, sy + 5, c);
        g.fill(sx + 2, sy + 5, sx + 14, sy + 7, c);
        g.fill(sx + 3, sy + 7, sx + 13, sy + 12, c);
        g.fill(sx + 4, sy + 12, sx + 12, sy + 14, c);
        if (full) g.fill(sx + 4, sy + 6, sx + 12, sy + 8, 0x503F76E4);
        g.fill(sx + 5, sy + 8, sx + 6, sy + 12, 0x30FFFFFF);
    }

    /** 12500 -> "12 500" */
    private static String fmt(long v) {
        String t = Long.toString(v);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            if (i > 0 && (t.length() - i) % 3 == 0) b.append(' ');
            b.append(t.charAt(i));
        }
        return b.toString();
    }
}
