package thaumcraft.thaumatorium;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import thaumcraft.*;
import thaumcraft.content.*;
public final class ThaumatoriumContent{
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Thaumcraft.MODID);
 private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Thaumcraft.MODID);
 public static final DeferredHolder<net.minecraft.world.level.block.Block, ThaumatoriumBlock> BASE=Registrar.BLOCKS.register("thaumatorium",()->new ThaumatoriumBlock(false,props("thaumatorium")));
 public static final DeferredHolder<net.minecraft.world.level.block.Block, ThaumatoriumBlock> TOP=Registrar.BLOCKS.register("thaumatorium_top",()->new ThaumatoriumBlock(true,props("thaumatorium_top")));
 public static final DeferredHolder<net.minecraft.world.level.block.Block, BrainBoxBlock> BRAIN=Registrar.BLOCKS.register("brain_box",()->new BrainBoxBlock(props("brain_box")));
 public static final DeferredHolder<Item, ? extends Item> ICON=Registrar.ITEMS.register("thaumatorium",()->new Item(item("thaumatorium").useBlockDescriptionPrefix()));
 public static final DeferredHolder<Item, ? extends Item> BRAIN_ITEM=Registrar.ITEMS.register("brain_box",()->new BlockItem(BRAIN.get(),item("brain_box").useBlockDescriptionPrefix()));
 public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Thaumatorium>> TYPE=TYPES.register("thaumatorium",()->new BlockEntityType<>(Thaumatorium::new,Set.of(BASE.get(),TOP.get())));
 public static final DeferredHolder<MenuType<?>, MenuType<ThaumatoriumMenu>> MENU=MENUS.register("thaumatorium",()->new MenuType<>(ThaumatoriumMenu::new,FeatureFlags.VANILLA_SET));
 static{BasicContent.display(BRAIN_ITEM);}
 private static BlockBehaviour.Properties props(String n){return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,SimpleContent.id(n))).strength(2,10).sound(SoundType.METAL).noOcclusion();}
 private static Item.Properties item(String n){return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,SimpleContent.id(n)));}
 public static void register(IEventBus b){TYPES.register(b);MENUS.register(b);}
}
