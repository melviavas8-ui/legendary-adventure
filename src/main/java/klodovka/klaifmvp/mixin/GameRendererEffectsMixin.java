package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.List;
import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.EventPool;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.lifecycle.ResourceTransition;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.AspectRatioModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.module.impl.visual.ShaderHandsModule;
import klodovka.klaifmvp.optimization.FrameActivation;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.gui.BackdropBlur;
import klodovka.klaifmvp.render.hands.ArmEffectsRenderer;
import klodovka.klaifmvp.render.world.WorldEffectRegistry;
import klodovka.klaifmvp.render.world.WorldRenderContext;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(GameRenderer.class)
public abstract class GameRendererEffectsMixin {

    private static ArmEffectsRenderer shaderHandsRenderer;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private boolean daamky$worldFrameSkipped;

    @ModifyArg(method = "render3dHud", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lnet/minecraft/client/renderer/Projection;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
    private Projection daamky$editorProjection(Projection projection) {
        HandsEditorScreen.beginHands(projection);
        return projection;
    }

    @WrapOperation(method = "update", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0))
    private boolean daamky$onlyRequestInstalledFrameEffect(List<Object> list, Object var2, Operation<Boolean> operation) {
        return var2 instanceof Identifier identifier && 
            identifier.getNamespace()
            .equals("minecraft") && 
            identifier.getPath()
            .equals("end_of_frame") && 
            this.minecraft.getResourceManager()
            .getResource(identifier.withPath("post_effect/end_of_frame.json"))
            .isEmpty() ? false : (Boolean) operation.call(new Object[] { list, var2 });
    }

    @ModifyArgs(method = "render3dHud", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"))
    private void daamky$handAspect(Args args) {
        args.set(3, AspectRatioModule.projectionWidth((Float) args.get(3), (Float) args.get(4)));
    }

    @WrapOperation(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extract(Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/Camera;F)V"))
    private void daamky$skipLevelExtractWithoutWorld(
        LevelExtractor levelExtractor, 
        DeltaTracker deltaTracker, 
        Camera camera, 
        float var4, 
        Operation<Void> operation) {
        this.daamky$worldFrameSkipped = BotManager.INSTANCE.suppressWorldRender() || 
            ResourceTransition.INSTANCE.isTransitioning() || 
            this.minecraft.level == null;
        if (!this.daamky$worldFrameSkipped) {
            operation.call(new Object[] { levelExtractor, deltaTracker, camera, var4 });
        }
    }

    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true)
    private void daamky$skipWorldRenderDuringTransition(CallbackInfo callback) {
        if (this.daamky$worldFrameSkipped || BotManager.INSTANCE.suppressWorldRender()) {
            callback.cancel();
        }
    }

    @Inject(method = { "resetData", "onResourceManagerReload", "close" }, at = @At("HEAD"))
    private void daamky$releaseWorldResources(CallbackInfo callback) {
        try {
            FrameActivation.clear();
        } catch (LinkageError failure) {
            daamky$reportCleanupFailure("optimization caches", failure);
        }
        try {
            WorldEffectRegistry.release();
        } catch (LinkageError failure2) {
            daamky$reportCleanupFailure("world effects", failure2);
        }
        try {
            BackdropBlur.release();
        } catch (LinkageError failure3) {
            daamky$reportCleanupFailure("GUI backdrop", failure3);
        }
        daamky$releaseShaderHands();
    }

    @Unique
    private static void daamky$releaseShaderHands() {
        ArmEffectsRenderer armEffectsRenderer = shaderHandsRenderer;
        shaderHandsRenderer = null;
        if (armEffectsRenderer != null) {
            try {
                armEffectsRenderer.release();
            } catch (LinkageError failure) {
                daamky$reportCleanupFailure("shader hands", failure);
            }
        }
    }

    @Unique
    private static void daamky$reportCleanupFailure(String var0, LinkageError failure) {
        LoggerFactory.getLogger(GameRenderer.class)
            .error("Could not release Daamky {}; continuing vanilla resource cleanup", var0, failure);
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V", shift = Shift.AFTER))
    private void renderWorldEffectsAfterComposite(CallbackInfo callback) {
        if (!ResourceTransition.INSTANCE.isTransitioning()) {
            LevelRenderState levelRenderState = ((GameRenderer) (Object) (Object) this).gameRenderState().levelRenderState;
            WorldEffectRegistry.render(new WorldRenderContext(levelRenderState, levelRenderState.cameraRenderState, levelRenderState.worldPartialTicks));
        }
    }

    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
    private Matrix4f captureLevelProjection(Matrix4f matrix) {
        WorldProjection.captureLevelProjection(matrix);
        return matrix;
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void onBobHurt(CameraRenderState cameraRenderState, PoseStack pose, CallbackInfo callback) {
        if (RemovalsModule.shouldRemoveShaking()) {
            callback.cancel();
        }
    }

    @WrapOperation(method = "render3dHud", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V"))
    private void renderShaderHands(
        GameRenderer gameRenderer, 
        CameraRenderState cameraRenderState, 
        PlayerRenderState playerRenderState, 
        GpuTextureView gpuTextureView, 
        Operation<Void> operation) {
        if (ResourceTransition.INSTANCE.isTransitioning()) {
            operation.call(new Object[] { gameRenderer, cameraRenderState, playerRenderState, gpuTextureView });
        } else {
            ShaderHandsModule enabled = ModuleManager.INSTANCE.getEnabled(ShaderHandsModule.class);
            if (HandsEditorScreen.active()) {
                enabled = HandsEditorScreen.outlineStyle();
            }
            if (enabled == null) {
                daamky$releaseShaderHands();
                operation.call(new Object[] { gameRenderer, cameraRenderState, playerRenderState, gpuTextureView });
            } else {
                if (shaderHandsRenderer == null) {
                    shaderHandsRenderer = new ArmEffectsRenderer();
                }
                shaderHandsRenderer.render(enabled, gpuTextureView, () -> operation.call(new Object[] { gameRenderer, cameraRenderState, playerRenderState, gpuTextureView }));
            }
        }
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void onRender3D(CallbackInfo callback) {
        if (!HandsEditorScreen.active()) {
            if (EventBus.hasListeners(Render3DEvent.class)) {
                DeltaTracker deltaTracker = this.minecraft.getDeltaTracker();
                RenderContext.enter3D((GameRenderer) (Object) (Object) this, deltaTracker);
                try {
                    EventBus.call(EventPool.RENDER_3D.set(this.minecraft, (GameRenderer) (Object) (Object) this, deltaTracker));
                } finally {
                    RenderContext.exit3D();
                }
            }
        }
    }
}
