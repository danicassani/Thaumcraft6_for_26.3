package thaumcraft.research;

import com.google.gson.*;
import java.util.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import thaumcraft.crystals.CrystalContent;

public final class AspectCatalog {
    private static final JsonObject DATA=ResearchCatalog.load("aspects.json").getAsJsonObject();
    private static final JsonObject SUPPLEMENT=ResearchCatalog.load("aspect-supplement.json").getAsJsonObject();
    private static final JsonObject VANILLA_TC6=ResearchCatalog.load("vanilla-tc6-aspects.json").getAsJsonObject();
    private static final JsonObject ITEM_FAMILIES=ResearchCatalog.load("item-families.json").getAsJsonObject();
    private record ItemFamily(TagKey<Item> tag,Map<String,Integer> aspects){}
    private static final List<ItemFamily> FAMILIES=ITEM_FAMILIES.getAsJsonObject("tags").entrySet().stream()
        .map(entry->new ItemFamily(TagKey.create(Registries.ITEM,Identifier.parse(entry.getKey())),values(entry.getValue().getAsJsonObject())))
        .toList();

    public record VanillaCopy(ItemStack parent,Map<String,Integer> additions,Map<String,Integer> minimums){
        public Map<String,Integer> apply(Map<String,Integer> inherited){
            var result=new TreeMap<>(inherited);
            additions.forEach((aspect,count)->result.merge(aspect,count,Integer::sum));
            minimums.forEach((aspect,count)->result.merge(aspect,count,Math::max));
            return Map.copyOf(result);
        }
    }
    private AspectCatalog(){}
    private static Map<String,Integer> values(JsonObject object){var result=new LinkedHashMap<String,Integer>();object.entrySet().forEach(e->result.put(e.getKey(),e.getValue().getAsInt()));return Map.copyOf(result);}
    /** First matching tag wins, so a chest boat uses the more specific family. */
    public static Map<String,Integer> family(ItemStack stack){
        if(stack.isEmpty())return Map.of();
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(!id.getNamespace().equals("minecraft")&&!id.getNamespace().equals("thaumcraft"))return Map.of();
        var exact=ITEM_FAMILIES.getAsJsonObject("items").getAsJsonObject(id.toString());
        if(exact!=null)return values(exact);
        for(var family:FAMILIES)if(stack.is(family.tag()))return family.aspects();
        return Map.of();
    }
    public static Map<String,Integer> item(ItemStack stack){
        if(stack.isEmpty())return Map.of();
        var family=family(stack);
        if(!family.isEmpty()&&BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft"))return family;
        if(stack.is(thaumcraft.infusion.CuriosityContent.CURIO.get())){var type=thaumcraft.infusion.CuriosityContent.variant(stack);return switch(type){case "knowledge"->Map.of("cognitio",30);case "rites"->Map.of("cognitio",15,"alienis",5,"spiritus",5,"praecantatio",5);default->Map.of("cognitio",15,switch(type){case "arcane"->"praecantatio";case "preserved"->"bestia";case "ancient"->"mortuus";case "eldritch"->"alienis";default->"vitium";},15);};}if(stack.is(thaumcraft.alchemy.AlchemyContent.PHIAL.get())&&thaumcraft.alchemy.AlchemyContent.amount(stack)==10&&!thaumcraft.alchemy.AlchemyContent.aspect(stack).isEmpty())return Map.of(thaumcraft.alchemy.AlchemyContent.aspect(stack),10);if(stack.is(CrystalContent.ESSENCE.get()))return Map.of(CrystalContent.aspect(stack),1);
        var definitions=DATA.getAsJsonObject("items");String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        var original=VANILLA_TC6.getAsJsonObject("items").getAsJsonObject(id);
        if(original!=null)return values(original);
        if(VANILLA_TC6.getAsJsonObject("copies").has(id))return Map.of();
        if(definitions.has(id))return values(definitions.getAsJsonObject(id));
        if(SUPPLEMENT.getAsJsonObject("items").has(id))return values(SUPPLEMENT.getAsJsonObject("items").getAsJsonObject(id));
        Map<String,Integer> result=Map.of();
        for(var e:definitions.entrySet())if(e.getKey().startsWith("#")&&stack.is(TagKey.create(Registries.ITEM,Identifier.parse(e.getKey().substring(1)))))result=values(e.getValue().getAsJsonObject());
        return result;
    }
    /** Original assignments based on another item's composition, such as a filled bucket. */
    public static VanillaCopy vanillaCopy(ItemStack stack){
        var copy=VANILLA_TC6.getAsJsonObject("copies").getAsJsonObject(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if(copy==null)return null;
        var parent=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(copy.get("item").getAsString())));
        return new VanillaCopy(parent,values(copy.getAsJsonObject("add")),values(copy.getAsJsonObject("min")));
    }
    /** Explicit material equivalents for world-only transformations (waxing, oxidation, dyeing). */
    public static ItemStack equivalent(ItemStack stack){
        if(stack.isEmpty())return ItemStack.EMPTY;
        var alias=SUPPLEMENT.getAsJsonObject("aliases").get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if(alias==null)return ItemStack.EMPTY;var id=Identifier.parse(alias.getAsString());
        return BuiltInRegistries.ITEM.containsKey(id)?new ItemStack(BuiltInRegistries.ITEM.getValue(id)):ItemStack.EMPTY;
    }
    public static Map<String,Integer> augment(ItemStack stack,Map<String,Integer> base){
        if(stack.isEmpty())return base;
        var key=BuiltInRegistries.ITEM.getKey(stack.getItem());
        var family=family(stack);
        if(!family.isEmpty()&&key.getNamespace().equals("minecraft"))return family;
        String id=key.toString();
        var result=new TreeMap<>(base);
        var original=VANILLA_TC6.getAsJsonObject("complex").getAsJsonObject(id);
        if(original!=null)original.entrySet().forEach(e->result.merge(e.getKey(),e.getValue().getAsInt(),Integer::sum));
        else for(var source:List.of(DATA,SUPPLEMENT)){
            var extra=source.getAsJsonObject("complex").getAsJsonObject(id);
            if(extra!=null)extra.entrySet().forEach(e->result.merge(e.getKey(),e.getValue().getAsInt(),Integer::sum));
        }
        for(var table:List.of("minimums","adapted_minimums")){
            var minimums=VANILLA_TC6.getAsJsonObject(table).getAsJsonObject(id);
            if(minimums!=null)minimums.entrySet().forEach(e->result.merge(e.getKey(),e.getValue().getAsInt(),Math::max));
        }
        // Preserve extra aspects of Thaumcraft materials, such as Auram in silverwood.
        family.forEach(result::put);
        return Map.copyOf(result);
    }
    public static Map<String,Integer> entity(Entity entity){if(entity instanceof thaumcraft.pech.Pech p)return Map.of("humanus",10,"auram",5,"permutatio",10,p.variant()==0?"desiderium":p.variant()==1?"aversio":"praecantatio",5);if(entity instanceof thaumcraft.rifts.Wisp w){var aspects=new LinkedHashMap<String,Integer>();aspects.put("auram",5);aspects.put("volatus",5);aspects.merge(w.aspect(),5,Integer::sum);return Map.copyOf(aspects);}var id=BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();return entityType(id);}
    public static Map<String,Integer> entityType(String id){
        // Tamed cats were ocelot variants in 1.12.2. They have their own scan identity today.
        String original=id.equals("minecraft:cat")?"minecraft:ocelot":id;
        var e=DATA.getAsJsonObject("entities").getAsJsonObject(original);if(e==null)e=SUPPLEMENT.getAsJsonObject("entities").getAsJsonObject(id);return e==null?Map.of():values(e);}
    public static int observation(String category,Map<String,Integer> aspects){var formula=DATA.getAsJsonObject("formulae").getAsJsonObject(category);double total=0;for(var e:formula.entrySet())total+=aspects.getOrDefault(e.getKey(),0)*e.getValue().getAsInt()/10D;return (int)Math.ceil(Math.sqrt(total));}
    public static List<String> triggers(boolean entity,String id){var o=DATA.getAsJsonObject("triggers").getAsJsonObject(entity?"entities":"items");return o.has(id)?ResearchCatalog.strings(o,id):List.of();}
    public static List<String> components(String aspect){var o=DATA.getAsJsonObject("components");return o.has(aspect)?ResearchCatalog.strings(o,aspect):List.of();}
    public static String combine(String first,String second){for(var aspect:DATA.getAsJsonObject("components").keySet()){var c=components(aspect);if(c.size()==2&&((c.get(0).equals(first)&&c.get(1).equals(second))||(c.get(1).equals(first)&&c.get(0).equals(second))))return aspect;}return null;}
}
