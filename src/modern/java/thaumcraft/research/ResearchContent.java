package thaumcraft.research;

import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import thaumcraft.*;
import thaumcraft.content.*;

public final class ResearchContent {
    private static final DeferredRegister<net.minecraft.core.component.DataComponentType<?>> COMPONENTS=DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,Thaumcraft.MODID);
    public static final DeferredHolder<net.minecraft.core.component.DataComponentType<?>, net.minecraft.core.component.DataComponentType<net.minecraft.util.Unit>> CHEAT_SHEET=COMPONENTS.register("cheat_sheet",()->net.minecraft.core.component.DataComponentType.<net.minecraft.util.Unit>builder().persistent(net.minecraft.util.Unit.CODEC).networkSynchronized(net.minecraft.util.Unit.STREAM_CODEC).build());
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Thaumcraft.MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<ResearchMenu>> MENU=MENUS.register("thaumonomicon",()->new MenuType<>(ResearchMenu::new,FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<Item, ? extends Item> BOOK=Registrar.ITEMS.register("thaumonomicon",()->new ThaumonomiconItem(properties("thaumonomicon")));
    public static final DeferredHolder<Item, ? extends Item> METER=Registrar.ITEMS.register("thaumometer",()->new ThaumometerItem(properties("thaumometer")));
    static{BasicContent.display(BOOK);BasicContent.display(METER);}
    private ResearchContent(){}
    private static Item.Properties properties(String id){return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,SimpleContent.id(id))).stacksTo(1).rarity(Rarity.UNCOMMON);}
    public static void register(IEventBus bus){COMPONENTS.register(bus);MENUS.register(bus);ScanEffects.register(bus);ResearchSounds.register(bus);NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent.class, e->{if(CheatSheet.special(e.getItemStack()))e.getToolTip().add(net.minecraft.network.chat.Component.translatable(CheatSheet.allowed()?"research.thaumcraft.cheat_hint":"research.thaumcraft.cheat_disabled"));});}
}
