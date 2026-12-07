package thaumcraft.aura;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Server-to-client only. Clients cannot write or request mutations to world aura. */
public final class AuraNetwork {
    public record Snapshot(Identifier dimension, long chunk, AuraCell cell) implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE = new Type<>(Identifier.fromNamespaceAndPath("thaumcraft", "aura"));
        @Override public Type<Snapshot> type() { return TYPE; }
}
    private static Snapshot clientSnapshot;
    private AuraNetwork() {}
    public static void register() {
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
                var cell = AuraManager.get(player.level(), player.blockPosition());
                if (cell != null) PacketDistributor.sendToPlayer(player, new Snapshot(player.level().dimension().identifier(), player.chunkPosition().pack(), cell));
            }
        });
    }
    public static Snapshot clientSnapshot() { return clientSnapshot; }
    public static void clearClient() { clientSnapshot = null; }
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(Snapshot.TYPE, StreamCodec.ofMember((message, buffer) -> {
                buffer.writeIdentifier(message.dimension()); buffer.writeLong(message.chunk());
                buffer.writeVarInt(message.cell().base()); buffer.writeFloat(message.cell().vis()); buffer.writeFloat(message.cell().flux());
            }, buffer -> new Snapshot(buffer.readIdentifier(), buffer.readLong(), new AuraCell(buffer.readVarInt(), buffer.readFloat(), buffer.readFloat()))), (message, context) -> clientSnapshot = message);
    }
}
