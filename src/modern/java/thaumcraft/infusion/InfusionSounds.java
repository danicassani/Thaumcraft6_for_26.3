package thaumcraft.infusion;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.*;
public final class InfusionSounds {
 private static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,"thaumcraft");
 public static final DeferredHolder<SoundEvent, SoundEvent> DUST=sound("dust"),START=sound("infusion_start"),FAIL=sound("infusion_fail"),COMPLETE=sound("infusion_complete");
 private static DeferredHolder<SoundEvent, SoundEvent> sound(String name){return SOUNDS.register(name,()->SoundEvent.createVariableRangeEvent(thaumcraft.content.SimpleContent.id(name)));}
 public static void register(net.neoforged.bus.api.IEventBus bus){SOUNDS.register(bus);}
}
