package thaumcraft.thaumaturgy;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import thaumcraft.crystals.CrystalContent;
import thaumcraft.research.KnowledgeState;
import thaumcraft.research.ResearchCatalog;
import thaumcraft.research.ResearchService;
public final class FocalMenu extends AbstractContainerMenu {
    public static final int WIDTH = 314;
    public static final int HEIGHT = 238;
    public static final int PALETTE_MEDIUM = 31, PALETTE_EFFECT = 32, PALETTE_MODIFIER = 33, EMPTY_EFFECT = 34;
    private static final int DATA_COUNT = 35;
    private int selectedBranch,selectedEffect=-1,selectedKind;
    private String requestedName;
    private final java.util.List<Integer> address=new java.util.ArrayList<>();
    private FocusProgram node(){var n=table.draft.at(address);if(n==null){address.clear();selectedBranch=0;selectedEffect=-1;selectedKind=0;return table.draft;}return n;}
    private int selected(){return selectedBranch==1&&table!=null&&node().split()?1:0;}
    private final SimpleContainer preview=new SimpleContainer(1);
    private final FocalEntity table;private final Container inventory;private final ContainerData data;
    public FocalMenu(int id,Inventory inv){this(id,inv,null);}
    public FocalMenu(int id,Inventory inv,FocalEntity f){super(ThaumaturgyContent.MENU.get(),id);table=f;inventory=f==null?new SimpleContainer(10):f.inventory;data=f==null?new SimpleContainerData(DATA_COUNT):new ContainerData(){public int get(int i){var d=node();var path=selected()==0?d.root():d.branches().getFirst();int effect=effectIndex();var e=effect<0?new FocusProgram.Effect("fire",1,1):path.effects().get(effect);return switch(i){case 0->f.working()?1:0;case 1->f.remaining();case 2->f.total();case 3->FocusProgram.MEDIA.indexOf(path.medium());case 4->FocusProgram.EFFECTS.indexOf(e.kind());case 5->e.kind().equals("rift")?e.depth():e.power();case 6->e.duration();case 7->f.draft.complexity();case 8->f.draft.totalEffects();case 9->f.capacity();case 10->selected();case 11->FocusProgram.MODIFIERS.indexOf(d.modifier());case 12->d.forks();case 13->d.cone();case 14->path.radius();case 15->path.seconds();case 16->path.friendly()?1:0;case 17->d.plan().x();case 18->d.plan().y();case 19->d.plan().z();case 20->d.plan().surface()?1:0;case 21->path.projectile().speed();case 22->path.projectile().option();case 23->e.fortune();case 24->e.silk()?1:0;case 25->address.size();case 26->d.child(selected())==null?0:1;case 27->effect;case 28->selectedKind;case 29->selectionIndex();case 30->f.craftIssue(inv.player);
        case PALETTE_MEDIUM->palette(inv.player, FocusCanvas.MEDIUM);
        case PALETTE_EFFECT->palette(inv.player, FocusCanvas.EFFECT);
        case PALETTE_MODIFIER->palette(inv.player, FocusCanvas.MODIFIER);
        case EMPTY_EFFECT->f.emptyEffect()?1:0;
        default->0;};}public void set(int i,int v){}public int getCount(){return DATA_COUNT;}};
        addSlot(new Slot(inventory,0,9,24){public boolean mayPlace(ItemStack s){return !working()&&s.getItem() instanceof FocusItem;}public boolean mayPickup(Player p){return !working();}});
        for(int i=1;i<10;i++)addSlot(new Slot(inventory,i,146+(i-1)*18,145){public boolean mayPlace(ItemStack s){return !working()&&s.is(CrystalContent.ESSENCE.get());}public boolean mayPickup(Player p){return !working();}});
        addSlot(new Slot(preview,0,-1000,-1000){public boolean mayPlace(ItemStack s){return false;}public boolean mayPickup(Player p){return false;}});
        addStandardInventorySlots(inv,146,164);addDataSlots(data);
    }
    private int effectIndex(){var n=node();var effects=(selected()==0?n.root():n.branches().getFirst()).effects();return effects.isEmpty()?-1:selectedEffect<0?effects.size()-1:Math.min(selectedEffect,effects.size()-1);}
    public FocusProgram program(){return table!=null?table.draft:preview.getItem(0).getOrDefault(ThaumaturgyContent.PROGRAM.get(),new FocusProgram("touch",java.util.List.of(new FocusProgram.Effect("fire",1,1))));}
    private int selectionIndex(){var nodes=FocusCanvas.nodes(table.draft);for(int i=0;i<nodes.size();i++){var n=nodes.get(i);if(n.address().equals(address)&&n.branch()==selected()&&n.kind()==selectedKind&&(selectedKind!=FocusCanvas.EFFECT||n.effect()==effectIndex()))return i;}for(int i=0;i<nodes.size();i++){var n=nodes.get(i);if(n.address().equals(address)&&n.branch()==selected()&&n.kind()==FocusCanvas.MEDIUM)return i;}return -1;}
    public int value(int i){return data.get(i);}public boolean working(){return value(0)==1;}
    public boolean clickMenuButton(Player p,int b){
        if(table==null||!stillValid(p)||table.working())return false;
        if (b == 0) {
            if (!table.start(p, requestedName)) return false;
            requestedName = null;
        }
        else if(b>=FocusCanvas.FIRST_SELECT&&b<=FocusCanvas.LAST_SELECT){var nodes=FocusCanvas.nodes(table.draft);int index=b-FocusCanvas.FIRST_SELECT;if(index>=nodes.size())return false;var n=nodes.get(index);address.clear();address.addAll(n.address());selectedBranch=n.branch();selectedEffect=n.effect();selectedKind=n.kind();}
        else if(b==8){if(!node().split())return false;selectedBranch=1-selected();}
        else if(b==23){if(address.isEmpty())return false;address.removeLast();selectedBranch=0;}
        else if(b==22){int branch=selected();if(node().child(branch)==null&&!table.edit(p,22,branch,address))return false;address.add(branch);selectedBranch=0;}
        else {
            if (b >= 80 && !allowsChoice(ResearchService.state(p), b)) return false;
            if(!table.edit(p,b,selected(),address,effectIndex()))return false;if(b==5){selectedEffect=(selected()==0?node().root():node().branches().getFirst()).effects().size()-1;selectedKind=FocusCanvas.EFFECT;}}
        if(b==22||b==23||b==8){selectedEffect=-1;selectedKind=FocusCanvas.MEDIUM;}
        broadcastChanges();return true;
    }
    private int palette(Player player, int kind) {
        int base = kind == FocusCanvas.MEDIUM ? 80 : kind == FocusCanvas.EFFECT ? 88 : 100;
        int count = kind == FocusCanvas.MEDIUM ? FocusProgram.MEDIA.size()
                : kind == FocusCanvas.EFFECT ? FocusProgram.EFFECTS.size() : FocusProgram.MODIFIERS.size();
        if (table.capacity() == 0) return 0;
        var knowledge = ResearchService.state(player);
        int mask = 0;
        for (int i = 0; i < count; i++) if (allowsChoice(knowledge, base + i)) mask |= 1 << i;
        return mask;
    }

