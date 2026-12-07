package thaumcraft.transfer;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import thaumcraft.alchemy.AlchemyContent;
import thaumcraft.alchemy.AlchemyMachine;

@ExtendWith(EphemeralTestServerProvider.class)
class NeoForgeServerSmokeTest {
    @Test
    void loadsRecipesAndCrucibleTransactions(MinecraftServer server) throws Exception {
        server.submit(() -> {
            var crucible = new AlchemyMachine(BlockPos.ZERO, AlchemyContent.CRUCIBLE.get().defaultBlockState());
            var water = crucible.water;
            var resource = FluidResource.of(Fluids.WATER);
            try (var tx = Transaction.openRoot()) {
                assertEquals(1000, water.insert(resource, 1000, tx));
            }
            assertEquals(0, water.getAmountAsInt(0));
            try (var tx = Transaction.openRoot()) {
                assertEquals(1000, water.insert(resource, 1000, tx));
                tx.commit();
            }
            assertEquals(1000, water.getAmountAsInt(0));
            assertTrue(server.getRecipeManager().getRecipes().stream()
                    .anyMatch(recipe -> recipe.id().identifier().toString().equals("thaumcraft:crucible/nitor")));
        }).get(60, TimeUnit.SECONDS);
    }
}
