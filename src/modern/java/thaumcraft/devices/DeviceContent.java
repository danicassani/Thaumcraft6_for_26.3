package thaumcraft.devices;

import java.util.Set;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import thaumcraft.Registrar;
import thaumcraft.Thaumcraft;
import thaumcraft.content.BasicContent;
import thaumcraft.content.SimpleContent;

public final class DeviceContent {
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Thaumcraft.MODID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Thaumcraft.MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE = COMPONENTS.register("vis_charge", () -> DataComponentType.<Integer>builder()
        .persistent(Codec.intRange(0, 32766)).networkSynchronized(ByteBufCodecs.fromCodec(Codec.intRange(0, 32766))).build());
    public static final DeferredHolder<net.minecraft.world.level.block.Block, AuraDeviceBlock> GENERATOR = block("vis_generator", AuraDeviceBlock.Kind.GENERATOR);
    public static final DeferredHolder<net.minecraft.world.level.block.Block, AuraDeviceBlock> DIOPTRA = block("dioptra", AuraDeviceBlock.Kind.DIOPTRA);
    public static final DeferredHolder<net.minecraft.world.level.block.Block, AuraDeviceBlock> PEDESTAL = block("recharge_pedestal", AuraDeviceBlock.Kind.PEDESTAL);
    public static final DeferredHolder<net.minecraft.world.level.block.Block, AuraDeviceBlock> LEVITATOR = block("levitator", AuraDeviceBlock.Kind.LEVITATOR);
    public static final DeferredHolder<net.minecraft.world.level.block.Block, AuraDeviceBlock> SIPHON = block("void_siphon", AuraDeviceBlock.Kind.SIPHON);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LevitatorEntity>> LEVITATOR_TYPE = TYPES.register("levitator", () -> new BlockEntityType<>(LevitatorEntity::new, Set.of(LEVITATOR.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VisGeneratorEntity>> GENERATOR_TYPE = TYPES.register("vis_generator", () -> new BlockEntityType<>(VisGeneratorEntity::new, Set.of(GENERATOR.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DioptraEntity>> DIOPTRA_TYPE = TYPES.register("dioptra", () -> new BlockEntityType<>(DioptraEntity::new, Set.of(DIOPTRA.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RechargePedestalEntity>> PEDESTAL_TYPE = TYPES.register("recharge_pedestal", () -> new BlockEntityType<>(RechargePedestalEntity::new, Set.of(PEDESTAL.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VoidSiphonEntity>> SIPHON_TYPE = TYPES.register("void_siphon", () -> new BlockEntityType<>(VoidSiphonEntity::new, Set.of(SIPHON.get())));
    public static final DeferredHolder<net.minecraft.world.level.block.Block, GrassBlock> GRASS = Registrar.BLOCKS.register("grass_ambient", () -> new AmbientGrassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK)
        .setId(ResourceKey.create(Registries.BLOCK, SimpleContent.id("grass_ambient")))));
    static { item("grass_ambient", GRASS); }
    private DeviceContent() {}
    public static void register(IEventBus bus) { TYPES.register(bus); COMPONENTS.register(bus); }
    private static DeferredHolder<net.minecraft.world.level.block.Block, AuraDeviceBlock> block(String name, AuraDeviceBlock.Kind kind) {
        var block = Registrar.BLOCKS.register(name, () -> new AuraDeviceBlock(kind, BlockBehaviour.Properties.of()
            .setId(ResourceKey.create(Registries.BLOCK, SimpleContent.id(name))).strength(2).noOcclusion()
            .sound(kind == AuraDeviceBlock.Kind.GENERATOR ? SoundType.WOOD : SoundType.STONE)));
        item(name, block); return block;
    }
    private static void item(String name, DeferredHolder<net.minecraft.world.level.block.Block, ? extends Block> block) {
        var item = Registrar.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, SimpleContent.id(name))).useBlockDescriptionPrefix()));
        BasicContent.display(item);
    }
}
