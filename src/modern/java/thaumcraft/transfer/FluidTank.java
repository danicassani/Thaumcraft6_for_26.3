package thaumcraft.transfer;

import java.util.function.Predicate;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class FluidTank extends FluidStacksResourceHandler {
    private final Predicate<FluidStack> accepts;
    public FluidTank(int capacity, Predicate<FluidStack> accepts) {
        super(1, capacity);
        this.accepts = accepts;
    }

    public FluidStack getFluid() { return stacks.getFirst(); }
    public int getFluidAmount() { return getAmountAsInt(0); }
    public boolean isEmpty() { return getFluid().isEmpty(); }
    public void setFluid(FluidStack fluid) { set(0, FluidResource.of(fluid), fluid.getAmount()); }

    @Override public boolean isValid(int slot, FluidResource resource) {
        return !resource.isEmpty() && accepts.test(resource.toStack(1));
    }

    public int fill(FluidStack stack) {
        if (stack.isEmpty()) return 0;
        try (var tx = Transaction.openRoot()) {
            int filled = insert(0, FluidResource.of(stack), stack.getAmount(), tx);
            tx.commit();
            return filled;
        }
    }

    public FluidStack drain(int amount) {
        var resource = getResource(0);
        if (resource.isEmpty() || amount <= 0) return FluidStack.EMPTY;
        try (var tx = Transaction.openRoot()) {
            int drained = extract(0, resource, amount, tx);
            tx.commit();
            return resource.toStack(drained);
        }
    }

    protected void onContentsChanged() {}
    @Override protected final void onContentsChanged(int slot, FluidStack previous) { onContentsChanged(); }
}
