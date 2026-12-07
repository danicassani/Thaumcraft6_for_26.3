package thaumcraft.banners;

import net.neoforged.neoforge.common.NeoForge;
import java.util.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import thaumcraft.*;
import thaumcraft.content.*;

public final class BannerContent {
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Thaumcraft.MODID);
 private static final DeferredRegister<DataComponentType<?>> COMPONENTS=DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,Thaumcraft.MODID);
 public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ASPECT=COMPONENTS.register("banner_aspect",()->DataComponentType.<String>builder().persistent(thaumcraft.essentia.TubeState.FILTER).networkSynchronized(ByteBufCodecs.fromCodec(thaumcraft.essentia.TubeState.FILTER)).build());
 public static final Map<DyeColor,DeferredHolder<net.minecraft.world.level.block.Block, AspectBannerBlock>> COLOURS=new LinkedHashMap<>();
 static {for(var dye:DyeColor.values())COLOURS.put(dye,block(id(dye),dye));}
 public static final DeferredHolder<net.minecraft.world.level.block.Block, AspectBannerBlock> CULT=block("banner_crimson_cult",null);
 public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AspectBannerEntity>> TYPE=TYPES.register("banner",()->{var blocks=new HashSet<net.minecraft.world.level.block.Block>();COLOURS.values().forEach(b->blocks.add(b.get()));blocks.add(CULT.get());return new BlockEntityType<>(AspectBannerEntity::new,blocks);});
 public static String id(DyeColor d){return BannerDesign.id(d);}
 private static DeferredHolder<net.minecraft.world.level.block.Block, AspectBannerBlock> block(String id,DyeColor dye){var b=Registrar.BLOCKS.register(id,()->new AspectBannerBlock(dye,BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,SimpleContent.id(id))).strength(1).mapColor(dye==null?net.minecraft.world.level.material.MapColor.COLOR_RED:dye.getMapColor()).sound(SoundType.WOOD).noOcclusion().noCollision()));var item=Registrar.ITEMS.register(id,()->new BlockItem(b.get(),new Item.Properties().setId(ResourceKey.create(Registries.ITEM,SimpleContent.id(id))).useBlockDescriptionPrefix()));BasicContent.display(item);return b;}
 public static void register(IEventBus bus){TYPES.register(bus);COMPONENTS.register(bus);NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent.class, e->{var a=e.getItemStack().get(ASPECT.get());if(a!=null&&!a.isEmpty())e.getToolTip().add(net.minecraft.network.chat.Component.translatable("tc.aspect."+a));});}
 private BannerContent(){}
}
