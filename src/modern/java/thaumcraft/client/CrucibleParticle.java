package thaumcraft.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.alchemy.CrucibleEffects;

@Mod.EventBusSubscriber(modid="thaumcraft", value=Dist.CLIENT)
public final class CrucibleParticle extends SingleQuadParticle {
    private final boolean smoke;
    private final float initialSize;

    private CrucibleParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite, boolean smoke) {
        super(level,x,y,z,sprite);
        this.smoke=smoke;
        hasPhysics=false;
        lifetime=smoke?72+random.nextInt(45):8+random.nextInt(8);
        initialSize=smoke?.13F+random.nextFloat()*.07F:.032F+random.nextFloat()*.018F;
        quadSize=initialSize;
        if(smoke){
            rCol=.72F+random.nextFloat()*.20F;
            gCol=.18F+random.nextFloat()*.14F;
            bCol=.76F+random.nextFloat()*.19F;
            xd=(random.nextDouble()-.5)*.009;
            zd=(random.nextDouble()-.5)*.009;
            yd=.019+random.nextDouble()*.008;
        }else{
            rCol=.69F;gCol=.85F;bCol=1;
            yd=.008+random.nextDouble()*.012;
        }
        alpha=0;
    }

    @Override public void tick(){
        xo=x;yo=y;zo=z;oRoll=roll;
        if(age++>=lifetime){remove();return;}
        float progress=age/(float)lifetime;
        if(smoke){
            quadSize=initialSize*(1+2*progress);
            alpha=.58F*Math.min(1,progress*9)*(1-progress);
            roll+=.008F;
        }else{
            quadSize=initialSize*(.7F+progress);
            alpha=.8F*Math.min(1,progress*5)*(1-progress);
        }
        setPos(x+xd,y+yd,z+zd);
    }

    @Override protected Layer getLayer(){return Layer.TRANSLUCENT;}

    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event){
        event.registerSpriteSet(CrucibleEffects.FLUX_SMOKE.get(),
            sprites->(options,level,x,y,z,dx,dy,dz,random)->new CrucibleParticle(level,x,y,z,sprites.get(random),true));
        event.registerSpriteSet(CrucibleEffects.FROTH.get(),
            sprites->(options,level,x,y,z,dx,dy,dz,random)->new CrucibleParticle(level,x,y,z,sprites.get(random),false));
    }
}
