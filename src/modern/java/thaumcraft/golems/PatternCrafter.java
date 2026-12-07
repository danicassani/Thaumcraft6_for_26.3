package thaumcraft.golems;

import java.util.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import thaumcraft.transfer.ItemTransfers;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import thaumcraft.aura.AuraManager;
import thaumcraft.devices.AuraDeviceEntity;

/** Ten original repeated-ingredient patterns; physical sided inventories and paid aura. */
public final class PatternCrafter extends AuraDeviceEntity {

    private int pattern;private float power;private int crafts;
    public PatternCrafter(BlockPos p,BlockState s){super(GolemContent.PATTERN_TYPE.get(),p,s);}
    public int pattern(){return pattern;}public float power(){return power;}public int crafts(){return crafts;}
    public static int[] slots(int pattern){return GolemPatterns.slots(pattern);}
    public void cycle(){pattern=(pattern+1)%10;sync();}
    private ResourceHandler<ItemResource> handler(BlockPos pos, Direction face) {
        return level.hasChunkAt(pos) ? level.getCapability(Capabilities.Item.BLOCK, pos, face) : null;
    }

    public boolean craft() {
        if (!(level instanceof ServerLevel server) || server.hasNeighborSignal(worldPosition)) return false;
        var input = handler(worldPosition.above(), Direction.DOWN);
        var output = handler(worldPosition.below(), Direction.UP);
        if (input == null || output == null || input == output || input.size() > 256 || output.size() > 256) return false;

        for (int source = 0; source < input.size(); source++) {
            var sample = ItemTransfers.extract(input, source, 1, true);
            if (sample.isEmpty()) continue;
            var grid = new ArrayList<ItemStack>(Collections.nCopies(9, ItemStack.EMPTY));
            var patternSlots = GolemPatterns.slots(pattern);
            for (int slot : patternSlots) grid.set(slot, sample.copy());
            var matrix = CraftingInput.ofPositioned(3, 3, grid).input();
            var match = server.recipeAccess().getRecipeFor(RecipeType.CRAFTING, matrix, server);
            if (match.isEmpty()) continue;
            var recipe = match.get().value();
            var result = recipe.assemble(matrix);
            if (result.isEmpty() || !result.isItemEnabled(server.enabledFeatures())) continue;
            var outputs = new ArrayList<ItemStack>();
            outputs.add(result);
            for (var remainder : recipe.getRemainingItems(matrix))
                if (!remainder.isEmpty()) outputs.add(remainder);

            try (var tx = Transaction.openRoot()) {
                var material = ItemResource.of(sample);
                if (input.extract(material, patternSlots.length, tx) != patternSlots.length) continue;
                boolean fits = true;
                for (var stack : outputs) {
                    if (ResourceHandlerUtil.insertStacking(output, ItemResource.of(stack), stack.getCount(), tx) != stack.getCount()) {
                        fits = false;
                        break;
                    }
                }
                if (!fits) continue;
                if (power < 1) {
                    float available = AuraManager.drainVis(server, worldPosition, 5 - power, true);
                    if (power + available < .9999F) return false;
                    power += AuraManager.drainVis(server, worldPosition, 5 - power, false);
                    sync();
                }
                if (power < .9999F) return false;
                tx.commit();
            }
            power = Math.max(0, power - 1);
            crafts = crafts == Integer.MAX_VALUE ? 0 : crafts + 1;
            sync();
            server.levelEvent(2001, worldPosition, Block.getId(Blocks.CRAFTING_TABLE.defaultBlockState()));
            return true;
        }
        return false;
    }
    public void serverTick(){if(level.getGameTime()%20==0)craft();}
    protected void saveAdditional(ValueOutput o){super.saveAdditional(o);o.putInt("pattern",pattern);o.putFloat("power",power);o.putInt("crafts",crafts);}
    protected void loadAdditional(ValueInput i){super.loadAdditional(i);pattern=Math.clamp(i.getIntOr("pattern",0),0,9);float fuel=i.getFloatOr("power",0);power=Float.isFinite(fuel)?Math.clamp(fuel,0,5):0;crafts=Math.max(0,i.getIntOr("crafts",0));}
}
