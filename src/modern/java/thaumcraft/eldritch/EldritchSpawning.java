package thaumcraft.eldritch;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import thaumcraft.config.ThaumcraftConfig;
public final class EldritchSpawning {
 private static final int FIRE_BAT_LOCAL_LIMIT=2;
 private static final double FIRE_BAT_LOCAL_RADIUS=32;
 private static boolean enabled(LevelAccessor l){return !ThaumcraftConfig.wussMode.get()&&l.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL;}
 private static boolean zombie(EntityType<BrainyZombie> t,ServerLevelAccessor l,EntitySpawnReason r,BlockPos p,RandomSource random){return enabled(l)&&(t==EldritchContent.ZOMBIES.get(EldritchMob.Kind.INHABITED).get()||ThaumcraftConfig.allowSpawnAngryZombie.get())&&net.minecraft.world.entity.monster.Monster.checkMonsterSpawnRules(t,l,r,p,random);}
 private static boolean bat(EntityType<FireBat> type,ServerLevelAccessor level,EntitySpawnReason reason,BlockPos pos,RandomSource random){
  if(!enabled(level)||!ThaumcraftConfig.allowSpawnFireBat.get()||!level.getFluidState(pos).isEmpty()
      ||level.getMaxLocalRawBrightness(pos)>random.nextInt(8))return false;
  if(reason!=EntitySpawnReason.NATURAL)return true;
  var center=Vec3.atCenterOf(pos);
  var nearby=level.getLevel().getEntitiesOfClass(FireBat.class,new AABB(pos).inflate(FIRE_BAT_LOCAL_RADIUS),
      bat->bat.isAlive()&&bat.distanceToSqr(center)<FIRE_BAT_LOCAL_RADIUS*FIRE_BAT_LOCAL_RADIUS);
  return nearby.size()<FIRE_BAT_LOCAL_LIMIT;
 }
 private static boolean elder(EntityType<thaumcraft.warp.WarpMonster> t,ServerLevelAccessor l,EntitySpawnReason r,BlockPos p,RandomSource random){return enabled(l)&&ThaumcraftConfig.allowSpawnElder.get()&&net.minecraft.world.entity.Mob.checkMobSpawnRules(t,l,r,p,random)&&l.getLevel().getEntitiesOfClass(thaumcraft.warp.WarpMonster.class,new net.minecraft.world.phys.AABB(p).inflate(32,16,32),m->m.kind==thaumcraft.warp.WarpMonster.Kind.GUARDIAN).isEmpty();}
 public static void register(net.neoforged.bus.api.IEventBus modBus){modBus.addListener(RegisterSpawnPlacementsEvent.class, e->{e.register(thaumcraft.warp.WarpCreatures.GUARDIAN.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,EldritchSpawning::elder,RegisterSpawnPlacementsEvent.Operation.REPLACE);for(var k:java.util.List.of(EldritchMob.Kind.BRAINY,EldritchMob.Kind.GIANT,EldritchMob.Kind.INHABITED))e.register(EldritchContent.ZOMBIES.get(k).get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,EldritchSpawning::zombie,RegisterSpawnPlacementsEvent.Operation.REPLACE);e.register(EldritchContent.FIREBAT.get(),SpawnPlacementTypes.NO_RESTRICTIONS,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,EldritchSpawning::bat,RegisterSpawnPlacementsEvent.Operation.REPLACE);});}
}