    private boolean allowsChoice(KnowledgeState knowledge, int button) {
        String research;
        if (button >= 80 && button < 80 + FocusProgram.MEDIA.size()) {
            research = FocusProgram.mediumResearch(FocusProgram.MEDIA.get(button - 80));
        } else if (button >= 88 && button < 88 + FocusProgram.EFFECTS.size()) {
            research = new FocusProgram.Effect(FocusProgram.EFFECTS.get(button - 88), 1, 1).research();
        } else if (button >= 100 && button < 100 + FocusProgram.MODIFIERS.size()) {
            if (table.emptyEffect()) return false;
            research = switch (FocusProgram.MODIFIERS.get(button - 100)) {
                case "none" -> null;
                case "scatter" -> "FOCUSSCATTER";
                default -> "FOCUSSPLIT";
            };
        } else return false;
        return (research == null || knowledge != null && ResearchCatalog.knows(knowledge, research))
                && table.proposedEdit(button, selected(), address, effectIndex()) != null;
    }

    void rename(Player player, String name) {
        if (table != null && stillValid(player) && !working() && !inventory.getItem(0).isEmpty()) {
            requestedName = net.minecraft.util.StringUtil.filterText(name).strip();
        }
    }

    @Override public void clicked(int slot, int button, ContainerInput input, Player player) {
        ItemStack before = inventory.getItem(0);
        super.clicked(slot, button, input, player);
        if (table != null && before != inventory.getItem(0)) {
            table.reloadDraft();
            requestedName = null;
            address.clear();
            selectedBranch = 0;
            selectedEffect = -1;
            selectedKind = FocusCanvas.MEDIUM;
            broadcastChanges();
        }
    }

    public boolean stillValid(Player p){return table==null||table.valid(p);}
    public void broadcastChanges(){if(table!=null){var stack=new ItemStack(net.minecraft.world.item.Items.PAPER);stack.set(ThaumaturgyContent.PROGRAM.get(),table.draft);preview.setItem(0,stack);}super.broadcastChanges();}
    public ItemStack quickMoveStack(Player p,int i){if(i==10)return ItemStack.EMPTY;if(i<0||i>=slots.size())return ItemStack.EMPTY;var slot=slots.get(i);if(!slot.hasItem()||i<10&&working())return ItemStack.EMPTY;var s=slot.getItem();var copy=s.copy();if(i<10){if(!moveItemStackTo(s,11,47,true))return ItemStack.EMPTY;}else if(s.getItem() instanceof FocusItem){if(working()||!moveItemStackTo(s,0,1,false))return ItemStack.EMPTY;}else if(s.is(CrystalContent.ESSENCE.get())){if(working()||!moveItemStackTo(s,1,10,false))return ItemStack.EMPTY;}else return ItemStack.EMPTY;if(s.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();return copy;}
}
