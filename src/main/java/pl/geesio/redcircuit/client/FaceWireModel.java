package pl.geesio.redcircuit.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import org.jetbrains.annotations.Nullable;
import pl.geesio.redcircuit.wire.FaceWireBlock;
import pl.geesio.redcircuit.wire.RedWireBlock;
import pl.geesio.redcircuit.wire.WireConnections;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Model przewodu przyklejonego do ścian - geometria jest generowana w locie
 * na podstawie połączeń z sąsiadami (Fabric Renderer API: emitBlockQuads).
 */
public class FaceWireModel implements BakedModel, FabricBakedModel {

    private final FaceWireBlock block;
    private final net.minecraft.client.resources.model.Material spriteMat;
    @Nullable
    private final net.minecraft.client.resources.model.Material poweredMat;
    private final Map<CacheKey, List<BakedQuad>> cache = new ConcurrentHashMap<>();

    private record CacheKey(BlockState state, WireConnections conn) {}

    public FaceWireModel(FaceWireBlock block, net.minecraft.client.resources.model.Material sprite, @Nullable net.minecraft.client.resources.model.Material poweredSprite) {
        this.block = block;
        this.spriteMat = sprite;
        this.poweredMat = poweredSprite;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter level, BlockState state, BlockPos pos,
                               Supplier<RandomSource> randomSupplier, RenderContext context) {
        WireConnections conn = state.getBlock() instanceof FaceWireBlock wire
                ? wire.computeConnections(level, pos, state) : WireConnections.EMPTY;
        List<BakedQuad> quads = quads(state, conn);
        QuadEmitter emitter = context.getEmitter();
        RenderMaterial material = material();
        for (BakedQuad q : quads) {
            emitter.fromVanilla(q, material, null);
            emitter.emit();
        }
    }

    private static RenderMaterial material;

    private static RenderMaterial material() {
        if (material == null) {
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            material = renderer.materialFinder().find();
        }
        return material;
    }

    private List<BakedQuad> quads(BlockState state, WireConnections conn) {
        return cache.computeIfAbsent(new CacheKey(state, conn), k -> build(k.state(), k.conn()));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
        if (side != null || state == null) return List.of();
        return quads(state, WireConnections.EMPTY);
    }

    private List<BakedQuad> build(BlockState state, WireConnections conn) {
        TextureAtlasSprite tex = spriteMat.sprite();
        if (poweredMat != null && state.hasProperty(RedWireBlock.POWER) && state.getValue(RedWireBlock.POWER) > 0) {
            tex = poweredMat.sprite();
        }
        List<BakedQuad> quads = new ArrayList<>();
        for (Direction face : Direction.values()) {
            if (!FaceWireBlock.hasFace(state, face)) continue;
            for (float[] b : block.boxes(face, conn)) {
                addBox(quads, b, tex);
            }
        }
        return quads;
    }

    // ------------------------------------------------------------------ geometria quadów

    private static void addBox(List<BakedQuad> out, float[] b, TextureAtlasSprite tex) {
        float x0 = b[0] / 16f, y0 = b[1] / 16f, z0 = b[2] / 16f;
        float x1 = b[3] / 16f, y1 = b[4] / 16f, z1 = b[5] / 16f;
        out.add(quad(Direction.DOWN, tex, new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}}));
        out.add(quad(Direction.UP, tex, new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}}));
        out.add(quad(Direction.NORTH, tex, new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}}));
        out.add(quad(Direction.SOUTH, tex, new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}}));
        out.add(quad(Direction.WEST, tex, new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}}));
        out.add(quad(Direction.EAST, tex, new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}}));
    }

    private static float clamp01(float v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    private static BakedQuad quad(Direction face, TextureAtlasSprite tex, float[][] v) {
        int[] data = new int[32];
        int normal = (((int) (face.getStepX() * 127)) & 0xFF)
                | ((((int) (face.getStepY() * 127)) & 0xFF) << 8)
                | ((((int) (face.getStepZ() * 127)) & 0xFF) << 16);
        for (int i = 0; i < 4; i++) {
            float x = v[i][0], y = v[i][1], z = v[i][2];
            // Automatyczne UV jak w modelach JSON (rzut na płaszczyznę ściany).
            float u, w;
            switch (face) {
                case DOWN -> { u = x; w = 1 - z; }
                case UP -> { u = x; w = z; }
                case NORTH -> { u = 1 - x; w = 1 - y; }
                case SOUTH -> { u = x; w = 1 - y; }
                case WEST -> { u = z; w = 1 - y; }
                default -> { u = 1 - z; w = 1 - y; }
            }
            u = clamp01(u);
            w = clamp01(w);
            float su = tex.getU0() + (tex.getU1() - tex.getU0()) * u;
            float sv = tex.getV0() + (tex.getV1() - tex.getV0()) * w;
            int o = i * 8;
            data[o] = Float.floatToRawIntBits(x);
            data[o + 1] = Float.floatToRawIntBits(y);
            data[o + 2] = Float.floatToRawIntBits(z);
            data[o + 3] = 0xFFFFFFFF; // kolor
            data[o + 4] = Float.floatToRawIntBits(su);
            data[o + 5] = Float.floatToRawIntBits(sv);
            data[o + 6] = 0; // światło (liczone przez silnik)
            data[o + 7] = normal;
        }
        return new BakedQuad(data, -1, face, tex, true);
    }

    // ------------------------------------------------------------------ BakedModel

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return false;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return spriteMat.sprite();
    }

    @Override
    public ItemTransforms getTransforms() {
        return ItemTransforms.NO_TRANSFORMS;
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }
}
