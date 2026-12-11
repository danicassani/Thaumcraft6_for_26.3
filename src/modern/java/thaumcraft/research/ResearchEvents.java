package thaumcraft.research;

import net.neoforged.neoforge.common.NeoForge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.*;
import thaumcraft.config.ThaumcraftConfig;
import thaumcraft.crystals.CrystalContent;

public final class ResearchEvents {
    private ResearchEvents(){}
    public static void register(){
        KnowledgeStore.register();
        ScanInspection.register();
        InventoryInspection.register();
        ResearchCommands.register();
        NeoForge.EVENT_BUS.addListener(PlayerEvent.ItemCraftedEvent.class, event->ResearchService.recordCraft(event.getEntity(),event.getCrafting()));
        NeoForge.EVENT_BUS.addListener(PlayerWakeUpEvent.class, event->{var player=event.getEntity();if(!player.level().isClientSide()&&ResearchService.knows(player,"!gotcrystals")&&!ResearchService.knows(player,"!gotdream"))dream(player);});
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post.class, event->{
            if(!(event.getEntity() instanceof ServerPlayer player)||player.tickCount%20!=0)return;
            var state=ResearchService.state(player);if(state==null)return;var next=craftingKnowledge(player,movementKnowledge(player,state));
            next=ResearchDiscovery.reconcile(next,thaumcraft.persistence.PlayerWarpStore.read(player).result().map(w->w.permanent()+w.normal()>0).orElse(false));
            boolean crystal=false;
            for(int i=0;i<player.getInventory().getContainerSize();i++){
                var stack=player.getInventory().getItem(i);
                if(stack.is(CrystalContent.ESSENCE.get()))crystal=true;
                else if(stack.is(Items.WRITTEN_BOOK))restoreJournal(stack);
            }
            if(crystal)next=next.flag("!gotcrystals");
            if(player.level().dimension().equals(Level.NETHER))next=next.flag("m_hellandback");
            if(player.level().dimension().equals(Level.END))next=next.flag("m_endoftheworld");
            if(ResearchCatalog.knows(next,"UNLOCKAUROMANCY@1")){
                if(player.getY()<10)next=next.flag("m_deepdown");if(player.getY()>player.level().getMaxY()*.4)next=next.flag("m_uphigh");
            }
            if(player.isOnFire())next=next.flag("f_onfire");
            if(!next.equals(state))KnowledgeStore.write(player,next);
            if(ThaumcraftConfig.noSleep.get()&&next.flags().contains("!gotcrystals")&&!next.flags().contains("!gotdream"))dream(player);
            if(player.getMainHandItem().is(ResearchContent.METER.get())||player.getOffhandItem().is(ResearchContent.METER.get())){
                var aura=thaumcraft.aura.AuraManager.get(player.level(),player.blockPosition());
                if(aura!=null&&(aura.flux()>aura.vis()||aura.flux()>aura.base()/3F))ResearchService.flag(player,"FLUX");
            }
        });
    }
    /** Recover the scribing prerequisite from vanilla's paid-craft statistic, never mere possession. */
    public static KnowledgeState craftingKnowledge(ServerPlayer player,KnowledgeState state){
        String proof="thaumcraft:scribing_tools";
        return !state.crafts().contains(proof)&&player.getStats().getValue(net.minecraft.stats.Stats.ITEM_CRAFTED.get(thaumcraft.theory.TheoryContent.SCRIBE.get()))>0?state.craft(proof):state;
    }
    /** Original movement observations, read from persistent vanilla statistics. */
    public static KnowledgeState movementKnowledge(ServerPlayer player,KnowledgeState state){
        var stats=player.getStats();
        if(stats.getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.WALK_ONE_CM))>160000)state=state.flag("m_walker");
        if(stats.getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.SPRINT_ONE_CM))>80000)state=state.flag("m_runner");
        if(stats.getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.SWIM_ONE_CM))>8000)state=state.flag("m_swimmer");
        if(stats.getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.JUMP))>500)state=state.flag("m_jumper");
        return state;
    }
    public static void dream(net.minecraft.world.entity.player.Player player){
        if(ResearchService.knows(player,"!gotdream")||!ResearchService.flag(player,"!gotdream"))return;
        var journal=new ItemStack(Items.WRITTEN_BOOK);
        journal.set(DataComponents.WRITTEN_BOOK_CONTENT,new WrittenBookContent(
            Filterable.passThrough("Strange Dreams"),player.getName().getString(),0,
            List.of(journalPage(1),journalPage(2),journalPage(3)),true));
        if(!player.getInventory().add(journal))net.minecraft.world.level.block.Block.popResource(player.level(),player.blockPosition(),journal);
        player.sendSystemMessage(Component.translatable("research.thaumcraft.dream"));
    }

    private static Filterable<Component> journalPage(int number){
        return Filterable.passThrough(Component.translatable("research.thaumcraft.journal."+number));
    }

    private static void restoreJournal(ItemStack stack){
        var book=stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if(book==null||book.pages().size()!=2||!book.title().raw().equals("Strange Dream"))return;
        if(!book.pages().get(0).equals(journalPage(1))||!book.pages().get(1).equals(journalPage(2)))return;
        var pages=new ArrayList<>(book.pages());
        pages.add(journalPage(3));
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT,new WrittenBookContent(
            book.title(),book.author(),book.generation(),pages,book.resolved()));
    }
}
