package thaumcraft.equipment;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.server.level.ServerPlayer;
public final class CloudJump {
    public record Request() implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath("thaumcraft", "cloud_jump"));
        @Override public Type<Request> type() { return TYPE; }
}
    public static void register(){NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post.class, e->{if(e.getEntity() instanceof ServerPlayer p&&(p.onGround()||p.isInWater()||p.onClimbable()))p.getPersistentData().putBoolean("tc_cloud_used",false);});}
    public static boolean jump(ServerPlayer p){if(AccessorySlots.find(p,"ring_cloud").isEmpty()||!p.isAlive()||p.isSpectator()||p.onGround()||p.isPassenger()||p.onClimbable()||p.isInWater()||p.getAbilities().flying||p.getPersistentData().getBooleanOr("tc_cloud_used",false))return false;p.getPersistentData().putBoolean("tc_cloud_used",true);var motion=p.getDeltaMovement();double boost=.75;var jump=p.getEffect(net.minecraft.world.effect.MobEffects.JUMP_BOOST);if(jump!=null)boost+=(jump.getAmplifier()+1)*.1;double x=motion.x,z=motion.z;if(p.isSprinting()){double yaw=p.getYRot()*Math.PI/180;x-=Math.sin(yaw)*.2;z+=Math.cos(yaw)*.2;}p.setDeltaMovement(x,boost,z);p.syncVelocity=true;p.fallDistance=0;p.level().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,p.getX(),p.getY(),p.getZ(),12,.3,.1,.3,.03);return true;}
    public static void request(){ClientPacketDistributor.sendToServer(new Request());}
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Request.TYPE, StreamCodec.ofMember((m,b)->{}, b->new Request()), (m,c)->{if (c.player() instanceof ServerPlayer p) jump(p);});
    }
}
