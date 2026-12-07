package thaumcraft.client;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
@EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class WarpFeedbackClient {
 @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){int k=thaumcraft.warp.WarpFeedback.pending;if(k==0)return;thaumcraft.warp.WarpFeedback.pending=0;var mc=net.minecraft.client.Minecraft.getInstance();if(mc.player==null||thaumcraft.config.ThaumcraftConfig.nostress.get())return;if(k==1)mc.player.playSound(net.minecraft.sounds.SoundEvents.CREEPER_PRIMED,1,.5F);else mc.player.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(),4,.7F);}
}
