package thaumcraft.thaumaturgy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import thaumcraft.content.SimpleContent;

public record FocalName(int containerId, String name) implements CustomPacketPayload {
    public static final int LIMIT = 50;
    private static final Type<FocalName> TYPE = new Type<>(SimpleContent.id("focal_name"));
    private static final StreamCodec<RegistryFriendlyByteBuf, FocalName> CODEC = StreamCodec.ofMember(
            (message, buffer) -> {
                buffer.writeVarInt(message.containerId);
                buffer.writeUtf(message.name, LIMIT);
            },
            buffer -> new FocalName(buffer.readVarInt(), buffer.readUtf(LIMIT)));

    @Override public Type<FocalName> type() { return TYPE; }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (message, context) -> {
            var player = context.player();
            if (player.containerMenu instanceof FocalMenu menu && menu.containerId == message.containerId) {
                menu.craftNamed(player, message.name);
            }
        });
    }
}
