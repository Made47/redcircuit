package pl.geesio.redcircuit.client;

import pl.geesio.redcircuit.util.CableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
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
import pl.geesio.redcircuit.energy.FluidPipeBlockEntity;

/** Rysuje ciecz w przezroczystej rurze (środek i ramia do połączeń, poziom zależny od wypełnienia). */
public class FluidPipeRenderer implements BlockEntityRenderer<FluidPipeBlockEntity, FluidPipeRenderer.State> {
    private static final float MIN = 1.02f / 16f, MAX = 14.98f / 16f;

    public static class State extends BlockEntityRenderState {
        @Nullable TextureAtlasSprite sprite;
        int color;
        int light;
        float fill;
        int conn;
    }

    public FluidPipeRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FluidPipeBlockEntity be, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        FluidStack fs = be.getTank().getFluid();
        state.sprite = null;
        if (fs.isEmpty()) return;
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fs.getFluid().defaultFluidState());
        state.sprite = model.stillMaterial().sprite();
        FluidVariant variant = fs.toVariant();
        int color = be.getLevel() instanceof BlockAndTintGetter tintGetter
                ? FluidVariantRendering.getColor(variant, tintGetter, be.getBlockPos())
                : FluidVariantRendering.getColor(variant);
        if ((color >>> 24) == 0) color |= 0xFF000000;
        state.color = color;
        int fluidLight = fs.getFluidType().getLightLevel(fs);
        state.light = LightCoordsUtil.pack(Math.max(LightCoordsUtil.block(state.lightCoords), fluidLight), LightCoordsUtil.sky(state.lightCoords));
        state.fill = be.fill();
        state.conn = mask(be.getBlockState());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        TextureAtlasSprite sprite = state.sprite;
        if (sprite == null) return;
        int color = state.color, lightUv = state.light;
        float h = Math.max(0.02f, state.fill);
        float y0 = 1.02f / 16f, y1 = y0 + (MAX - y0) * h;
        float v0 = 1 - h;
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentCullItemTarget(TextureAtlas.LOCATION_BLOCKS), (p, vc) -> {
            drawPipe(vc, p, sprite, color, lightUv, h, state.conn);
        });
    }

    /** Czworokąt: wierzchołki (x,y,z) x4 w kolejności przeciwnej do ruchu wskazówek, UV jako ułamki sprite'a. */
    private static void quad(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, int color, int light,
                             float nx, float ny, float nz,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float u0, float v0, float u1, float v1) {
        float a = s.getU(u0), b = s.getU(u1), c = s.getV(v0), d = s.getV(v1);
        vc.addVertex(p, x1, y1, z1).setColor(color).setUv(a, c).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x2, y2, z2).setColor(color).setUv(a, d).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x3, y3, z3).setColor(color).setUv(b, d).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x4, y4, z4).setColor(color).setUv(b, c).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }

    private static final float A = 5.5f / 16f, B = 10.5f / 16f;

    static int mask(BlockState s) {
        int m = 0;
        for (Direction d : Direction.values()) if (CableBlock.isConnected(s, d)) m |= 1 << d.ordinal();
        return m;
    }

    /** Ciecz: środek + ramiona; ściany między częściami i na końcach ramion pominięte. */
    private static void drawPipe(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, int color, int light, float fill, int conn) {
        boolean vertical = (conn & 3) != 0;
        float top = vertical ? B : A + (B - A) * Math.max(0.1f, Math.min(1f, fill));
        // środek
        int skip = 0;
        for (int d = 0; d < 6; d++) if ((conn >> d & 1) != 0) skip |= 1 << d;
        box(vc, p, s, color, light, A, A, A, B, top, B, skip);
        for (Direction d : Direction.values()) {
            if ((conn >> d.ordinal() & 1) == 0) continue;
            int sk = (1 << d.ordinal()) | (1 << d.getOpposite().ordinal());
            float t = d.getAxis() == Direction.Axis.Y ? B : top;
            switch (d) {
                case DOWN -> box(vc, p, s, color, light, A, 0, A, B, A, B, sk);
                case UP -> box(vc, p, s, color, light, A, B, A, B, 1, B, sk);
                case NORTH -> box(vc, p, s, color, light, A, A, 0, B, t, A, sk);
                case SOUTH -> box(vc, p, s, color, light, A, A, B, B, t, 1, sk);
                case WEST -> box(vc, p, s, color, light, 0, A, A, A, t, B, sk);
                default -> box(vc, p, s, color, light, B, A, A, 1, t, B, sk);
            }
        }
    }

    /** Prostopadłościan; bit d w skip pomija ścianę o kierunku d (wg Direction.ordinal()). */
    private static void box(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, int c, int l,
                            float x0, float y0, float z0, float x1, float y1, float z1, int skip) {
        if ((skip & 2) == 0) quad(vc, p, s, c, l, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, z0, x1, z1);
        if ((skip & 1) == 0) quad(vc, p, s, c, l, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, z0, x1, z1);
        if ((skip & 4) == 0) quad(vc, p, s, c, l, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, x0, 1 - y1, x1, 1 - y0);
        if ((skip & 8) == 0) quad(vc, p, s, c, l, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, 1 - y1, x1, 1 - y0);
        if ((skip & 16) == 0) quad(vc, p, s, c, l, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, z0, 1 - y1, z1, 1 - y0);
        if ((skip & 32) == 0) quad(vc, p, s, c, l, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, z0, 1 - y1, z1, 1 - y0);
    }
}
