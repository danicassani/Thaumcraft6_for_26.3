package thaumcraft.test;
import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import thaumcraft.research.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.alchemy.AspectResolver;
@EventBusSubscriber(modid="thaumcraft")
public final class AspectCoverageProbe {
 @SubscribeEvent public static void start(ServerStartedEvent e){
  String mode=System.getProperty("thaumcraft.bookProbe","");if(!mode.equals("aspect-audit")&&!mode.equals("aspect-coverage"))return;
  var l=e.getServer().overworld();
  e.getServer().tickRateManager().setFrozen(true);
  var out=audit(l);
  var output=Path.of(System.getProperty("thaumcraft.aspectAuditPath","aspect-coverage.json"));
  try{Files.writeString(output,new GsonBuilder().setPrettyPrinting().create().toJson(out)+"\n");}
  catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}
  if(mode.equals("aspect-coverage")){
   var p=new net.minecraft.world.entity.player.Player(l,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"AspectCoverage")){public net.minecraft.world.level.GameType gameMode(){return net.minecraft.world.level.GameType.SURVIVAL;}};
   thaumcraft.research.KnowledgeStore.write(p,thaumcraft.research.KnowledgeState.EMPTY);
   for(var item:BuiltInRegistries.ITEM){var id=BuiltInRegistries.ITEM.getKey(item);if(!Set.of("minecraft","thaumcraft").contains(id.getNamespace())||item==Items.AIR)continue;var stack=new ItemStack(item);var target=new thaumcraft.research.ScanTarget(2,1,net.minecraft.core.BlockPos.ZERO,stack,null,new net.minecraft.world.phys.AABB(0,0,0,1,1,1),false);
    var preview=thaumcraft.research.ScanInspection.describe(p,target);ScanProbe.check(preview!=null&&preview.scannable()&&!preview.known()&&preview.aspects().isEmpty(),"Unstudyable or leaked preview: "+id);
    var before=thaumcraft.research.ResearchService.state(p);ScanProbe.check(thaumcraft.research.ScanningService.observe(p,stack),"Item could not be studied: "+id);
    var known=thaumcraft.research.ScanInspection.describe(p,target);ScanProbe.check(known.known()&&!known.scannable(),"Item did not become studied: "+id);
    var after=thaumcraft.research.ResearchService.state(p);ScanProbe.check(!thaumcraft.research.ScanningService.observe(p,stack)&&after.equals(thaumcraft.research.ResearchService.state(p)),"Duplicate knowledge: "+id);
    if(AspectResolver.item(l,stack).isEmpty())ScanProbe.check(before.points().equals(after.points()),"Unknown composition invented points: "+id);
   }
   ScanProbe.check(!thaumcraft.research.ScanningService.observe(p,ItemStack.EMPTY),"Empty hand became a discovery");
   ScanProbe.check(AspectResolver.item(l,new ItemStack(thaumcraft.content.BasicContent.AMBER.get())).equals(Map.of("vinculum",10,"vitreus",10)),"Amber lost original aspects");
   for(var id:List.of("minecraft:amethyst_shard","minecraft:raw_copper","minecraft:netherite_sword","minecraft:sculk","minecraft:bamboo_planks","minecraft:oxidized_copper","thaumcraft:mirror","thaumcraft:traveller_boots"))ScanProbe.check(!AspectResolver.item(l,new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)))).isEmpty(),"Representative lacks aspects: "+id);
   var supplement=thaumcraft.research.ResearchCatalog.load("aspect-supplement.json").getAsJsonObject();for(var entry:supplement.getAsJsonObject("aliases").entrySet())for(var id:List.of(entry.getKey(),entry.getValue().getAsString()))ScanProbe.check(BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse(id)),"Unknown material equivalent: "+id);
   for(var aspect:thaumcraft.crystals.CrystalAspects.COLORS.keySet()){
    var crystal=thaumcraft.crystals.CrystalContent.essence(aspect,1);ScanProbe.check(AspectResolver.item(l,crystal).equals(Map.of(aspect,1)),"Crystal variant lost its aspect");
    var phial=thaumcraft.alchemy.AlchemyContent.filled(thaumcraft.alchemy.AlchemyContent.PHIAL.get(),aspect,10);ScanProbe.check(AspectResolver.item(l,phial).equals(Map.of(aspect,10)),"Phial variant lost its aspect");
   }
   verifyVanilla(p,l);
   thaumcraft.Thaumcraft.LOGGER.info("ASPECT79_COVERAGE_OK: every registered nonempty item previewed, studied, repeated without duplicate rewards; amber and modern materials verified");
  }
  thaumcraft.Thaumcraft.LOGGER.info("ASPECT88_AUDIT: {} Minecraft items, {} unsupported entity types, {} blocks without a scan stack",
      out.getAsJsonObject("items").size(),out.getAsJsonObject("entity_types_without_scan").size(),out.getAsJsonArray("blocks_without_scan_stack").size());
  if(e.getServer() instanceof net.minecraft.gametest.framework.GameTestServer)e.getServer().tickRateManager().setFrozen(false);
  else e.getServer().halt(false);
 }

 private static JsonObject audit(ServerLevel level){
  var gson=new Gson();
  var original=ResearchCatalog.load("vanilla-tc6-aspects.json").getAsJsonObject();
  var base=ResearchCatalog.load("aspects.json").getAsJsonObject();
  var supplement=ResearchCatalog.load("aspect-supplement.json").getAsJsonObject();
  var items=new TreeMap<String,Object>();
  var missingAspects=new TreeSet<String>();
  int covered=0,total=0;
  for(var item:BuiltInRegistries.ITEM){
   var id=BuiltInRegistries.ITEM.getKey(item);
   if(!Set.of("minecraft","thaumcraft").contains(id.getNamespace())||item==Items.AIR)continue;
   var stack=new ItemStack(item);
   var aspects=AspectResolver.item(level,stack);
   total++;
   if(!aspects.isEmpty())covered++;
   else missingAspects.add(id.toString());
   if(!id.getNamespace().equals("minecraft"))continue;
   var record=new LinkedHashMap<String,Object>();
   var key=id.toString();
   var source=new ArrayList<String>();
   if(original.getAsJsonObject("items").has(key))source.add("tc6-explicit");
   if(original.getAsJsonObject("copies").has(key))source.add("tc6-derived-from-material");
   if(original.getAsJsonObject("complex").has(key))source.add("tc6-recipe-extras");
   if(original.getAsJsonObject("minimums").has(key))source.add("tc6-equipment-or-dye-rule");
   if(original.getAsJsonObject("adapted_minimums").has(key))source.add("modern-equipment-adaptation");
   if(item==Items.POTION||item==Items.SPLASH_POTION||item==Items.LINGERING_POTION||item==Items.TIPPED_ARROW)source.add("tc6-potion-rule");
   if(!AspectCatalog.family(stack).isEmpty())source.add("item-family-rule");
   if(source.isEmpty()){
    if(aspects.isEmpty())source.add("composition-pending");
    else if(base.getAsJsonObject("items").has(key)||supplement.getAsJsonObject("items").has(key))source.add("port-definition");
    else if(!AspectCatalog.item(stack).isEmpty())source.add("port-material-tag");
    else if(!AspectCatalog.equivalent(stack).isEmpty())source.add("recipe-or-material-equivalent");
    else source.add("recipe-or-port-augmentation");
   }
   record.put("source",source);
   record.put("aspects",new TreeMap<>(aspects));
   items.put(key,record);
  }

  var entityGaps=new TreeMap<String,String>();
  for(var type:BuiltInRegistries.ENTITY_TYPE){
   var id=BuiltInRegistries.ENTITY_TYPE.getKey(type);
   if(!Set.of("minecraft","thaumcraft").contains(id.getNamespace())||type==EntityTypes.ITEM)continue;
   var entity=type.create(level,EntitySpawnReason.COMMAND);
   var aspects=entity==null?AspectCatalog.entityType(id.toString()):AspectCatalog.entity(entity);
   if(aspects.isEmpty()&&AspectCatalog.triggers(true,id.toString()).isEmpty()){
    entityGaps.put(id.toString(),entity instanceof LivingEntity||type==EntityTypes.PLAYER?"living":"other");
   }
  }

  var blockGaps=new TreeSet<String>();
  for(var block:BuiltInRegistries.BLOCK){
   var id=BuiltInRegistries.BLOCK.getKey(block);
   if(!Set.of("minecraft","thaumcraft").contains(id.getNamespace()))continue;
   var state=block.defaultBlockState();
   if(state.isAir()||state.is(thaumcraft.taint.TaintContent.GOO.get()))continue;
   if(ScanTarget.blockStack(state).isEmpty())blockGaps.add(id.toString());
  }

  var out=new JsonObject();
  out.addProperty("minecraft_version","26.3");
  out.addProperty("all_items_minecraft_and_thaumcraft",total);
  out.addProperty("all_items_with_aspects",covered);
  out.add("items",gson.toJsonTree(items));
  out.add("items_studiable_without_aspects",gson.toJsonTree(missingAspects));
  out.add("entity_types_without_scan",gson.toJsonTree(entityGaps));
  out.add("blocks_without_scan_stack",gson.toJsonTree(blockGaps));
  return out;
 }

 private static void verifyVanilla(Player player,ServerLevel level){
  var original=ResearchCatalog.load("vanilla-tc6-aspects.json").getAsJsonObject();
  for(var table:original.entrySet()){
   for(var id:table.getValue().getAsJsonObject().keySet()){
    ScanProbe.check(BuiltInRegistries.ITEM.containsKey(Identifier.parse(id)),"Unknown original item: "+id);
   }
  }
  for(var equipment:Map.of(Items.WOODEN_PICKAXE,4,Items.GOLDEN_AXE,4,Items.STONE_HOE,8,
      Items.IRON_SHOVEL,12,Items.DIAMOND_PICKAXE,16,Items.SHEARS,16,Items.COPPER_AXE,8,
      Items.NETHERITE_HOE,20).entrySet()){
   var aspects=AspectResolver.item(level,new ItemStack(equipment.getKey()));
   ScanProbe.check(aspects.getOrDefault("instrumentum",0)>=equipment.getValue(),"Equipment lacks Instrumentum: "+equipment.getKey());
  }
  verifyItemFamilies(player,level);
  ScanProbe.check(AspectResolver.item(level,new ItemStack(Items.SPONGE)).equals(Map.of("terra",5,"vacuos",5,"vinculum",5)),"Dry sponge has wrong composition");
  ScanProbe.check(AspectResolver.item(level,new ItemStack(Items.WET_SPONGE)).equals(Map.of("terra",5,"aqua",5,"vinculum",5)),"Wet sponge has wrong composition");
  ScanProbe.check(AspectResolver.item(level,new ItemStack(Items.WATER_BUCKET)).get("aqua")==20,"Water bucket lost TC6's aqua");
  ScanProbe.check(AspectResolver.item(level,new ItemStack(Items.FURNACE)).getOrDefault("ignis",0)>=10,"Furnace lost TC6's recipe addition");
  var water=net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.WATER);
  var healing=net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.HEALING);
  ScanProbe.check(AspectResolver.item(level,water).equals(Map.of("aqua",10)),"Water bottle does not match the TC6 potion rule");
  var healingAspects=AspectResolver.item(level,healing);
  ScanProbe.check(healingAspects.containsKey("alkimia")&&healingAspects.size()>3,"Healing potion did not inherit brewing reagents: "+healingAspects);
  ScanProbe.check(!ResearchCatalog.proof(water).equals(ResearchCatalog.proof(healing))&&ScanningService.observe(player,water)&&ScanningService.observe(player,healing),"Potion variants did not scan separately");
  var cat=Objects.requireNonNull(EntityTypes.CAT.create(level,EntitySpawnReason.COMMAND));
  var position=new BlockPos(57008,180,8);
  for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.getChunk((position.getX()>>4)+x,z);
  for(int z=0;z<=9;z++)for(int y=0;y<3;y++){
   level.setBlockAndUpdate(position.offset(0,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
  }
  player.setPos(position.getX()+.5,position.getY(),position.getZ()+.5);
  player.setNoGravity(true);
  player.setYRot(0);
  player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ResearchContent.METER.get()));
  cat.setPos(position.getX()+.5,position.getY(),position.getZ()+3.5);
  cat.setNoGravity(true);
  ScanProbe.check(level.addFreshEntity(cat),"Could not place cat in test world");
  player.setXRot((float)-Math.toDegrees(Math.atan2(cat.getBoundingBox().getCenter().y-player.getEyeY(),3)));
  var target=ScanTarget.find(player);
  ScanProbe.check(target!=null&&target.entity()==cat,"Thaumometer ray missed the cat");
  var preview=ScanInspection.describe(player,target);
  ScanProbe.check(preview.scannable()&&!preview.known()&&preview.aspects().isEmpty(),"Cat scan preview unavailable");
  ResearchContent.METER.get().use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND);
  ScanProbe.tick(player,20);
  var studied=ScanInspection.describe(player,ScanTarget.find(player));
  ScanProbe.check(studied!=null&&studied.known()&&studied.aspects().equals(Map.of("bestia",10,"perditio",10))&&!ScanningService.observe(player,cat),"Cat scan gave wrong aspects or allowed duplicate study");
  cat.discard();
 }

 private static void verifyItemFamilies(Player player,ServerLevel level){
  for(var item:BuiltInRegistries.ITEM){
   var id=BuiltInRegistries.ITEM.getKey(item);
   if(!id.getNamespace().equals("minecraft"))continue;
   var stack=new ItemStack(item);
   var family=AspectCatalog.family(stack);
   if(!family.isEmpty())ScanProbe.check(AspectResolver.item(level,stack).equals(family),"Inconsistent item family for "+id);
   if(stack.is(ItemTags.LOGS))ScanProbe.check(AspectResolver.item(level,stack).equals(Map.of("herba",20)),"Inconsistent log composition: "+id);
   if(stack.is(ItemTags.LEAVES))ScanProbe.check(AspectResolver.item(level,stack).equals(Map.of("herba",5)),"Inconsistent leaves composition: "+id);
   if(stack.is(ItemTags.SAPLINGS))ScanProbe.check(AspectResolver.item(level,stack).equals(Map.of("herba",15,"victus",5)),"Inconsistent sapling composition: "+id);
   if(stack.is(ItemTags.BOATS)){
    ScanProbe.check(family.getOrDefault("motus",0)==15&&family.getOrDefault("aqua",0)==10,"Boat lacks movement or water: "+id);
    if(stack.is(ItemTags.CHEST_BOATS))ScanProbe.check(family.getOrDefault("vacuos",0)==11,"Chest boat lacks storage: "+id);
   }
  }
  var expected=Map.of(
    Items.OAK_BUTTON,Map.of("herba",2,"machina",5),
    Items.STONE_BUTTON,Map.of("terra",3,"machina",5),
    Items.POLISHED_BLACKSTONE_BUTTON,Map.of("terra",2,"machina",5),
    Items.OAK_BOAT,Map.of("aqua",10,"herba",11,"motus",15),
    Items.DARK_OAK_BOAT,Map.of("aqua",10,"herba",11,"motus",15),
    Items.BAMBOO_CHEST_RAFT,Map.of("aqua",10,"herba",21,"motus",15,"vacuos",11));
  for(var example:expected.entrySet()){
   var stack=new ItemStack(example.getKey());
   player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
   var menu=player.containerMenu;
   var slot=menu.slots.stream().filter(s->s.getItem()==stack).findFirst().orElseThrow();
   var reply=InventoryInspection.inspect(player,new InventoryInspection.Request(1,menu.containerId,slot.index));
   ScanProbe.check(reply.known()&&reply.aspects().equals(example.getValue()),"Inventory tooltip returned wrong aspects for "+example.getKey()+": "+reply.aspects());
  }
  var silverwood=BuiltInRegistries.ITEM.getValue(Identifier.parse("thaumcraft:plank_silverwood"));
  ScanProbe.check(AspectResolver.item(level,new ItemStack(silverwood)).equals(Map.of("auram",1,"herba",3)),"Silverwood planks lost their material aspect");
  thaumcraft.Thaumcraft.LOGGER.info("ASPECT90_FAMILIES_OK: wood types, boats, storage, and the actual server inventory tooltip");
 }

}
