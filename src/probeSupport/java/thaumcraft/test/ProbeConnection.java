package thaumcraft.test;

import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;

/** Supplies channel attributes to tests that use a player without a network session. */
public final class ProbeConnection extends Connection {
    private final Channel attributes = new EmbeddedChannel();

    public ProbeConnection() {
        super(PacketFlow.SERVERBOUND);
    }

    @Override public Channel channel() {
        return attributes;
    }
}
