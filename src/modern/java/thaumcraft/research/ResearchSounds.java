package thaumcraft.research;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import thaumcraft.content.SimpleContent;

public final class ResearchSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, "thaumcraft");
    public static final RegistryObject<SoundEvent> LEARN = sound("learn");
    public static final RegistryObject<SoundEvent> CLACK = sound("clack");
    public static final RegistryObject<SoundEvent> PAGE = sound("page");
    public static final RegistryObject<SoundEvent> PAGE_TURN = sound("pageturn");
    public static final RegistryObject<SoundEvent> WRITE = sound("write");

    private ResearchSounds() {}

    private static RegistryObject<SoundEvent> sound(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(SimpleContent.id(id)));
    }

    static void register(BusGroup bus) { SOUNDS.register(bus); }
}
