package thaumcraft.pech;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.*;
import thaumcraft.Registrar;
import thaumcraft.content.SimpleContent;

public final class PechContent {
    public static final DeferredHolder<EntityType<?>, EntityType<Pech>> PECH=Registrar.ENTITIES.register("pech",()->EntityType.Builder.<Pech>of(Pech::new,MobCategory.MONSTER).sized(.6F,1.8F).eyeHeight(1.188F).clientTrackingRange(8).build(key("pech")));
    public static final DeferredHolder<EntityType<?>, EntityType<PechBolt>> BOLT=Registrar.ENTITIES.register("pech_bolt",()->EntityType.Builder.<PechBolt>of(PechBolt::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(8).updateInterval(1).build(key("pech_bolt")));
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"thaumcraft");
    private static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,"thaumcraft");
    public static final DeferredHolder<MenuType<?>, MenuType<PechMenu>> MENU=MENUS.register("pech",()->new MenuType<>(PechMenu::new,FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<SoundEvent, SoundEvent> IDLE=sound("pech_idle"),HIT=sound("pech_hit"),DEATH=sound("pech_death"),TRADE=sound("pech_trade"),DICE=sound("pech_dice"),CHARGE=sound("pech_charge");
    private static DeferredHolder<SoundEvent, SoundEvent> sound(String id){return SOUNDS.register(id,()->SoundEvent.createVariableRangeEvent(SimpleContent.id(id)));}
    private static ResourceKey<EntityType<?>> key(String id){return ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id(id));}
    private PechContent(){}
    public static void register(net.neoforged.bus.api.IEventBus bus){
        SimpleContent.item("pech_spawn_egg",p->new net.minecraft.world.item.SpawnEggItem(p.spawnEgg(PECH.get())));
        MENUS.register(bus);SOUNDS.register(bus);
        bus.addListener(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent.class, e->e.put(PECH.get(),Pech.attributes()));
        bus.addListener(RegisterSpawnPlacementsEvent.class, e->e.register(PECH.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Pech::placement,RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
}
