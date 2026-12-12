package thaumcraft.alchemy;
import java.util.List;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import thaumcraft.crystals.CrystalAspects;
public final class AlchemyMenu extends AbstractContainerMenu {
    public static final List<String> ASPECTS=List.copyOf(CrystalAspects.COLORS.keySet());
    private final AlchemyMachine machine;
    private final Container inventory;
    private final ContainerData data=new SimpleContainerData(50);
    public static final int SMELTER_REMAINDER_X=132, SMELTER_REMAINDER_Y=48;
    public AlchemyMenu(int id,Inventory inv){this(id,inv,null,false);}
    public static AlchemyMenu smelter(int id,Inventory inv){return new AlchemyMenu(id,inv,null,true);}
    public AlchemyMenu(int id,Inventory inv,AlchemyMachine machine){
        this(id,inv,machine,machine!=null&&machine.kind()==AlchemyBlock.Kind.SMELTER);
    }
    private AlchemyMenu(int id,Inventory inv,AlchemyMachine machine,boolean smelter){
        super(smelter?AlchemyContent.SMELTER_MENU.get():AlchemyContent.MENU.get(),id);
        this.machine=machine;
        inventory=machine==null?new SimpleContainer(3):machine.inventory;
        addMachineSlot(0,smelter?80:216,smelter?8:24,smelter);
        addMachineSlot(1,smelter?80:240,smelter?48:24,smelter);
        addMachineSlot(2,smelter?SMELTER_REMAINDER_X:264,smelter?SMELTER_REMAINDER_Y:24,smelter);
        addStandardInventorySlots(inv,smelter?8:79,smelter?84:146);
        addDataSlots(data);
        refresh();
    }
    private void addMachineSlot(int index,int x,int y,boolean smelter){
        addSlot(new Slot(inventory,index,x,y){
            @Override public boolean isActive(){return smelter;}
            @Override public boolean mayPlace(ItemStack stack){return index!=2&&(machine==null||index==0||machine.fuelTime(stack)>0);}
        });
    }
    private void refresh(){if(machine==null)return;data.set(0,machine.kind().ordinal());data.set(1,machine.supported()?1:0);data.set(2,machine.water.getFluidAmount());data.set(3,machine.heat());data.set(4,Math.min(32766,machine.burn()));data.set(5,Math.min(32766,machine.burnTotal()));data.set(6,machine.cook());data.set(7,machine.needed());data.set(45,machine.tier());data.set(46,machine.bellows());data.set(47,machine.attachments(SmelterUpgradeBlock.Kind.VENT).size());data.set(48,machine.attachments(SmelterUpgradeBlock.Kind.AUX).size());data.set(49,machine.speedBoost()&&machine.burn()>0?1:0);for(int i=0;i<ASPECTS.size();i++)data.set(8+i,machine.aspects().getOrDefault(ASPECTS.get(i),0));}
    public int value(int i){return data.get(i);}
    @Override public void broadcastChanges(){refresh();super.broadcastChanges();}
    @Override public boolean stillValid(Player p){return machine==null||machine.valid(p);}
    @Override public ItemStack quickMoveStack(Player p,int index){if(index<0||index>=slots.size()||value(0)!=AlchemyBlock.Kind.SMELTER.ordinal())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;var s=slot.getItem();var copy=s.copy();if(index<3){if(!moveItemStackTo(s,3,39,true))return ItemStack.EMPTY;}else if(machine!=null&&machine.fuelTime(s)>0){if(!moveItemStackTo(s,1,2,false))return ItemStack.EMPTY;}else if(!moveItemStackTo(s,0,1,false))return ItemStack.EMPTY;if(s.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,s);return copy;}
}
