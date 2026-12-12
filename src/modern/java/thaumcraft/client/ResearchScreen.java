package thaumcraft.client;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.crystals.CrystalAspects;
import thaumcraft.research.AspectCatalog;
import thaumcraft.research.BookMarkup;
import thaumcraft.research.ResearchAtlas;
import thaumcraft.research.ResearchCatalog;
import thaumcraft.research.ResearchContent;
import thaumcraft.research.ResearchMenu;
import thaumcraft.research.ResearchService;
import thaumcraft.research.ResearchSounds;

@EventBusSubscriber(modid=Thaumcraft.MODID,value=Dist.CLIENT)
public final class ResearchScreen extends AbstractContainerScreen<ResearchMenu> {
    private static final Identifier FRAME=ResearchLinks.ATLAS;
    private static final Identifier BOOK=ResearchIcons.texture("gui/gui_researchbook");
    private static final Identifier PAPER=ResearchIcons.texture("gui/paper");
    private static final int[] BACKGROUNDS={1,2,3,4,7,5,6};
    private static final int FRAME_EDGE=8;
    private static final int INK=0xff493224, MUTED=0xff775d43, PARCHMENT=0xffead5a2;
    private static final float TEXT_SCALE=.78F;
    private static final int PANEL_PAGER_OFFSET=48, PANEL_PAGER_HEIGHT=16;
    private enum Panel { NONE, KNOWLEDGE, ASPECTS, RECIPES, RECIPE }
    private enum GoalType { CRAFT, DISCOVER, DELIVER, KNOWLEDGE, WARP }
    private record Goal(GoalType type, Component title, Component detail, ItemStack item, String icon,
                        ResearchCatalog.Cost cost, boolean complete) {}
    private record DrawPart(FormattedCharSequence text,BookMarkup.Part markup,Goal goal,int y,int height){}
    private record Bookmark(String key,List<String> variants){}

    private final ResearchAtlas.Camera[] cameras=new ResearchAtlas.Camera[7];
    private final boolean[] centered=new boolean[7];
    private final boolean[] seen=new boolean[ResearchCatalog.ENTRIES.size()];
    private final List<ArtButton> nodes=new ArrayList<>(),tabs=new ArrayList<>(),results=new ArrayList<>(),recipeRows=new ArrayList<>();
    private final List<ArtButton> recipeTabs=new ArrayList<>();
    private boolean reading,dragging,observedCatalog;
    private int category,pending=-1,spread,lastSelected=-1,lastStage=-1;
    private int mapW,mapH,bookX,bookY,bookW,bookH,pageWidth,pageY,pageHeight,panelPage;
    private int animatedSpread=-1,animationDirection=1,selectedBookmark=-1;
    private long transitionAt;
    private Panel panel=Panel.NONE;
    private ArtButton advance,back,previous,next,center,knowledge,aspects,recipeIndex,previousVariant,nextVariant;
    private EditBox search;
    private String pageCache="";
    private List<Bookmark> bookmarks=List.of();
    private int[] variant=new int[0];
    private List<List<DrawPart>> textPages=List.of(List.of());

