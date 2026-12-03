package thaumcraft.research;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** Transient notices for committed gameplay rewards. The saved knowledge remains authoritative. */
public final class ResearchFeedback {
    public enum Kind { OBSERVATION, THEORY, COMPLETE, ADDENDUM, DISCOVERY }

    public record Notice(Kind kind, int index, int amount) {
        public Notice {
            int limit = kind.ordinal() < 2 ? ResearchCatalog.CATEGORIES.size() : ResearchCatalog.ENTRIES.size();
            if (index < 0 || index >= limit || amount < 1 || amount > KnowledgeState.MAX_POINTS)
                throw new IllegalArgumentException("Invalid research notice");
        }
    }

    private record Report(List<Notice> notices) {}
    private static final int LIMIT = 64;
    private static final SimpleChannel CHANNEL = ChannelBuilder.named("thaumcraft:research_feedback")
        .networkProtocolVersion(1).simpleChannel();
    private static final ArrayDeque<Notice> client = new ArrayDeque<>();

    private ResearchFeedback() {}

    public static void register() {
        CHANNEL.messageBuilder(Report.class, NetworkDirection.PLAY_TO_CLIENT)
            .encoder((report, buf) -> {
                buf.writeVarInt(report.notices().size());
                for (var notice : report.notices()) {
                    buf.writeEnum(notice.kind());
                    buf.writeVarInt(notice.index());
                    buf.writeVarInt(notice.amount());
                }
            })
            .decoder(buf -> {
                int size = buf.readVarInt();
                if (size < 1 || size > LIMIT) throw new IllegalArgumentException("Invalid research report size");
                var notices = new ArrayList<Notice>(size);
                for (int i = 0; i < size; i++)
                    notices.add(new Notice(buf.readEnum(Kind.class), buf.readVarInt(), buf.readVarInt()));
                return new Report(List.copyOf(notices));
            })
            .consumerMainThread((report, context) -> {
                for (var notice : report.notices()) {
                    if (client.size() == LIMIT) client.removeFirst();
                    client.addLast(notice);
                }
            }).add().build();
    }

    public static Notice poll() { return client.pollFirst(); }
    public static void clear() { client.clear(); }

    public static void earned(Player player, KnowledgeState previous, KnowledgeState next) {
        if (!(player instanceof ServerPlayer server) || server.connection == null || !server.connection.isAcceptingMessages()) return;
        var notices = between(previous, next);
        for (int i = 0; i < notices.size(); i += LIMIT) {
            var batch = notices.subList(i, Math.min(i + LIMIT, notices.size()));
            CHANNEL.send(new Report(batch), PacketDistributor.PLAYER.with(server));
        }
    }

    public static List<Notice> between(KnowledgeState previous, KnowledgeState next) {
        var notices = new ArrayList<Notice>();
        for (var kind : List.of(Kind.OBSERVATION, Kind.THEORY)) {
            int unit = ResearchCatalog.progression(kind.name());
            for (int i = 0; i < ResearchCatalog.CATEGORIES.size(); i++) {
                String category = ResearchCatalog.CATEGORIES.get(i);
                int added = next.raw(kind.name(), category) / unit - previous.raw(kind.name(), category) / unit;
                if (added > 0) notices.add(new Notice(kind, i, added));
            }
        }
        if (!previous.stages().equals(next.stages()) || !previous.flags().equals(next.flags())) {
            for (int i = 0; i < ResearchCatalog.ENTRIES.size(); i++) {
                var topic = ResearchCatalog.ENTRIES.get(i);
                if (topic.key().startsWith("!") || !ResearchCatalog.categoryUnlocked(next, topic.category())) continue;
                if (ResearchCatalog.knows(next, topic.key()) && !ResearchCatalog.knows(previous, topic.key()))
                    notices.add(new Notice(Kind.COMPLETE, i, 1));
                else if (topic.addenda().stream().anyMatch(a -> ResearchCatalog.addendumVisible(next, topic, a)
                    && !ResearchCatalog.addendumVisible(previous, topic, a)))
                    notices.add(new Notice(Kind.ADDENDUM, i, 1));
                else if (!topic.key().equals("FIRSTSTEPS") && ResearchService.available(next, topic)
                    && (!ResearchService.available(previous, topic) || !ResearchCatalog.categoryUnlocked(previous, topic.category())))
                    notices.add(new Notice(Kind.DISCOVERY, i, 1));
            }
        }
        return List.copyOf(notices);
    }
}
