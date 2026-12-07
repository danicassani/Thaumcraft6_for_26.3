package thaumcraft.client;

import java.util.List;
import net.minecraft.client.color.block.BlockTintSources;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.trees.TreeContent;

/** Original greatwood biome tint; silverwood keeps its own pale texture colors. */
@EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class TreeColors {
    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(BlockTintSources.foliage()),TreeContent.BLOCKS.get("leaves_greatwood").get());
        event.register(List.of(BlockTintSources.constant(-1)),TreeContent.BLOCKS.get("leaves_silverwood").get());
    }
}
