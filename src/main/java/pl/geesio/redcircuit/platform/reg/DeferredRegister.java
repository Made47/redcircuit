package pl.geesio.redcircuit.platform.reg;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Odpowiednik DeferredRegister z NeoForge 1.21 zbudowany na rejestrze Forge 1.20.1. */
public class DeferredRegister<R> {
    protected final net.minecraftforge.registries.DeferredRegister<R> forge;
    protected final String modid;
    private final List<DeferredHolder<R, ? extends R>> entries = new ArrayList<>();

    protected DeferredRegister(ResourceKey<? extends Registry<R>> key, String modid) {
        this.forge = net.minecraftforge.registries.DeferredRegister.create(key, modid);
        this.modid = modid;
    }

    public static <R> DeferredRegister<R> create(ResourceKey<? extends Registry<R>> key, String modid) {
        return new DeferredRegister<>(key, modid);
    }

    public static Blocks createBlocks(String modid) {
        return new Blocks(modid);
    }

    public static Items createItems(String modid) {
        return new Items(modid);
    }

    protected <T extends R> DeferredHolder<R, T> wrap(RegistryObject<T> obj) {
        return new DeferredHolder<>(obj);
    }

    public <T extends R> DeferredHolder<R, T> register(String name, Supplier<? extends T> sup) {
        @SuppressWarnings("unchecked")
        RegistryObject<T> obj = (RegistryObject<T>) forge.register(name, sup);
        DeferredHolder<R, T> holder = wrap(obj);
        entries.add(holder);
        return holder;
    }

    public void register(IEventBus bus) {
        forge.register(bus);
    }

    public Collection<DeferredHolder<R, ? extends R>> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public String getNamespace() {
        return modid;
    }

    public static class Blocks extends DeferredRegister<Block> {
        protected Blocks(String modid) {
            super(ForgeRegistries.Keys.BLOCKS, modid);
        }

        @Override
        protected <T extends Block> DeferredHolder<Block, T> wrap(RegistryObject<T> obj) {
            return new DeferredBlock<>(obj);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends Block> DeferredBlock<T> register(String name, Supplier<? extends T> sup) {
            return (DeferredBlock<T>) super.register(name, sup);
        }

        public <T extends Block> DeferredBlock<T> register(String name, Function<BlockBehaviour.Properties, ? extends T> func) {
            return register(name, () -> func.apply(BlockBehaviour.Properties.of()));
        }

        public <T extends Block> DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends T> func, BlockBehaviour.Properties props) {
            return register(name, () -> func.apply(props));
        }

        public DeferredBlock<Block> registerSimpleBlock(String name, BlockBehaviour.Properties props) {
            return register(name, () -> new Block(props));
        }
    }

    public static class Items extends DeferredRegister<Item> {
        protected Items(String modid) {
            super(ForgeRegistries.Keys.ITEMS, modid);
        }

        @Override
        protected <T extends Item> DeferredHolder<Item, T> wrap(RegistryObject<T> obj) {
            return new DeferredItem<>(obj);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends Item> DeferredItem<T> register(String name, Supplier<? extends T> sup) {
            return (DeferredItem<T>) super.register(name, sup);
        }

        public <T extends Item> DeferredItem<T> register(String name, Function<Item.Properties, ? extends T> func) {
            return register(name, () -> func.apply(new Item.Properties()));
        }

        public <T extends Item> DeferredItem<T> registerItem(String name, Function<Item.Properties, ? extends T> func, Item.Properties props) {
            return register(name, () -> func.apply(props));
        }

        public <T extends Item> DeferredItem<T> registerItem(String name, Function<Item.Properties, ? extends T> func) {
            return registerItem(name, func, new Item.Properties());
        }

        public DeferredItem<Item> registerSimpleItem(String name, Item.Properties props) {
            return register(name, () -> new Item(props));
        }

        public DeferredItem<Item> registerSimpleItem(String name) {
            return registerSimpleItem(name, new Item.Properties());
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, Item.Properties props) {
            return register(name, () -> new BlockItem(block.get(), props));
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block) {
            return registerSimpleBlockItem(name, block, new Item.Properties());
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredHolder<Block, ? extends Block> block) {
            return registerSimpleBlockItem(block.getId().getPath(), block);
        }
    }
}
