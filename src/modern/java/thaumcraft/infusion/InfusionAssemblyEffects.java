package thaumcraft.infusion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class InfusionAssemblyEffects {
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xffdf8c, .9F);

    private InfusionAssemblyEffects() {}

    static void begin(ServerLevel level, Player player, BlockPos matrix) {
        Vec3 hand = player.getEyePosition().add(0, -.3, 0);
        Vec3 target = Vec3.atCenterOf(matrix);
        for (int i = 0; i <= 8; i++) {
            Vec3 point = hand.lerp(target, i / 8.0);
            level.sendParticles(GOLD, point.x, point.y, point.z, 5, .08, .08, .08, 0);
        }
        level.playSound(null, matrix, InfusionSounds.DUST.get(), SoundSource.PLAYERS, .33F, 1);
    }

    static void sparkle(ServerLevel level, BlockPos column, BlockPos matrix) {
        Vec3 start = Vec3.atCenterOf(matrix);
        Vec3 end = Vec3.atCenterOf(column);
        for (int i = 1; i <= 5; i++) {
            Vec3 point = start.lerp(end, i / 5.0);
            level.sendParticles(GOLD, point.x, point.y, point.z, 3, .12, .12, .12, 0);
        }
        level.sendParticles(GOLD, end.x, end.y-.4, end.z, 14, .48, .55, .48, 0);
    }

    static void transform(ServerLevel level, BlockPos column, BlockState stone) {
        Vec3 center = Vec3.atCenterOf(column);
        level.sendParticles(ParticleTypes.WITCH, center.x, center.y, center.z, 18, .35, .50, .35, .04);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stone), center.x, center.y, center.z, 12, .25, .48, .25, .08);
    }
}
