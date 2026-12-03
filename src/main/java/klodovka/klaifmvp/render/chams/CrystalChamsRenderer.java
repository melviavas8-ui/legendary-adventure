package klodovka.klaifmvp.render.chams;

import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import klodovka.klaifmvp.mixin.EntityGlowInvoker;
import klodovka.klaifmvp.module.impl.visual.CrystalChamsModule;
import klodovka.klaifmvp.render.EntityRenderFrame;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.post.KawaseBlur;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.post.WorldPipelines;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;

public final class CrystalChamsRenderer {

    private final GpuBuffer styleUniforms;

    private final KawaseBlur maskBlur;

    private TextureTarget maskBuffer;

    private static final int MAX_MIPS = 3;

    private static final double MATCH_DISTANCE_SQ = 9.0;

    private FeatureRenderDispatcher isolatedDispatcher;

    private static final int STYLE_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();

    public static boolean isCrystalState(EntityRenderState entityRenderState, List<EndCrystal> endCrystals) {
        return !endCrystals.isEmpty() && 
            entityRenderState.entityType == ((EndCrystal) endCrystals.get(0)).getType() ? matchingCrystal(entityRenderState, endCrystals) != null : false;
    }

    private void renderMask(LevelRenderState levelRenderState, EntityGlowInvoker entityGlowInvoker, PoseStack pose, List<EntityRenderState> entityRenderStates) {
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
                    () -> "Daamky crystal chams mask", 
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
    }

    private static RenderPipeline fillPipeline(CrystalChamsModule crystalChamsModule) {
        if (crystalChamsModule.shader.is("Nebula")) {
            return WorldPipelines.CHAMS_NEBULA;
        } else if (crystalChamsModule.shader.is("Hologram")) {
            return WorldPipelines.CHAMS_HOLOGRAM;
        } else {
            return crystalChamsModule.shader.is("Magma") ? WorldPipelines.CHAMS_MAGMA : WorldPipelines.CHAMS_PLASMA;
        }
    }

    public static boolean matchesVanillaState(EntityRenderState entityRenderState, List<? extends Entity> list) {
        if (!list.isEmpty() && entityRenderState.entityType == ((Entity) list.get(0)).getType()) {
            double var2 = Double.MAX_VALUE;
            for (Entity entity : list) {
                double var6 = entity.getX() - entityRenderState.x;
                double var8 = entity.getY() - entityRenderState.y;
                double var10 = entity.getZ() - entityRenderState.z;
                double var12 = var6 * var6 + var8 * var8 + var10 * var10;
                if (var12 < var2) {
                    var2 = var12;
                }
            }
            return var2 <= 9.0;
        } else {
            return false;
        }
    }

