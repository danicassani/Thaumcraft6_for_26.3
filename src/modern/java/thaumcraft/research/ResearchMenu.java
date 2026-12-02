package thaumcraft.research;

import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import thaumcraft.crystals.CrystalAspects;

/** The server sends display state and owns every discovery, requirement and payment. */
public final class ResearchMenu extends AbstractContainerMenu {
    private static final int SIZE=ResearchCatalog.ENTRIES.size(), CATEGORY_COUNT=ResearchCatalog.CATEGORIES.size();
    private static final int ADDENDUM_COUNT=ResearchCatalog.ENTRIES.stream().mapToInt(e->e.addenda().size()).sum();
    private static final int GOAL_COUNT=64, POINT_COUNT=CATEGORY_COUNT*2, POINT_RADIX=32768;
    private static final int SELECTED=SIZE, READY=SELECTED+1, POINTS=READY+1, POINTS_HIGH=POINTS+POINT_COUNT;
    private static final int SCANS=POINTS_HIGH+POINT_COUNT, VALID=SCANS+1, TOPICS=VALID+1, PARENTS=TOPICS+SIZE;
    private static final int CATEGORIES=PARENTS+SIZE, GOALS=CATEGORIES+CATEGORY_COUNT;
    private static final int ADDENDA=GOALS+GOAL_COUNT, ASPECTS=ADDENDA+ADDENDUM_COUNT;
    private static final int OPEN_BUTTON=1000, ADVANCE_BUTTON=2000, STAGE_RANGE=16;
    public static final List<String> ASPECT_KEYS=CrystalAspects.COLORS.keySet().stream().sorted().toList();

    private final Player owner;
    private final ContainerData data=new SimpleContainerData(ASPECTS+ASPECT_KEYS.size());
    private int selected=ResearchCatalog.ENTRIES.indexOf(ResearchCatalog.BY_KEY.get("FIRSTSTEPS"));

    public ResearchMenu(int id,Inventory inventory){
        super(ResearchContent.MENU.get(),id);
        owner=inventory.player;
        data.set(SELECTED,selected);
        addDataSlots(data);
        refresh();
    }

    private void refresh(){
        if(owner.level().isClientSide())return;
        var state=ResearchService.state(owner);
        data.set(VALID,state==null?0:1);
        if(state==null){data.set(READY,0);return;}
        for(int i=0;i<CATEGORY_COUNT;i++)
            data.set(CATEGORIES+i,ResearchCatalog.categoryUnlocked(state,ResearchCatalog.CATEGORIES.get(i))?1:0);
        if(!categoryUnlocked(ResearchCatalog.CATEGORIES.indexOf(ResearchCatalog.ENTRIES.get(selected).category())))
            selected=ResearchCatalog.ENTRIES.indexOf(ResearchCatalog.BY_KEY.get("FIRSTSTEPS"));
        int addendumIndex=0;
        for(int i=0;i<SIZE;i++){
            var entry=ResearchCatalog.ENTRIES.get(i);
            int stage=state.stages().getOrDefault(entry.key(),0);
            boolean complete=ResearchCatalog.knows(state,entry.key());
            data.set(i,complete?entry.stages().size()+1:stage);
            boolean available=ResearchService.available(state,entry);
            boolean known=complete||stage>0||state.flags().contains(entry.key());
            boolean locked=!entry.hidden()&&!entry.parents().isEmpty()&&entry.parents().stream().allMatch(p->parentDisclosed(state,p));
            data.set(TOPICS+i,known||available?2:locked?1:0);
            int missing=0;
            for(int parent=0;parent<entry.parents().size();parent++)
                if(!ResearchCatalog.knows(state,entry.parents().get(parent)))missing|=1<<parent;
            data.set(PARENTS+i,missing);
            for(var addendum:entry.addenda())
                data.set(ADDENDA+addendumIndex++,ResearchCatalog.addendumVisible(state,entry,addendum)?1:0);
        }
        for(int i=0;i<ASPECT_KEYS.size();i++)data.set(ASPECTS+i,state.flags().contains("!"+ASPECT_KEYS.get(i))?1:0);
        for(int i=0;i<POINT_COUNT;i++){
            int raw=state.raw(i<CATEGORY_COUNT?"OBSERVATION":"THEORY",ResearchCatalog.CATEGORIES.get(i%CATEGORY_COUNT));
            data.set(POINTS+i,raw%POINT_RADIX);data.set(POINTS_HIGH+i,raw/POINT_RADIX);
        }
        data.set(SELECTED,selected);data.set(SCANS,state.scans().size());
        var entry=ResearchCatalog.ENTRIES.get(selected);
        int current=state.stages().getOrDefault(entry.key(),0);
        var checks=current>0&&current<=entry.stages().size()?ResearchService.requirements(owner,state,entry.stages().get(current-1)):null;
        data.set(READY,ResearchService.available(state,entry)&&(checks==null||checks.complete())?1:0);
        for(int i=0;i<GOAL_COUNT;i++)data.set(GOALS+i,checks!=null&&i<checks.progress().size()?checks.progress().get(i):0);
    }

