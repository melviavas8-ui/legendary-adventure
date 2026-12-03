package klodovka.klaifmvp.render.chams;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import klodovka.klaifmvp.mixin.EntityGlowInvoker;
import klodovka.klaifmvp.module.impl.visual.ChamsModule;
import klodovka.klaifmvp.render.EntityRenderFrame;
import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.WorldProjection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4fStack;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

public final class EntityMaskRenderer {

    private static final float BOUNDS_PADDING = 1.25F;

    private FeatureRenderDispatcher isolatedDispatcher;

    private TextureTarget maskBuffer;

    private final Vector4f corner = new Vector4f();

    public void renderTarget(LevelRenderState levelRenderState, Entity entity, float var3, Consumer<MaskFrame> consumer) {
        Minecraft client = Minecraft.getInstance();
        if (levelRenderState != null && entity != null && client.level != null && client.player != null) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            if (renderTarget != null) {
                EntityRenderState entityRenderState = client.getEntityRenderDispatcher().extractEntity(entity, var3);
                if (entityRenderState != null) {
                    var entityRenderStates = List.of(entityRenderState);
                    this.ensureResources(client, renderTarget.width, renderTarget.height);
                    if (client.getEntityRenderDispatcher() instanceof EntityGlowInvoker entityGlowInvoker) {
                        client.getEntityRenderDispatcher().prepare(client.gameRenderer.mainCamera(), entity);
                        if (this.renderMask(levelRenderState, entityGlowInvoker, new PoseStack(), entityRenderStates)) {
                            consumer.accept(new MaskFrame(this.maskBuffer, renderTarget, 0.0F, this.screenBounds(levelRenderState, entityRenderStates, renderTarget.width, renderTarget.height)));
                        }
                    }
                }
            }
        }
    }

    private boolean renderMask(LevelRenderState levelRenderState, EntityGlowInvoker entityGlowInvoker, PoseStack pose, List<EntityRenderState> entityRenderStates) {
        RenderSystem.getDevice()
            .createCommandEncoder()
            .clearColorAndDepthTextures(this.maskBuffer.getColorTexture(), new Vector4f(0.0F, 0.0F, 0.0F, 0.0F), this.maskBuffer.getDepthTexture(), 0.0);
        SubmitNodeStorage submitNodeStorage = new SubmitNodeStorage();
        double var6 = levelRenderState.cameraRenderState.pos.x();
        double var8 = levelRenderState.cameraRenderState.pos.y();
        double var10 = levelRenderState.cameraRenderState.pos.z();
        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        try {
            modelViewStack.pushMatrix();
            modelViewStack.mul(levelRenderState.cameraRenderState.viewRotationMatrix);
            for (EntityRenderState entityRenderState : entityRenderStates) {
                entityGlowInvoker.submitForGlow(
                    entityRenderState, 
                    levelRenderState.cameraRenderState, 
                    entityRenderState.x - var6, 
                    entityRenderState.y - var8, 
                    entityRenderState.z - var10, 
                    pose, 
                    submitNodeStorage);
            }
            try (PreparedFrame preparedFrame = this.isolatedDispatcher.prepareFrame(submitNodeStorage);
                RenderPass renderPass = RenderSystem.getDevice()
                    .createCommandEncoder()
                    .createRenderPass(
                    () -> "Daamky chams mask", 
                    this.maskBuffer.getColorTextureView(), 
                    Optional.empty(), 
                    this.maskBuffer.getDepthTextureView(), 
                    OptionalDouble.empty())) {
                RenderSystem.bindDefaultUniforms(renderPass);
                FeatureRenderDispatcher.renderAllFeatures(renderPass, preparedFrame);
            }
        } finally {
            modelViewStack.popMatrix();
        }
        return true;
    }

    private void ensureResources(Minecraft client, int var2, int var3) {
        if (this.isolatedDispatcher == null) {
            this.isolatedDispatcher = new FeatureRenderDispatcher(
                client.gameRenderer.renderBuffers(), 
                client.getModelManager(), 
                client.getAtlasManager(), 
                client.font, 
                client.gameRenderer.gameRenderState());
        }
        if (this.maskBuffer == null || this.maskBuffer.width != var2 || this.maskBuffer.height != var3) {
            if (this.maskBuffer != null) {
                this.maskBuffer.deklaifmvpBuffers();
            }
            this.maskBuffer = new TextureTarget("daamky-chams-mask", var2, var3, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
        }
    }

    public void renderGroups(LevelRenderState levelRenderState, ChamsModule chamsModule, Consumer<MaskFrame> consumer) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.player != null && client.gameRenderer != null && levelRenderState != null) {
            List<EntityRenderState> entityRenderStates = EntityRenderFrame.currentStates();
            var targets = ChamsTargetSelector.collectTargets(client, chamsModule);
            if (!entityRenderStates.isEmpty() && !targets.isEmpty()) {
                RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
                if (renderTarget != null) {
                    this.ensureResources(client, renderTarget.width, renderTarget.height);
                    if (this.maskBuffer != null && 
                        this.isolatedDispatcher != null && 
                        client.getEntityRenderDispatcher() instanceof EntityGlowInvoker entityGlowInvoker) {
                        ArrayList<EntityRenderState> entityRenderStates2 = new ArrayList();
                        ArrayList<EntityRenderState> entityRenderStates3 = new ArrayList(2);
                        ArrayList<Float> list = new ArrayList(2);
                        for (EntityRenderState entityRenderState : entityRenderStates) {
                            Entity entity = ChamsTargetSelector.matchingTarget(entityRenderState, targets);
                            if (entity != null) {
                                float var15 = HurtFlashColors.flash(entity);
                                if (var15 > 0.001F) {
                                    entityRenderStates3.add(entityRenderState);
                                    list.add(var15);
                                } else {
                                    entityRenderStates2.add(entityRenderState);
                                }
                            }
                        }
                        client.getEntityRenderDispatcher()
                            .prepare(client.gameRenderer.mainCamera(), (Entity) (client.crosshairPickEntity != null ? client.crosshairPickEntity : client.player));
                        if (!entityRenderStates2.isEmpty() && 
                            this.renderMask(levelRenderState, entityGlowInvoker, new PoseStack(), entityRenderStates2)) {
                            consumer.accept(new MaskFrame(this.maskBuffer, renderTarget, 0.0F, this.screenBounds(levelRenderState, entityRenderStates2, renderTarget.width, renderTarget.height)));
                        }
                        for (int index = 0; index < entityRenderStates3.size(); index++) {
                            var entityRenderStates4 = List.of((EntityRenderState) entityRenderStates3.get(index));
                            if (this.renderMask(levelRenderState, entityGlowInvoker, new PoseStack(), entityRenderStates4)) {
                                consumer.accept(new MaskFrame(this.maskBuffer, renderTarget, (Float) list.get(index), this.screenBounds(levelRenderState, entityRenderStates4, renderTarget.width, renderTarget.height)));
                            }
                        }
                    }
                }
            }
        }
    }

    private int[] screenBounds(LevelRenderState levelRenderState, List<EntityRenderState> entityRenderStates, int var3, int var4) {
        Matrix4fc matrix = WorldProjection.levelProjection();
        if (matrix != null && levelRenderState != null && levelRenderState.cameraRenderState.initialized) {
            CameraRenderState cameraRenderState = levelRenderState.cameraRenderState;
            float var7 = Float.MAX_VALUE;
            float var8 = Float.MAX_VALUE;
            float var9 = -Float.MAX_VALUE;
            float var10 = -Float.MAX_VALUE;
            for (EntityRenderState entityRenderState : entityRenderStates) {
                float var13 = entityRenderState.boundingBoxWidth * 0.5F + 1.25F;
                double var14 = entityRenderState.x - cameraRenderState.pos.x();
                double var16 = entityRenderState.y - cameraRenderState.pos.y();
                double var18 = entityRenderState.z - cameraRenderState.pos.z();
                float var20 = -1.25F;
                float var21 = entityRenderState.boundingBoxHeight + 1.25F;
                for (int index = 0; index < 8; index++) {
                    this.corner.set((float) (var14 + ((index & 1) == 0 ? -var13 : var13)), (float) (var16 + ((index & 2) == 0 ? var20 : var21)), (float) (var18 + ((index & 4) == 0 ? -var13 : var13)), 1.0F);
                    cameraRenderState.viewRotationMatrix.transform(this.corner);
                    matrix.transform(this.corner);
                    if (this.corner.w <= 0.05F) {
                        return null;
                    }
                    float var23 = this.corner.x / this.corner.w;
                    float var24 = this.corner.y / this.corner.w;
                    var7 = Math.min(var7, var23);
                    var9 = Math.max(var9, var23);
                    var8 = Math.min(var8, var24);
                    var10 = Math.max(var10, var24);
                }
            }
            if (var7 > var9) {
                return null;
            } else {
                int var25 = (int) Math.floor((var7 * 0.5F + 0.5F) * var3);
                int var26 = (int) Math.ceil((var9 * 0.5F + 0.5F) * var3);
                int var27 = (int) Math.floor((var8 * 0.5F + 0.5F) * var4);
                int var28 = (int) Math.ceil((var10 * 0.5F + 0.5F) * var4);
                return new int[] { var25, var27, var26 - var25, var28 - var27 };
            }
        } else {
            return null;
        }
    }

    public void release() {
        if (this.maskBuffer != null) {
            this.maskBuffer.deklaifmvpBuffers();
            this.maskBuffer = null;
        }
    }

    public record MaskFrame(RenderTarget mask, RenderTarget output, float hurtFactor, int[] bounds) {

        public MaskFrame(RenderTarget renderTarget, RenderTarget renderTarget2, float hurtFactor) {
            this(renderTarget, renderTarget2, hurtFactor, null);
        }
    }
}
