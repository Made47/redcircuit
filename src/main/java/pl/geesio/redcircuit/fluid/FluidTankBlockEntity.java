package pl.geesio.redcircuit.fluid;

import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import pl.geesio.redcircuit.platform.fluids.FluidStack;
import pl.geesio.redcircuit.platform.fluids.SimpleFluidContent;
import pl.geesio.redcircuit.platform.fluids.capability.IFluidHandler;
import pl.geesio.redcircuit.platform.fluids.capability.templates.FluidTank;
import pl.geesio.redcircuit.registry.ModBlockEntities;
import pl.geesio.redcircuit.registry.ModDataComponents;
import net.minecraft.world.Containers;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import pl.geesio.redcircuit.platform.items.IItemHandler;
import pl.geesio.redcircuit.platform.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import pl.geesio.redcircuit.energy.BatteryHelper;

/**
 * Zbiornik na ciecz: 16 000 mB (16 wiader). Ciecz spływa do zbiornika postawionego pod spodem.
 * Zawartość zostaje w przedmiocie po rozbiciu bloku.
 */
public class FluidTankBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CAPACITY = 16_000;

    /** Pojemność zależna od rodzaju zbiornika (miedziany, żelazny, ...). */
    public static int capacityOf(BlockState state) {
        return state.getBlock() instanceof FluidTankBlock b ? b.capacity() : CAPACITY;
    }
    private static final int FLOW_DOWN = 1_000;

    private int lastLight = -1;
    private final FluidTank tank = new FluidTank(capacityOf(getBlockState())) {
        @Override
        protected void onContentsChanged() {
            changed();
        }
    };


    /** Sloty: górny napełnia wiadro z zbiornika, dolny wylewa wiadro do zbiornika (jak w akumulatorze). */
    public static final int DRAIN = 0, FILL = 1;

    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return mayPlace(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };

    /** Ilość i pojemność w kawałkach po 15 bitów + id cieczy (pakiet danych menu przesyła tylko short). */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            int a = tank.getFluidAmount(), c = capacityOf(getBlockState());
            return switch (i) {
                case 0 -> a & 0x7FFF;
                case 1 -> (a >> 15) & 0x7FFF;
                case 2 -> c & 0x7FFF;
                case 3 -> (c >> 15) & 0x7FFF;
                default -> tank.isEmpty() ? -1 : BuiltInRegistries.FLUID.getId(tank.getFluid().getFluid());
            };
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return 5;
        }
    };

    public ItemStackHandler getItems() {
        return items;
    }

    /** Ciecz w pełnym wiadrze (albo null dla pustego wiadra / innego przedmiotu). */
    @Nullable
    public static Fluid bucketFluid(ItemStack stack) {
        if (stack.isEmpty() || stack.is(Items.BUCKET)) return null;
        for (Fluid f : BuiltInRegistries.FLUID) {
            if (f.isSource(f.defaultFluidState()) && bucketItem(f) == stack.getItem()) return f;
        }
        return null;
    }

    /** Pełne wiadro danej cieczy. */
    @SuppressWarnings("unchecked")
    public static Item bucketItem(Fluid f) {
        Object b = f.getBucket();
        return b instanceof Item i ? i : BuiltInRegistries.ITEM.getValue((net.minecraft.resources.ResourceKey<Item>) b);
    }

    public static boolean mayPlace(int slot, ItemStack stack) {
        return slot == DRAIN ? stack.is(Items.BUCKET) : bucketFluid(stack) != null;
    }

    /** Wiadra w slotach: puste napełnia z zbiornika, pełne wylewa do zbiornika. */
    private void processBuckets() {
        ItemStack full = items.getStackInSlot(FILL);
        Fluid f = bucketFluid(full);
        if (f != null) {
            FluidStack in = new FluidStack(f, 1000);
            if (tank.fill(in, IFluidHandler.FluidAction.SIMULATE) == 1000) {
                tank.fill(in, IFluidHandler.FluidAction.EXECUTE);
                items.setStackInSlot(FILL, new ItemStack(Items.BUCKET));
            }
        }
        ItemStack empty = items.getStackInSlot(DRAIN);
        if (empty.is(Items.BUCKET) && tank.getFluidAmount() >= 1000) {
            Item filled = bucketItem(tank.getFluid().getFluid());
            if (filled != Items.AIR && filled != Items.BUCKET
                    && tank.drain(1000, IFluidHandler.FluidAction.SIMULATE).getAmount() == 1000) {
                tank.drain(1000, IFluidHandler.FluidAction.EXECUTE);
                items.setStackInSlot(DRAIN, new ItemStack(filled));
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FluidTankMenu(id, inventory, items, data, this);
    }

    public FluidTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_TANK.get(), pos, state);
    }

    public FluidTank getTank() {
        return tank;
    }

    /** Wypełnienie 0..1 (do renderowania i komparatora). */
    public float fill() {
        return tank.getFluidAmount() / (float) capacityOf(getBlockState());
    }

    public int lightLevel() {
        FluidStack fs = tank.getFluid();
        return fs.isEmpty() ? 0 : fs.getFluidType().getLightLevel(fs);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState s = getBlockState();
            level.sendBlockUpdated(worldPosition, s, s, Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, s.getBlock());
            int light = lightLevel();
            if (light != lastLight) {
                lastLight = light;
                if (s.hasProperty(FluidTankBlock.LIGHT) && s.getValue(FluidTankBlock.LIGHT) != light) {
                    level.setBlock(worldPosition, s.setValue(FluidTankBlock.LIGHT, light), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FluidTankBlockEntity be) {
        if (!level.isClientSide()) be.processBuckets();
        if (level.isClientSide() || be.tank.isEmpty() || (level.getGameTime() % 5) != 0) return;
        // Grawitacja: ciecz spływa do zbiornika poniżej (gazy, np. lżejsze od powietrza, zostają)
        if (be.tank.getFluid().getFluidType().isLighterThanAir()) return;
        if (level.getBlockEntity(pos.below()) instanceof FluidTankBlockEntity below) {
            FluidStack moving = be.tank.drain(FLOW_DOWN, IFluidHandler.FluidAction.SIMULATE);
            int accepted = below.tank.fill(moving, IFluidHandler.FluidAction.EXECUTE);
            if (accepted > 0) be.tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
        }
    }

    // ------------------------------------------------------------------ zapis / sync / przedmiot

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        items.save(output.child("Items"));
        tank.save(output.child("Tank"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        if (input.child("Items").isPresent()) items.load(input.childOrEmpty("Items"));
        tank.load(input.childOrEmpty("Tank"));
        if (level != null && level.isClientSide()) level.getLightEngine().checkBlock(worldPosition);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!tank.isEmpty()) components.set(ModDataComponents.FLUID.get(), SimpleFluidContent.copyOf(tank.getFluid()));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter input) {
        super.applyImplicitComponents(input);
        tank.setFluid(input.getOrDefault(ModDataComponents.FLUID.get(), SimpleFluidContent.EMPTY).copy());
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("Tank");
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null) return;
            for (int i = 0; i < this.getItems().getSlots(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.getItems().getStackInSlot(i));
            }
    }
}
