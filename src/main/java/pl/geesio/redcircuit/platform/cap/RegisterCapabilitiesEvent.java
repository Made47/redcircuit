package pl.geesio.redcircuit.platform.cap;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.BiFunction;

/** Odpowiednik RegisterCapabilitiesEvent z NeoForge - wywoływany przez mod w FMLCommonSetupEvent. */
public final class RegisterCapabilitiesEvent {
    @SuppressWarnings("unchecked")
    public <T, BE extends BlockEntity> void registerBlockEntity(BlockCapability<T> cap, BlockEntityType<BE> type,
                                                               BiFunction<? super BE, Direction, ? extends T> provider) {
        cap.blockEntities.put(type, (be, side) -> provider.apply((BE) be, side));
    }

    public <T> void registerBlock(BlockCapability<T> cap, BlockCapability.BlockProvider<T> provider, Block... blocks) {
        for (Block b : blocks) cap.blocks.put(b, provider);
    }

    public <T> void registerItem(ItemCapability<T> cap, BiFunction<ItemStack, Void, ? extends T> provider, ItemLike... items) {
        for (ItemLike i : items) cap.items.put(i.asItem(), provider::apply);
    }
}
