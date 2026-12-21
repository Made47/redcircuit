package pl.geesio.redcircuit.fluid;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.EnumSkyBlock;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * Zbiornik na ciecz: 16 000 mB (16 wiader). Ciecz spływa do zbiornika postawionego pod spodem.
 * Zawartość zostaje w przedmiocie po rozbiciu bloku.
 */
public class TileFluidTank extends TileEntity implements IFluidHandler, net.minecraft.inventory.IInventory {
    public static final int CAPACITY = 16_000;
    private static final int FLOW_DOWN = 1_000;

    public final FluidTank tank = new FluidTank(CAPACITY);
    private int lastAmount = -1, lastLight = -1;
    private String lastFluid = "";
    /** Rozbity przez gracza w trybie kreatywnym - bez przedmiotu. */
    public boolean noDrop;

    public TileFluidTank() {
    }

    public TileFluidTank(int capacity) {
        tank.setCapacity(capacity);
    }

    /** Pojemność wg rodzaju zbiornika (po wczytaniu świata płytka powstaje bez parametru). */
    private void syncCapacity() {
        if (worldObj != null && getBlockType() instanceof BlockFluidTank b && tank.getCapacity() != b.capacity) {
            tank.setCapacity(b.capacity);
        }
    }

    /** Wypełnienie 0..1 (rysowanie, komparator). */
    public float fill() {
        syncCapacity();
        return tank.getFluidAmount() / (float) tank.getCapacity();
    }

    public int lightLevel() {
        FluidStack fs = tank.getFluid();
        return fs == null || fs.getFluid() == null ? 0 : fs.getFluid().getLuminosity(fs);
    }

    @Override
    public void updateEntity() {
        syncCapacity();
        if (worldObj.isRemote) return;
        // Grawitacja: ciecz spływa do zbiornika poniżej (gazy zostają)
        if (tank.getFluidAmount() > 0 && worldObj.getTotalWorldTime() % 5 == 0 && !tank.getFluid().getFluid().isGaseous(tank.getFluid())
                && worldObj.getTileEntity(xCoord, yCoord - 1, zCoord) instanceof TileFluidTank below) {
            FluidStack moving = tank.drain(FLOW_DOWN, false);
            int accepted = below.tank.fill(moving, true);
            if (accepted > 0) tank.drain(accepted, true);
        }
        processBuckets();
        checkChanged();
    }

    /** Synchronizacja z klientem, komparatory i światło po zmianie zawartości. */
    private void checkChanged() {
        FluidStack fs = tank.getFluid();
        String name = fs == null ? "" : fs.getFluid().getName();
        int amount = tank.getFluidAmount();
        if (amount == lastAmount && name.equals(lastFluid)) return;
        lastAmount = amount;
        lastFluid = name;
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
        int light = lightLevel();
        if (light != lastLight) {
            lastLight = light;
            worldObj.updateLightByType(EnumSkyBlock.Block, xCoord, yCoord, zCoord);
        }
    }

    // ------------------------------------------------------------------ zapis / synchronizacja

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        net.minecraft.nbt.NBTTagList list = new net.minecraft.nbt.NBTTagList();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) continue;
            NBTTagCompound st = new NBTTagCompound();
            st.setByte("Slot", (byte) i);
            slots[i].writeToNBT(st);
            list.appendTag(st);
        }
        tag.setTag("Items", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        java.util.Arrays.fill(slots, null);
        net.minecraft.nbt.NBTTagList list = tag.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound st = list.getCompoundTagAt(i);
            int s = st.getByte("Slot");
            if (s >= 0 && s < slots.length) slots[s] = ItemStack.loadItemStackFromNBT(st);
        }
        tank.setFluid(null);
        tank.readFromNBT(tag.getCompoundTag("Tank"));
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        int light = lightLevel();
        tank.setFluid(null);
        tank.readFromNBT(pkt.func_148857_g().getCompoundTag("Tank"));
        if (light != lightLevel()) worldObj.updateLightByType(EnumSkyBlock.Block, xCoord, yCoord, zCoord);
    }

    // ------------------------------------------------------------------ IFluidHandler

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return tank.fill(resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || !resource.isFluidEqual(tank.getFluid())) return null;
        return tank.drain(resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return tank.drain(maxDrain, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return true;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return true;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[]{tank.getInfo()};
    }

    // ------------------------------------------------------------------ sloty na wiadra (jak w akumulatorze)

    /** Górny slot napełnia wiadro ze zbiornika, dolny wylewa wiadro do zbiornika. */
    public static final int DRAIN = 0, FILL = 1;
    private final ItemStack[] slots = new ItemStack[2];

    private void processBuckets() {
        ItemStack full = slots[FILL];
        if (full != null && !net.minecraftforge.fluids.FluidContainerRegistry.isEmptyContainer(full)) {
            FluidStack c = net.minecraftforge.fluids.FluidContainerRegistry.getFluidForFilledItem(full);
            ItemStack emptied = net.minecraftforge.fluids.FluidContainerRegistry.drainFluidContainer(full);
            if (c != null && emptied != null && tank.fill(c, false) == c.amount) {
                tank.fill(c, true);
                slots[FILL] = emptied;
                markDirty();
            }
        }
        ItemStack empty = slots[DRAIN];
        if (empty != null && tank.getFluid() != null && net.minecraftforge.fluids.FluidContainerRegistry.isEmptyContainer(empty)) {
            ItemStack filled = net.minecraftforge.fluids.FluidContainerRegistry.fillFluidContainer(tank.getFluid(), empty);
            FluidStack c = filled == null ? null : net.minecraftforge.fluids.FluidContainerRegistry.getFluidForFilledItem(filled);
            if (c != null) {
                FluidStack d = tank.drain(c.amount, false);
                if (d != null && d.amount == c.amount) {
                    tank.drain(c.amount, true);
                    slots[DRAIN] = filled;
                    markDirty();
                }
            }
        }
    }

    public void dropBuckets() {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) continue;
            net.minecraft.entity.item.EntityItem e = new net.minecraft.entity.item.EntityItem(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, slots[i]);
            worldObj.spawnEntityInWorld(e);
            slots[i] = null;
        }
    }

    @Override
    public int getSizeInventory() {
        return slots.length;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (slots[i] == null) return null;
        ItemStack out = slots[i].splitStack(n);
        if (slots[i].stackSize <= 0) slots[i] = null;
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack stack) {
        slots[i] = stack;
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return getBlockType().getUnlocalizedName() + ".name";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUseableByPlayer(net.minecraft.entity.player.EntityPlayer player) {
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this && player.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
    }

    @Override
    public void openInventory() {
    }

    @Override
    public void closeInventory() {
    }

    @Override
    public boolean isItemValidForSlot(int i, ItemStack stack) {
        if (stack == null) return false;
        boolean empty = net.minecraftforge.fluids.FluidContainerRegistry.isEmptyContainer(stack);
        return i == DRAIN ? empty : !empty && net.minecraftforge.fluids.FluidContainerRegistry.isFilledContainer(stack);
    }
}