    private boolean parentDisclosed(KnowledgeState state,String query){
        if(ResearchCatalog.knows(state,query))return true;
        String key=query.replaceFirst("^~","").split("@",2)[0];
        var parent=ResearchCatalog.BY_KEY.get(key);
        return parent!=null&&ResearchCatalog.categoryUnlocked(state,parent.category())
            &&state.stages().getOrDefault(key,0)>0;
    }

    @Override public void broadcastChanges(){refresh();super.broadcastChanges();}
    public int stage(int index){return data.get(index);}
    public int selected(){return data.get(SELECTED);}
    public boolean ready(){return data.get(READY)==1;}
    public int points(boolean theory,int category){
        int i=category+(theory?CATEGORY_COUNT:0);
        return data.get(POINTS_HIGH+i)*POINT_RADIX+data.get(POINTS+i);
    }
    public int scans(){return data.get(SCANS);}
    public boolean validData(){return data.get(VALID)==1;}
    public int requirementProgress(int index){return index>=0&&index<GOAL_COUNT?data.get(GOALS+index):0;}
    public boolean requirementDone(int index){
        var entry=ResearchCatalog.ENTRIES.get(selected());
        int stage=stage(selected());
        if(stage<=0||stage>entry.stages().size()||index<0)return false;
        var page=entry.stages().get(stage-1);
        int nonConsumable=page.crafts().size()+page.research().size();
        if(index<nonConsumable)return requirementProgress(index)==1;
        int item=index-nonConsumable;
        if(item<page.items().size())return requirementProgress(index)>=page.items().get(item).count();
        int cost=item-page.items().size();
        return cost<page.costs().size()&&requirementProgress(index)>=page.costs().get(cost).amount();
    }
    public boolean categoryUnlocked(int index){return index==0||data.get(CATEGORIES+index)==1;}
    public boolean addendumVisible(int entry,int index){
        if(entry<0||entry>=SIZE||index<0||index>=ResearchCatalog.ENTRIES.get(entry).addenda().size())return false;
        int offset=0;
        for(int i=0;i<entry;i++)offset+=ResearchCatalog.ENTRIES.get(i).addenda().size();
        return data.get(ADDENDA+offset+index)==1;
    }
    public boolean visible(int index){return data.get(TOPICS+index)>0;}
    public boolean canOpen(int index){return data.get(TOPICS+index)==2;}
    public boolean parentMet(int entry,int parent){return (data.get(PARENTS+entry)&(1<<parent))==0;}
    public boolean aspectKnown(int index){return data.get(ASPECTS+index)==1;}
    public static int openButton(int entry){return OPEN_BUTTON+entry;}
    public int advanceButton(){return ADVANCE_BUTTON+selected()*STAGE_RANGE+stage(selected());}

    @Override public boolean stillValid(Player player){return player==owner&&ResearchService.hasBook(player);}
    @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
    @Override public boolean clickMenuButton(Player player,int button){
        if(!stillValid(player)||player.level().isClientSide())return false;
        refresh();
        if(button>=OPEN_BUTTON&&button<OPEN_BUTTON+SIZE){
            int target=button-OPEN_BUTTON;
            var chosen=ResearchCatalog.ENTRIES.get(target);
            if(!canOpen(target)||!categoryUnlocked(ResearchCatalog.CATEGORIES.indexOf(chosen.category())))return false;
            selected=target;
            if(stage(target)==0&&ResearchService.canAdvance(owner,chosen))ResearchService.advance(owner,chosen.key());
            broadcastChanges();
            return true;
        }
        if(button==advanceButton()&&ready()){
            boolean changed=ResearchService.advance(player,ResearchCatalog.ENTRIES.get(selected).key());
            broadcastChanges();
            return changed;
        }
        return false;
    }
}
