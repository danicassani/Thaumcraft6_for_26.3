package thaumcraft.test;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraft.world.level.material.Fluids;
import thaumcraft.Thaumcraft;
import thaumcraft.alchemy.AlchemyContent;
import thaumcraft.alchemy.AlchemyMachine;
import thaumcraft.aura.AuraManager;
import thaumcraft.research.KnowledgeState;
import thaumcraft.research.KnowledgeStore;
import thaumcraft.research.ResearchContent;
import thaumcraft.research.ResearchService;
import thaumcraft.research.ScanningService;
import thaumcraft.theory.ResearchTableEntity;
import thaumcraft.theory.TheoryCards;
import thaumcraft.theory.TheoryContent;

@Mod.EventBusSubscriber(modid="thaumcraft")
public final class ResearchFeedbackScene {
    private static ServerPlayer player;
    private static BlockPos base;
    private static ResearchTableEntity table;
    public static volatile ServerPlayer actor;
    public static volatile AlchemyMachine crucible;

    static boolean enabled(){return System.getProperty("thaumcraft.bookProbe","").equals("research-feedback");}

    @SubscribeEvent public static void login(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event){
        if(enabled()&&event.getEntity() instanceof ServerPlayer p)player=p;
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent.Post event){
        if(player==null||actor!=null||player.tickCount<45)return;
        var level=player.level();
        base=new BlockPos(player.getBlockX(),188,player.getBlockZ());
        for(var pos:BlockPos.betweenClosed(base.offset(-4,-2,-4),base.offset(4,4,5)))
            level.setBlockAndUpdate(pos,pos.getY()==base.getY()-1?Blocks.SMOOTH_STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
        var tablePos=base.south(3);
        level.setBlockAndUpdate(tablePos,TheoryContent.TABLE.get().defaultBlockState());
        level.setBlockAndUpdate(tablePos.east(2),Blocks.BOOKSHELF.defaultBlockState());
        table=(ResearchTableEntity)level.getBlockEntity(tablePos);
        table.inventory.setItem(0,new ItemStack(TheoryContent.SCRIBE.get()));
        table.inventory.setItem(1,new ItemStack(Items.PAPER,16));
        player.getInventory().clearContent();
        player.getInventory().setItem(0,new ItemStack(ResearchContent.BOOK.get()));
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().invulnerable=true;player.onUpdateAbilities();
        player.teleportTo(level,base.getX()+.5,base.getY(),base.getZ()+.5,Set.of(),0,14,true);
        var knowledge=KnowledgeState.EMPTY.flag("!gotthaumonomicon").stage("FIRSTSTEPS",2).stage("KNOWLEDGETYPES",2)
            .stage("THEORYRESEARCH",3).craft("thaumcraft:thaumometer").addPoints("OBSERVATION","BASICS",15);
        KnowledgeStore.write(player,knowledge);
        ResearchService.openBook(player);
        actor=player;
        Thaumcraft.LOGGER.info("RESEARCH83_SCENE");
    }

    public static void observe(){
        check(ScanningService.observe(player,new ItemStack(Items.OAK_LOG)),"New observation was rejected");
        check(ResearchService.state(player).raw("OBSERVATION","BASICS")>=16,"Observation did not cross a threshold");
    }

    public static void prepareRecipeTopics(){
        var state=ResearchService.state(player).stage("UNLOCKALCHEMY",4).stage("UNLOCKINFUSION",3);
        KnowledgeStore.write(player,state);
        player.containerMenu.broadcastChanges();
    }

    public static void openTable(){player.openMenu(table);}
    public static void prepareLastCard(){
        var session=table.session();
        check(session!=null&&session.choices.size()==2&&table.inventory.getItem(1).getCount()==15,"Normal draw failed");
        session.inspiration=1;session.totals.clear();session.add("BASICS",100);session.add("ALCHEMY",50);
        session.choices=List.of(new TheoryCards.Card(TheoryCards.Kind.STUDY,0,0,0,0,1234,true));
        player.containerMenu.broadcastChanges();
    }

    public static void emptyWater(){
        check(table.session()==null&&ResearchService.state(player).raw("THEORY","BASICS")>=32,"Theory was not committed");
        var level=player.level();
        var pos=base.south(3);
        level.setBlockAndUpdate(pos.below(),Blocks.MAGMA_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(pos,AlchemyContent.CRUCIBLE.get().defaultBlockState());
        crucible=(AlchemyMachine)level.getBlockEntity(pos);
        crucible.water.fill(new FluidStack(Fluids.WATER,1000),IFluidHandler.FluidAction.EXECUTE);
        float flux=AuraManager.get(level,pos).flux();
        crucible.dump();
        check(crucible.water.getFluidAmount()==0&&AuraManager.get(level,pos).flux()==flux,"Clean water polluted the aura");
        crucible.water.fill(new FluidStack(Fluids.WATER,1000),IFluidHandler.FluidAction.EXECUTE);
        for(int i=0;i<151;i++)crucible.serverTick();
    }

    public static void spillEssentia(){
        var level=player.level();
        var pos=crucible.getBlockPos();
        check(crucible.process(new ItemStack(Items.CHARCOAL),player)&&crucible.total()>0,"Ingredient did not dissolve");
        float flux=AuraManager.get(level,pos).flux();
        float expected=crucible.total()*.25F+crucible.aspects().getOrDefault("vitium",0)*.75F;
        crucible.dump();
        check(crucible.total()==0&&Math.abs(AuraManager.get(level,pos).flux()-flux-expected)<.01,"Spill charged the wrong amount of flux");
    }

    public static void check(boolean test,String message){if(!test)throw new AssertionError(message);}
}
