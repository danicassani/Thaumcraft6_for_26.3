package thaumcraft.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import thaumcraft.crafting.ArcaneRecipe;
import thaumcraft.crystals.CrystalContent;

final class BookRecipePage {
    private static final Identifier DIAGRAMS=ResearchIcons.texture("gui/gui_researchbook_overlay");
    private static final int INK=0xff505050, WARNING=0xff992f28, CELL=0x24946a43;
    private static final int CENTER=128;
    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final int mouseX,mouseY;
    private final float x,y,scale;
    private final long frame=System.currentTimeMillis()/1250;

    BookRecipePage(GuiGraphicsExtractor graphics,Font font,int mouseX,int mouseY,float x,float y,float scale){
        this.graphics=graphics;this.font=font;this.mouseX=mouseX;this.mouseY=mouseY;this.x=x;this.y=y;this.scale=scale;
    }

    private Component message(String key,Object... values){
        return Component.translatable("research.thaumcraft."+key,values);
    }
    private void text(Component text,int center,int top,int width,int color){
        for(var line:font.split(text,width)){
            graphics.text(font,line,center-font.width(line)/2,top,color,false);
            top+=10;
        }
    }
    private boolean hover(int px,int py,int width,int height){
        return mouseX>=x+px*scale&&mouseX<x+(px+width)*scale&&mouseY>=y+py*scale&&mouseY<y+(py+height)*scale;
    }

    // The original atlas was addressed on a 256-unit grid with 2x artwork.
    private void illustration(int px,int py,int u,int v,int width,int height){
        illustration(px,py,u,v,width,height,-1);
    }
    private void illustration(int px,int py,int u,int v,int width,int height,int tint){
        graphics.blit(RenderPipelines.GUI_TEXTURED,DIAGRAMS,px,py,u*2,v*2,width*2,height*2,
            width*2,height*2,512,512,tint);
    }

    private void item(ItemStack stack,int px,int py,Component role){
        if(stack.isEmpty())return;
        graphics.item(stack,px,py);
        graphics.itemDecorations(font,stack,px,py);
        if(!hover(px,py,16,16))return;
        if(role==null)graphics.setTooltipForNextFrame(font,stack,mouseX,mouseY);
        else{
            var tooltip=new ArrayList<Component>();
            tooltip.add(role);
            tooltip.addAll(Screen.getTooltipFromItem(net.minecraft.client.Minecraft.getInstance(),stack));
            graphics.setComponentTooltipForNextFrame(font,tooltip,mouseX,mouseY);
        }
    }

    private void ingredient(JsonElement raw,int px,int py,Component role){
        var choices=BookRecipes.options(raw);
        if(choices.isEmpty())return;
        var stack=choices.get((int)(frame%choices.size()));
        item(stack,px,py,role);
        if(choices.size()>1&&hover(px,py,16,16)){
            var tooltip=new ArrayList<Component>();
            if(role!=null)tooltip.add(role);
            tooltip.add(message("recipe_alternatives"));
            for(int i=0;i<Math.min(8,choices.size());i++)tooltip.add(choices.get(i).getHoverName());
            if(choices.size()>8)tooltip.add(message("recipe_more",choices.size()-8));
            graphics.setComponentTooltipForNextFrame(font,tooltip,mouseX,mouseY);
        }
    }

    void draw(String recipe){
        var view=BookRecipes.get(recipe);
        if(view==null){text(message("process_page"),CENTER,24,176,INK);return;}
        var result=BookRecipes.result(view);
        String kind=view.get("kind").getAsString();
        text(message("recipe_kind."+kind),CENTER,24,176,INK);

        switch(kind){
            case "blueprint"->blueprint(view,result);
            case "crucible"->crucible(view,result);
            case "infusion"->infusion(view,result);
            case "salis_conversion","smelting"->conversion(view,result,kind);
            default->crafting(view,result,kind);
        }
    }

    private void crafting(JsonObject view,ItemStack result,String kind){
        boolean arcane=kind.equals("arcane");
        illustration(76,76,arcane?112:60,15,52,52);
        illustration(112,36,20,3,16,16);
        item(result,120,44,message("recipe_result"));

        var grid=view.getAsJsonArray("grid");
        for(int i=0;i<grid.size()&&i<9;i++)ingredient(grid.get(i),88+i%3*32,88+i/3*32,null);

        if(arcane){
            int vis=view.get("vis").getAsInt();
            var crystals=view.getAsJsonObject("crystals");
            int px=120-(crystals.size()-1)*10;
            for(var aspect:ArcaneRecipe.PRIMALS){
                if(!crystals.has(aspect))continue;
                int count=crystals.get(aspect).getAsInt();
                item(CrystalContent.essence(aspect,count),px,187,message("recipe_crystal",count,Component.translatable("tc.aspect."+aspect)));
                px+=20;
            }
            illustration(116,204,68,76,12,12,0x66ffffff);
            text(Component.literal(Integer.toString(vis)),CENTER,215,36,INK);
            if(hover(112,203,32,23))graphics.setTooltipForNextFrame(font,message("recipe_cost",vis),mouseX,mouseY);
        }
        if(kind.equals("salis_mundus"))text(message("recipe_returned"),CENTER,192,175,INK);
        if(view.has("note"))text(Component.translatable(view.get("note").getAsString()),CENTER,192,175,INK);
    }

