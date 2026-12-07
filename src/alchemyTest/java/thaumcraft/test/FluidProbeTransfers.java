package thaumcraft.test;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class FluidProbeTransfers {
    private FluidProbeTransfers() {}

    static int fill(ResourceHandler<FluidResource> handler, FluidStack stack, boolean simulate) {
        try (var tx = Transaction.openRoot()) {
            int amount = handler.insert(FluidResource.of(stack), stack.getAmount(), tx);
            if (!simulate) tx.commit();
            return amount;
        }
    }

    static FluidStack drain(ResourceHandler<FluidResource> handler, int amount, boolean simulate) {
        var fluid = handler.getResource(0);
        if (fluid.isEmpty()) return FluidStack.EMPTY;
        try (var tx = Transaction.openRoot()) {
            int drained = handler.extract(0, fluid, amount, tx);
            if (!simulate) tx.commit();
            return fluid.toStack(drained);
        }
    }
}