    public ResearchScreen(ResearchMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title,390,226);
        Arrays.setAll(cameras,i->new ResearchAtlas.Camera());
    }

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event){
        event.register(ResearchContent.MENU.get(),ResearchScreen::new);
    }

    private Component message(String key,Object... values){return Component.translatable("research.thaumcraft."+key,values);}
    private String label(String key){return Component.translatable(key).getString();}

    @Override protected void init(){
        int oldW=mapW,oldH=mapH;
        mapW=Math.max(150,width-64);mapH=Math.max(130,height-42);
        for(int i=0;i<7;i++)if(centered[i])cameras[i].pan((mapW-oldW)/2D,(mapH-oldH)/2D);
        super.init();
        leftPos=(width-mapW)/2;topPos=(height-mapH)/2;
        nodes.clear();tabs.clear();results.clear();recipeRows.clear();recipeTabs.clear();pageCache="";
        for(int i=0;i<7;i++){
            int tab=i;
            tabs.add(button("tab",i,ResearchIcons.name(i),b->{
                category=tab;dragging=false;ensureCentered();position();
            }));
        }
        for(int i=0;i<ResearchCatalog.ENTRIES.size();i++){
            int id=i;
            nodes.add(button("node",id,Component.translatable(ResearchCatalog.ENTRIES.get(id).name()),b->open(id)));
        }
        center=button("center",0,message("atlas_center"),b->{centered[category]=false;ensureCentered();position();});
        back=button("back",0,message("atlas_back"),b->{if(panel==Panel.NONE)returnToMap();else toggle(Panel.NONE);});
        previous=button("previous",0,message("previous"),b->step(-1));
        next=button("next",0,message("next"),b->step(1));
        advance=button("advance",0,message("advance"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,menu.advanceButton()));
        knowledge=button("knowledge",0,message("knowledge_panel"),b->toggle(Panel.KNOWLEDGE));
        aspects=button("aspects",0,message("aspects_panel"),b->toggle(Panel.ASPECTS));
        recipeIndex=button("recipe_index",0,message("recipe_index"),b->toggle(Panel.RECIPES));
        previousVariant=button("variant",-1,message("previous_variant"),b->turnVariant(-1));
        nextVariant=button("variant",1,message("next_variant"),b->turnVariant(1));
        for(int i=0;i<12;i++){
            int index=i;
            recipeTabs.add(button("recipe_tab",i,Component.empty(),b->showRecipe(index)));
        }
        search=addRenderableWidget(new EditBox(font,leftPos+mapW-112,topPos-14,110,12,message("search")));
        search.setHint(message("search"));search.setMaxLength(64);search.setResponder(query->position());
        for(int i=0;i<8;i++){
            int row=i;
            results.add(button("search",i,Component.empty(),b->{
                var found=matches();
                if(row<found.size())open(found.get(row));
            }));
            recipeRows.add(button("recipe_row",i,Component.empty(),b->showRecipe(panelPage*8+row)));
        }
        bookH=Math.min(height-26,284);
        bookW=Math.min(width-48,(int)(bookH*512F/362));
        bookH=Math.round(bookW*362F/512);
        bookX=(width-bookW)/2;bookY=(height-bookH)/2;
        pageWidth=Math.round(bookW*.41F);pageY=bookY+37;
        pageHeight=Math.max(36,bookY+bookH-54-pageY);
        ensureCentered();position();
    }

    private ArtButton button(String art,int index,Component title,Button.OnPress press){
        return addRenderableWidget(new ArtButton(art,index,title,press));
    }
    private void place(ArtButton button,int x,int y,int w,int h,boolean visible,boolean enabled){
        button.setX(x);button.setY(y);button.setWidth(Math.max(8,w));button.setHeight(h);
        button.visible=visible;button.active=visible&&enabled;
    }

    private List<Integer> matches(){
        if(search==null||search.getValue().isBlank())return List.of();
        String query=BookMarkup.searchable(search.getValue());
        var found=new ArrayList<Integer>();
        for(int i=0;i<nodes.size();i++){
            var entry=ResearchCatalog.ENTRIES.get(i);
            if(menu.canOpen(i)&&menu.categoryUnlocked(ResearchCatalog.CATEGORIES.indexOf(entry.category()))
                &&BookMarkup.searchable(label(entry.name())).contains(query))found.add(i);
        }
        return found;
    }

    private void open(int index){
        if(!menu.canOpen(index))return;
        if(!search.getValue().isBlank()){
            var entry=ResearchCatalog.ENTRIES.get(index);
            category=ResearchCatalog.CATEGORIES.indexOf(entry.category());
            var topic=ResearchAtlas.TOPICS.get(entry.key());
            cameras[category].center(topic.x(),topic.y(),mapW,mapH);
            centered[category]=true;
            search.setValue("");
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId,ResearchMenu.openButton(index));
        pending=index;dragging=false;
    }

    private boolean inside(double x,double y){
        return x>=leftPos+FRAME_EDGE&&x<leftPos+mapW-FRAME_EDGE
            &&y>=topPos+FRAME_EDGE&&y<topPos+mapH-FRAME_EDGE;
    }
    private void ensureCentered(){
        if(centered[category]||!menu.validData())return;
        String group=ResearchCatalog.CATEGORIES.get(category);
        if(category==0&&!completed("FIRSTSTEPS")){
            centered[category]=centerOpeningBranch(group);
            return;
        }
        var target=ResearchCatalog.BY_KEY.get(category==0?"FIRSTSTEPS":"BASE"+group);
        if(target==null||!menu.visible(ResearchCatalog.ENTRIES.indexOf(target)))
            target=ResearchCatalog.ENTRIES.stream().filter(e->e.category().equals(group)&&menu.visible(ResearchCatalog.ENTRIES.indexOf(e))).findFirst().orElse(null);
        var topic=target==null?null:ResearchAtlas.TOPICS.get(target.key());
        cameras[category].center(topic==null?0:topic.x(),topic==null?0:topic.y(),mapW,mapH);
        centered[category]=true;
    }

    private boolean centerOpeningBranch(String group){
        float minX=Float.POSITIVE_INFINITY,minY=Float.POSITIVE_INFINITY;
        float maxX=Float.NEGATIVE_INFINITY,maxY=Float.NEGATIVE_INFINITY;
        for(int i=0;i<ResearchCatalog.ENTRIES.size();i++){
            var entry=ResearchCatalog.ENTRIES.get(i);
            if(!entry.category().equals(group)||!menu.visible(i))continue;
            var topic=ResearchAtlas.TOPICS.get(entry.key());
            minX=Math.min(minX,topic.x());maxX=Math.max(maxX,topic.x());
            minY=Math.min(minY,topic.y());maxY=Math.max(maxY,topic.y());
        }
        if(minX>maxX)return false;
        cameras[category].centerOnOpeningBranch(minX,minY,maxX,maxY,mapW,mapH);
        return true;
    }

    private void position(){
        int row=0;
        for(int i=0;i<tabs.size();i++){
            boolean shown=!reading&&menu.categoryUnlocked(i);
            int step=Math.min(29,Math.max(19,(height-topPos-9)/7));
            place(tabs.get(i),leftPos-29,topPos+row*step,28,Math.min(28,step),shown,i!=category);
            if(shown)row++;
        }
        var camera=cameras[category];
        for(int i=0;i<nodes.size();i++){
            var entry=ResearchCatalog.ENTRIES.get(i);
            var topic=ResearchAtlas.TOPICS.get(entry.key());
            int size=(int)Math.round(32*camera.zoom());
            int x=leftPos+(int)Math.round(camera.screenX(topic.x()))-size/2,y=topPos+(int)Math.round(camera.screenY(topic.y()))-size/2;
            boolean visible=!reading&&menu.validData()&&menu.visible(i)&&entry.category().equals(ResearchCatalog.CATEGORIES.get(category))
                &&x+size>leftPos&&x<leftPos+mapW&&y+size>topPos&&y<topPos+mapH;
            var node=nodes.get(i);
            place(node,x,y,size,size,visible,menu.canOpen(i));
            if(visible)node.tip(topicTip(i));
        }
        place(center,leftPos+mapW-70,topPos+mapH+3,68,16,!reading,true);
        if(search!=null){
            search.visible=!reading;
            var found=matches();
            for(int i=0;i<results.size();i++){
                var button=results.get(i);
                boolean visible=!reading&&i<found.size();
                place(button,leftPos+mapW-128,topPos+5+i*17,124,16,visible,visible&&menu.canOpen(found.get(i)));
                if(visible){button.setMessage(nodes.get(found.get(i)).getMessage());button.tip(topicTip(found.get(i)));}
            }
        }
        positionReader();
    }

    private void positionReader(){
        int footer=bookY+bookH-29;
        boolean normal=reading&&panel==Panel.NONE;
        var entry=entry();
        boolean current=reading&&entry!=null&&menu.stage(menu.selected())>0&&menu.stage(menu.selected())<=entry.stages().size();
        int prevAt=panel==Panel.NONE?spread:panelPage,max=panel==Panel.NONE?spreads():panelPages();
        int leftMargin=pageX(0),rightMargin=2*bookX+bookW-leftMargin;
        place(back,leftMargin,Math.max(2,bookY-16),22,14,reading,true);
        boolean pagedPanel=panel==Panel.ASPECTS||panel==Panel.RECIPES;
        int pagerY=bookY+bookH-PANEL_PAGER_OFFSET;
        place(previous,pagedPanel?leftMargin:bookX+7,pagedPanel?pagerY:footer,
            pagedPanel?28:18,pagedPanel?PANEL_PAGER_HEIGHT:14,reading&&max>1,prevAt>0);
        place(next,pagedPanel?rightMargin-28:bookX+bookW-25,pagedPanel?pagerY:footer,
            pagedPanel?28:18,pagedPanel?PANEL_PAGER_HEIGHT:14,reading&&max>1,prevAt+1<max);
        int indexWidth=Math.min(82,bookW/2-49),advanceWidth=Math.min(110,bookW/2-49);
        place(recipeIndex,bookX+bookW/4-indexWidth/2,footer,indexWidth,14,
            reading&&panel!=Panel.RECIPE&&!bookmarks.isEmpty(),true);
        place(advance,bookX+3*bookW/4-advanceWidth/2,footer,advanceWidth,14,normal&&current,menu.ready());
        if(current){
            boolean completes=ResearchService.nextStage(entry,menu.stage(menu.selected()))>entry.stages().size();
            advance.setMessage(message(completes?"complete_button":"advance"));
            if(menu.ready())advance.tip(message(completes?"complete_action":"advance"));
            else{
                var tooltip=message("unmet_requirements").copy();
                for(var goal:goals())if(!goal.complete()&&goal.type()!=GoalType.WARP)tooltip.append("\n").append(goal.title());
                advance.tip(tooltip);
            }
        }
        int ribbonHeight=Math.clamp(bookH/13,10,19),ribbonWidth=ribbonHeight*3/2;
        int x=Math.max(0,bookX-ribbonWidth+8),y=bookY+Math.round(bookH*.15F);
        place(aspects,x,y,ribbonWidth,ribbonHeight,reading&&completed("FIRSTSTEPS"),true);
        place(knowledge,x,y+ribbonHeight+6,ribbonWidth,ribbonHeight,
            reading&&completed("KNOWLEDGETYPES")&&!entry.key().equals("KNOWLEDGETYPES"),true);
        positionRecipeTabs(ribbonWidth,ribbonHeight);
        int variants=panel==Panel.RECIPE?bookmarks.get(selectedBookmark).variants().size():0;
        int currentVariant=variants==0?0:variant[selectedBookmark];
        positionRecipeArrow(previousVariant,56,variants>1&&currentVariant>0);
        positionRecipeArrow(nextVariant,200,variants>1&&currentVariant+1<variants);
        for(int i=0;i<recipeRows.size();i++){
            int index=panelPage*8+i;
            boolean visible=reading&&panel==Panel.RECIPES&&index<bookmarks.size();
            int side=i/4;
            int h=Math.max(13,Math.min(27,(pageHeight-2)/4));
            var button=recipeRows.get(i);
            place(button,pageX(side),pageY+i%4*h,pageWidth,h-2,visible,true);
            if(visible)nameBookmark(button,index);
        }
    }

    private void positionRecipeTabs(int ribbonWidth,int ribbonHeight){
        int count=Math.min(Math.min(recipeTabs.size(),bookmarks.size()),Math.max(1,(bookH-28)/10));
        int step=Math.min(ribbonHeight+9,(bookH-28)/Math.max(1,count));
        int y=bookY+Math.round(bookH*.08F),h=Math.min(ribbonHeight,step-1);
        for(int i=0;i<recipeTabs.size();i++){
            var tab=recipeTabs.get(i);
            boolean visible=reading&&i<count;
            place(tab,bookX+bookW-8,y+i*step,ribbonWidth,h,visible,true);
            if(visible)nameBookmark(tab,i);
        }
    }

    private void positionRecipeArrow(ArtButton arrow,int x,boolean visible){
        float scale=recipeScale();
        int w=Math.max(10,Math.round(16*scale)),h=Math.max(8,Math.round(12*scale));
        place(arrow,Math.round(recipeX()+x*scale)-w/2,Math.round(recipeY()+230*scale)-h/2,w,h,visible,true);
    }

    private void nameBookmark(ArtButton button,int index){
        var mark=bookmarks.get(index);
        ItemStack item=bookmarkItem(index);
        String key="research.thaumcraft.bookmark."+mark.key().substring(mark.key().indexOf(':')+1);
        button.setMessage(Component.translatableWithFallback(key,item.getHoverName().getString()));
        button.tip(mark.variants().size()>1?titleForVariants(button.getMessage(),mark.variants().size()):button.getMessage());
    }

    private ItemStack bookmarkItem(int index){
        return BookRecipes.result(BookRecipes.get(bookmarks.get(index).variants().get(variant[index])));
    }

    private Component titleForVariants(Component title,int count){return title.copy().append("\n").append(message("variants_count",count));}
    private Component topicTip(int index){
        var e=ResearchCatalog.ENTRIES.get(index);
        var tip=Component.empty().append(Component.translatable(e.name()).withStyle(net.minecraft.ChatFormatting.GOLD));
        int stage=menu.stage(index);
        if(!menu.canOpen(index)){
            tip.append("\n").append(message("unmet_requirements"));
            for(int i=0;i<e.parents().size();i++)if(!menu.parentMet(index,i))tip.append("\n  ").append(researchName(e.parents().get(i)));
        }else if(stage>e.stages().size())tip.append("\n").append(message("status_complete"));
        else if(stage>0)tip.append("\n").append(message("stage",stage,e.stages().size()));
        else tip.append("\n").append(message("status_begin").copy().withStyle(net.minecraft.ChatFormatting.GREEN));
        if(ResearchHud.fresh(index))tip.append("\n").append(message("new_research"));
        if(ResearchHud.newPage(index))tip.append("\n").append(message("new_page"));
        return tip;
    }

    @Override public void containerTick(){
        super.containerTick();
        if(!menu.validData())return;
        if(!menu.categoryUnlocked(category))category=0;
        ensureCentered();
        for(int i=0;i<seen.length;i++){
            boolean visible=menu.visible(i)&&menu.categoryUnlocked(ResearchCatalog.CATEGORIES.indexOf(ResearchCatalog.ENTRIES.get(i).category()));
            if(observedCatalog&&visible&&!seen[i]&&menu.canOpen(i))ResearchHud.markFresh(i);
            seen[i]=visible;
        }
        observedCatalog=true;
        if(pending>=0&&menu.selected()==pending&&menu.stage(pending)>0){
            reading=true;pending=-1;spread=0;panel=Panel.NONE;selectedBookmark=-1;animatedSpread=-1;
            ResearchHud.viewed(menu.selected());
        }
        if(lastSelected!=menu.selected()||lastStage!=menu.stage(menu.selected())){
            lastSelected=menu.selected();lastStage=menu.stage(menu.selected());spread=0;animatedSpread=-1;pageCache="";
            if(reading)ResearchHud.viewed(menu.selected());
        }
        if(reading){
            refreshBookmarks();
            spread=Math.min(spread,spreads()-1);
            panelPage=Math.min(panelPage,panelPages()-1);
        }
        position();
    }

    private void step(int direction){
        if(panel==Panel.NONE)turn(Math.clamp(spread+direction,0,spreads()-1));
        else if(panel==Panel.RECIPE)turnVariant(direction);
        else{
            int target=Math.clamp(panelPage+direction,0,panelPages()-1);
            if(target==panelPage)return;
            panelPage=target;
            if(minecraft.player!=null)minecraft.player.playSound(ResearchSounds.PAGE_TURN.get(),.58F,1);
            positionReader();
        }
    }
    private void turn(int target){
        if(target==spread)return;
        animationDirection=target>spread?1:-1;spread=target;
        if(minecraft.player!=null)minecraft.player.playSound(ResearchSounds.PAGE_TURN.get(),.58F,1);
        positionReader();
    }
    private void toggle(Panel target){
        panel=panel==target?Panel.NONE:target;
        panelPage=0;selectedBookmark=-1;
        if(panel!=Panel.NONE&&minecraft.player!=null)minecraft.player.playSound(ResearchSounds.PAGE.get(),.48F,1);
        positionReader();
    }
    private void showRecipe(int index){
        if(index<0||index>=bookmarks.size())return;
        if(panel==Panel.RECIPE&&selectedBookmark==index){toggle(Panel.NONE);return;}
        selectedBookmark=index;panel=Panel.RECIPE;
        if(minecraft.player!=null)minecraft.player.playSound(ResearchSounds.PAGE.get(),.48F,1);
        positionReader();
    }
    private void turnVariant(int delta){
        if(panel!=Panel.RECIPE)return;
        int current=variant[selectedBookmark],max=bookmarks.get(selectedBookmark).variants().size()-1;
        int next=Math.clamp(current+delta,0,max);
        if(current==next)return;
        variant[selectedBookmark]=next;
        if(minecraft.player!=null)minecraft.player.playSound(ResearchSounds.PAGE_TURN.get(),.52F,1);
        positionReader();
    }

    private void returnToMap(){reading=false;pending=-1;dragging=false;position();}
    @Override public void onClose(){
        if(panel!=Panel.NONE)toggle(Panel.NONE);
        else if(reading)returnToMap();
        else super.onClose();
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(!reading&&inside(e.x(),e.y())&&results.stream().noneMatch(b->b.visible&&b.isMouseOver(e.x(),e.y()))
            &&(e.button()==InputConstants.MOUSE_BUTTON_RIGHT||e.button()==InputConstants.MOUSE_BUTTON_LEFT
            &&nodes.stream().noneMatch(b->b.visible&&b.isMouseOver(e.x(),e.y())))){
            dragging=true;return true;
        }
        return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(dragging&&!reading){cameras[category].pan(dx,dy);position();return true;}
        return super.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        if(dragging){dragging=false;return true;}
        return super.mouseReleased(e);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(!reading&&inside(x,y)){cameras[category].zoom(vertical,x-leftPos,y-topPos);position();return true;}
        if(reading&&panel!=Panel.NONE&&vertical!=0){step(vertical>0?-1:1);return true;}
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(search!=null&&search.visible&&search.isFocused()&&event.key()!=InputConstants.KEY_ESCAPE)
            return search.keyPressed(event);
        if(reading&&panelPages()>1){
            if(event.key()==InputConstants.KEY_PAGEUP||event.key()==InputConstants.KEY_PAGEDOWN){
                step(event.key()==InputConstants.KEY_PAGEUP?-1:1);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    public String searchQuery(){return search==null?"":search.getValue();}
    public int searchMatches(){return matches().size();}
    public boolean mapView(){return !reading;}
    public int currentCategory(){return category;}
    public double zoom(){return cameras[category].zoom();}
    public double[] nodeCenter(String key){
        var b=nodes.get(ResearchCatalog.ENTRIES.indexOf(ResearchCatalog.BY_KEY.get(key)));
        return new double[]{b.getX()+b.getWidth()/2D,b.getY()+b.getHeight()/2D};
    }
    public int visibleTopics(){return (int)nodes.stream().filter(b->b.visible).count();}
    public boolean readerLayoutFits(){
        if(!reading)return true;
        var controls=List.of(recipeIndex,advance,previous,next).stream().filter(button->button.visible).toList();
        for(int i=0;i<controls.size();i++){
            var button=controls.get(i);
            var bounds=button.getRectangle();
            if(bounds.left()<bookX||bounds.top()<bookY||bounds.right()>bookX+bookW||bounds.bottom()>bookY+bookH)return false;
            for(int j=0;j<i;j++)if(bounds.overlaps(controls.get(j).getRectangle()))return false;
        }
        layoutText();
        for(var page:textPages)for(var part:page)if(part.y()+part.height()>(int)(pageHeight/TEXT_SCALE))return false;
        return true;
    }
    public String layoutDescription(){
        return "GUI "+width+"x"+height+"; book "+bookX+","+bookY+" "+bookW+"x"+bookH+"; text bottom "+(pageY+pageHeight);
    }

    private ResearchCatalog.Entry entry(){return ResearchCatalog.ENTRIES.get(menu.selected());}
    private ResearchCatalog.Stage stage(){
        int current=menu.stage(menu.selected());
        return current<=0?null:entry().stages().get(Math.min(current,entry().stages().size())-1);
    }
    private boolean completed(String key){
        var topic=ResearchCatalog.BY_KEY.get(key);
        return menu.stage(ResearchCatalog.ENTRIES.indexOf(topic))>topic.stages().size();
    }
    private List<ResearchCatalog.Addendum> addenda(){
        var available=new ArrayList<ResearchCatalog.Addendum>();
        for(int i=0;i<entry().addenda().size();i++)if(menu.addendumVisible(menu.selected(),i))available.add(entry().addenda().get(i));
        return available;
    }

    private ItemStack item(ResearchCatalog.ItemRequirement requirement){
        if(requirement.legacy().contains("enchanted_placeholder"))return new ItemStack(Items.ENCHANTED_BOOK);
        var data=new JsonObject();data.addProperty("id",requirement.id());data.addProperty("aspect",requirement.aspect());
        return BookRecipes.stack(data);
    }
    private Component itemName(ResearchCatalog.ItemRequirement requirement,ItemStack stack){
        if(requirement.legacy().contains("enchanted_placeholder")){
            String legacy=requirement.legacy();
            return Component.translatable(legacy.contains("id:0s")?"equipment.thaumcraft.protection_requirement":legacy.contains("id:33s")
                ?"equipment.thaumcraft.silk_requirement":legacy.contains("id:35s")?"equipment.thaumcraft.fortune_requirement":"infusion.thaumcraft.sharpness_requirement");
        }
        return stack.isEmpty()?message("process_page"):stack.getHoverName();
    }
    private Component researchName(String key){
        var parts=key.replaceFirst("^~","").split("@",2);
        var entry=ResearchCatalog.BY_KEY.get(parts[0]);
        if(entry!=null){
            Component name=Component.translatable(entry.name());
            return parts.length==2?message("goal_stage",name,parts[1]):name;
        }
        String flag=key.replaceFirst("^!","");
        if(CrystalAspects.COLORS.containsKey(flag))return Component.translatable("tc.aspect."+flag);
        return Component.translatableWithFallback("research.thaumcraft.goal."+flag,flag.replace('_',' '));
    }

    private List<Goal> goals(){
        var stage=stage();
        if(stage==null||menu.stage(menu.selected())>entry().stages().size())return List.of();
        var result=new ArrayList<Goal>();
        int index=0;
        for(var requirement:stage.crafts()){
            var item=item(requirement);
            result.add(new Goal(GoalType.CRAFT,message("goal_craft",itemName(requirement,item)),message("goal_craft_help"),
                item,"",null,menu.requirementDone(index++)));
        }
        for(var key:stage.research()){
            var advice=Component.translatableWithFallback("research.thaumcraft.hint."+key,message("goal_discover_help").getString());
            result.add(new Goal(GoalType.DISCOVER,message("goal_discover",researchName(key)),advice,ItemStack.EMPTY,key,null,menu.requirementDone(index++)));
        }
        for(var requirement:stage.items()){
            var item=item(requirement);
            result.add(new Goal(GoalType.DELIVER,message("goal_deliver",itemName(requirement,item),menu.requirementProgress(index),requirement.count()),
                message("goal_deliver_help"),item,"",null,menu.requirementDone(index++)));
        }
        for(var cost:stage.costs()){
            int category=ResearchCatalog.CATEGORIES.indexOf(cost.category());
            boolean theory=cost.kind().equals("THEORY");
            var type=message(theory?"points.theory":"points.observation");
            result.add(new Goal(GoalType.KNOWLEDGE,message("goal_cost",type,ResearchIcons.name(category),menu.requirementProgress(index),cost.amount()),
                message(theory?"goal_theory_help":"goal_observation_help"),ItemStack.EMPTY,"",cost,menu.requirementDone(index++)));
        }
        int warp=stage.warp(),current=menu.stage(menu.selected());
        if(ResearchService.nextStage(entry(),current)>current+1)warp+=entry().stages().get(current).warp();
        if(warp>0)result.add(new Goal(GoalType.WARP,message("goal_warp",warp),message("goal_warp_help"),ItemStack.EMPTY,"",null,true));
        return result;
    }

    private String body(){
        var stage=stage();
        if(stage==null)return "";
        var text=new StringBuilder(label(stage.text()));
        for(var addendum:addenda())text.append("<PAGE>").append(message("addendum").getString()).append("<BR>").append(label(addendum.text()));
        return text.toString();
    }

    private void refreshBookmarks(){
        var stage=stage();
        var refs=new LinkedHashSet<String>();
        if(stage!=null)refs.addAll(stage.recipes());
        for(var addendum:addenda())refs.addAll(addendum.recipes());
        if(stage!=null)for(var entry:stage.crafts())if(BookRecipes.get(entry.id())!=null)refs.add(entry.id());
        var used=new LinkedHashSet<String>();
        var next=new ArrayList<Bookmark>();
        for(var ref:refs){
            var choices=BookRecipes.expand(ref).stream().filter(choice->BookRecipes.get(choice)!=null&&used.add(choice)).toList();
            if(!choices.isEmpty())next.add(new Bookmark(ref,choices));
        }
        if(!next.equals(bookmarks)){
            bookmarks=List.copyOf(next);variant=new int[bookmarks.size()];
            if(panel==Panel.RECIPE){panel=Panel.NONE;selectedBookmark=-1;}
        }
    }

    public List<String> illustratedRecipes(){
        refreshBookmarks();
        return bookmarks.stream().flatMap(mark->mark.variants().stream()).toList();
    }

    private void layoutText(){
        if(!reading||stage()==null){
            textPages=List.of(List.of());
            pageCache="";
            return;
        }
        var definition=stage();
        int count=definition.crafts().size()+definition.items().size()+definition.research().size()+definition.costs().size();
        String body=body(),key=body+"\u0000"+pageWidth+":"+pageHeight+":"+menu.selected()+":"+menu.stage(menu.selected())+
            ":"+java.util.stream.IntStream.range(0,count).map(menu::requirementProgress).boxed().toList();
        if(key.equals(pageCache))return;
        pageCache=key;
        var layout=new PageLayout();
        for(var goal:goals()){
            int lines=font.split(goal.title(),Math.max(36,layout.lineWidth-29)).size();
            layout.add(null,null,goal,Math.max(20,lines*10+4));
        }
        if(!layout.page.isEmpty())layout.add(null,new BookMarkup.Part(BookMarkup.Kind.BREAK,"",null),null,7);
        for(var part:BookMarkup.parse(body)){
            switch(part.kind()){
                case PAGE->layout.newPage();
                case TEXT->{
                    for(var line:font.split(BookMarkup.formatted(part.text()),layout.lineWidth))layout.add(line,null,null,10);
                }
                case BREAK->layout.add(null,part,null,7);
                case LINE,DIVIDER->layout.add(null,part,null,10);
                case IMAGE->{
                    var image=part.image();
                    int height=Math.round(image.height()*image.scale()*Math.min(1,layout.lineWidth/(image.width()*image.scale())));
                    layout.add(null,part,null,Math.min(layout.limit,height+4));
                }
            }
        }
        textPages=layout.pages.stream().map(List::copyOf).toList();
    }

    private final class PageLayout {
        final int lineWidth=(int)(pageWidth/TEXT_SCALE),limit=(int)(pageHeight/TEXT_SCALE);
        final List<List<DrawPart>> pages=new ArrayList<>();
        List<DrawPart> page=new ArrayList<>();
        int y;
        PageLayout(){pages.add(page);}
        void newPage(){
            if(page.isEmpty())return;
            page=new ArrayList<>();pages.add(page);y=0;
        }
        void add(FormattedCharSequence text,BookMarkup.Part mark,Goal goal,int size){
            if(y+size>limit)newPage();
            page.add(new DrawPart(text,mark,goal,y,size));y+=size;
        }
    }

    private boolean inlineKnowledge(){return reading&&entry().key().equals("KNOWLEDGETYPES")&&completed("KNOWLEDGETYPES");}
    private int textLeaves(){layoutText();return textPages.size()+(inlineKnowledge()?1:0);}
    private int spreads(){return Math.max(1,(textLeaves()+1)/2);}
    private int pageX(int side){return bookX+Math.round(bookW*(side==0?.06F:.535F));}
    private int panelPages(){
        return switch(panel){
            case ASPECTS->Math.max(1,(knownAspects().size()+aspectRows()*2-1)/(aspectRows()*2));
            case RECIPES->Math.max(1,(bookmarks.size()+7)/8);
            default->1;
        };
    }
    public List<String> shownRecipes(){return panel==Panel.RECIPE?List.of(currentRecipe()):List.of();}
    public String currentRecipe(){return panel==Panel.RECIPE?bookmarks.get(selectedBookmark).variants().get(variant[selectedBookmark]):"";}
    public boolean showingTextPart(BookMarkup.Kind kind){
        layoutText();
        for(int leaf=spread*2;leaf<=spread*2+1&&leaf<textPages.size();leaf++)
            if(textPages.get(leaf).stream().anyMatch(p->p.markup()!=null&&p.markup().kind()==kind))return true;
        return false;
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics,int mouseX,int mouseY){}

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial){
        super.extractBackground(g,mx,my,partial);
        if(reading){
            if(bookmarks.isEmpty())refreshBookmarks();
            book(g,mx,my);
        }else atlas(g);
    }

    private void atlas(GuiGraphicsExtractor g){
        var camera=cameras[category];
        clipAtlas(g);
        int u=Math.floorMod((int)(-camera.x()/4),256),v=Math.floorMod((int)(-camera.y()/4),256);
        float sample=Math.min(2,768F/Math.max(mapW,mapH));
        g.blit(RenderPipelines.GUI_TEXTURED,ResearchIcons.texture("gui/gui_research_back_"+BACKGROUNDS[category]),
            leftPos,topPos,u,v,mapW,mapH,Math.round(mapW*sample),Math.round(mapH*sample),1024,1024);
        for(int i=0;i<nodes.size();i++){
            var child=ResearchCatalog.ENTRIES.get(i);
            if(!menu.visible(i)||!child.category().equals(ResearchCatalog.CATEGORIES.get(category)))continue;
            boolean reverse=ResearchAtlas.TOPICS.get(child.key()).meta().contains("REVERSE");
            for(int parentIndex=0;parentIndex<child.parents().size();parentIndex++){
                String query=child.parents().get(parentIndex);
                if(query.startsWith("~"))continue;
                var parent=ResearchCatalog.BY_KEY.get(query.split("@",2)[0]);
                if(parent==null||parent.siblings().contains(child.key()))continue;
                connect(g,child,parent,menu.parentMet(i,parentIndex),reverse,false);
            }
            for(String sibling:child.siblings()){
                var linked=ResearchCatalog.BY_KEY.get(sibling);
                if(linked!=null)connect(g,child,linked,completed(sibling),reverse,true);
            }
        }
        g.disableScissor();
        drawAtlasFrame(g);
        g.text(font,title,leftPos,topPos-12,PARCHMENT,true);
        int labelWidth=Math.max(24,mapW/2-112);
        g.text(font,font.substrByWidth(ResearchIcons.name(category),labelWidth).getString(),leftPos+mapW/2,topPos-12,PARCHMENT,true);
        ResearchIcons.knowledge(g,false,leftPos,topPos+mapH+4,13);
        ResearchIcons.knowledge(g,true,leftPos+53,topPos+mapH+4,13);
        g.text(font,Integer.toString(menu.points(false,category)/16),leftPos+17,topPos+mapH+7,PARCHMENT,true);
        g.text(font,Integer.toString(menu.points(true,category)/32),leftPos+70,topPos+mapH+7,PARCHMENT,true);
    }

    private void clipAtlas(GuiGraphicsExtractor g){
        g.enableScissor(leftPos+FRAME_EDGE,topPos+FRAME_EDGE,leftPos+mapW-FRAME_EDGE,topPos+mapH-FRAME_EDGE);
    }

    private void drawAtlasFrame(GuiGraphicsExtractor g){
        int right=leftPos+mapW-FRAME_EDGE,bottom=topPos+mapH-FRAME_EDGE;
        for(int x=leftPos+FRAME_EDGE;x<right;x+=64){
            int span=Math.min(64,right-x);
            g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x,topPos,48,16,span,FRAME_EDGE,span,16,256,256);
            g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x,bottom,48,16,span,FRAME_EDGE,span,16,256,256);
        }
        for(int y=topPos+FRAME_EDGE;y<bottom;y+=64){
            int span=Math.min(64,bottom-y);
            g.blit(RenderPipelines.GUI_TEXTURED,FRAME,leftPos,y,16,48,FRAME_EDGE,span,16,span,256,256);
            g.blit(RenderPipelines.GUI_TEXTURED,FRAME,right,y,16,48,FRAME_EDGE,span,16,span,256,256);
        }
        for(int x:new int[]{leftPos,right})for(int y:new int[]{topPos,bottom})
            g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x,y,16,16,FRAME_EDGE,FRAME_EDGE,16,16,256,256);
    }

    private void connect(GuiGraphicsExtractor g,ResearchCatalog.Entry child,ResearchCatalog.Entry related,
                         boolean met,boolean reverse,boolean sibling){
        int parent=ResearchCatalog.ENTRIES.indexOf(related);
        if(!menu.visible(parent)||!related.category().equals(child.category()))return;
        ResearchLinks.draw(g,ResearchAtlas.TOPICS.get(child.key()),ResearchAtlas.TOPICS.get(related.key()),
            cameras[category],leftPos,topPos,met,reverse,sibling);
    }

    private void book(GuiGraphicsExtractor g,int mx,int my){
        g.blit(RenderPipelines.GUI_TEXTURED,BOOK,bookX,bookY,0,0,bookW,bookH,512,362,512,512);
        layoutText();
        if(panel!=Panel.NONE&&panel!=Panel.RECIPE){drawPanel(g,mx,my);return;}
        boolean recipeVisible=panel==Panel.RECIPE;
        for(int side=0;side<2;side++){
            int leaf=spread*2+side;
            if(leaf>=textLeaves())continue;
            int x=pageX(side);
            g.enableScissor(x-1,bookY+7,x+pageWidth+1,bookY+bookH-52);
            int tooltipX=recipeVisible?-1:mx,tooltipY=recipeVisible?-1:my;
            if(leaf<textPages.size())drawTextPage(g,leaf,x,tooltipX,tooltipY);
            else drawInlineKnowledge(g,x,pageY,tooltipX,tooltipY);
            g.disableScissor();
            centeredText(g,Component.literal(Integer.toString(leaf+1)),x+pageWidth/2,bookY+bookH-38,.68F,MUTED);
        }
        if(recipeVisible){drawRecipe(g,mx,my);return;}
        if(animatedSpread!=spread){animatedSpread=spread;transitionAt=System.currentTimeMillis();}
        float fraction=1-Math.clamp((System.currentTimeMillis()-transitionAt)/180F,0,1);
        if(fraction>0){
            int fold=animationDirection>0?bookX+bookW/2+Math.round(bookW*.46F*(1-fraction)):bookX+bookW/2-Math.round(bookW*.46F*(1-fraction));
            g.fill(fold-3,bookY+8,fold,bookY+bookH-45,((int)(fraction*100)<<24)|0x63452b);
            g.fill(fold,bookY+8,fold+2,bookY+bookH-45,((int)(fraction*180)<<24)|0xffefce);
        }
    }

    private void drawTextPage(GuiGraphicsExtractor g,int leaf,int x,int mx,int my){
        int current=Math.min(menu.stage(menu.selected()),entry().stages().size());
        drawHeading(g,Component.translatable(entry().name()),x);
        drawSmall(g,message("stage",current,entry().stages().size()),x,bookY+27,.66F,MUTED);
        g.pose().pushMatrix();g.pose().translate(x,pageY);g.pose().scale(TEXT_SCALE,TEXT_SCALE);
        for(var part:textPages.get(leaf)){
            if(part.text()!=null){g.text(font,part.text(),0,part.y(),INK,false);continue;}
            if(part.goal()!=null){drawGoal(g,part,x,mx,my);continue;}
            var mark=part.markup();
            if(mark.kind()==BookMarkup.Kind.IMAGE){
                var im=mark.image();
                float factor=Math.min(1,Math.min(pageWidth/TEXT_SCALE/(im.width()*im.scale()),(part.height()-4F)/(im.height()*im.scale())));
                int w=Math.round(im.width()*im.scale()*factor),h=Math.round(im.height()*im.scale()*factor);
                g.blit(RenderPipelines.GUI_TEXTURED,Identifier.parse(im.texture()),Math.round((pageWidth/TEXT_SCALE-w)/2),part.y()+2,
                    im.x(),im.y(),w,h,im.width(),im.height(),256,256);
            }else if(mark.kind()==BookMarkup.Kind.LINE||mark.kind()==BookMarkup.Kind.DIVIDER){
                int w=Math.min((int)(pageWidth/TEXT_SCALE),mark.kind()==BookMarkup.Kind.DIVIDER?126:92);
                g.blit(RenderPipelines.GUI_TEXTURED,BOOK,Math.round((pageWidth/TEXT_SCALE-w)/2),part.y()+2,24,184,w,4,96,4,256,256);
            }
        }
        g.pose().popMatrix();
    }

    private void drawGoal(GuiGraphicsExtractor g,DrawPart part,int pageX,int mx,int my){
        var goal=part.goal();
        int y=part.y(),rowWidth=(int)(pageWidth/TEXT_SCALE);
        g.fill(0,y,rowWidth,y+part.height()-1,goal.complete()?0x208b7244:0x339d6250);
        if(goal.type()==GoalType.KNOWLEDGE){
            int key=ResearchCatalog.CATEGORIES.indexOf(goal.cost().category());
            ResearchIcons.knowledge(g,goal.cost().kind().equals("THEORY"),1,y+1,16);
            ResearchIcons.category(g,key,10,y+9,9);
        }else if(!goal.item().isEmpty())g.item(goal.item(),1,y+1);
        else if(goal.type()==GoalType.WARP)g.item(new ItemStack(Items.FERMENTED_SPIDER_EYE),1,y+1);
        else{
            String name=goal.icon().replaceFirst("^~","").split("@",2)[0];
            String aspect=name.replaceFirst("^!","");
            var topic=ResearchAtlas.TOPICS.get(name);
            if(topic!=null)ResearchIcons.topic(g,topic,1,y+1,16);
            else ResearchIcons.aspect(g,CrystalAspects.COLORS.containsKey(aspect)?aspect:null,1,y+1,16);
        }
        int textY=y+3;
        for(var line:font.split(goal.title(),rowWidth-29)){
            g.text(font,line,21,textY,goal.type()==GoalType.WARP?0xff8b2846:INK,false);textY+=10;
        }
        if(goal.type()!=GoalType.WARP)g.text(font,goal.complete()?"✓":"○",rowWidth-8,y+5,goal.complete()?0xff4a6833:0xff9b492d,false);
        if(mx>=pageX&&mx<pageX+pageWidth&&my>=pageY+y*TEXT_SCALE&&my<pageY+(y+part.height())*TEXT_SCALE)
            g.setComponentTooltipForNextFrame(font,List.of(goal.title(),goal.detail()),mx,my);
    }

    private float recipeScale(){return Math.min(bookW/332F,bookH/228F);}
    private float recipeX(){return (width-256*recipeScale())/2F;}
    private float recipeY(){return (height-256*recipeScale())/2F;}

    private void drawRecipe(GuiGraphicsExtractor g,int mx,int my){
        float scale=recipeScale(),x=recipeX(),y=recipeY();
        g.nextStratum();
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);
        g.blit(RenderPipelines.GUI_TEXTURED,PAPER,0,0,0,0,256,256,256,256);
        new BookRecipePage(g,font,mx,my,x,y,scale).draw(currentRecipe());
        int count=bookmarks.get(selectedBookmark).variants().size();
        if(count>1)centeredText(g,Component.literal((variant[selectedBookmark]+1)+" / "+count),128,228,.9F,MUTED);
        g.pose().popMatrix();
    }

    private void drawHeading(GuiGraphicsExtractor g,Component heading,int x){
        g.pose().pushMatrix();g.pose().translate(x,bookY+10);g.pose().scale(.8F,.8F);
        int y=0;
        for(var line:font.split(heading,(int)(pageWidth/.8F))){
            if(y>=20)break;
            g.text(font,line,0,y,INK,false);y+=10;
        }
        g.pose().popMatrix();
    }
    private void centeredText(GuiGraphicsExtractor g,Component text,int center,int y,float scale,int color){
        drawSmall(g,text,center-Math.round(font.width(text)*scale/2),y,scale,color);
    }
    private void drawSmall(GuiGraphicsExtractor g,Component text,int x,int y,float scale,int color){
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);
        g.text(font,text,0,0,color,false);g.pose().popMatrix();
    }

    private List<Integer> knownAspects(){
        var list=new ArrayList<Integer>();
        for(int i=0;i<ResearchMenu.ASPECT_KEYS.size();i++)if(menu.aspectKnown(i))list.add(i);
        return list;
    }
    private int aspectRows(){return Math.max(2,Math.min(6,pageHeight/18));}

    private void drawPanel(GuiGraphicsExtractor g,int mx,int my){
        drawHeading(g,message(switch(panel){case ASPECTS->"aspects_panel";case RECIPES->"recipe_index";default->"knowledge_panel";}),pageX(0));
        if(panel==Panel.KNOWLEDGE){
            drawKnowledgeType(g,pageX(0),pageY,false,mx,my);
            drawKnowledgeType(g,pageX(1),pageY,true,mx,my);
        }else if(panel==Panel.ASPECTS)drawAspects(g,mx,my);
        int pages=panelPages();
        if(pages>1)centeredText(g,Component.literal((panelPage+1)+" / "+pages),
            pageX(1)+pageWidth/2,bookY+bookH-PANEL_PAGER_OFFSET+4,.82F,INK);
    }
    private void drawInlineKnowledge(GuiGraphicsExtractor g,int x,int y,int mx,int my){
        drawHeading(g,message("knowledge_panel"),x);
        for(int type=0;type<2;type++){
            boolean theory=type==1;
            int step=Math.max(10,Math.min(22,pageWidth/7)),size=Math.min(14,step-1);
            int cell=0,top=y+type*Math.min(29,pageHeight/2);
            for(int category=0;category<7;category++){
                if(!menu.categoryUnlocked(category))continue;
                int px=x+step*cell++;
                drawKnowledgeIcon(g,category,theory,px,top,size,mx,my);
                int units=menu.points(theory,category)/ResearchCatalog.progression(theory?"THEORY":"OBSERVATION");
                centeredText(g,Component.literal(Integer.toString(units)),px+size/2,top+size+4,.65F,INK);
            }
        }
    }
    private void drawKnowledgeType(GuiGraphicsExtractor g,int x,int y,boolean theory,int mx,int my){
        int rows=(int)java.util.stream.IntStream.range(0,7).filter(menu::categoryUnlocked).count();
        int rowHeight=Math.min(17,Math.max(9,(pageHeight-13)/Math.max(1,rows)));
        int size=Math.min(14,rowHeight-1);
        drawSmall(g,message(theory?"points.theory":"points.observation"),x,y,.85F,INK);
        int index=0;
        for(int i=0;i<7;i++){
            if(!menu.categoryUnlocked(i))continue;
            int py=y+13+(index++)*rowHeight;
            drawKnowledgeIcon(g,i,theory,x,py,size,mx,my);
            int unit=ResearchCatalog.progression(theory?"THEORY":"OBSERVATION"),raw=menu.points(theory,i);
            var caption=Component.literal(font.substrByWidth(ResearchIcons.name(i),Math.max(12,(int)((pageWidth-54)/.74F))).getString());
            drawSmall(g,caption,x+size+5,py+1,.74F,INK);
            drawSmall(g,Component.literal(raw/unit+"  "+raw%unit+"/"+unit),x+pageWidth-40,py+1,.64F,MUTED);
        }
    }
    private void drawKnowledgeIcon(GuiGraphicsExtractor g,int category,boolean theory,int x,int y,int size,int mx,int my){
        int unit=ResearchCatalog.progression(theory?"THEORY":"OBSERVATION"),raw=menu.points(theory,category);
        ResearchIcons.knowledge(g,theory,x,y,size);
        ResearchIcons.category(g,category,x+size/2,y+size/2,Math.max(5,size/2));
        g.fill(x,y+size,x+size,y+size+2,0xffaf9475);
        int filled=raw%unit*size/unit;
        if(filled>0)g.fill(x,y+size,x+filled,y+size+2,0xff513d80);
        if(mx>=x&&mx<x+size&&my>=y&&my<y+size+3)g.setComponentTooltipForNextFrame(font,
            List.of(message(theory?"points.theory":"points.observation"),ResearchIcons.name(category),message("knowledge_progress",raw/unit,raw%unit,unit),
                message(theory?"goal_theory_help":"goal_observation_help")),mx,my);
    }

    private void drawAspects(GuiGraphicsExtractor g,int mx,int my){
        var known=knownAspects();
        if(known.isEmpty()){drawSmall(g,message("aspects_empty"),pageX(0),pageY,.75F,INK);return;}
        int rows=aspectRows(),size=14;
        for(int i=0;i<rows*2;i++){
            int index=panelPage*rows*2+i;
            if(index>=known.size())break;
            String aspect=ResearchMenu.ASPECT_KEYS.get(known.get(index));
            int x=pageX(i/rows),y=pageY+i%rows*18;
            ResearchIcons.aspect(g,aspect,x,y,size);
            var name=Component.translatable("tc.aspect."+aspect);
            drawSmall(g,name,x+17,y+3,.7F,INK);
            var components=AspectCatalog.components(aspect);
            int cell=0;
            for(var component:components){
                int key=ResearchMenu.ASPECT_KEYS.indexOf(component);
                boolean knownComponent=key>=0&&menu.aspectKnown(key);
                int px=x+pageWidth-30+(cell++)*15;
                ResearchIcons.aspect(g,knownComponent?component:null,px,y,13);
                if(mx>=px&&mx<px+13&&my>=y&&my<y+13)g.setTooltipForNextFrame(font,
                    knownComponent?Component.translatable("tc.aspect."+component):message("aspect_unknown"),mx,my);
            }
            if(mx>=x&&mx<x+pageWidth-31&&my>=y&&my<y+size)g.setTooltipForNextFrame(font,
                name.copy().append("\n").append(Component.translatable("tc.aspect.description."+aspect)).append("\n").append(message(components.isEmpty()?"aspect_primal":"aspect_compound")),mx,my);
        }
    }

    private final class ArtButton extends Button {
        private final String kind;
        private final int ref;
        private Component currentTip;
        ArtButton(String kind,int ref,Component text,OnPress press){
            super(0,0,25,14,text,press,DEFAULT_NARRATION);
            this.kind=kind;this.ref=ref;tip(text);
        }
        void tip(Component tooltip){
            if(tooltip.equals(currentTip))return;
            currentTip=tooltip;setTooltip(Tooltip.create(tooltip));
        }
        @Override public boolean isMouseOver(double x,double y){return (!kind.equals("node")||inside(x,y))&&super.isMouseOver(x,y);}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float partial){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            if(kind.equals("node")){drawNode(g,x,y,w,h,mx,my);return;}
            if(kind.equals("tab")){
                g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x,y,80,ref==category?80:48,w,h,32,32,256,256);
                ResearchIcons.category(g,ref,x+(w-16)/2,y+(h-16)/2,16);
                return;
            }
            if(kind.equals("variant")){
                g.blit(RenderPipelines.GUI_TEXTURED,BOOK,x,y,ref<0?0:24,368,w,h,24,16,512,512);
                return;
            }
            if(kind.equals("previous")||kind.equals("next")){
                int iconWidth=Math.min(24,w);
                if(active&&(isHovered||isFocused()))iconWidth=Math.min(26,w);
                g.blit(RenderPipelines.GUI_TEXTURED,BOOK,x+(w-iconWidth)/2,y,kind.equals("next")?24:0,368,
                    iconWidth,h,24,16,512,512,active?-1:0x55ffffff);
                return;
            }
            if(kind.equals("back")){
                g.blit(RenderPipelines.GUI_TEXTURED,BOOK,x,y,76,404,w,h,40,24,512,512);
                return;
            }
            if(kind.equals("knowledge")||kind.equals("aspects")){
                boolean aspectTab=kind.equals("aspects");
                boolean selected=panel==(aspectTab?Panel.ASPECTS:Panel.KNOWLEDGE);
                g.blit(RenderPipelines.GUI_TEXTURED,BOOK,x+(isHovered?0:2),y,aspectTab?152:88,464,
                    w-2,h,48,32,512,512,selected?0xffffa7a7:-1);
                return;
            }
            if(kind.equals("recipe_tab")){
                drawRecipeTab(g,x,y,w,h);
                return;
            }
            if(kind.equals("recipe_row")){
                int index=panelPage*8+ref;
                if(index>=bookmarks.size())return;
                g.fill(x,y,x+w,y+h,isHovered?0x64ab7150:0x28946b46);
                g.item(bookmarkItem(index),x+1,y+Math.max(0,(h-16)/2));
                var caption=font.substrByWidth(getMessage(),Math.max(10,(int)((w-20)/.73F)));
                drawSmall(g,Component.literal(caption.getString()),x+20,y+Math.max(1,(h-6)/2),.73F,INK);
                return;
            }
            if(kind.equals("recipe_index")||kind.equals("advance")||kind.equals("search"))
                g.blit(RenderPipelines.GUI_TEXTURED,BOOK,x,y,168,432,w,h,126,22,512,512);
            int color=reading?(active?0xff67341f:0xff30263b):PARCHMENT;
            if(kind.equals("advance")){
                g.nextStratum();
                String caption=getMessage().getString();
                g.text(font,caption,x+(w-font.width(caption))/2,y+(h-font.lineHeight)/2,color,false);
                return;
            }
            float scale=Math.min(.83F,(w-5F)/Math.max(1,font.width(getMessage())));
            centeredText(g,getMessage(),x+w/2,y+(h-7)/2,scale,color);
            if(isHovered&&active)g.fill(x,y+h-1,x+w,y+h,reading?0xff9c6441:PARCHMENT);
        }

        private void drawRecipeTab(GuiGraphicsExtractor g,int x,int y,int w,int h){
            int shift=isHovered?2:0;
            boolean selected=panel==Panel.RECIPE&&selectedBookmark==ref;
            g.blit(RenderPipelines.GUI_TEXTURED,BOOK,x+shift,y,232,464,w-2,h,64,32,512,512,selected?0xffff8383:-1);
            var stack=bookmarkItem(ref);
            int size=Math.min(16,h);
            g.pose().pushMatrix();
            g.pose().translate(x+shift+(w-size)/2F-2,y+(h-size)/2F);
            g.pose().scale(size/16F,size/16F);
            g.item(stack,0,0);
            g.pose().popMatrix();
        }

        private void drawNode(GuiGraphicsExtractor g,int x,int y,int w,int h,int mx,int my){
            var entry=ResearchCatalog.ENTRIES.get(ref);
            var topic=ResearchAtlas.TOPICS.get(entry.key());
            clipAtlas(g);
            int u=topic.meta().contains("ROUND")?144:topic.meta().contains("HEX")?112:80;
            int v=topic.meta().contains("HIDDEN")?80:48;
            int stage=menu.stage(ref);
            boolean complete=stage>entry.stages().size();
            int shade=complete?255:active?Math.round(191+64*(float)Math.sin(System.currentTimeMillis()%600/600D*Math.TAU)):77;
            int tint=0xff000000|shade*0x010101;
            g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x,y,u,v,w,h,32,32,256,256,tint);
            if(topic.meta().contains("SPIKY"))g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x,y,176,v,w,h,32,32,256,256,tint);
            ResearchIcons.topic(g,topic,x+w/4,y+h/4,w/2,active?-1:0xff454545);
            if(!active&&topic.icons().stream().anyMatch(icon->!icon.has("texture")))
                g.fill(x+w/4,y+h/4,x+3*w/4,y+3*h/4,0x77161a22);
            if(complete)g.text(font,"✓",x+w-7,y+h-8,0xff7be289,true);
            else if(stage>0)g.fill(x+w/2-2,y+h-3,x+w/2+2,y+h-1,0xfff8d27b);
            if(entry.stages().stream().anyMatch(page->page.warp()>0)&&active)
                g.text(font,"!",x+w-6,y+1,0xffdd8adc,true);
            if(ResearchHud.fresh(ref)||ResearchHud.newPage(ref)){
                int badge=ResearchHud.newPage(ref)?208:176;
                g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x-1,y-1,badge,16,12,12,32,32,256,256);
            }
            if(isHovered||isFocused())g.fill(x+3,y+h-2,x+w-3,y+h-1,PARCHMENT);
            g.disableScissor();
        }
    }
}
