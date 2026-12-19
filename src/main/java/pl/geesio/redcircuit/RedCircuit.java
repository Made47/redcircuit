package pl.geesio.redcircuit;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import pl.geesio.redcircuit.alloy.ModRecipes;
import pl.geesio.redcircuit.registry.ModBlockEntities;
import pl.geesio.redcircuit.registry.ModBlocks;
import pl.geesio.redcircuit.registry.ModCapabilities;
import pl.geesio.redcircuit.registry.ModItems;
import pl.geesio.redcircuit.registry.ModDataComponents;
import pl.geesio.redcircuit.registry.ModMenus;
import pl.geesio.redcircuit.registry.ModTabs;

/**
 * RedCircuit - kable, bramki logiczne, rury i Azurity.
 * RedCircuit: przewody redstone, bramki logiczne, rury i energia dla Forge 1.20.1.
 */
@Mod(RedCircuit.MODID)
public class RedCircuit {
    public static final String MODID = "redcircuit";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RedCircuit() {
        IEventBus modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, pl.geesio.redcircuit.config.RedCircuitConfig.SPEC);
        pl.geesio.redcircuit.worldgen.ModWorldgen.BIOME_MODIFIERS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        pl.geesio.redcircuit.registry.ModSounds.SOUNDS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModTabs.TABS.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            ModCapabilities.register(new pl.geesio.redcircuit.platform.cap.RegisterCapabilitiesEvent());
            pl.geesio.redcircuit.network.ModNetwork.register();
        }));
        // Trociny jako paliwo (w 1.21 przez data map furnace_fuels)
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent e) -> {
            if (e.getItemStack().is(ModItems.SAWDUST.get())) e.setBurnTime(100);
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.level.block.entity.BlockEntity.class,
                pl.geesio.redcircuit.platform.cap.Capabilities::attachBlockEntity);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.item.ItemStack.class,
                pl.geesio.redcircuit.platform.cap.Capabilities::attachItemStack);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            pl.geesio.redcircuit.client.RedCircuitClient.init(modBus);
        }
        // Opcjonalna integracja z CC: Tweaked (kabel wiązkowy + peryferia)
        if (net.minecraftforge.fml.ModList.get().isLoaded("computercraft")) {
            pl.geesio.redcircuit.compat.cc.CcCompat.init(modBus);
        }
    }
}
