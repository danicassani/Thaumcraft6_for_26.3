package thaumcraft.equipment;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.registries.*;
public final class AccessoryMenuAccess {
 private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"thaumcraft");
 public static final DeferredHolder<MenuType<?>, MenuType<AccessoryMenu>> MENU=MENUS.register("accessories",()->new MenuType<>(AccessoryMenu::new,FeatureFlags.VANILLA_SET));
 public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(Identifier.fromNamespaceAndPath("thaumcraft", "accessories"));
        @Override public Type<Open> type() { return TYPE; }
}
 public static void open(ServerPlayer p){if(!p.isAlive()||p.isSpectator()||p.containerMenu instanceof AccessoryMenu)return;long now=p.level().getGameTime();long due=p.getPersistentData().getLongOr("tc_accessory_open",0);if(now<due&&due<=now+10)return;var storage=AccessorySlots.storage(p);if(storage==null){p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("equipment.thaumcraft.invalid_accessories"));return;}p.getPersistentData().putLong("tc_accessory_open",now+10);p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,q)->new AccessoryMenu(id,inv,storage),net.minecraft.network.chat.Component.translatable("equipment.thaumcraft.accessories")));}
 public static void request(){ClientPacketDistributor.sendToServer(new Open());}
 public static void register(net.neoforged.bus.api.IEventBus bus){MENUS.register(bus);AccessorySlots.register();}
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Open.TYPE, StreamCodec.ofMember((m,b)->{}, b->new Open()), (m,c)->{if (c.player() instanceof ServerPlayer p) open(p);});
    }
}
