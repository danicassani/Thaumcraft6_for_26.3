package thaumcraft.transfer;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A transactional view of a slot owned by a block entity. */
public final class ItemSlot implements ResourceHandler<ItemResource> {
    private final Supplier<ItemStack> read;
    private final Consumer<ItemStack> write;
    private final int capacity;
    private final Predicate<ItemStack> accepts;
    private final Predicate<ItemStack> extracts;
    private final SnapshotJournal<ItemStack> journal;

    public ItemSlot(Supplier<ItemStack> read, Consumer<ItemStack> write, int capacity,
                    Predicate<ItemStack> accepts, Predicate<ItemStack> extracts, Consumer<ItemStack> changed) {
        this.read = read;
        this.write = write;
        this.capacity = capacity;
        this.accepts = accepts;
        this.extracts = extracts;
        this.journal = new SnapshotJournal<>() {
            @Override protected ItemStack createSnapshot() { return read.get().copy(); }
            @Override protected void revertToSnapshot(ItemStack previous) { write.accept(previous); }
            @Override protected void onRootCommit(ItemStack previous) { changed.accept(previous); }
        };
    }

    @Override public int size() { return 1; }
    @Override public ItemResource getResource(int slot) {
        Objects.checkIndex(slot, 1);
        return ItemResource.of(read.get());
    }
    @Override public long getAmountAsLong(int slot) {
        Objects.checkIndex(slot, 1);
        return read.get().getCount();
    }
    @Override public long getCapacityAsLong(int slot, ItemResource resource) {
        Objects.checkIndex(slot, 1);
        return Math.min(capacity, resource.isEmpty() ? capacity : resource.toStack().getMaxStackSize());
    }
    @Override public boolean isValid(int slot, ItemResource resource) {
        Objects.checkIndex(slot, 1);
        return !resource.isEmpty() && accepts.test(resource.toStack());
    }
    @Override public int insert(int slot, ItemResource resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (!isValid(slot, resource)) return 0;
        var current = read.get();
        if (!current.isEmpty() && !resource.equals(ItemResource.of(current))) return 0;
        int inserted = Math.min(amount, getCapacityAsInt(slot, resource) - current.getCount());
        if (inserted <= 0) return 0;
        journal.updateSnapshots(tx);
        write.accept(resource.toStack(current.getCount() + inserted));
        return inserted;
    }
    @Override public int extract(int slot, ItemResource resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        Objects.checkIndex(slot, 1);
        var current = read.get();
        if (current.isEmpty() || !resource.equals(ItemResource.of(current)) || !extracts.test(current)) return 0;
        int extracted = Math.min(amount, current.getCount());
        if (extracted == 0) return 0;
        journal.updateSnapshots(tx);
        write.accept(current.copyWithCount(current.getCount() - extracted));
        return extracted;
    }
}
