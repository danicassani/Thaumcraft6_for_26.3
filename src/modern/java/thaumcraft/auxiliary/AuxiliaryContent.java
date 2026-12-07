package thaumcraft.auxiliary;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.EventPriority;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.*;
import thaumcraft.Registrar;
import thaumcraft.content.SimpleContent;
public final class AuxiliaryContent {
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"thaumcraft");
 public static final DeferredHolder<net.minecraft.world.level.block.Block, ? extends Block> TRAVEL=block("paving_stone_travel",p->new PavingStone(false,p));
 public static final DeferredHolder<net.minecraft.world.level.block.Block, ? extends Block> BARRIER=block("paving_stone_barrier",p->new PavingStone(true,p));
 public static final DeferredHolder<net.minecraft.world.level.block.Block, ? extends Block> EAR=block("arcane_ear",p->new ArcaneEarBlock(false,p));
 public static final DeferredHolder<net.minecraft.world.level.block.Block, ? extends Block> TOGGLE=block("arcane_ear_toggle",p->new ArcaneEarBlock(true,p));
 public static final DeferredHolder<net.minecraft.world.level.block.Block, ? extends Block> RELAY=block("redstone_relay",RelayBlock::new);
 public static final DeferredHolder<net.minecraft.world.level.block.Block, ? extends Block> FIELD=Registrar.BLOCKS.register("barrier",()->new BarrierField(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,SimpleContent.id("barrier"))).noOcclusion().noLootTable().replaceable().strength(-1,3600000).pushReaction(net.minecraft.world.level.material.PushReaction.POPPED)));
 public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneEarEntity>> EAR_TYPE=TYPES.register("arcane_ear",()->new BlockEntityType<>(ArcaneEarEntity::new,Set.of(EAR.get(),TOGGLE.get())));
 public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayEntity>> RELAY_TYPE=TYPES.register("redstone_relay",()->new BlockEntityType<>(RelayEntity::new,Set.of(RELAY.get())));
 private static DeferredHolder<net.minecraft.world.level.block.Block, ? extends Block> block(String n,java.util.function.Function<BlockBehaviour.Properties,Block>b){var r=Registrar.BLOCKS.register(n,()->b.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,SimpleContent.id(n))).strength(n.startsWith("arcane_ear")?1:2.5F).sound(n.startsWith("arcane_ear")?SoundType.WOOD:SoundType.STONE).noOcclusion()));SimpleContent.BLOCKS.put(n,r);SimpleContent.item(n,p->new net.minecraft.world.item.BlockItem(r.get(),p));return r;}
 public static void register(net.neoforged.bus.api.IEventBus bus){TYPES.register(bus);NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, net.neoforged.neoforge.event.level.NoteBlockEvent.Play.class, event->{if(event.getLevel() instanceof net.minecraft.server.level.ServerLevel l)ArcaneEarEntity.hear(l,event.getPos(),event.getVanillaNoteId(),event.getInstrument());});}
}
