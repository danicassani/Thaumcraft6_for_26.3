package thaumcraft.client;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import thaumcraft.crystals.CrystalAspects;
import thaumcraft.research.ResearchAtlas;
import thaumcraft.research.ResearchCatalog;

final class ResearchIcons {
    private static final Identifier[] CATEGORIES = ResearchCatalog.CATEGORIES.stream()
        .map(key -> texture(key.equals("BASICS") ? "items/thaumonomicon_cheat" : "research/cat_" + key.toLowerCase(Locale.ROOT)))
        .toArray(Identifier[]::new);
    private static final Identifier[] KNOWLEDGE = {texture("research/knowledge_observation"), texture("research/knowledge_theory")};
    private static final Identifier BOOK = texture("items/thaumonomicon");
    private static final Identifier UNKNOWN = texture("aspects/_unknown");

    private ResearchIcons() {}

    static Identifier texture(String path) { return Identifier.parse("thaumcraft:textures/" + path + ".png"); }
    static Component name(int category) {
        return Component.translatable("research.thaumcraft.category." + ResearchCatalog.CATEGORIES.get(category));
    }
    static void category(GuiGraphicsExtractor graphics, int category, int x, int y, int size) {
        draw(graphics,CATEGORIES[category],x,y,size,32,0xffffffff);
    }
    static void knowledge(GuiGraphicsExtractor graphics, boolean theory, int x, int y, int size) {
        draw(graphics,KNOWLEDGE[theory?1:0],x,y,size,16,0xffffffff);
    }
    static void book(GuiGraphicsExtractor graphics, int x, int y, int size, int alpha) {
        draw(graphics,BOOK,x,y,size,32,(alpha<<24)|0xffffff);
    }
    static void aspect(GuiGraphicsExtractor graphics, String aspect, int x, int y, int size) {
        if(aspect==null){draw(graphics,UNKNOWN,x,y,size,32,0xffffffff);return;}
        int color=CrystalAspects.COLORS.getOrDefault(aspect,0xffffff);
        draw(graphics,texture("aspects/"+aspect),x,y,size,32,0xff000000|color);
    }
    private static void draw(GuiGraphicsExtractor graphics, Identifier id, int x, int y, int size, int source, int color){
        graphics.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,size,size,source,source,source,source,color);
    }

    static void topic(GuiGraphicsExtractor graphics, ResearchAtlas.Topic topic, int x, int y, int size) {
        topic(graphics,topic,x,y,size,0xffffffff);
    }
    static void topic(GuiGraphicsExtractor graphics, ResearchAtlas.Topic topic, int x, int y, int size,int tint) {
        if(topic==null||topic.icons().isEmpty())return;
        long time=System.currentTimeMillis();
        var icon=topic.icons().get((int)(time/1200%topic.icons().size()));
        if(icon.has("texture")){
            int w=icon.get("width").getAsInt(),h=icon.get("height").getAsInt(),cell=Math.min(w,h);
            int frame=(int)(time/160%(Math.max(w,h)/cell));
            graphics.blit(RenderPipelines.GUI_TEXTURED,Identifier.parse(icon.get("texture").getAsString()),
                x,y,w>h?frame*cell:0,h>w?frame*cell:0,size,size,cell,cell,w,h,tint);
        }else{
            graphics.pose().pushMatrix();
            graphics.pose().translate(x,y);
            graphics.pose().scale(size/16F,size/16F);
            graphics.item(BookRecipes.stack(icon),0,0);
            graphics.pose().popMatrix();
        }
    }
}
