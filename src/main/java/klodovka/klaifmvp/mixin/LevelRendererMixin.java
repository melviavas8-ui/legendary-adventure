package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.lifecycle.ResourceTransition;
import klodovka.klaifmvp.module.impl.visual.BlockOutlineModule;
import klodovka.klaifmvp.module.impl.visual.ChamsModule;
import klodovka.klaifmvp.module.impl.visual.CrystalChamsModule;
import klodovka.klaifmvp.render.EntityRenderFrame;
import klodovka.klaifmvp.render.chams.ChamsTargetSelector;
import klodovka.klaifmvp.render.chams.CrystalChamsRenderer;
import klodovka.klaifmvp.render.world.WorldEffectRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void daamky$skipTerrainDuringHandoff(
        GraphicsResourceAllocator graphicsResourceAllocator, 
        boolean var2, 
        CameraRenderState cameraRenderState, 
        GpuBufferSlice gpuBufferSlice, 
        Vector4f vector, 
        boolean var6, 
        boolean var7, 
        CallbackInfo callback) {
        if (BotManager.INSTANCE.suppressWorldRender() || BotManager.INSTANCE.viewing() && ResourceTransition.INSTANCE.isTransitioning()) {
            callback.cancel();
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void beginWorldDepthFrame(CallbackInfo callback) {
        WorldEffectRegistry.beginWorldFrame();
    }

    @Inject(method = "executeAlwaysOnTop", at = @At("HEAD"))
    private void preserveWorldDepth(PreparedFrame preparedFrame, RenderTarget renderTarget, boolean var3, CallbackInfo callback) {
        WorldEffectRegistry.captureWorldDepth(renderTarget);
    }

    @Inject(method = "submitEntities", at = @At("HEAD"))
    private void captureEntityEspStates(PoseStack pose, LevelRenderState levelRenderState, SubmitNodeCollector submitNodeCollector, CallbackInfo callback) {
        EntityRenderFrame.capture(levelRenderState.entityRenderStates);
        CrystalChamsModule enabled = CrystalChamsModule.getEnabled();
        if (enabled != null && enabled.hideOriginal.getValue() && !levelRenderState.entityRenderStates.isEmpty()) {
            var crystals = CrystalChamsRenderer.collectCrystals(Minecraft.getInstance(), enabled);
            if (!crystals.isEmpty()) {
                levelRenderState.entityRenderStates.removeIf(entityRenderState -> CrystalChamsRenderer.matchesVanillaState(entityRenderState, crystals));
            }
        }
        ChamsModule enabled2 = ChamsModule.getEnabled();
        if (enabled2 != null && !enabled2.keepsOriginalModel() && !levelRenderState.entityRenderStates.isEmpty()) {
            var targets = ChamsTargetSelector.collectTargets(Minecraft.getInstance(), enabled2);
            if (!targets.isEmpty()) {
                levelRenderState.entityRenderStates.removeIf(entityRenderState2 -> ChamsTargetSelector.matchingTarget(entityRenderState2, targets) != null);
            }
        }
    }

    @Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true)
    private void replaceVanillaBlockOutline(PoseStack pose, SubmitNodeCollector submitNodeCollector, LevelRenderState levelRenderState, CallbackInfo callback) {
        BlockOutlineModule enabled = BlockOutlineModule.getEnabled();
        if (enabled != null && enabled.usesShader()) {
            callback.cancel();
        }
    }
}
