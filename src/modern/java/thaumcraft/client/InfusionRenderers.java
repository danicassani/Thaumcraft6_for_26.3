package thaumcraft.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;
import thaumcraft.content.SimpleContent;
import thaumcraft.infusion.*;
@EventBusSubscriber(modid=Thaumcraft.MODID,value=Dist.CLIENT)
public final class InfusionRenderers{
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){e.registerBlockEntityRenderer(InfusionContent.PEDESTAL_TYPE.get(),PedestalRenderer::new);e.registerBlockEntityRenderer(InfusionContent.MATRIX_TYPE.get(),MatrixRenderer::new);}
    public static final class State extends BlockEntityRenderState{final ItemStackRenderState item=new ItemStackRenderState();float time;}
    public static final class PedestalRenderer implements BlockEntityRenderer<InfusionPedestal,State>{
        private final ItemModelResolver resolver;public PedestalRenderer(BlockEntityRendererProvider.Context c){resolver=c.itemModelResolver();}
        @Override public State createRenderState(){return new State();}
        @Override public void extractRenderState(InfusionPedestal t,State s,float p,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay breaking){BlockEntityRenderer.super.extractRenderState(t,s,p,camera,breaking);s.time=t.getLevel()==null?0:t.getLevel().getGameTime()+p;resolver.updateForTopItem(s.item,t.item(),ItemDisplayContext.GROUND,t.getLevel(),null,t.getBlockPos().hashCode());}
        @Override public void submit(State s,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){pose.pushPose();pose.translate(.5F,1.15F+(float)Math.sin(s.time/10)*.025F,.5F);pose.rotateDegrees(Axis.YP,s.time*2);pose.scale(.65F,.65F,.65F);s.item.submit(pose,collector,s.lightCoords,OverlayTexture.NO_OVERLAY,0);pose.popPose();}
    }
    public static final class MatrixState extends BlockEntityRenderState {
        double time;
        float yaw, startup, instability;
        Identifier texture;
    }

    public static final class MatrixRenderer implements BlockEntityRenderer<InfusionMatrix, MatrixState> {
        private static final float HALF_SPACING = .25F;
        private static final float CUBE_SIZE = .45F;
        private static final Identifier ARCANE = texture("normal");
        private static final Identifier ANCIENT = texture("ancient");
        private static final Identifier ELDRITCH = texture("eldritch");
        private final ModelPart stone = cube(0, CubeDeformation.NONE);
        private final ModelPart runes = cube(32, new CubeDeformation(.025F));

        public MatrixRenderer(BlockEntityRendererProvider.Context context) {}

        private static Identifier texture(String style) {
            return SimpleContent.id("textures/blocks/infuser_" + style + ".png");
        }

        private static ModelPart cube(int textureY, CubeDeformation inflation) {
            var mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("stone", CubeListBuilder.create().texOffs(0, textureY)
                    .addBox(-8, -8, -8, 16, 16, 16, inflation), net.minecraft.client.model.geom.PartPose.ZERO);
            return LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }

        @Override public MatrixState createRenderState() { return new MatrixState(); }

        @Override
        public void extractRenderState(InfusionMatrix matrix, MatrixState state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(matrix, state, partial, camera, breaking);
            var level = matrix.getLevel();
            var corner = matrix.getBlockPos().offset(-1, -2, -1);
            state.time = level == null ? 0 : level.getGameTime() + (double) partial;
            state.startup = matrix.startup(partial);
            state.yaw = (float) (state.time % 360) * state.startup;
            state.instability = matrix.instabilityMotion();
            state.texture = ARCANE;
            if (level != null && level.hasChunkAt(corner)) {
                var pillar = level.getBlockState(corner);
                if (pillar.is(SimpleContent.BLOCKS.get("pillar_ancient").get())) state.texture = ANCIENT;
                if (pillar.is(SimpleContent.BLOCKS.get("pillar_eldritch").get())) state.texture = ELDRITCH;
            }
        }

        @Override
        public AABB getRenderBoundingBox(InfusionMatrix matrix) {
            return new AABB(matrix.getBlockPos()).inflate(.45);
        }

        @Override
        public void submit(MatrixState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            var stoneLayer = RenderTypes.entitySolid(state.texture);
            var runeLayer = RenderTypes.entityTranslucentEmissive(state.texture);
            pose.pushPose();
            pose.translate(.5F, .5F, .5F);
            pose.rotateDegrees(Axis.YP, state.yaw);
            pose.rotateDegrees(Axis.XP, 35F * state.startup);
            pose.rotateDegrees(Axis.ZP, 45F * state.startup);
            for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) for (int z = 0; z < 2; z++) {
                pose.pushPose();
                pose.translate(offset(state, x, 15), offset(state, y, 14), offset(state, z, 13));
                pose.rotateDegrees(Axis.XP, x * 90F);
                pose.rotateDegrees(Axis.YP, y * 90F);
                pose.rotateDegrees(Axis.ZP, z * 90F);
                pose.scale(CUBE_SIZE, CUBE_SIZE, CUBE_SIZE);
                collector.submitModelPart(stone, pose, stoneLayer, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
                if (state.startup > 0) {
                    double pulse = Math.sin((state.time + x * 2 + y * 3 + z * 4) / 4) * .1 + .2;
                    int alpha = (int) (255 * pulse * state.startup);
                    collector.order(1).submitModelPart(runes, pose, runeLayer, 0xF000F0,
                            OverlayTexture.NO_OVERLAY, null, (alpha << 24) | 0xCC1AFF);
                }
                pose.popPose();
            }
            pose.popPose();
        }

        private static float offset(MatrixState state, int side, int period) {
            return (side == 0 ? -HALF_SPACING : HALF_SPACING)
                    + (float) Math.sin((state.time + side * 10) / period) * .01F * state.startup * state.instability;
        }
    }
}
