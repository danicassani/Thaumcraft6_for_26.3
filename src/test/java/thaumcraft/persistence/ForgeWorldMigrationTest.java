package thaumcraft.persistence;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ForgeWorldMigrationTest {
    @TempDir Path temp;

    @Test
    void migratesPlayerAndEntityRegionOnCopyOnly() throws IOException {
        var world = Files.createDirectory(temp.resolve("forge"));
        var playerFile = Files.createDirectories(world.resolve("players/data"))
                .resolve("cf92111f-079e-4d2d-84a4-6bcad3073f8a.dat");
        var entityDir = Files.createDirectories(world.resolve("dimensions/minecraft/overworld/entities"));
        var original = forgeEntity("thaumcraft:knowledge", "known");
        NbtIo.writeCompressed(original, playerFile);
        NbtIo.writeCompressed(new CompoundTag(), world.resolve("level.dat"));
        var configDir = Files.createDirectories(world.resolve("serverconfig"));
        Files.writeString(configDir.resolve("thaumcraft-server.toml"), "example = true");
        var entity = forgeEntity("tc_mirror_exit", "mirror");
        var entities = new ListTag();
        entities.add(entity);
        var chunk = new CompoundTag();
        chunk.put("Entities", entities);
        var info = new RegionStorageInfo("test", Level.OVERWORLD, "entities");
        var chunkPos = new ChunkPos(-1, 0);
        try (var region = new RegionFile(info, entityDir.resolve("r.-1.0.mca"), entityDir, true);
                var out = region.getChunkDataOutputStream(chunkPos)) {
            NbtIo.write(chunk, out);
        }

        var converted = temp.resolve("neo");
        assertEquals(2, ForgeWorldMigration.migrate(world, converted));
        assertEquals(original, NbtIo.readCompressed(playerFile, NbtAccounter.unlimitedHeap()));
        var player = NbtIo.readCompressed(converted.resolve(world.relativize(playerFile)), NbtAccounter.unlimitedHeap());
        var data = player.getCompoundOrEmpty("NeoForgeData");
        assertEquals("known", data.getStringOr("thaumcraft:knowledge", ""));
        assertFalse(data.contains("another_mod:key"));
        assertFalse(ForgeWorldMigration.migrateEntity(player, "player"));
        assertEquals("example = true", Files.readString(converted.resolve("syncedconfig/thaumcraft-server.toml")));

        var convertedEntities = converted.resolve(world.relativize(entityDir));
        try (var region = new RegionFile(info, convertedEntities.resolve("r.-1.0.mca"), convertedEntities, true);
                var in = region.getChunkDataInputStream(chunkPos)) {
            assertNotNull(in);
            var upgraded = NbtIo.read(in).getListOrEmpty("Entities").getCompoundOrEmpty(0);
            assertEquals("mirror", upgraded.getCompoundOrEmpty("NeoForgeData").getStringOr("tc_mirror_exit", ""));
        }
        assertEquals(0, ForgeWorldMigration.migrate(converted, temp.resolve("idempotent")));
    }

    @Test
    void conflictingProgressLeavesOriginalAndDestinationUntouched() throws IOException {
        var world = Files.createDirectory(temp.resolve("conflict"));
        var tag = forgeEntity("thaumcraft:warp", "old");
        tag.put("NeoForgeData", compound("thaumcraft:warp", "new"));
        var players = Files.createDirectories(world.resolve("players"));
        var player = players.resolve("cf92111f-079e-4d2d-84a4-6bcad3073f8a.dat");
        NbtIo.writeCompressed(tag, player);
        NbtIo.writeCompressed(new CompoundTag(), world.resolve("level.dat"));
        var destination = temp.resolve("destination");

        assertThrows(IOException.class, () -> ForgeWorldMigration.migrate(world, destination));
        assertFalse(Files.exists(destination));
        assertEquals(tag, NbtIo.readCompressed(player, NbtAccounter.unlimitedHeap()));
    }

    private static CompoundTag forgeEntity(String key, String value) {
        var entity = new CompoundTag();
        var data = compound(key, value);
        data.putInt("another_mod:key", 42);
        entity.put("ForgeData", data);
        return entity;
    }

    private static CompoundTag compound(String key, String value) {
        var tag = new CompoundTag();
        tag.putString(key, value);
        return tag;
    }
}
