package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.combat.MovementHistory;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.EventPool;
import klodovka.klaifmvp.event.player.PlayerMotionAppliedEvent;
import klodovka.klaifmvp.event.player.PlayerMotionEvent;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent.Phase;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.combat.NoEntityTraceModule;
import klodovka.klaifmvp.module.impl.combat.NoFriendDamageModule;
import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import klodovka.klaifmvp.module.impl.movement.NoSlowModule;
import klodovka.klaifmvp.module.impl.player.NoPushModule;
import klodovka.klaifmvp.module.impl.visual.ParticlesModule;
import klodovka.klaifmvp.movement.NoClipState;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerEventsMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @ModifyExpressionValue(method = "modifyInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;itemUseSpeedMultiplier()F"))
    private float daamky$noSlowItemUse(float var1) {
        LocalPlayer player = (LocalPlayer) (Object) (Object) this;
        return NoSlowModule.shouldRemoveSlowdown(player) ? 1.0F : var1;
    }

    @Inject(method = "raycastHitResult", at = @At("HEAD"), cancellable = true)
    private void daamky$ignoreEntityTrace(float var1, Entity entity, CallbackInfoReturnable<HitResult> callback) {
        if ((Object) (Object) this == this.minecraft.player && 
            this.minecraft.level != null && 
            entity != null && 
            NoEntityTraceModule.shouldIgnoreEntityTrace()) {
            LocalPlayer player = (LocalPlayer) (Object) (Object) this;
            callback.setReturnValue(entity.pick(player.blockInteractionRange(), var1, false));
        }
    }

    @Inject(method = "raycastHitResult", at = @At("RETURN"), cancellable = true)
    private void daamky$missFriends(float var1, Entity entity, CallbackInfoReturnable<HitResult> callback) {
        if ((Object) (Object) this == this.minecraft.player && 
            this.minecraft.level != null && 
            entity != null && 
            callback.getReturnValue() instanceof EntityHitResult entityHitResult && 
            NoFriendDamageModule.shouldBlock(entityHitResult.getEntity())) {
            LocalPlayer player = (LocalPlayer) (Object) (Object) this;
            callback.setReturnValue(entity.pick(player.blockInteractionRange(), var1, false));
        }
    }

    @Inject(method = "canStartSprinting", at = @At("HEAD"), cancellable = true)
    private void daamky$holdSprintReset(CallbackInfoReturnable<Boolean> callback) {
        if (AuraModule.isSprintResetPending()) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "crit", at = @At("HEAD"))
    private void daamky$criticalHitParticles(Entity entity, CallbackInfo callback) {
        ParticlesModule enabled = ParticlesModule.getEnabled();
        if (enabled != null) {
            enabled.criticalHit(entity);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTickPre(CallbackInfo callback) {
        if (EventBus.hasListeners(PlayerTickEvent.class)) {
            EventBus.call(EventPool.PLAYER_TICK.set((LocalPlayer) (Object) (Object) this, Phase.PRE));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTickPost(CallbackInfo callback) {
        if (!BotManager.INSTANCE.background()) {
            LocalPlayer player = (LocalPlayer) (Object) (Object) this;
            MovementHistory.record(player);
            if (EventBus.hasListeners(PlayerTickEvent.class)) {
                EventBus.call(EventPool.PLAYER_TICK.set(player, Phase.POST));
            }
        }
    }

    @Inject(method = "sendChanges", at = @At("RETURN"))
    private void daamky$playerSyncPost(CallbackInfo callback) {
        if (!BotManager.INSTANCE.background()) {
            EventBus.call(EventPool.PLAYER_SYNC_POST.set((LocalPlayer) (Object) (Object) this));
        }
    }

    @Inject(method = "moveTowardsClosestSpace(DD)V", at = @At("HEAD"), cancellable = true)
    private void cancelClosestSpacePush(double var1, double var3, CallbackInfo callback) {
        if (NoPushModule.shouldCancelClosestSpacePush((LocalPlayer) (Object) (Object) this) || 
            NoClipState.isActive((LocalPlayer) (Object) (Object) this) || 
            NoClipModule.isNoClipActive()) {
            callback.cancel();
        }
    }

    @Redirect(method = "applyInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getXRot()F"))
    private float useCameraPitchForHandBob(LocalPlayer player) {
        return this.minecraft.options.getCameraType().isFirstPerson() ? this.minecraft.gameRenderer.mainCamera().xRot() : player.getXRot();
    }

    @Redirect(method = "applyInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"))
    private float useCameraYawForHandBob(LocalPlayer player) {
        return this.minecraft.options.getCameraType().isFirstPerson() ? this.minecraft.gameRenderer.mainCamera().yRot() : player.getYRot();
    }

    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void daamky$motion(CallbackInfo callback) {
        LocalPlayer player = (LocalPlayer) (Object) (Object) this;
        PlayerMotionEvent event = new PlayerMotionEvent(
            player.getX(), 
            player.getY(), 
            player.getZ(), 
            player.getYRot(), 
            player.getXRot(), 
            player.onGround(), 
            player.isShiftKeyDown(), 
            player.isSprinting());
        EventBus.call(event);
        if (event.isCancelled()) {
            callback.cancel();
            EventBus.call(new PlayerPositionSentEvent(false));
        } else {
            player.setPos(event.getX(), event.getY(), event.getZ());
            player.setYRot(event.getYaw());
            player.setXRot(event.getPitch());
            player.setOnGround(event.isOnGround());
            EventBus.call(new PlayerMotionAppliedEvent());
        }
    }

    @Inject(method = "sendPosition", at = @At("RETURN"))
    private void daamky$postUpdate(CallbackInfo callback) {
        EventBus.call(new PlayerPositionSentEvent(true));
    }

    @Redirect(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"))
    private float daamky$networkSafeYaw(LocalPlayer player) {
        if (BotManager.INSTANCE.background()) {
            return player.getYRot();
        } else if (RotationManager.isClientOnly()) {
            return RotationManager.getFreeYaw();
        } else {
            float networkYaw = NoClipModule.getNetworkYaw(player);
            return Float.isFinite(networkYaw) ? networkYaw : player.getYRot();
        }
    }

    @Redirect(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getXRot()F"))
    private float daamky$networkSafePitch(LocalPlayer player) {
        if (BotManager.INSTANCE.background()) {
            return player.getXRot();
        } else {
            return RotationManager.isClientOnly() ? RotationManager.getFreePitch() : player.getXRot();
        }
    }

    @Redirect(method = "isHorizontalCollisionMinor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"))
    private float daamky$clientOnlyCollisionYaw(LocalPlayer player) {
        if (RotationManager.isClientOnly()) {
            return RotationManager.getFreeYaw();
        } else {
            float networkYaw = NoClipModule.getNetworkYaw(player);
            return Float.isFinite(networkYaw) ? networkYaw : player.getYRot();
        }
    }

    @Inject(method = "getViewYRot", at = @At("HEAD"), cancellable = true)
    private void onGetViewYRot(float var1, CallbackInfoReturnable<Float> callback) {
        if (RotationManager.isActive()) {
            AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
            if (enabled != null && enabled.clientLook.getValue() && enabled.getTarget() != null) {
                LivingEntity target = enabled.getTarget();
                LocalPlayer player = (LocalPlayer) (Object) (Object) this;
                Vec3 eyePosition = player.getEyePosition(var1);
                Vec3 vector = target.getPosition(var1).add(0.0, target.getBbHeight() * 0.5, 0.0);
                float var8 = (float) Math.toDegrees(Math.atan2(-(vector.x - eyePosition.x), vector.z - eyePosition.z));
                if (!enabled.componentMode.is("Плавный") && !enabled.componentMode.is("HVH")) {
                    Vec3 eyePosition2 = player.getEyePosition(1.0F);
                    Vec3 vector2 = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                    float var11 = (float) Math.toDegrees(Math.atan2(-(vector2.x - eyePosition2.x), vector2.z - eyePosition2.z));
                    Vec3 vector3 = new Vec3(player.xo, player.yo + player.getEyeHeight(), player.zo);
                    Vec3 vector4 = new Vec3(target.xo, target.yo + target.getBbHeight() * 0.5, target.zo);
                    float var14 = (float) Math.toDegrees(Math.atan2(-(vector4.x - vector3.x), vector4.z - vector3.z));
                    float var15 = Mth.wrapDegrees(player.yRotO - var14);
                    float var16 = Mth.wrapDegrees(player.getYRot() - var11);
                    float var17 = Mth.lerp(var1, var15, var16);
                    callback.setReturnValue(var8 + var17);
                    return;
                }
                callback.setReturnValue(var8);
                return;
            }
            callback.setReturnValue(RotationManager.getFreeYaw());
        }
    }
}
