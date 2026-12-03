package thaumcraft.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.research.ScanEffects;

@Mod.EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class ScanSparkleParticle extends SingleQuadParticle {
    private static final int FRAMES_PER_SHAPE=4;
    private static final int LAST_FRAME=2*FRAMES_PER_SHAPE-1;
    private final SpriteSet sprites;
    private final int firstFrame,phase;
    private final float initialSize;
    private Entity anchor;
    private Vec3 offset;

    private ScanSparkleParticle(ClientLevel level,double x,double y,double z,SpriteSet sprites){
        super(level,x,y,z,sprites.first());
        this.sprites=sprites;
        firstFrame=random.nextInt(5)==0?0:FRAMES_PER_SHAPE;
        phase=random.nextInt(8);
        sprite=sprites.get(firstFrame+phase/2,LAST_FRAME);
        lifetime=14+random.nextInt(7);
        initialSize=.036F+random.nextFloat()*.024F;
        quadSize=initialSize;
        rCol=(16+random.nextInt(17))/255F;
        gCol=(132+random.nextInt(34))/255F;
        bCol=(223+random.nextInt(17))/255F;
        alpha=0;
        hasPhysics=false;
    }

    void attach(Entity entity){
        anchor=entity;
        offset=new Vec3(x-entity.getX(),y-entity.getY(),z-entity.getZ());
    }

    @Override public void tick(){
        xo=x;yo=y;zo=z;
        if(++age>=lifetime||anchor!=null&&!anchor.isAlive()){remove();return;}
        if(anchor!=null)setPos(anchor.getX()+offset.x,anchor.getY()+offset.y,anchor.getZ()+offset.z);
        int frame=(age+phase)/2%FRAMES_PER_SHAPE;
        sprite=sprites.get(firstFrame+frame,LAST_FRAME);
        float progress=age/(float)lifetime;
        quadSize=initialSize*(1+.6F*progress);
        alpha=Math.min(1,age/3F)*Math.min(1,(lifetime-age)/5F)*(.62F+.1F*frame);
    }

    @Override public void remove(){
        super.remove();
        alpha=0;
    }

    @Override protected Layer getLayer(){return Layer.TRANSLUCENT;}
    @Override public int getLightCoords(float partialTick){return 0xF000F0;}

    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event){
        event.registerSpriteSet(ScanEffects.SPARKLE.get(),
            sprites->(options,level,x,y,z,dx,dy,dz,random)->new ScanSparkleParticle(level,x,y,z,sprites));
    }
}
