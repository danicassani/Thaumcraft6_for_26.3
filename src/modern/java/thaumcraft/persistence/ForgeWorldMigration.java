package thaumcraft.persistence;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;

/** Offline conversion for closed Minecraft 26.3 worlds from the Forge port. */
public final class ForgeWorldMigration {
    private static final Set<String> THAUMCRAFT_KEYS = Set.of(
            "thaumcraft:knowledge", "thaumcraft:warp", "thaumcraft:accessories",
            "thaumcraft:alchemy_output", "thaumcraft_pech_returned",
            "tc_accessory_open", "tc_cloud_used", "tc_mirror_exit", "tc_mirror_until",
            "tc_runic_charge", "tc_runic_next", "tc_warp_next");
    private static final Pattern REGION = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");
    private static final Pattern PLAYER = Pattern.compile("[0-9a-fA-F-]{36}\\.dat(?:_old)?");
    private static final long NBT_LIMIT = 128L * 1024 * 1024;

    private ForgeWorldMigration() {}

    public static void main(String[] args) throws IOException {
        if (args.length != 2) throw new IllegalArgumentException("Expected a closed Forge world and a new destination directory");
        int containers = migrate(Path.of(args[0]), Path.of(args[1]));
        System.out.printf("Migrated %d NBT containers into %s%n", containers, args[1]);
    }

    static int migrate(Path source, Path destination) throws IOException {
        source = source.toRealPath();
        destination = destination.toAbsolutePath().normalize();
        Path parent = destination.getParent().toRealPath();
        destination = parent.resolve(destination.getFileName());
        if (!Files.isRegularFile(source.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS)
                || destination.startsWith(source) || Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Expected a world with level.dat and a new destination outside that world");
        }

        Path staging = Files.createTempDirectory(parent, ".thaumcraft-migration-");
        try {
            Path lock = source.resolve("session.lock");
            if (Files.exists(lock, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isRegularFile(lock, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Invalid world lock: " + lock);
                try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE); var held = channel.tryLock()) {
                    if (held == null) throw new IOException("Close the world before migrating " + source);
                    copyWorld(source, staging);
                }
            } else {
                copyWorld(source, staging);
            }

            int patched = migrateWorld(staging);
            Files.move(staging, destination);
            return patched;
        } finally {
            if (Files.exists(staging)) {
                try (var files = Files.walk(staging)) {
                    for (var file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
                }
            }
        }
    }

    private static void copyWorld(Path source, Path staging) throws IOException {
        try (var files = Files.walk(source)) {
            for (var file : files.toList()) {
                if (file.equals(source) || file.equals(source.resolve("session.lock"))) continue;
                if (Files.isSymbolicLink(file)) throw new IOException("World contains a symbolic link: " + file);
                var target = staging.resolve(source.relativize(file));
                if (Files.isDirectory(file)) Files.createDirectories(target);
                else if (Files.isRegularFile(file)) Files.copy(file, target);
                else throw new IOException("World contains an unsupported file: " + file);
            }
        }
    }

    private static int migrateWorld(Path world) throws IOException {
        int changed = 0;
        try (var paths = Files.walk(world)) {
            for (var file : paths.filter(Files::isRegularFile).toList()) {
                Path relative = world.relativize(file);
                String name = file.getFileName().toString();
                if (relative.getNameCount() == 1 && (name.equals("level.dat") || name.equals("level.dat_old"))) {
                    var root = NbtIo.readCompressed(file, NbtAccounter.create(NBT_LIMIT));
                    var player = root.getCompoundOrEmpty("Data").getCompound("Player");
                    if (player.isPresent() && migrateEntity(player.get(), file.toString())) {
                        NbtIo.writeCompressed(root, file);
                        changed++;
                    }
                } else if (isPlayerFile(relative)) {
                    var player = NbtIo.readCompressed(file, NbtAccounter.create(NBT_LIMIT));
                    if (migrateEntity(player, file.toString())) {
                        NbtIo.writeCompressed(player, file);
                        changed++;
                    }
                } else if ((relative.startsWith("dimensions") || relative.getNameCount() == 2)
                        && file.getParent().getFileName().toString().equals("entities")) {
                    var region = REGION.matcher(name);
                    if (region.matches()) {
                        changed += migrateRegion(file, Integer.parseInt(region.group(1)), Integer.parseInt(region.group(2)));
                    }
                }
            }
        }
        Path oldConfig = world.resolve("serverconfig/thaumcraft-server.toml");
        if (Files.isRegularFile(oldConfig)) {
            Path config = world.resolve("syncedconfig/thaumcraft-server.toml");
            Files.createDirectories(config.getParent());
            if (!Files.exists(config)) Files.copy(oldConfig, config);
            else if (Files.mismatch(oldConfig, config) != -1) throw new IOException("Conflicting Thaumcraft server configurations");
        }
        return changed;
    }

    private static boolean isPlayerFile(Path file) {
        return (file.getNameCount() == 2 && (file.startsWith("players") || file.startsWith("playerdata"))
                || file.getNameCount() == 3 && file.startsWith(Path.of("players", "data")))
                && PLAYER.matcher(file.getFileName().toString()).matches();
    }

    private static int migrateRegion(Path file, int regionX, int regionZ) throws IOException {
        int changed = 0;
        var info = new RegionStorageInfo("Thaumcraft migration", Level.OVERWORLD, "entities");
        try (var region = new RegionFile(info, file, file.getParent(), true)) {
            for (int z = 0; z < 32; z++) {
                for (int x = 0; x < 32; x++) {
                    var pos = new ChunkPos(regionX * 32 + x, regionZ * 32 + z);
                    if (!region.hasChunk(pos)) continue;
                    String location = file + " " + pos;
                    CompoundTag tag;
                    try (var data = region.getChunkDataInputStream(pos)) {
                        if (data == null) throw new IOException("Could not read " + location);
                        tag = NbtIo.read(data, NbtAccounter.create(NBT_LIMIT));
                    }
                    boolean modified = false;
                    for (var entity : tag.getListOrEmpty("Entities"))
                        if (entity instanceof CompoundTag compound) modified |= migrateEntity(compound, location);
                    if (modified) {
                        try (var out = region.getChunkDataOutputStream(pos)) { NbtIo.write(tag, out); }
                        changed++;
                    }
                }
            }
        }
        return changed;
    }

    static boolean migrateEntity(CompoundTag entity, String location) throws IOException {
        boolean changed = false;
        if (entity.get("ForgeData") instanceof CompoundTag forge) {
            var neo = entity.getCompoundOrEmpty("NeoForgeData");
            for (var key : THAUMCRAFT_KEYS) {
                var old = forge.get(key);
                if (old == null) continue;
                if (entity.contains("NeoForgeData") && !(entity.get("NeoForgeData") instanceof CompoundTag))
                    throw new IOException("Invalid NeoForgeData in " + location);
                var existing = neo.get(key);
                if (existing == null) {
                    neo.put(key, old.copy());
                    changed = true;
                } else if (!existing.equals(old)) {
                    throw new IOException("Conflicting " + key + " in " + location);
                }
            }
            if (changed) entity.put("NeoForgeData", neo);
        }
        for (var passenger : entity.getListOrEmpty("Passengers"))
            if (passenger instanceof CompoundTag compound) changed |= migrateEntity(compound, location);
        var vehicle = entity.getCompoundOrEmpty("RootVehicle").getCompound("Entity");
        if (vehicle.isPresent()) changed |= migrateEntity(vehicle.get(), location);
        return changed;
    }
}
