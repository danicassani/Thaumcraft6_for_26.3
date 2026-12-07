package thaumcraft.transfer;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/** Item storage for block entities that use a mutable stack internally. */
public class ItemInventory extends ItemStacksResourceHandler {
    public ItemInventory(int size) {
        super(size);
    }

    public ItemStack getStackInSlot(int slot) {
        return stacks.get(slot);
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        set(slot, ItemResource.of(stack), stack.getCount());
    }

    public int getSlotLimit(int slot) {
        return 64;
    }

    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }

    @Override public final boolean isValid(int slot, ItemResource resource) {
        return !resource.isEmpty() && isItemValid(slot, resource.toStack());
    }

    @Override protected int getCapacity(int slot, ItemResource resource) {
        return Math.min(getSlotLimit(slot), super.getCapacity(slot, resource));
    }

    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return ItemTransfers.insert(this, slot, stack, simulate);
    }

    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemTransfers.extract(this, slot, amount, simulate);
    }

    protected void onContentsChanged(int slot) {}

    @Override protected final void onContentsChanged(int slot, ItemStack previous) {
        onContentsChanged(slot);
    }
}
