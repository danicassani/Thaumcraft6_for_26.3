package thaumcraft.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import thaumcraft.aura.AuraManager;

/** 1 vis -> 1000 FE, capacity 1000, powered off by redstone, output <=20 FE/tick. */
public final class VisGeneratorEntity extends AuraDeviceEntity implements EnergyHandler {
    private int energy;
    public VisGeneratorEntity(BlockPos pos, BlockState state) { super(DeviceContent.GENERATOR_TYPE.get(), pos, state); }
    @Override public void serverTick() {
        if (!(level instanceof ServerLevel server) || getBlockState().getValue(AuraDeviceBlock.POWERED)) return;
        int before = energy;
        if (energy == 0) {
            float available = AuraManager.drainVis(server, worldPosition, 1, true);
            int produced = (int)(available * 1000);
            // Do not consume fractions too small to produce even one FE.
            if (produced > 0) energy = (int)(AuraManager.drainVis(server, worldPosition, produced / 1000F, false) * 1000 + .0001F);
        }
        Direction face = getBlockState().getValue(AuraDeviceBlock.FACING);
        BlockPos target = worldPosition.relative(face);
        if (energy > 0 && server.hasChunkAt(target)) {
            var receiver = server.getCapability(Capabilities.Energy.BLOCK, target, face.getOpposite());
            if (receiver != null) {
                try (var tx = Transaction.openRoot()) {
                    int offered = Math.min(20, energy);
                    int accepted = Math.clamp(receiver.insert(offered, tx), 0, offered);
                    tx.commit();
                    energy -= accepted;
                }
            }
        }
        if (energy != before) { setChanged(); if ((energy == 0) != (before == 0)) sync(); }
    }
    public EnergyHandler energyHandler(Direction side) {
        return !isRemoved() && side == getBlockState().getValue(AuraDeviceBlock.FACING) ? this : null;
    }
    @Override protected void saveAdditional(ValueOutput output) { super.saveAdditional(output); output.putInt("energy", energy); }
    @Override protected void loadAdditional(ValueInput input) { super.loadAdditional(input); energy = Math.clamp(input.getIntOr("energy", 0), 0, 1000); }
    // The generator pushes energy into the adjacent receiver.
    @Override public int insert(int amount, TransactionContext tx) { return 0; }
    @Override public int extract(int amount, TransactionContext tx) { return 0; }
    @Override public long getAmountAsLong() { return energy; }
    @Override public long getCapacityAsLong() { return 1000; }
}
