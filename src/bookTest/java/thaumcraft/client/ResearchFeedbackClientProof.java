package thaumcraft.client;

import java.io.File;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.Thaumcraft;
import thaumcraft.research.ResearchCatalog;
import thaumcraft.test.ResearchFeedbackScene;
import thaumcraft.theory.TheoryCards;
import thaumcraft.theory.TheoryMenu;

@Mod.EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class ResearchFeedbackClientProof {
    private static int phase,ticks,wait;
    private static String initialLanguage;

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent.Post event) throws ReflectiveOperationException{
        if(!System.getProperty("thaumcraft.bookProbe","").equals("research-feedback"))return;
        var client=Minecraft.getInstance();
        if(ResearchFeedbackScene.actor==null||client.player==null||client.getSingleplayerServer()==null)return;
        if(++ticks>1000)throw new AssertionError("Research feedback scenario timed out at phase "+phase);
        if(phase==0&&client.gui.screen() instanceof ResearchScreen book&&book.getMenu().validData()&&book.visibleTopics()>0){
            initialLanguage=client.options.languageCode;
            var center=book.nodeCenter("FIRSTSTEPS");
            click(book,center[0],center[1]);
            phase=1;wait=ticks;
        }else if(phase==1&&client.gui.screen() instanceof ResearchScreen book&&!book.mapView()&&ticks-wait>6){
            ResearchFeedbackScene.check(!book.getMenu().ready()&&book.readerLayoutFits(),"Blocked research reader layout or readiness invalid");
            capture(client,"research83-objectives-"+initialLanguage);
            Thaumcraft.LOGGER.info("RESEARCH83_OBJECTIVES_OK");
            client.getSingleplayerServer().execute(ResearchFeedbackScene::observe);
            phase=2;wait=ticks;
        }else if(phase==2&&client.gui.screen() instanceof ResearchScreen book&&book.getMenu().ready()&&hudFlights()>0&&ticks-wait>8){
            capture(client,"research83-knowledge-flight-"+initialLanguage);
            phase=20;wait=ticks;
        }else if(phase==20&&ticks-wait>6&&client.gui.screen() instanceof ResearchScreen book){
            press(client,book.getMenu().containerId,book.getMenu().advanceButton());
            phase=3;
        }else if(phase==3&&client.gui.screen() instanceof ResearchScreen book&&book.getMenu().stage(book.getMenu().selected())==4){
            Thaumcraft.LOGGER.info("RESEARCH83_OBSERVATION_AND_ADVANCE_OK");
            button(book,"research.thaumcraft.knowledge_panel");
            phase=21;wait=ticks;
        }else if(phase==21&&ticks-wait>5&&client.gui.screen() instanceof ResearchScreen book){
            capture(client,"research83-totals-"+initialLanguage);
            phase=22;wait=ticks;
        }else if(phase==22&&ticks-wait>5&&client.gui.screen() instanceof ResearchScreen book){
            button(book,"research.thaumcraft.recipe_index");
            phase=23;wait=ticks;
        }else if(phase==23&&ticks-wait>6&&client.gui.screen() instanceof ResearchScreen book){
            capture(client,"research83-recipes-"+initialLanguage);
            clickRecipe(book,"thaumcraft:thaumometer",false);
            ResearchFeedbackScene.check(book.currentRecipe().equals("thaumcraft:thaumometer"),"Recipe index did not open the overlay");
            clickRecipe(book,"thaumcraft:thaumometer",true);
            ResearchFeedbackScene.check(book.currentRecipe().isEmpty()&&!book.mapView(),"Clicking the same ribbon did not return to the text");
            book.onClose();
            client.getSingleplayerServer().execute(ResearchFeedbackScene::prepareRecipeTopics);
            phase=24;wait=ticks;
        }else if(phase==24&&client.gui.screen() instanceof ResearchScreen book&&completed(book,"UNLOCKALCHEMY")){
            var center=book.nodeCenter("UNLOCKALCHEMY");
            click(book,center[0],center[1]);
            phase=25;
        }else if(phase==25&&client.gui.screen() instanceof ResearchScreen book&&!book.mapView()){
            button(book,"research.thaumcraft.bookmark.nitorcolor");
            String recipe=book.currentRecipe();
            ResearchFeedbackScene.check(!recipe.isEmpty(),"Crucible ribbon did not open a recipe");
            button(book,"research.thaumcraft.next_variant");
            ResearchFeedbackScene.check(!book.currentRecipe().equals(recipe),"Next variant did not change the recipe");
            button(book,"research.thaumcraft.previous_variant");
            ResearchFeedbackScene.check(book.currentRecipe().equals(recipe),"Previous variant did not restore the recipe");
            phase=26;wait=ticks;
        }else if(phase==26&&ticks-wait>9&&client.gui.screen() instanceof ResearchScreen book){
            capture(client,"research84-crucible-"+initialLanguage);
            book.onClose();book.onClose();
            book.mouseScrolled(book.width/2D,book.height/2D,0,-3);
            var center=book.nodeCenter("UNLOCKINFUSION");
            click(book,center[0],center[1]);
            phase=27;
        }else if(phase==27&&client.gui.screen() instanceof ResearchScreen book&&!book.mapView()){
            clickRecipe(book,"thaumcraft:RobeLegs",true);
            ResearchFeedbackScene.check(book.currentRecipe().equals("thaumcraft:RobeLegs")&&book.readerLayoutFits(),
                "The Thaumaturge's Leggings ribbon opened the wrong recipe or moved the book");
            phase=28;wait=ticks;
        }else if(phase==28&&ticks-wait>9&&client.gui.screen() instanceof ResearchScreen book){
            capture(client,"research84-thaumaturges-leggings-"+initialLanguage);
            clickRecipe(book,"thaumcraft:RobeBoots",true);
            ResearchFeedbackScene.check(book.currentRecipe().equals("thaumcraft:RobeBoots"),"A second ribbon did not switch recipes");
            book.onClose();
            ResearchFeedbackScene.check(book.currentRecipe().isEmpty()&&!book.mapView(),"Escape closed the research along with the recipe");
            Thaumcraft.LOGGER.info("RESEARCH84_RECIPE_RIBBONS_OK");
            client.getSingleplayerServer().execute(ResearchFeedbackScene::openTable);
            phase=4;
        }else if(phase==4&&client.gui.screen() instanceof TheoryScreen board&&board.getMenu().value(10)==1){
            TheoryMenu menu=board.getMenu();
            int shelf=TheoryCards.AID_KEYS.indexOf("minecraft:bookshelf");
            ResearchFeedbackScene.check((menu.value(8)&(1<<shelf))!=0,"Bookshelf was not detected");
            press(client,menu.containerId,menu.packet(10+shelf));
            phase=5;
        }else if(phase==5&&client.gui.screen() instanceof TheoryScreen board&&board.getMenu().value(9)!=0){
            var menu=board.getMenu();
            press(client,menu.containerId,menu.packet(1));
            phase=6;
        }else if(phase==6&&client.gui.screen() instanceof TheoryScreen board&&board.getMenu().value(12)==1){
            var menu=board.getMenu();
            ResearchFeedbackScene.check(menu.value(4)-menu.value(3)==1,"Aid cost was not applied");
            press(client,menu.containerId,menu.packet(2));
            phase=7;
        }else if(phase==7&&client.gui.screen() instanceof TheoryScreen board&&board.getMenu().card(1)!=null){
            client.getSingleplayerServer().execute(ResearchFeedbackScene::prepareLastCard);
            phase=8;
        }else if(phase==8&&client.gui.screen() instanceof TheoryScreen board&&board.getMenu().card(0)!=null
            &&board.getMenu().card(0).kind()==TheoryCards.Kind.STUDY){
            var menu=board.getMenu();
            press(client,menu.containerId,menu.packet(4));
            phase=9;wait=ticks;
        }else if(phase==9&&client.gui.screen() instanceof TheoryScreen board&&board.getMenu().canFinish()&&ticks-wait>10){
            var menu=board.getMenu();
            var controls=board.children().stream().filter(c->c instanceof Button).map(c->(Button)c).toList();
            var finish=controls.get(1);
            ResearchFeedbackScene.check(finish.visible&&finish.active&&!controls.get(2).visible
                &&finish.getX()+finish.getWidth()/2==(board.width-255)/2+191,"Finish control has wrong state or position");
            ResearchFeedbackScene.check(menu.lastCard()!=null&&menu.reward(0)>=32&&menu.reward(2)==10,"Theory rewards did not match the preview");
            capture(client,"research83-complete-theory-"+initialLanguage);
            phase=10;wait=ticks;
        }else if(phase==10&&ticks-wait>15&&client.gui.screen() instanceof TheoryScreen board){
            button(board,"theory.thaumcraft.finish");
            phase=11;wait=ticks;
        }else if(phase==11&&client.gui.screen() instanceof TheoryScreen board&&board.getMenu().value(1)==1&&ticks-wait>10){
            ResearchFeedbackScene.check(hudFlights()>0,"Theory reward did not reach the HUD");
            client.player.closeContainer();
            client.getSingleplayerServer().execute(ResearchFeedbackScene::emptyWater);
            Thaumcraft.LOGGER.info("RESEARCH83_FINISH_AND_HUD_OK");
            phase=12;wait=ticks;
        }else if(phase==12&&ticks-wait>22){
            ResearchFeedbackScene.check(smoke(client)==0,"Clean water emitted purple smoke");
            client.getSingleplayerServer().execute(ResearchFeedbackScene::spillEssentia);
            phase=13;wait=ticks;
        }else if(phase==13&&ticks-wait>8&&smoke(client)>0){
            capture(client,"research83-flux-smoke-"+initialLanguage);
            Thaumcraft.LOGGER.info("RESEARCH83_FLUX_OK");
            phase=14;wait=ticks;
        }else if(phase==14&&ticks-wait>30){
            Thaumcraft.LOGGER.info("RESEARCH83_NATIVE_CLIENT_OK");
            client.stop();
            phase=15;
        }
    }

    private static void button(Screen screen,String key){
        String label=Component.translatable(key).getString();
        var button=screen.children().stream().filter(c->c instanceof Button).map(c->(Button)c)
            .filter(b->b.visible&&b.active&&b.getMessage().getString().equals(label)).findFirst().orElseThrow();
        click(screen,button.getX()+button.getWidth()/2D,button.getY()+button.getHeight()/2D);
    }
    static void clickRecipe(ResearchScreen screen,String recipe,boolean ribbon){
        String label=BookRecipes.result(BookRecipes.get(recipe)).getHoverName().getString();
        Comparator<Button> leftToRight=Comparator.comparingInt(Button::getX);
        var button=screen.children().stream().filter(c->c instanceof Button).map(c->(Button)c)
            .filter(b->b.visible&&b.active&&b.getMessage().getString().equals(label))
            .min(ribbon?leftToRight.reversed():leftToRight).orElseThrow();
        click(screen,button.getX()+button.getWidth()/2D,button.getY()+button.getHeight()/2D);
    }
    private static boolean completed(ResearchScreen book,String key){
        var entry=ResearchCatalog.BY_KEY.get(key);
        return book.getMenu().stage(ResearchCatalog.ENTRIES.indexOf(entry))>entry.stages().size();
    }
    private static void click(Screen screen,double x,double y){
        var input=new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
        ResearchFeedbackScene.check(screen.mouseClicked(input,false),"Visible control did not accept a click");
        screen.mouseReleased(input);
    }

    private static void press(Minecraft client,int container,int button){client.gameMode.handleInventoryButtonClick(container,button);}
    private static void capture(Minecraft client,String name){
        Screenshot.grab(new File("."),name+".png",client.gameRenderer.mainRenderTarget(),1,
            result->Thaumcraft.LOGGER.info("RESEARCH83_CAPTURE {}",result.getString()));
    }
    private static Object field(Class<?> type,Object object,String name)throws ReflectiveOperationException{
        Field f=type.getDeclaredField(name);f.setAccessible(true);return f.get(object);
    }
    private static int hudFlights()throws ReflectiveOperationException{
        return ((Collection<?>)field(ResearchHud.class,null,"flights")).size();
    }
    private static int smoke(Minecraft client)throws ReflectiveOperationException{
        var groups=(Map<?,?>)field(client.particleEngine.getClass(),client.particleEngine,"particles");
        int count=0;
        for(var group:groups.values()){
            for(var particle:(Collection<?>)field(net.minecraft.client.particle.ParticleGroup.class,group,"particles"))
                if(particle instanceof CrucibleParticle&&(boolean)field(CrucibleParticle.class,particle,"smoke"))count++;
        }
        return count;
    }
}