    public void render(LevelRenderState levelRenderState, CrystalChamsModule crystalChamsModule) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.player != null && client.gameRenderer != null && levelRenderState != null) {
            List<EntityRenderState> entityRenderStates = EntityRenderFrame.currentStates();
            if (!entityRenderStates.isEmpty()) {
                var crystals = collectCrystals(client, crystalChamsModule);
                if (!crystals.isEmpty()) {
                    ArrayList<EntityRenderState> entityRenderStates2 = new ArrayList(4);
                    EntityType type = ((EndCrystal) crystals.get(0)).getType();
                    for (EntityRenderState entityRenderState : entityRenderStates) {
                        if (entityRenderState.entityType == type && matchingCrystal(entityRenderState, crystals) != null) {
                            entityRenderStates2.add(entityRenderState);
                        }
                    }
                    if (!entityRenderStates2.isEmpty()) {
                        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
                        if (renderTarget != null) {
                            this.ensureResources(client, renderTarget.width, renderTarget.height);
                            if (this.maskBuffer != null && 
                                this.isolatedDispatcher != null && 
                                client.getEntityRenderDispatcher() instanceof EntityGlowInvoker entityGlowInvoker) {
                                client.getEntityRenderDispatcher()
                                    .prepare(client.gameRenderer.mainCamera(), (Entity) (client.crosshairPickEntity != null ? client.crosshairPickEntity : client.player));
                                PoseStack pose = new PoseStack();
                                this.renderMask(levelRenderState, entityGlowInvoker, pose, entityRenderStates2);
                                this.composite(renderTarget, crystalChamsModule);
                            }
                        }
                    }
                }
            }
        }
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
            this.maskBuffer = new TextureTarget("daamky-crystalchams-mask", var2, var3, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
        }
    }

    private static EndCrystal matchingCrystal(EntityRenderState entityRenderState, List<EndCrystal> endCrystals) {
        EndCrystal endCrystal = null;
        double var3 = Double.MAX_VALUE;
        for (EndCrystal endCrystal2 : endCrystals) {
            double var7 = endCrystal2.getX() - entityRenderState.x;
            double var9 = endCrystal2.getY() - entityRenderState.y;
            double var11 = endCrystal2.getZ() - entityRenderState.z;
            double var13 = var7 * var7 + var9 * var9 + var11 * var11;
            if (var13 < var3) {
                endCrystal = endCrystal2;
                var3 = var13;
            }
        }
        return var3 <= 9.0 ? endCrystal : null;
    }

    private void composite(RenderTarget renderTarget, CrystalChamsModule crystalChamsModule) {
        if (this.maskBuffer.getColorTextureView() != null && renderTarget.getColorTextureView() != null) {
            int var3 = renderTarget.width;
            int var4 = renderTarget.height;
            this.writeStyle(crystalChamsModule);
            GpuSampler gpuSampler = PostProcessing.linearSampler();
            GpuTextureView gpuTextureView = null;
            if (crystalChamsModule.glow.getValue()) {
                float var7 = Math.max(1.0F, crystalChamsModule.glowRadius.getValue().floatValue() * 2.0F);
                gpuTextureView = this.maskBlur.run(
                    this.maskBuffer.getColorTextureView(), 
                    var3, 
                    var4, 
                    Math.clamp((long) ((int) Math.ceil(var7 / 2.0F)), 1, 3), 
                    Math.clamp(var7, 0.5F, 4.0F), 
                    gpuSampler);
            }
            this.stylePass("Daamky CrystalChams Fill", fillPipeline(crystalChamsModule), renderTarget, renderPass -> renderPass.setUniform("MaskSampler", this.maskBuffer.getColorTextureView(), gpuSampler));
            if (crystalChamsModule.outline.getValue()) {
                this.stylePass("Daamky CrystalChams Outline", WorldPipelines.CHAMS_OUTLINE, renderTarget, renderPass2 -> renderPass2.setUniform("MaskSampler", this.maskBuffer.getColorTextureView(), gpuSampler));
            }
            if (crystalChamsModule.glow.getValue() && gpuTextureView != null) {
                GpuTextureView gpuTextureView2 = gpuTextureView;
                this.stylePass("Daamky CrystalChams Glow", crystalChamsModule.additiveGlow.getValue() ? WorldPipelines.CHAMS_GLOW_ADDITIVE : WorldPipelines.CHAMS_GLOW, renderTarget, renderPass3 -> {
                    renderPass3.setUniform("BlurredSampler", gpuTextureView2, gpuSampler);
                    renderPass3.setUniform("MaskSampler", this.maskBuffer.getColorTextureView(), gpuSampler);
                });
            }
        }
    }

    public CrystalChamsRenderer() {
        this.styleUniforms = PostProcessing.createUniforms("Daamky CrystalChams Style UBO", STYLE_SIZE);
        this.maskBlur = new KawaseBlur("daamky-crystalchams-mask");
    }

    private void writeStyle(CrystalChamsModule crystalChamsModule) {
        int var2 = crystalChamsModule.resolvedColor();
        PostProcessing.writeUniforms(this.styleUniforms, STYLE_SIZE, std140Builder -> std140Builder.putVec4(Colors.red(var2) / 255.0F, Colors.green(var2) / 255.0F, Colors.blue(var2) / 255.0F, crystalChamsModule.opacity.getValue()
            .floatValue())
            .putVec4(PostProcessing.shaderTime() * crystalChamsModule.shaderSpeed.getValue()
            .floatValue(), 1.0F, crystalChamsModule.outlineThickness.getValue()
            .floatValue(), crystalChamsModule.glowStrength.getValue()
            .floatValue()));
    }

    public static List<EndCrystal> collectCrystals(Minecraft client, CrystalChamsModule crystalChamsModule) {
        if (client.level != null && client.player != null && crystalChamsModule != null) {
            double var2 = crystalChamsModule.distance.getValue();
            List<EndCrystal> entitiesOfClass = client.level.getEntitiesOfClass(EndCrystal.class, client.player.getBoundingBox()
                .inflate(var2), Entity::isAlive);
            ArrayList<EndCrystal> endCrystals = new ArrayList(entitiesOfClass.size());
            boolean var6 = crystalChamsModule.throughWalls.getValue();
            for (EndCrystal endCrystal : entitiesOfClass) {
                if (crystalChamsModule.shouldRender(endCrystal) && 
                    VisibilityVolumes.visible(endCrystal.getBoundingBox()
                    .inflate(1.0)) && 
                    (var6 || 
                    client.player.hasLineOfSight(endCrystal))) {
                    endCrystals.add(endCrystal);
                }
            }
            return endCrystals;
        } else {
            return List.of();
        }
    }

    private void stylePass(String var1, RenderPipeline renderPipeline, RenderTarget renderTarget, Consumer<RenderPass> consumer) {
        PostProcessing.pass(var1, renderPipeline, renderTarget, renderPass -> {
            renderPass.setUniform("ChamsStyle", this.styleUniforms);
            consumer.accept(renderPass);
        });
    }

    public void release() {
        if (this.maskBuffer != null) {
            this.maskBuffer.deklaifmvpBuffers();
            this.maskBuffer = null;
        }
        this.maskBlur.release();
        this.styleUniforms.close();
    }
}
