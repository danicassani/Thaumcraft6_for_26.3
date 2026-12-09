package thaumcraft.client;
import java.util.*;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.infusion.*;
@EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class StabilizationColors {
    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.BlockTintSources e){e.register(List.of(new BlockTintSource(){public int color(BlockState s){int charge=s.getValue(InfusionBlock.CHARGE);int v=charge==0?76:127+128*charge/15;return 0xff000000|v<<16|v<<8|v;}public Set<Property<?>> relevantProperties(){return Set.of(InfusionBlock.CHARGE);}}),InfusionContent.STABILIZER.get(),InfusionContent.INLAY.get());}
}
