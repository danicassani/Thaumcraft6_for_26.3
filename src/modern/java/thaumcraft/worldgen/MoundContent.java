package thaumcraft.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class MoundContent {
    private static final DeferredRegister<StructureType<?>> TYPES=DeferredRegister.create(Registries.STRUCTURE_TYPE,"thaumcraft");
    private static final DeferredRegister<StructurePieceType> PIECES=DeferredRegister.create(Registries.STRUCTURE_PIECE,"thaumcraft");
    public static final DeferredHolder<StructureType<?>, StructureType<MoundStructure>> MOUND=TYPES.register("mound",()->()->MoundStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE=PIECES.register("mound",()->(context,tag)->new MoundPiece(tag));
    private MoundContent() {}
    public static void register(IEventBus bus) {TYPES.register(bus);PIECES.register(bus);}
}
