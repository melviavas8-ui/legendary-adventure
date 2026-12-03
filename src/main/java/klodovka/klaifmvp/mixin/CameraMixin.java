package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.impl.combat.ElytraTargetModule;
import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import klodovka.klaifmvp.module.impl.player.FreeCamModule;
import klodovka.klaifmvp.module.impl.visual.AspectRatioModule;
import klodovka.klaifmvp.module.impl.visual.FreeLookModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.module.impl.visual.SmoothCameraModule;
import klodovka.klaifmvp.render.EntityRenderGeometry;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private boolean detached;

    @Shadow
    private Level level;

    @Shadow
    private float eyeHeight;

    @Shadow
    private float eyeHeightOld;

    @Unique
    private boolean daamky$smoothCameraInitialized;

    @Unique
    private Vec3 daamky$smoothCameraPosition;

    @Unique
    private float daamky$smoothCameraYaw;

    @Unique
    private float daamky$smoothCameraPitch;

    @ModifyArgs(method = "setupPerspective", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"))
    private void daamky$worldAspect(Args args) {
        args.set(3, AspectRatioModule.projectionWidth((Float) args.get(3), (Float) args.get(4)));
    }

    @ModifyArg(method = "createProjectionMatrixForCulling", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;perspective(FFFFZ)Lorg/joml/Matrix4f;"), index = 1)
    private float daamky$cullingAspect(float var1) {
        return AspectRatioModule.aspect(var1);
    }

    @Shadow
    protected abstract void setRotation(float var1, float var2);

    @Shadow
    protected abstract void setPosition(Vec3 vector);

    @Shadow
    protected abstract float getMaxZoom(float var1);

    @Shadow
    protected abstract void move(float var1, float var2, float var3);

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void daamky$skipCameraWithoutLevel(CameraRenderState cameraRenderState, DeltaTracker deltaTracker, CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        if (this.level == null || client.level == null || client.player == null) {
            callback.cancel();
        }
    }

    @Inject(method = "getCameraEntityPartialTicks", at = @At("HEAD"), cancellable = true)
    private void daamky$zeroPartialTicksWithoutCameraLevel(DeltaTracker deltaTracker, CallbackInfoReturnable<Float> callback) {
        if (this.level == null) {
            callback.setReturnValue(0.0F);
        }
    }

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void daamky$onGetMaxZoom(float var1, CallbackInfoReturnable<Float> callback) {
        if (daamky$ignoresBlockCollision()) {
            callback.setReturnValue(var1);
        }
    }

    @Unique
    private static boolean daamky$ignoresBlockCollision() {
        return RemovalsModule.shouldRemoveCameraClip() || FreeCamModule.isActive() || NoClipModule.isNoClipActive();
    }

    @Inject(method = "isDetached", at = @At("HEAD"), cancellable = true)
    private void daamky$isDetached(CallbackInfoReturnable<Boolean> callback) {
        if (FreeCamModule.isActive() || FreeLookModule.isActive()) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void onExtractRenderState(CameraRenderState cameraRenderState, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (RemovalsModule.shouldRemoveBadEffectsVisuals()) {
            cameraRenderState.entityRenderState.doesMobEffectBlockSky = false;
        }
        ElytraTargetModule elytraTargetModule = ElytraTargetModule.INSTANCE;
        boolean var5 = elytraTargetModule != null && 
            elytraTargetModule.isEnabled() && 
            Minecraft.getInstance().player != null && 
            Minecraft.getInstance().player.isFallFlying();
        if (FreeCamModule.isActive() || RemovalsModule.shouldRemoveCameraClip() || SmoothCameraModule.getEnabled() != null || var5) {
            cameraRenderState.smartCull = false;
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeHeight()F"))
    private float daamky$hideNoWebSneakEye(Entity entity) {
        return EntityRenderGeometry.eyeHeight(entity);
    }

    @Inject(method = "alignWithEntity", at = @At("HEAD"))
    private void onAlignWithEntity(float var1, CallbackInfo callback) {
        Camera camera = (Camera) (Object) (Object) this;
        Entity entity = camera.entity();
        if (entity != null) {
            RotationManager.applyRenderInterpolation();
            RotationManager.tickDisengage();
            if (!FreeLookModule.isActive()) {
                RotationManager.syncFreeLook(entity.getViewYRot(var1), entity.getViewXRot(var1));
            }
        }
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void daamky$smoothThirdPersonCamera(float var1, CallbackInfo callback) {
        Camera camera = (Camera) (Object) (Object) this;
        if (FreeCamModule.isActive()) {
            FreeCamModule freeCamModule = FreeCamModule.getInstance();
            if (freeCamModule != null) {
                this.setRotation(freeCamModule.getYaw(), freeCamModule.getPitch());
                this.setPosition(freeCamModule.getInterpolatedPos(var1));
                this.detached = true;
            }
            this.daamky$resetSmoothCamera();
        } else if (FreeLookModule.isActive()) {
            FreeLookModule freeLookModule = FreeLookModule.getInstance();
            Entity entity = camera.entity();
            if (freeLookModule != null && entity != null) {
                this.setPosition(entity.getPosition(var1).add(0.0, Mth.lerp(var1, this.eyeHeightOld, this.eyeHeight), 0.0));
                this.setRotation(freeLookModule.getYaw(), freeLookModule.getPitch());
                float maxZoom = this.getMaxZoom(4.0F);
                this.move(-maxZoom, 0.0F, 0.0F);
                this.detached = true;
                SmoothCameraModule enabled = SmoothCameraModule.getEnabled();
                if (enabled != null) {
                    Vec3 vector = enabled.teleportPosition(entity, camera.position());
                    if (vector != null) {
                        this.setPosition(vector);
                    }
                }
            }
            this.daamky$resetSmoothCamera();
        } else {
            SmoothCameraModule enabled2 = SmoothCameraModule.getEnabled();
            Minecraft client = Minecraft.getInstance();
            if (enabled2 != null && camera.entity() != null) {
                Vec3 daamky$smoothCameraPosition = camera.position();
                float daamky$smoothCameraYaw = camera.yRot();
                float daamky$smoothCameraPitch = camera.xRot();
                Vec3 daamky$smoothCameraPosition2 = enabled2.teleportPosition(camera.entity(), daamky$smoothCameraPosition);
                if (client.options.getCameraType().isFirstPerson() || !camera.isDetached()) {
                    this.daamky$resetSmoothCamera();
                    if (daamky$smoothCameraPosition2 != null) {
                        this.setPosition(daamky$smoothCameraPosition2);
                    }
                } else if (daamky$smoothCameraPosition2 != null) {
                    this.daamky$smoothCameraPosition = daamky$smoothCameraPosition2;
                    this.daamky$smoothCameraYaw = daamky$smoothCameraYaw;
                    this.daamky$smoothCameraPitch = daamky$smoothCameraPitch;
                    this.daamky$smoothCameraInitialized = true;
                    this.setPosition(daamky$smoothCameraPosition2);
                } else if (this.daamky$smoothCameraInitialized && this.daamky$smoothCameraPosition != null) {
                    float var10 = enabled2.smoothingFactor();
                    this.daamky$smoothCameraYaw = this.daamky$smoothCameraYaw + Mth.wrapDegrees(daamky$smoothCameraYaw - this.daamky$smoothCameraYaw) * var10;
                    this.daamky$smoothCameraPitch = this.daamky$smoothCameraPitch + (daamky$smoothCameraPitch - this.daamky$smoothCameraPitch) * var10;
                    Vec3 daamky$smoothCameraPosition3 = this.daamky$smoothCameraPosition.lerp(daamky$smoothCameraPosition, var10);
                    Vec3 vector2 = daamky$smoothCameraPosition3.subtract(daamky$smoothCameraPosition);
                    if (vector2.lengthSqr() > 64.0) {
                        daamky$smoothCameraPosition3 = daamky$smoothCameraPosition.add(vector2.normalize().scale(8.0));
                    }
                    if (!daamky$ignoresBlockCollision() && client.level != null && camera.entity() != null) {
                        BlockHitResult blockHitResult = client.level.clip(new ClipContext(
                            daamky$smoothCameraPosition, 
                            daamky$smoothCameraPosition3, 
                            Block.VISUAL, 
                            Fluid.NONE, 
                            camera.entity()));
                        if (blockHitResult.getType() != Type.MISS) {
                            Vec3 vector3 = daamky$smoothCameraPosition.subtract(blockHitResult.getLocation());
                            daamky$smoothCameraPosition3 = vector3.lengthSqr() > 0.0 ? blockHitResult.getLocation()
                                .add(vector3.normalize()
                                .scale(0.15)) : daamky$smoothCameraPosition;
                        }
                    }
                    this.daamky$smoothCameraPosition = daamky$smoothCameraPosition3;
                    this.setRotation(this.daamky$smoothCameraYaw, this.daamky$smoothCameraPitch);
                    this.setPosition(this.daamky$smoothCameraPosition);
                } else {
                    this.daamky$smoothCameraPosition = daamky$smoothCameraPosition;
                    this.daamky$smoothCameraYaw = daamky$smoothCameraYaw;
                    this.daamky$smoothCameraPitch = daamky$smoothCameraPitch;
                    this.daamky$smoothCameraInitialized = true;
                }
            } else {
                this.daamky$resetSmoothCamera();
            }
        }
    }

    @Unique
    private void daamky$resetSmoothCamera() {
        this.daamky$smoothCameraInitialized = false;
        this.daamky$smoothCameraPosition = null;
    }
}
