package thaumcraft.utility;
import thaumcraft.transfer.ItemSlot;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import thaumcraft.transfer.ItemTransfers;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
public abstract class InventoryDevice extends thaumcraft.devices.AuraDeviceEntity implements MenuProvider {
 protected boolean loading;public abstract boolean supported();public abstract boolean accepts(ItemStack stack);public String kind(){return ((UtilityBlock)getBlockState().getBlock()).kind;}
 public final SimpleContainer inventory=new SimpleContainer(1){public void setItem(int slot,ItemStack stack){var old=getItem(slot).copy();super.setItem(slot,stack);if(!loading&&!ItemStack.isSameItemSameComponents(old,stack))patternChanged();}public void setChanged(){super.setChanged();if(!loading)sync();}};
 protected void patternChanged(){}
 protected InventoryDevice(BlockEntityType<?> t,BlockPos p,BlockState s){super(t,p,s);}
 public boolean valid(Player p){return supported()&&!isRemoved()&&level!=null&&level.getBlockEntity(worldPosition)==this&&p.level()==level&&p.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)<=64;}
 public Component getDisplayName(){return Component.translatable("block.thaumcraft."+kind());}public AbstractContainerMenu createMenu(int id,Inventory inv,Player p){return new UtilityMenu(id,inv,this);}
 private ItemSlot items;
 public ResourceHandler<ItemResource> itemHandler(Direction side) {
     if (isRemoved() || kind().equals("everfull_urn") || kind().equals("spa") && side == Direction.UP) return null;
     if (items == null) {
         items = new ItemSlot(() -> inventory.getItem(0), stack -> inventory.getItems().set(0, stack),
                 kind().equals("spa") ? 64 : 1,
                 stack -> supported() && !isRemoved() && accepts(stack), stack -> supported() && !isRemoved(),
                 previous -> {
                     if (!loading && !ItemStack.isSameItemSameComponents(previous, inventory.getItem(0))) patternChanged();
                     inventory.setChanged();
                 });
     }
     return items;
 }
 public void preRemoveSideEffects(BlockPos p,BlockState s){super.preRemoveSideEffects(p,s);if(level!=null&&!level.isClientSide()&&supported()){var out=inventory.getItem(0);inventory.setItem(0,ItemStack.EMPTY);if(!out.isEmpty())net.minecraft.world.level.block.Block.popResource(level,p,out);}}
}
