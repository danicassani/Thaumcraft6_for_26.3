package thaumcraft.warp;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraft.server.level.ServerPlayer;
/** Private audiovisual signals; no world-changing request is accepted from clients. */
public final class WarpFeedback {
 public record Pulse(int kind) implements CustomPacketPayload {
        public static final Type<Pulse> TYPE = new Type<>(Identifier.fromNamespaceAndPath("thaumcraft", "warp_feedback"));
        @Override public Type<Pulse> type() { return TYPE; }
public Pulse{if(kind<1||kind>2)throw new IllegalArgumentException("Invalid warp signal");}}
 public static volatile int pending;
 public static void send(ServerPlayer p,int kind){if(p.connection!=null)PacketDistributor.sendToPlayer(p, new Pulse(kind));}
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(Pulse.TYPE, StreamCodec.ofMember((m,b)->b.writeVarInt(m.kind()), b->new Pulse(b.readVarInt())), (m,c)->pending=m.kind());
    }
}