    private void crucible(JsonObject view,ItemStack result){
        illustration(72,70,0,3,56,17);
        illustration(72,72,0,20,56,48);
        illustration(78,52,100,84,11,13);
        item(result,120,78,message("recipe_result"));

        boolean unavailable=view.has("optional_tag")
            &&BookRecipes.options(new JsonPrimitive("#"+view.get("optional_tag").getAsString())).isEmpty();
        if(unavailable){
            item(new ItemStack(Items.BARRIER),64,72,message("diagram.unavailable"));
            text(message("diagram.unavailable"),CENTER,174,175,WARNING);
        }else ingredient(view.getAsJsonArray("grid").get(4),64,72,message("recipe_catalyst"));
        aspects(view,128,3);
        if(view.has("note"))
            text(Component.translatable(view.get("note").getAsString()),CENTER,unavailable?196:178,175,INK);
    }

    private void infusion(JsonObject view,ItemStack result){
        illustration(72,36,0,3,56,17);
        illustration(68,58,200,77,60,44);
        item(result,120,44,message("recipe_result"));
        ingredient(view.get("input"),120,111,message("recipe_center"));

        var grid=view.getAsJsonArray("grid");
        int count=0;
        for(var component:grid)if(!component.isJsonNull())count++;
        int i=0;
        for(var component:grid){
            if(component.isJsonNull())continue;
            double angle=i++*(2*Math.PI/count)-Math.PI/2;
            int px=120+Math.round(43*(float)Math.cos(angle)),py=111+Math.round(36*(float)Math.sin(angle));
            ingredient(component,px,py,message("recipe_pedestal"));
        }

        aspects(view,169,5);
        int instability=view.has("instability")?view.get("instability").getAsInt():0;
        text(message("recipe_instability",instability),CENTER,206,164,INK);
        if(hover(53,205,150,13))graphics.setTooltipForNextFrame(font,message("recipe_instability_help"),mouseX,mouseY);
    }

    private void aspects(JsonObject view,int top,int columns){
        if(!view.has("aspects"))return;
        var costs=List.copyOf(view.getAsJsonObject("aspects").entrySet());
        for(int i=0;i<costs.size();i++){
            int inRow=Math.min(columns,costs.size()-i/columns*columns);
            int px=CENTER-inRow*10+2+i%columns*20,py=top+i/columns*18;
            var cost=costs.get(i);
            ResearchIcons.aspect(graphics,cost.getKey(),px,py,16);
            var amount=cost.getValue().getAsString();
            graphics.text(font,amount,px+17-font.width(amount),py+9,0xffffffff,true);
            if(hover(px,py,18,16))graphics.setTooltipForNextFrame(font,
                message("recipe_aspect",Component.translatable("tc.aspect."+cost.getKey()),cost.getValue().getAsInt()).copy()
                    .append("\n").append(Component.translatable("tc.aspect.description."+cost.getKey())),mouseX,mouseY);
        }
    }

    private void conversion(JsonObject view,ItemStack result,String kind){
        illustration(112,36,20,3,16,16);
        item(result,120,44,message("recipe_result"));
        ingredient(view.getAsJsonArray("grid").get(4),86,116,message("recipe_base"));
        ItemStack tool=kind.equals("smelting")?new ItemStack(Items.FURNACE):BookRecipes.stack(view.get("input"));
        item(tool,154,116,message("recipe_kind."+kind));
        text(Component.literal("+"),CENTER,121,12,INK);
    }

    private void blueprint(JsonObject view,ItemStack result){
        var layers=view.getAsJsonArray("layers");
        var palette=view.getAsJsonObject("palette");
        int span=170/layers.size(),maxHeight=0;
        illustration(112,36,20,3,16,16);
        item(result,120,44,message("recipe_result"));
        for(int n=0;n<layers.size();n++){
            var rows=layers.get(n).getAsJsonArray();
            int columns=1;
            for(var row:rows)columns=Math.max(columns,row.getAsString().length());
            int size=Math.min(16,(span-6)/columns);
            int center=CENTER-85+n*span+span/2,x0=center-columns*size/2;
            text(Component.literal(Integer.toString(n+1)),center,88,span,INK);
            for(int row=0;row<rows.size();row++){
                String cells=rows.get(row).getAsString();
                for(int column=0;column<cells.length();column++){
                    int px=x0+column*size,py=103+row*size;
                    graphics.fill(px,py,px+size-1,py+size-1,CELL);
                    var part=palette.get(String.valueOf(cells.charAt(column)));
                    if(part==null)continue;
                    var stack=BookRecipes.stack(part);
                    graphics.pose().pushMatrix();graphics.pose().translate(px,py);graphics.pose().scale(size/16F,size/16F);
                    graphics.item(stack,0,0);
                    graphics.pose().popMatrix();
                    if(hover(px,py,size,size))graphics.setTooltipForNextFrame(font,stack,mouseX,mouseY);
                }
            }
            maxHeight=Math.max(maxHeight,rows.size()*size);
        }
        text(Component.translatable(view.get("note").getAsString()),CENTER,113+maxHeight,176,INK);
    }
}
