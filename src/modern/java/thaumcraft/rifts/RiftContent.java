package thaumcraft.rifts;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.neoforged.neoforge.registries.DeferredHolder;
import thaumcraft.Registrar;
import thaumcraft.content.SimpleContent;

public final class RiftContent {
    public static final DeferredHolder<EntityType<?>, EntityType<FluxRiftEntity>> RIFT=Registrar.ENTITIES.register("flux_rift",()->EntityType.Builder.<FluxRiftEntity>of(FluxRiftEntity::new,MobCategory.MISC)
        .sized(2,2).fireImmune().clientTrackingRange(10).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("flux_rift"))));
    public static final DeferredHolder<EntityType<?>, EntityType<Wisp>> WISP=Registrar.ENTITIES.register("wisp",()->EntityType.Builder.<Wisp>of(Wisp::new,MobCategory.MONSTER).sized(.9F,.9F).clientTrackingRange(8).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("wisp"))));
    public static final DeferredHolder<EntityType<?>, EntityType<RiftCloud>> CLOUD=Registrar.ENTITIES.register("rift_cloud",()->EntityType.Builder.<RiftCloud>of(RiftCloud::new,MobCategory.MISC).sized(.25F,.25F).fireImmune().clientTrackingRange(8).updateInterval(5).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("rift_cloud"))));
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS=net.neoforged.neoforge.registries.DeferredRegister.create(Registries.SOUND_EVENT,"thaumcraft");
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> LIVE=sound("wisplive"),DEAD=sound("wispdead"),ZAP=sound("zap");
    private static DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> sound(String id){return SOUNDS.register(id,()->net.minecraft.sounds.SoundEvent.createVariableRangeEvent(SimpleContent.id(id)));}
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> PORTAL=sound("evilportal");
    private RiftContent() {}
    public static void register(net.neoforged.bus.api.IEventBus bus) {SOUNDS.register(bus);WispSpawning.register(bus);bus.addListener(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent.class, e->e.put(WISP.get(),Wisp.attributes()));}
}
