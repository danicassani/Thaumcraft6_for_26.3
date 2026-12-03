package thaumcraft.research;
import java.util.*;
import com.google.gson.*;
/** Original atlas coordinates, frame metadata and translated icon references. */
public final class ResearchAtlas {
 public record Topic(String key,float x,float y,Set<String> meta,List<JsonObject> icons){}
 public static final Map<String,Topic> TOPICS;
 static {var map=new LinkedHashMap<String,Topic>();for(var entry:ResearchCatalog.load("research_visuals.json").getAsJsonObject().entrySet()){var j=entry.getValue().getAsJsonObject();var icons=new ArrayList<JsonObject>();for(var i:j.getAsJsonArray("icons"))icons.add(i.getAsJsonObject());map.put(entry.getKey(),new Topic(entry.getKey(),j.get("x").getAsFloat(),j.get("y").getAsFloat(),Set.copyOf(ResearchCatalog.strings(j,"meta")),List.copyOf(icons)));}TOPICS=Map.copyOf(map);}

 static boolean canRead(KnowledgeState state,ResearchCatalog.Entry entry){
  return state.stages().getOrDefault(entry.key(),0)>0||state.flags().contains(entry.key())
      ||ResearchService.available(state,entry);
 }

 /** Public atlas branches follow visible topics. Research stages and discovery flags still gate access. */
 static Set<String> visibleTopics(KnowledgeState state){
  var visible=new HashSet<String>();
  for(var entry:ResearchCatalog.ENTRIES)if(canRead(state,entry))visible.add(entry.key());
  boolean changed;
  do{
   changed=false;
   for(var entry:ResearchCatalog.ENTRIES){
    if(entry.hidden()||visible.contains(entry.key()))continue;
    // Only a bare topic key is an atlas dependency. Stage and flag queries are unlock conditions.
    if(entry.parents().stream().allMatch(parent->!ResearchCatalog.BY_KEY.containsKey(parent)||visible.contains(parent)))
     changed|=visible.add(entry.key());
   }
  }while(changed);
  return visible;
 }

 /** Zoom about the pointer, with reversible world/screen transforms. */
 public static final class Camera {
  private double x,y,zoom=1;
  public double x(){return x;}public double y(){return y;}public double zoom(){return zoom;}
  public double screenX(double world){return x+world*zoom;}public double screenY(double world){return y+world*zoom;}
  public double worldX(double screen){return (screen-x)/zoom;}public double worldY(double screen){return (screen-y)/zoom;}
  public void center(double wx,double wy,double width,double height){x=width/2-wx*zoom;y=height/2-wy*zoom;}
  public void centerOnOpeningBranch(double minX,double minY,double maxX,double maxY,double width,double height){
   zoom=Math.clamp(Math.min(width*.8/(maxX-minX+32),height*.55/(maxY-minY+32)),.5,1);
   center((minX+maxX)/2,(minY+maxY)/2,width,height);
  }
  public void pan(double dx,double dy){if(Double.isFinite(dx)&&Double.isFinite(dy)){x=Math.clamp(x+dx,-8192,8192);y=Math.clamp(y+dy,-8192,8192);}}
  public void zoom(double delta,double sx,double sy){if(!Double.isFinite(delta)||!Double.isFinite(sx)||!Double.isFinite(sy))return;double wx=worldX(sx),wy=worldY(sy);zoom=Math.clamp(zoom+delta*.1,.5,2);x=sx-wx*zoom;y=sy-wy*zoom;}
 }
 private ResearchAtlas(){}
}
