package thaumcraft.alchemy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import thaumcraft.content.SimpleContent;

public final class CrucibleEffects {
    private static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES =
        DeferredRegister.create(Registries.PARTICLE_TYPE, "thaumcraft");
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, "thaumcraft");
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, SimpleParticleType> FLUX_SMOKE =
        PARTICLES.register("crucible_flux", () -> new SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, SimpleParticleType> FROTH =
        PARTICLES.register("crucible_froth", () -> new SimpleParticleType(false));
    private static final DeferredHolder<SoundEvent, SoundEvent> SPILL =
        SOUNDS.register("spill", () -> SoundEvent.createVariableRangeEvent(SimpleContent.id("spill")));

    private CrucibleEffects() {}

    static void register(IEventBus bus) {
        PARTICLES.register(bus);
        SOUNDS.register(bus);
    }

    static int puffs(float amount) {
        return amount > 0 ? Math.clamp((int) Math.ceil(amount), 1, 24) : 0;
    }

    static void pollution(ServerLevel level, BlockPos pos, float amount, boolean spill) {
        int count = puffs(amount);
        if (count > 0) level.sendParticles(FLUX_SMOKE.get(), pos.getX()+.5, pos.getY()+.89, pos.getZ()+.5,
            count, .18, .025, .18, 0);
        if (spill || count > 0)
            level.playSound(null, pos, SPILL.get(), SoundSource.BLOCKS, spill ? .4F : .18F, 1);
    }

    static void boil(ServerLevel level, BlockPos pos, double surface, boolean overflow) {
        level.sendParticles(FROTH.get(), pos.getX()+.5, pos.getY()+surface, pos.getZ()+.5, 3, .17, .01, .17, 0);
        if (overflow) level.sendParticles(ParticleTypes.SPLASH, pos.getX()+.5, pos.getY()+.99, pos.getZ()+.5,
            5, .33, .035, .33, .09);
    }

    static void splash(ServerLevel level, BlockPos pos, double surface, boolean crafted) {
        level.sendParticles(ParticleTypes.SPLASH, pos.getX()+.5, pos.getY()+surface, pos.getZ()+.5,
            8, .2, .035, .2, .13);
        if (crafted) level.sendParticles(ParticleTypes.END_ROD, pos.getX()+.5, pos.getY()+1.03, pos.getZ()+.5,
            6, .13, .08, .13, .03);
    }
}
