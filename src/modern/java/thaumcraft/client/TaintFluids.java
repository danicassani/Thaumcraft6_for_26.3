package thaumcraft.client;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import thaumcraft.taint.TaintContent;

@EventBusSubscriber(modid = "thaumcraft", value = Dist.CLIENT)
public final class TaintFluids {
    private static final Identifier GOO = Identifier.parse("thaumcraft:blocks/flux_goo");

    @SubscribeEvent
    public static void registerModels(RegisterFluidModelsEvent event) {
        for (var fluid : java.util.List.of(TaintContent.DEATH, TaintContent.PURE)) {
            var still = new Material(Identifier.parse(fluid.texture), true);
            var flow = new Material(flowingTexture(fluid), true);
            event.register(new FluidModel.Unbaked(still, flow, null, net.minecraft.client.color.block.BlockTintSources.constant(fluid.color)), fluid.source, fluid.flowing);
        }
        var goo = new Material(GOO);
        event.register(new FluidModel.Unbaked(goo, goo, null, null), TaintContent.GOO_FLUID);
    }

    private static Identifier flowingTexture(TaintContent.FluidSet fluid) {
        return Identifier.parse(fluid == TaintContent.PURE ? "minecraft:block/water_flow" : fluid.texture);
    }
}
