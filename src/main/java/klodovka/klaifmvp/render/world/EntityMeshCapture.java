package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import klodovka.klaifmvp.mixin.EntityGlowInvoker;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.LeashState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.ShadowPiece;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives.Group;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class EntityMeshCapture implements SubmitNodeCollector {
    private final CapturingConsumer consumer;
    private final List<Vector3f[]> quads = new ArrayList<>();

    @Override
    public OrderedSubmitNodeCollector order(int var1) {
        return this;
    }

    @Override
    public void submitLeash(PoseStack pose, LeashState leashState) {
    }

    @Override
    public void submitShapeOutline(PoseStack pose, VoxelShape voxelShape, RenderType renderType, int var4, float var5, boolean var6) {
    }

    private static float quadArea(Vector3f[] vectors) {
        Vector3f vector = new Vector3f(vectors[1]).sub(vectors[0]);
        Vector3f vector2 = new Vector3f(vectors[3]).sub(vectors[0]);
        return new Vector3f(vector).cross(vector2).length();
    }

    @Override
    public void submitShadow(PoseStack pose, float var2, List<ShadowPiece> shadowPieces) {
    }

    @Override
    public <S> void submitModel(
        Model<? super S> model,
        S var2,
        PoseStack pose,
        RenderType renderType,
        int var5,
        int var6,
        int var7,
        UvMapping map,
        int var9
    ) {
        model.setupAnim(var2);
        model.renderToBuffer(pose, this.consumer, var5, var6, -1);
        this.consumer.finishQuad();
        model.resetPose();
    }

    @Override
    public void submitBlockModel(
        PoseStack pose, RenderType renderType, List<BlockStateModelPart> blockStateModelParts, int[] values, int var5, int var6, int var7
    ) {
    }

    public <T extends SubmitNode> void submitCustom(SubmitRenderPhase<T> submitRenderPhase, T var2) {
    }

    private static Vector3f bilinear(Vector3f[] vectors, float var1, float var2) {
        Vector3f vector = new Vector3f(vectors[0]).lerp(vectors[1], var1);
        Vector3f vector2 = new Vector3f(vectors[3]).lerp(vectors[2], var1);
        return vector.lerp(vector2, var2);
    }

    @Override
    public void submitNameTag(
        PoseStack pose, Vec3 vector, int var3, Component text, boolean var5, int var6, CameraRenderState cameraRenderState
    ) {
    }

    private EntityMeshCapture() {
        this.consumer = new CapturingConsumer();
    }

    @Override
    public void submitText(
        PoseStack pose,
        float var2,
        float var3,
        FormattedCharSequence text,
        boolean var5,
        DisplayMode displayMode,
        int var7,
        int var8,
        int var9,
        int var10
    ) {
    }

    public static List<Vector3f> sample(EntityRenderState entityRenderState, CameraRenderState cameraRenderState, int var2, Random random) {
        Minecraft client = Minecraft.getInstance();
        if (cameraRenderState != null && client.player != null && client.getEntityRenderDispatcher() instanceof EntityGlowInvoker entityGlowInvoker) {
            client.getEntityRenderDispatcher()
                .prepare(
                    client.gameRenderer.mainCamera(),
                    (Entity)(client.crosshairPickEntity != null ? client.crosshairPickEntity : client.player)
                );
            EntityMeshCapture entityMeshCapture = new EntityMeshCapture();

            try {
                entityGlowInvoker.submitForGlow(entityRenderState, cameraRenderState, 0.0, 0.0, 0.0, new PoseStack(), entityMeshCapture);
            } catch (Exception failure) {
                return List.of();
            }

            return entityMeshCapture.scatterPoints(var2, random);
        } else {
            return List.of();
        }
    }

    private List<Vector3f> scatterPoints(int var1, Random random) {
        if (this.quads.isEmpty()) {
            return List.of();
        } else {
            float var3 = 0.0F;
            float[] values = new float[this.quads.size()];

            for (int index = 0; index < this.quads.size(); index++) {
                values[index] = quadArea(this.quads.get(index));
                var3 += values[index];
            }

            if (var3 <= 1.0E-4F) {
                return List.of();
            } else {
                ArrayList list = new ArrayList(var1);

                for (int index2 = 0; index2 < this.quads.size(); index2++) {
                    Vector3f[] vectors = this.quads.get(index2);
                    float var8 = values[index2] / var3 * var1;
                    int var9 = (int)var8 + (random.nextFloat() < var8 - (int)var8 ? 1 : 0);

                    for (int index3 = 0; index3 < var9; index3++) {
                        float var11 = random.nextFloat();
                        float var12 = random.nextFloat();
                        list.add(bilinear(vectors, var11, var12));
                    }
                }

                return list;
            }
        }
    }

    @Override
    public void submitItem(
        PoseStack pose,
        ItemDisplayContext itemDisplayContext,
        int var3,
        int var4,
        int var5,
        int[] values,
        ItemQuads itemQuads,
        FoilType foilType
    ) {
    }

    @Override
    public void submitGizmoPrimitives(Group group, CameraRenderState cameraRenderState, boolean var3) {
    }

    @Override
    public void submitQuadParticleGroup(QuadParticleRenderState quadParticleRenderState) {
    }

    @Override
    public <S> void submitCrumblingOverlay(
        Model<? super S> model,
        S var2,
        PoseStack pose,
        RenderType renderType,
        int var5,
        int var6,
        int var7,
        CrumblingOverlay crumblingOverlay
    ) {
        this.submitModel(model, var2, pose, renderType, var5, var6, var7, null, 0);
    }

    @Override
    public void submitTextBackground(
        PoseStack pose, float var2, float var3, float var4, float var5, int var6, DisplayMode displayMode, int var8
    ) {
    }

    @Override
    public void submitBreakingBlockModel(PoseStack pose, List<BlockStateModelPart> blockStateModelParts, int var3, boolean var4) {
    }

    @Override
    public void submitCustomGeometry(PoseStack pose, RenderType renderType, CustomGeometryRenderer customGeometryRenderer) {
    }

    @Override
    public void submitMovingBlock(PoseStack pose, MovingBlockRenderState movingBlockRenderState, int var3) {
    }

    @Override
    public void submitFlame(PoseStack pose, EntityRenderState entityRenderState, Quaternionf quaternionf) {
    }

    final class CapturingConsumer implements VertexConsumer {
        private final Vector3f[] pending;
        private int pendingCount;

        @Override
        public VertexConsumer setUv3(float var1, float var2) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float var1) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int var1, int var2) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float var1, float var2) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int var1, int var2) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int var1, int var2, int var3, int var4) {
            return this;
        }

        @Override
        public VertexConsumer addVertex(float var1, float var2, float var3) {
            this.pending[this.pendingCount++] = new Vector3f(var1, var2, var3);
            if (this.pendingCount == 4) {
                EntityMeshCapture.this.quads.add((Vector3f[])this.pending.clone());
                this.pendingCount = 0;
            }

            return this;
        }

        @Override
        public VertexConsumer setNormal(float var1, float var2, float var3) {
            return this;
        }

        private void finishQuad() {
            this.pendingCount = 0;
        }

        private CapturingConsumer() {
            Objects.requireNonNull(EntityMeshCapture.this);
            super();
            this.pending = new Vector3f[4];
        }

        @Override
        public VertexConsumer setColor(int var1) {
            return this;
        }
    }
}
