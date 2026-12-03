package klodovka.klaifmvp.render.chams;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.List;
import java.util.Optional;
import klodovka.klaifmvp.module.impl.visual.PopChamsModule;
import klodovka.klaifmvp.module.impl.visual.PopChamsModule.Snapshot;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class PopChamsRenderer {

    private static final float MODEL_DILATION = -0.2F;

    private PlayerModel model;

    private final PopChamsComposite composite = new PopChamsComposite();

    private static final int FULL_BRIGHT = 15728880;

    private static final float SCALE_AMOUNT = 0.7F;

    private static final Vector4f CLEAR = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);

    private TextureTarget maskBuffer;

    private static final float RISE_AMOUNT = 0.45F;

    private FeatureRenderDispatcher dispatcher;

    private static final float MODEL_OFFSET_Y = -1.501F;

    private void dispatcherSubmit(
        SubmitNodeStorage submitNodeStorage, 
        AvatarRenderState avatarRenderState, 
        PoseStack pose, 
        RenderType renderType, 
        int var5) {
        submitNodeStorage.submitModel(this.model, avatarRenderState, pose, renderType, 15728880, OverlayTexture.NO_OVERLAY, var5, null, 0);
    }

    public void release() {
        if (this.maskBuffer != null) {
            this.maskBuffer.deklaifmvpBuffers();
            this.maskBuffer = null;
        }
        this.composite.release();
    }

    private void submitPass(
        List<Snapshot> snapshots, 
        LevelRenderState levelRenderState, 
        PopChamsModule popChamsModule, 
        long var4, 
        GpuTextureView gpuTextureView, 
        boolean var7) {
        SubmitNodeStorage submitNodeStorage = new SubmitNodeStorage();
        PoseStack pose = new PoseStack();
        double var10 = levelRenderState.cameraRenderState.pos.x();
        double var12 = levelRenderState.cameraRenderState.pos.y();
        double var14 = levelRenderState.cameraRenderState.pos.z();
        int var16 = 0;
        for (Snapshot snapshot : snapshots) {
            float var19 = snapshot.animation(var4);
            if (!(var19 <= 0.0F)) {
                float var20 = easeOutQuart(1.0F - var19);
                float var21 = 1.0F + var20 * 0.7F;
                float var22 = var20 * 0.45F;
                if (VisibilityVolumes.visible(new Vec3(snapshot.x(), snapshot.y() + var22 + 1.0, snapshot.z()), var21 * 2.0F)) {
                    AvatarRenderState avatarRenderState = buildRenderState(snapshot);
                    this.model.setupAnim(avatarRenderState);
                    pose.pushPose();
                    pose.translate(snapshot.x() - var10, snapshot.y() - var12 + var22, snapshot.z() - var14);
                    pose.rotateDegrees(Axis.YP, 180.0F - snapshot.bodyYaw());
                    pose.scale(-var21, -var21, var21);
                    pose.translate(0.0F, -1.501F, 0.0F);
                    int var24 = var7 ? Colors.withAlpha(snapshot.baseColor(), 255) : Colors.multiplyAlpha(snapshot.baseColor(), var19);
                    this.dispatcherSubmit(
                        submitNodeStorage, 
                        avatarRenderState, 
                        pose, 
                        var7 ? ChamsRenderTypes.mask(snapshot.texture(), snapshot.textured()) : ChamsRenderTypes.model(snapshot.texture(), snapshot.textured(), popChamsModule.blending.getValue()), 
                        var24);
                    pose.popPose();
                    var16++;
                }
            }
        }
        if (var16 != 0) {
            try (PreparedFrame preparedFrame = this.dispatcher.prepareFrame(submitNodeStorage);
                RenderPass renderPass = RenderSystem.getDevice()
                    .createCommandEncoder()
                    .createRenderPass(() -> "Daamky pop chams", gpuTextureView, Optional.empty())) {
                RenderSystem.bindDefaultUniforms(renderPass);
                FeatureRenderDispatcher.renderAllFeatures(renderPass, preparedFrame);
            }
        }
    }

    private void ensureResources(Minecraft client, int var2, int var3) {
        if (this.dispatcher == null) {
            this.dispatcher = new FeatureRenderDispatcher(
                client.gameRenderer.renderBuffers(), 
                client.getModelManager(), 
                client.getAtlasManager(), 
                client.font, 
                client.gameRenderer.gameRenderState());
        }
        if (this.model == null) {
            this.model = new PlayerModel(client.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            this.model.root().offsetScale(new Vector3f(-0.2F, -0.2F, -0.2F));
        }
        if (this.maskBuffer == null || this.maskBuffer.width != var2 || this.maskBuffer.height != var3) {
            if (this.maskBuffer != null) {
                this.maskBuffer.deklaifmvpBuffers();
            }
            this.maskBuffer = new TextureTarget("daamky-popchams-mask", var2, var3, GpuFormat.RGBA8_UNORM, null);
        }
    }

    public void render(LevelRenderState levelRenderState, PopChamsModule popChamsModule) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.player != null && client.gameRenderer != null && levelRenderState != null) {
            long var4 = System.nanoTime();
            var snapshots = popChamsModule.activeSnapshots(var4);
            if (!snapshots.isEmpty()) {
                RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
                if (renderTarget != null && renderTarget.getColorTextureView() != null) {
                    this.ensureResources(client, renderTarget.width, renderTarget.height);
                    if (this.maskBuffer != null && this.dispatcher != null && this.model != null) {
                        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.maskBuffer.getColorTexture(), CLEAR);
                        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
                        modelViewStack.pushMatrix();
                        modelViewStack.mul(levelRenderState.cameraRenderState.viewRotationMatrix);
                        try {
                            this.submitPass(snapshots, levelRenderState, popChamsModule, var4, renderTarget.getColorTextureView(), false);
                            this.submitPass(snapshots, levelRenderState, popChamsModule, var4, this.maskBuffer.getColorTextureView(), true);
                        } finally {
                            modelViewStack.popMatrix();
                        }
                        this.composite.render(this.maskBuffer, renderTarget, popChamsModule.effectiveGlowRadius());
                    }
                }
            }
        }
    }

    private static AvatarRenderState buildRenderState(Snapshot snapshot) {
        AvatarRenderState avatarRenderState = new AvatarRenderState();
        avatarRenderState.bodyRot = snapshot.bodyYaw();
        avatarRenderState.yRot = snapshot.relativeHeadYaw();
        avatarRenderState.xRot = snapshot.pitch();
        avatarRenderState.walkAnimationPos = snapshot.limbProgress();
        avatarRenderState.walkAnimationSpeed = snapshot.limbSpeed();
        return avatarRenderState;
    }

    private static float easeOutQuart(float var0) {
        float var1 = 1.0F - var0;
        return 1.0F - var1 * var1 * var1 * var1;
    }
}
