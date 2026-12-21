package pl.geesio.redcircuit.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import pl.geesio.redcircuit.RedCircuit;
import pl.geesio.redcircuit.registry.ModBlockEntities;
import pl.geesio.redcircuit.registry.ModBlocks;
import pl.geesio.redcircuit.registry.ModItems;
import pl.geesio.redcircuit.registry.ModMenus;
import pl.geesio.redcircuit.wire.FaceWireBlock;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

/** Kod tylko po stronie klienta (renderery, ekrany GUI, modele przewodów) - Fabric. */
public class RedCircuitClient implements ClientModInitializer {
    /**
     * Sztabki i surowce używają tekstur sztabki/surowego żelaza z gry, przebarwionych na kolor metalu
     * (przebarwienie przedmiotów jest w plikach assets/redcircuit/items/*.json - "tints").
     */
    private static final int TIN = 0xC8D7E6, SILVER = 0xF5F8FF;

    @Override
    public void onInitializeClient() {
        registerRenderers();
        registerScreens();
        registerColors();
        registerWireModels();
    }

    /** Bloki metali używają tekstury bloku żelaza z gry, przebarwionej tak samo jak sztabki. */
    private static void registerColors() {
        tintBlock(TIN, ModBlocks.TIN_BLOCK.get());
        tintBlock(SILVER, ModBlocks.SILVER_BLOCK.get());
    }

    private static void tintBlock(int rgb, Block block) {
        final int argb = 0xFF000000 | rgb;
        BlockColorRegistry.register(List.of(state -> argb), block);
    }


    // Od 26.4 ekrany i renderery są wpisami w rejestrach klienta (Fabric opóźnia ich zamrożenie do końca inicjalizacji).
    private static <T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void blockEntityRenderer(
            net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type, net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER,
                java.util.Objects.requireNonNull(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type)));
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, key, provider);
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu, U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void menuScreen(
            net.minecraft.world.inventory.MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> factory) {
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN,
                java.util.Objects.requireNonNull(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type)));
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN, key, factory);
    }

    private static void registerRenderers() {
        blockEntityRenderer(ModBlockEntities.TUBE.get(), TubeRenderer::new);
        blockEntityRenderer(ModBlockEntities.FLUID_TANK.get(), FluidTankRenderer::new);
        blockEntityRenderer(ModBlockEntities.FLUID_PIPE.get(), FluidPipeRenderer::new);
        blockEntityRenderer(ModBlockEntities.ACCELERATOR.get(), TubeRenderer::new);
        blockEntityRenderer(ModBlockEntities.KINETIC_GENERATOR.get(), RotorRenderer::new);
    }

    private static void registerScreens() {
        menuScreen(ModMenus.ELECTRIC_FURNACE.get(), ElectricFurnaceScreen::new);
        menuScreen(ModMenus.MACERATOR.get(), MaceratorScreen::new);
        menuScreen(ModMenus.SAWMILL.get(), SawmillScreen::new);
        menuScreen(ModMenus.BATTERY_BOX.get(), BatteryBoxScreen::new);
        menuScreen(ModMenus.FLUID_TANK.get(), FluidTankScreen::new);
        menuScreen(ModMenus.CHARGER.get(), ChargerScreen::new);
        menuScreen(ModMenus.SOLID_FUEL_GENERATOR.get(), FuelGeneratorScreen::new);
        menuScreen(ModMenus.BLUEPRINT_TABLE.get(), BlueprintTableScreen::new);
        menuScreen(ModMenus.ALLOY_FURNACE.get(), AlloyFurnaceScreen::new);
        menuScreen(ModMenus.POWER_ALLOY_FURNACE.get(), AlloyFurnaceScreen::new);
    }

    /** Podmienia modele przewodów na dynamiczne (przyklejane do ścian). */
    private static void registerWireModels() {
        Map<Block, String[]> wires = new HashMap<>();
        wires.put(ModBlocks.SIGNAL_ALLOY_WIRE.get(), new String[]{"signal_alloy_off", "signal_alloy_on"});
        for (DyeColor color : DyeColor.values()) {
            wires.put(ModBlocks.INSULATED_WIRES.get(color.getId()).get(), new String[]{"insulated_" + color.getName(), null});
        }
        wires.put(ModBlocks.BUNDLED_CABLE.get(), new String[]{"bundled_cable", null});
        wires.put(ModBlocks.POWER_ALLOY_WIRE.get(), new String[]{"power_alloy_wire", null});

        ModelLoadingPlugin.register(ctx -> {
            Map<Block, FaceWireModel> built = new HashMap<>();   // każde przeładowanie zasobów = nowe tekstury
            ctx.modifyBlockModelAfterBake().register((model, context) -> {
                Block block = context.state().getBlock();
                String[] ws = wires.get(block);
                if (ws == null || !(block instanceof FaceWireBlock wire)) return model;
                return built.computeIfAbsent(block, b -> {
                    MaterialBaker materials = context.baker().materials();
                    return new FaceWireModel(wire, material(materials, ws[0]), ws[1] == null ? null : material(materials, ws[1]));
                });
            });
        });
    }

    private static Material.Baked material(MaterialBaker materials, String name) {
        return materials.get(new Material(Identifier.fromNamespaceAndPath(RedCircuit.MODID, "block/" + name)), () -> "redcircuit:" + name);
    }
}
