package thaumcraft.research;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import thaumcraft.config.ThaumcraftConfig;
import thaumcraft.persistence.PlayerWarpStore;

public final class ResearchService {
    private ResearchService(){}
    public static KnowledgeState state(Player player){return KnowledgeStore.read(player).result().orElse(null);}
    public static boolean knows(Player player,String key){if(key==null||key.isEmpty())return true;var state=state(player);return state!=null&&ResearchCatalog.knows(state,key);}
    public static boolean flag(Player player,String key){
        var previous=state(player);
        if(previous==null)return false;
        if(previous.flags().contains(key))return true;
        var next=previous.flag(key);
        if(!KnowledgeStore.write(player,next))return false;
        ResearchFeedback.earned(player,previous,next);
        return true;
    }
    public static void recordCraft(Player player,ItemStack stack){if(!(player.level() instanceof ServerLevel)||stack.isEmpty())return;var state=state(player);if(state==null)return;String key=ResearchCatalog.proof(stack);if(!state.crafts().contains(key))KnowledgeStore.write(player,state.craft(key));}
    public static boolean hasBook(Player player){for(int i=0;i<player.getInventory().getContainerSize();i++)if(player.getInventory().getItem(i).is(ResearchContent.BOOK.get()))return true;return false;}
    public static boolean parents(KnowledgeState state,ResearchCatalog.Entry entry){return entry.parents().stream().allMatch(key->ResearchCatalog.knows(state,key));}
    record Requirements(List<Integer> progress,boolean complete,int[] take) {}

    static Requirements requirements(Player player,KnowledgeState state,ResearchCatalog.Stage stage){
        var inventory=player.getInventory();
        int[] remaining=new int[inventory.getContainerSize()],take=new int[remaining.length];
        for(int i=0;i<remaining.length;i++)remaining[i]=inventory.getItem(i).getCount();
        var rows=new ArrayList<Integer>();
        for(var requirement:stage.crafts())rows.add(state.crafts().contains(requirement.proof())?1:0);
        for(var requirement:stage.research())rows.add(ResearchCatalog.knows(state,requirement)?1:0);
        boolean done=rows.stream().allMatch(value->value==1);

        var order=new ArrayList<Integer>();
        int[] found=new int[stage.items().size()];
        for(int i=0;i<found.length;i++)order.add(i);
        order.sort(Comparator.comparing(i->stage.items().get(i).aspect().isEmpty()));
        for(int index:order){
            var requirement=stage.items().get(index);
            int needed=requirement.count();
            for(int i=0;i<remaining.length&&needed>0;i++){
                if(remaining[i]==0||!requirement.matches(inventory.getItem(i)))continue;
                int reserved=Math.min(remaining[i],needed);
                remaining[i]-=reserved;take[i]+=reserved;needed-=reserved;
            }
            found[index]=requirement.count()-needed;
            done&=needed==0;
        }
        for(int count:found)rows.add(count);
        var available=new HashMap<>(state.points());
        for(var cost:stage.costs()){
            String key=cost.kind()+":"+cost.category();
            int raw=available.getOrDefault(key,0),required=cost.amount()*cost.progression();
            rows.add(Math.min(cost.amount(),raw/cost.progression()));
            done&=raw>=required;
            available.put(key,Math.max(0,raw-required));
        }
        return new Requirements(List.copyOf(rows),done,take);
    }

    static boolean available(KnowledgeState state,ResearchCatalog.Entry entry){
        return state!=null&&!ResearchCatalog.knows(state,entry.key())&&parents(state,entry)
            &&!entry.key().startsWith("!")
            &&(!entry.hidden()||!entry.parents().isEmpty()||state.stages().containsKey(entry.key())||state.flags().contains(entry.key()));
    }

    public static boolean canAdvance(Player player,ResearchCatalog.Entry entry){
        var state=state(player);
        if(!available(state,entry))return false;
        int current=state.stages().getOrDefault(entry.key(),0);
        return current==0||requirements(player,state,entry.stages().get(current-1)).complete();
    }

    public static int nextStage(ResearchCatalog.Entry entry,int current){
        int next=current+1;
        return next==entry.stages().size()&&entry.stages().get(next-1).free()?next+1:next;
    }

    public static boolean advance(Player player,String key){
        if(!(player.level() instanceof ServerLevel server)||!server.getServer().isSameThread())return false;
        var entry=ResearchCatalog.BY_KEY.get(key);
        var old=state(player);
        if(entry==null||!available(old,entry))return false;
        int current=old.stages().getOrDefault(key,0);
        var next=old;
        int[] take=new int[player.getInventory().getContainerSize()];
        int warp=0;
        if(current>0){
            var stage=entry.stages().get(current-1);
            var required=requirements(player,old,stage);
            if(!required.complete())return false;
            take=required.take();
            warp+=stage.warp();
            for(var cost:stage.costs())next=next.addPoints(cost.kind(),cost.category(),-cost.amount()*cost.progression());
        }
        int target=nextStage(entry,current);
        // A final page with no requirements is already complete, as in TC6.
        if(target>current+1)warp+=entry.stages().get(current).warp();
        next=next.stage(key,target);
        for(var sibling:entry.siblings()){
            var definition=ResearchCatalog.BY_KEY.get(sibling);
            if(definition==null)next=next.flag(sibling);
            else if(definition.stages().size()==1&&definition.stages().getFirst().free()&&parents(next,definition))next=next.stage(sibling,2);
        }
        PlayerWarpStore.State warpState=null;
        if(warp>0&&!ThaumcraftConfig.wussMode.get()&&player instanceof net.minecraft.server.level.ServerPlayer real){
            var saved=PlayerWarpStore.read(real).result();if(saved.isEmpty())return false;var w=saved.get();
            warpState=thaumcraft.warp.WarpRules.add(w,(warp+1)/2,warp/2,0);
        }
        if(!KnowledgeStore.write(player,next))return false;
        if(warpState!=null&&PlayerWarpStore.write((net.minecraft.server.level.ServerPlayer)player,warpState).result().isEmpty()){KnowledgeStore.write(player,old);return false;}
        for(int i=0;i<take.length;i++)if(take[i]>0)player.getInventory().removeItem(i,take[i]);
        player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();
        ResearchFeedback.earned(player,old,next);
        if(target<=entry.stages().size())player.sendOverlayMessage(Component.translatable("research.thaumcraft.progress",Component.translatable(entry.name())));
        return true;
    }
    public static void openBook(Player player){
        if(!(player.level() instanceof ServerLevel))return;
        if(!flag(player,"!gotthaumonomicon"))return;
        var state=state(player);if(state!=null&&!state.stages().containsKey("FIRSTSTEPS"))advance(player,"FIRSTSTEPS");
        player.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inventory,p)->new ResearchMenu(id,inventory),Component.translatable("item.thaumcraft.thaumonomicon")));
    }
    /** Operator-only callers may grant an entry; gameplay progress always uses advance(). */
    public static boolean grant(Player player,String key){var entry=ResearchCatalog.BY_KEY.get(key);var state=state(player);return entry!=null&&state!=null&&KnowledgeStore.write(player,state.stage(key,entry.stages().size()+1));}
}
