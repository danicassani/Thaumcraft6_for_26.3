package thaumcraft.research;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import thaumcraft.content.SimpleContent;

public final class ResearchSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, "thaumcraft");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEARN = sound("learn");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLACK = sound("clack");
    public static final DeferredHolder<SoundEvent, SoundEvent> PAGE = sound("page");
    public static final DeferredHolder<SoundEvent, SoundEvent> PAGE_TURN = sound("pageturn");
    public static final DeferredHolder<SoundEvent, SoundEvent> WRITE = sound("write");

    private ResearchSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(SimpleContent.id(id)));
    }

    static void register(IEventBus bus) { SOUNDS.register(bus); }
}
