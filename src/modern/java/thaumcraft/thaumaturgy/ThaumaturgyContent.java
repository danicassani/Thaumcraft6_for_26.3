package thaumcraft.thaumaturgy;
import net.neoforged.neoforge.common.NeoForge;
import java.util.*;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.*;
import net.neoforged.bus.api.IEventBus;
import thaumcraft.*;
import thaumcraft.content.*;
public final class ThaumaturgyContent {
    private static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,Thaumcraft.MODID);
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> GRAPPLE_SOUND=SOUNDS.register("ice",()->net.minecraft.sounds.SoundEvent.createVariableRangeEvent(SimpleContent.id("ice")));
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS=DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,Thaumcraft.MODID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Thaumcraft.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Thaumcraft.MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.UUID>> GRAPPLE_LINK=COMPONENTS.register("grapple_link",()->DataComponentType.<java.util.UUID>builder().persistent(net.minecraft.core.UUIDUtil.CODEC).networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FocusProgram>> PROGRAM=COMPONENTS.register("focus_program",()->DataComponentType.<FocusProgram>builder().persistent(FocusProgram.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(FocusProgram.CODEC)).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PlanControls.Selection>> PLAN_SELECTION=COMPONENTS.register("plan_selection",()->DataComponentType.<PlanControls.Selection>builder().persistent(PlanControls.Selection.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(PlanControls.Selection.CODEC)).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemStack>> PICKED_BLOCK=COMPONENTS.register("picked_block",()->DataComponentType.<ItemStack>builder().persistent(ItemStack.CODEC).networkSynchronized(ItemStack.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemStack>> FOCUS=COMPONENTS.register("caster_focus",()->DataComponentType.<ItemStack>builder().persistent(ItemStack.CODEC).networkSynchronized(ItemStack.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> POUCH_CURSOR=COMPONENTS.register("pouch_cursor",()->DataComponentType.<Integer>builder().persistent(Codec.intRange(0,17)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<MenuType<?>, MenuType<PouchMenu>> POUCH_MENU=MENUS.register("focus_pouch",()->new MenuType<>(PouchMenu::new,FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<net.minecraft.world.level.block.Block, FocalBlock> TABLE=Registrar.BLOCKS.register("wand_workbench",()->new FocalBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,SimpleContent.id("wand_workbench"))).strength(2).noOcclusion()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FocalEntity>> TABLE_TYPE=TYPES.register("wand_workbench",()->new BlockEntityType<>(FocalEntity::new,Set.of(TABLE.get())));
    public static final DeferredHolder<MenuType<?>, MenuType<FocalMenu>> MENU=MENUS.register("focal_manipulator",()->new MenuType<>(FocalMenu::new,FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<EntityType<?>, EntityType<FocusProjectile>> PROJECTILE=Registrar.ENTITIES.register("focus_projectile",()->EntityType.Builder.<FocusProjectile>of(FocusProjectile::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("focus_projectile"))));
    public static final DeferredHolder<EntityType<?>, EntityType<FocusFieldEntity>> FIELD=Registrar.ENTITIES.register("focus_field",()->EntityType.Builder.<FocusFieldEntity>of(FocusFieldEntity::new,MobCategory.MISC).sized(.25F,.25F).fireImmune().clientTrackingRange(8).updateInterval(5).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("focus_field"))));
    public static final DeferredHolder<EntityType<?>, EntityType<SpellBat>> SPELLBAT=Registrar.ENTITIES.register("focus_spellbat",()->EntityType.Builder.<SpellBat>of(SpellBat::new,MobCategory.MISC).sized(.5F,.9F).clientTrackingRange(8).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("focus_spellbat"))));
    public static final DeferredHolder<EntityType<?>, EntityType<CausalityProjectile>> COLLAPSER=Registrar.ENTITIES.register("causality_collapser",()->EntityType.Builder.<CausalityProjectile>of(CausalityProjectile::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("causality_collapser"))));
    public static final DeferredHolder<EntityType<?>, EntityType<GrappleProjectile>> GRAPPLE=Registrar.ENTITIES.register("grapple",()->EntityType.Builder.<GrappleProjectile>of(GrappleProjectile::new,MobCategory.MISC).sized(.2F,.2F).clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("grapple"))));
    public static final DeferredHolder<net.minecraft.world.level.block.Block, TurretBlock> TURRET=Registrar.BLOCKS.register("turret_basic",()->new TurretBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,SimpleContent.id("turret_basic"))).strength(3).noOcclusion(),false));
    public static final DeferredHolder<net.minecraft.world.level.block.Block, TurretBlock> TURRET_ADVANCED=Registrar.BLOCKS.register("turret_advanced",()->new TurretBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,SimpleContent.id("turret_advanced"))).strength(4).noOcclusion(),true));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TurretEntity>> TURRET_TYPE=TYPES.register("turret",()->new BlockEntityType<>(TurretEntity::new,Set.of(TURRET.get(),TURRET_ADVANCED.get())));
    public static final DeferredHolder<EntityType<?>, EntityType<TurretArrow>> TURRET_ARROW=Registrar.ENTITIES.register("turret_arrow",()->EntityType.Builder.<TurretArrow>of(TurretArrow::new,MobCategory.MISC).sized(.5F,.5F).clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE,SimpleContent.id("turret_arrow"))));
    public static final DeferredHolder<net.minecraft.world.level.block.Block, RiftHoleBlock> HOLE=Registrar.BLOCKS.register("hole",()->new RiftHoleBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,SimpleContent.id("hole"))).strength(-1,3600000).noOcclusion().noLootTable().lightLevel(s->10).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)));
    public static void register(IEventBus bus){
        SimpleContent.block("table_stone","stone","");SimpleContent.item("primordial_pearl",thaumcraft.rifts.PrimordialPearl::new);SimpleContent.material("primordial_nugget");
        SimpleContent.item("focus_1",p->new FocusItem(p,15));SimpleContent.item("focus_2",p->new FocusItem(p,25));SimpleContent.item("focus_3",p->new FocusItem(p,50));
        SimpleContent.item("wand_workbench",p->new BlockItem(TABLE.get(),p.useBlockDescriptionPrefix()));
        SimpleContent.item("caster_basic",CasterItem::new);SimpleContent.item("focus_pouch",FocusPouch::new);SimpleContent.item("pech_wand",PechWand::new);SimpleContent.item("causality_collapser",CausalityCollapser::new);
        SimpleContent.item("grapple_gun",GrappleGun::new);
        TurretContent.register(bus);

        bus.addListener(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent.class, e->e.put(SPELLBAT.get(),net.minecraft.world.entity.ambient.Bat.createAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,5).build()));RiftData.register();FocusBreaking.register();PlanControls.register();
        GrappleGun.register();SOUNDS.register(bus);RareEarthLoot.register(bus);COMPONENTS.register(bus);TYPES.register(bus);MENUS.register(bus);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent.class, e->{var s=e.getItemStack();if(s.getItem() instanceof CasterItem&&!ExchangeSelection.selected(s).isEmpty())e.getToolTip().add(net.minecraft.network.chat.Component.translatable("caster.thaumcraft.exchange_selected",ExchangeSelection.selected(s).getHoverName()));var program=s.get(PROGRAM.get());if(program==null&&s.getItem() instanceof CasterItem){var f=s.get(FOCUS.get());if(f!=null)program=f.get(PROGRAM.get());}if(program!=null){
            e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focus.thaumcraft.details",net.minecraft.network.chat.Component.translatable("focus.thaumcraft."+program.medium()),program.complexity(),program.vis()));
            e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focus.thaumcraft.materials",program.levels(),program.crystals()));
            e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focal.thaumcraft.inventory_crystals"));
            if(!program.modifier().equals("none"))e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focus.thaumcraft."+program.modifier()).append(program.modifier().equals("scatter")?" • "+program.forks()+" / "+program.cone()+"°":""));
            int nodeNumber=0;for(var graphNode:program.graphNodes()){nodeNumber++;if(program.graphNodes().size()>1)e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focal.thaumcraft.graph_node",nodeNumber).append(" • ").append(net.minecraft.network.chat.Component.translatable("focus.thaumcraft."+graphNode.modifier())));for(int index=0;index<=graphNode.branches().size();index++){var path=index==0?graphNode.root():graphNode.branches().get(index-1);if(program.split()||program.graphNodes().size()>1)e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focal.thaumcraft.path",index+1).append(" • ").append(net.minecraft.network.chat.Component.translatable("focus.thaumcraft."+path.medium())));
                if(path.medium().equals("plan"))e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focal.thaumcraft.plan_settings",program.plan().x(),program.plan().y(),program.plan().z(),net.minecraft.network.chat.Component.translatable("focal.thaumcraft."+(program.plan().surface()?"plan_surface":"plan_full"))));
                if(path.medium().equals("cloud"))e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focal.thaumcraft.field_settings",path.radius(),path.seconds()));
                if(path.medium().equals("mine")||path.medium().equals("spellbat"))e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focal.thaumcraft."+(path.friendly()?"friend":"enemy")));
                if(path.medium().equals("projectile"))e.getToolTip().add(net.minecraft.network.chat.Component.translatable("focal.thaumcraft.speed").append(": "+path.projectile().velocity()+" • ").append(net.minecraft.network.chat.Component.translatable("focal.thaumcraft.projectile_"+path.projectile().option())));
                for(var effect:path.effects()){
                    var line=net.minecraft.network.chat.Component.translatable("focus.thaumcraft."+effect.kind()).append(effect.kind().equals("rift")?" "+effect.depth()+" / "+effect.duration()+"s":" "+effect.power());
                    if(effect.harvest())line.append(" • ").append(net.minecraft.network.chat.Component.translatable("focal.thaumcraft.fortune")).append(" "+effect.fortune()).append(" • ").append(net.minecraft.network.chat.Component.translatable("focal.thaumcraft."+(effect.silk()?"silk_yes":"silk_no")));
                    e.getToolTip().add(line);
                }
            }}
        }});
    }
}
