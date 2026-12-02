package thaumcraft.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import thaumcraft.crafting.ArcaneRecipe;

final class BookRecipePage {
    private static final int INK=0xff493224, LABEL=0xff73553d, BORDER=0x5c946947, CELL=0x24946a43;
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
    private int text(Component text,int px,int py,int width,int color){
        for(var line:font.split(text,width)){graphics.text(font,line,px,py,color,false);py+=10;}
        return py;
    }
    private boolean hover(int px,int py,int width,int height){
        return mouseX>=x+px*scale&&mouseX<x+(px+width)*scale&&mouseY>=y+py*scale&&mouseY<y+(py+height)*scale;
    }

    private void item(ItemStack stack,int px,int py,Component role){
        if(stack.isEmpty())return;
        graphics.item(stack,px,py);graphics.itemDecorations(font,stack,px,py);
        if(hover(px,py,16,16)){
            if(role==null)graphics.setTooltipForNextFrame(font,stack,mouseX,mouseY);
            else graphics.setComponentTooltipForNextFrame(font,List.of(role,stack.getHoverName()),mouseX,mouseY);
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
        if(view==null){text(message("process_page"),0,12,156,INK);return;}
        var result=BookRecipes.result(view);
        String kind=view.get("kind").getAsString();
        int at=text(result.getHoverName(),0,0,156,INK)+1;
        at=text(message("recipe_kind."+kind),0,at,156,LABEL)+4;
        if(kind.equals("blueprint")){blueprint(view,at);return;}

        switch(kind){
            case "crucible"->crucible(view,result,at);
            case "infusion"->infusion(view,result,at);
            case "salis_conversion","smelting"->conversion(view,result,at,kind);
            default->crafting(view,result,at,kind);
        }
    }

    private void crafting(JsonObject view,ItemStack result,int top,String kind){
        var grid=view.getAsJsonArray("grid");
        for(int i=0;i<grid.size()&&i<9;i++){
            int left=4+i%3*20,y=top+i/3*20;
            graphics.fill(left,y,left+19,y+19,CELL);
            ingredient(grid.get(i),left+1,y+1,null);
        }
        text(Component.literal("→"),83,top+24,14,LABEL);
        item(result,111,top+21,message("recipe_result"));
        if(kind.equals("arcane")){
            int vis=view.get("vis").getAsInt();
            text(message("recipe_cost",vis),5,top+69,151,LABEL);
            var crystals=view.getAsJsonObject("crystals");
            int i=0;
            for(var aspect:ArcaneRecipe.PRIMALS){
                if(!crystals.has(aspect))continue;
                int count=crystals.get(aspect).getAsInt();
                var stack=thaumcraft.crystals.CrystalContent.essence(aspect,count);
                item(stack,5+i++*24,top+86,message("recipe_crystal",count,Component.translatable("tc.aspect."+aspect)));
            }
        }
        if(kind.equals("salis_mundus"))text(message("recipe_returned"),5,top+70,150,LABEL);
        if(view.has("note"))text(Component.translatable(view.get("note").getAsString()),5,top+(kind.equals("arcane")?107:74),150,LABEL);
    }

    private void crucible(JsonObject view,ItemStack result,int top){
        var catalyst=view.getAsJsonArray("grid").get(4);
        item(new ItemStack(thaumcraft.alchemy.AlchemyContent.CRUCIBLE.get()),60,top+21,message("recipe_kind.crucible"));
        ingredient(catalyst,15,top+21,message("recipe_catalyst"));
        text(Component.literal("+"),41,top+26,12,LABEL);
        text(Component.literal("→"),88,top+26,12,LABEL);
        item(result,118,top+21,message("recipe_result"));
        text(message("recipe_catalyst"),3,top+8,80,LABEL);
        if(view.has("optional_tag")&&BookRecipes.options(new JsonPrimitive("#"+view.get("optional_tag").getAsString())).isEmpty()){
            item(new ItemStack(Items.BARRIER),15,top+21,message("diagram.unavailable"));
            text(message("diagram.unavailable"),3,top+45,150,0xff992f28);
            top+=10;
        }
        text(message("recipe_essentia"),3,top+55,150,LABEL);
        int bottom=aspects(view,top+69);
        if(view.has("note"))text(Component.translatable(view.get("note").getAsString()),3,bottom+4,153,LABEL);
    }

    private void infusion(JsonObject view,ItemStack result,int top){
        var grid=view.getAsJsonArray("grid");
        int count=0;
        for(var component:grid)if(!component.isJsonNull())count++;
        var center=message("recipe_center");
        ingredient(view.get("input"),54,top+29,center);
        item(result,125,top+28,message("recipe_result"));
        text(Component.literal("→"),106,top+33,12,LABEL);
        int i=0;
        for(var component:grid){
            if(component.isJsonNull())continue;
            double angle=i++*(2*Math.PI/count)-Math.PI/2;
            int px=54+Math.round(35*(float)Math.cos(angle)),py=top+29+Math.round(25*(float)Math.sin(angle));
            graphics.fill(px-1,py-1,px+17,py+17,CELL);
            ingredient(component,px,py,message("recipe_pedestal"));
        }
        graphics.fill(52,top+27,72,top+28,BORDER);
        graphics.fill(52,top+46,72,top+47,BORDER);
        int instability=view.has("instability")?view.get("instability").getAsInt():0;
        text(message("recipe_instability",instability),4,top+72,150,LABEL);
        if(hover(4,top+72,148,10))graphics.setTooltipForNextFrame(font,message("recipe_instability_help"),mouseX,mouseY);
        aspects(view,top+86);
    }

    private int aspects(JsonObject view,int top){
        if(!view.has("aspects"))return top;
        int i=0;
        for(var cost:view.getAsJsonObject("aspects").entrySet()){
            int px=4+(i%4)*38,py=top+(i/4)*16;
            i++;
            ResearchIcons.aspect(graphics,cost.getKey(),px,py,13);
            graphics.text(font,cost.getValue().getAsString(),px+15,py+3,INK,false);
            if(hover(px,py,32,14))graphics.setTooltipForNextFrame(font,
                message("recipe_aspect",Component.translatable("tc.aspect."+cost.getKey()),cost.getValue().getAsInt()),mouseX,mouseY);
        }
        return top+(i+3)/4*16;
    }

    private void conversion(JsonObject view,ItemStack result,int top,String kind){
        ingredient(view.getAsJsonArray("grid").get(4),14,top+23,message("recipe_base"));
        ItemStack tool=kind.equals("smelting")?new ItemStack(Items.FURNACE):BookRecipes.stack(view.get("input"));
        item(tool,57,top+23,message(kind.equals("smelting")?"recipe_kind.smelting":"recipe_kind.salis_conversion"));
        text(Component.literal("→"),89,top+26,12,LABEL);
        item(result,118,top+23,message("recipe_result"));
    }

    private void blueprint(JsonObject view,int top){
        var layers=view.getAsJsonArray("layers");
        var palette=view.getAsJsonObject("palette");
        int base=top+12,max=0;
        for(int n=0;n<layers.size();n++){
            var rows=layers.get(n).getAsJsonArray();
            int size=14,x0=n*53+4;
            graphics.text(font,Integer.toString(n+1),x0+14,top,LABEL,false);
            for(int row=0;row<rows.size();row++){
                String cells=rows.get(row).getAsString();
                for(int column=0;column<cells.length();column++){
                    int px=x0+column*size,py=base+row*size;
                    graphics.fill(px,py,px+size-1,py+size-1,CELL);
                    var part=palette.get(String.valueOf(cells.charAt(column)));
                    if(part==null)continue;
                    var stack=BookRecipes.stack(part);
                    graphics.pose().pushMatrix();graphics.pose().translate(px,py);graphics.pose().scale(.8F,.8F);
                    graphics.item(stack,0,0);
                    graphics.pose().popMatrix();
                    if(hover(px,py,size,size))graphics.setTooltipForNextFrame(font,stack,mouseX,mouseY);
                }
            }
            max=Math.max(max,rows.size()*size);
        }
        text(Component.translatable(view.get("note").getAsString()),0,base+max+7,156,LABEL);
    }
}
