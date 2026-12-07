package thaumcraft.client;

import java.util.List;
import net.minecraft.client.color.block.BlockTintSources;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;
import thaumcraft.content.LuminousContent;

@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class LuminousColors {
    private LuminousColors() {}
    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.BlockTintSources event) {
        LuminousContent.BLOCKS.forEach((name, block) -> event.register(List.of(BlockTintSources.constant(0xFF000000 | LuminousContent.COLORS.get(name))), block.get()));
    }
}
