package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.TargetTimers;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.EventPool;
import klodovka.klaifmvp.event.player.PlayerJumpEvent;
import klodovka.klaifmvp.event.player.PlayerTravelEvent;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.misc.NoFallModule;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.module.impl.visual.SwingAnimationModule;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMovementMixin {

    @ModifyVariable(method = "setSprinting", at = @At("HEAD"), argsOnly = true)
    private boolean daamky$holdSprintReset(boolean var1) {
        return var1 && 
            (!(((Object) this) instanceof LocalPlayer) || 
            !AuraModule.isSprintResetPending() && 
            !GuiMoveModule.shouldStopMovement());
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void daamky$onTravel(Vec3 vector, CallbackInfo callback) {
        if ((Object) (Object) this == MinecraftAccess.mc.player && EventBus.hasListeners(PlayerTravelEvent.class)) {
            PlayerTravelEvent event = new PlayerTravelEvent((LivingEntity) (Object) (Object) this);
            EventBus.call(event);
            if (event.isCancelled()) {
                callback.cancel();
            }
        }
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void onPlayerJump(CallbackInfo callback) {
        LocalPlayer player = MinecraftAccess.mc.player;
        if (player != null && (Object) (Object) this == player && NoFallModule.shouldBlockJump(player)) {
            callback.cancel();
        } else {
            if (player != null && (Object) (Object) this == player && EventBus.hasListeners(PlayerJumpEvent.class)) {
                EventBus.call(EventPool.PLAYER_JUMP.set(player, player.position()));
            }
        }
    }

    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void daamky$correctClientOnlySprintJump(CallbackInfo callback) {
        if (((Object) this) instanceof LocalPlayer player && RotationManager.isClientOnly() && player.isSprinting()) {
            float var3 = player.getYRot() * (float) (Math.PI / 180.0);
            float var4 = RotationManager.getFreeYaw() * (float) (Math.PI / 180.0);
            double var5 = (Math.sin(var3) - Math.sin(var4)) * 0.2;
            double var7 = (Math.cos(var4) - Math.cos(var3)) * 0.2;
            player.addDeltaMovement(new Vec3(var5, 0.0, var7));
        }
    }

    @Inject(method = "getEffectBlendFactor", at = @At("HEAD"), cancellable = true)
    private void onGetEffectBlendFactor(Holder<MobEffect> holder, float var2, CallbackInfoReturnable<Float> callback) {
        if ((Object) (Object) this == MinecraftAccess.mc.player && RemovalsModule.shouldRemoveBadEffectsVisuals()) {
            callback.setReturnValue(0.0F);
        }
    }

    @Inject(method = "swing", at = @At("HEAD"))
    private void daamky$onSwing(InteractionHand interactionHand, SwingAnimation swingAnimation, boolean var3, CallbackInfoReturnable<Boolean> callback) {
        TargetTimers.reset((LivingEntity) (Object) (Object) this);
    }

    @ModifyVariable(method = "swing", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private SwingAnimation customSwingDuration(SwingAnimation swingAnimation, InteractionHand interactionHand) {
        if ((Object) (Object) this == MinecraftAccess.mc.player && interactionHand == InteractionHand.MAIN_HAND) {
            SwingAnimationModule enabled = ModuleManager.INSTANCE.getEnabled(SwingAnimationModule.class);
            if (enabled == null) {
                return swingAnimation;
            } else {
                LocalPlayer player = MinecraftAccess.mc.player;
                return player != null && 
                    SwingAnimationModule.keepVanillaRangedPose(player, player.getMainHandItem()) ? swingAnimation : new SwingAnimation(swingAnimation.type(), enabled.swingDurationTicks());
            }
        } else {
            return swingAnimation;
        }
    }
}
