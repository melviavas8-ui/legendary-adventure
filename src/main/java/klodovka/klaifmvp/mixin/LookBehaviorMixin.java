package klodovka.klaifmvp.mixin;

import baritone.api.event.events.PlayerUpdateEvent;
import baritone.api.event.events.type.EventState;
import baritone.api.utils.Rotation;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "baritone.behavior.LookBehavior", remap = false)
public abstract class LookBehaviorMixin {

    @Unique
    private boolean daamky$requested;

    @Unique
    private boolean daamky$ownsLook;

    @Unique
    private float daamky$yaw;

    @Unique
    private float daamky$pitch;

    @Unique
    private float daamky$previousYaw;

    @Unique
    private float daamky$previousPitch;

    @Inject(method = "updateTarget", at = @At("TAIL"), remap = false)
    private void daamky$request(Rotation rotation, boolean var2, CallbackInfo callback) {
        this.daamky$requested = true;
    }

    @Inject(method = "onPlayerUpdate", at = @At("HEAD"), remap = false)
    private void daamky$begin(PlayerUpdateEvent event, CallbackInfo callback) {
        if (event.getState() == EventState.PRE) {
            if (!this.daamky$requested) {
                if (this.daamky$ownsLook && this.daamky$stillOwns()) {
                    RotationManager.clearToFreeLook();
                }
                this.daamky$ownsLook = false;
            } else if (Minecraft.getInstance().player != null && !RotationManager.isClientOnly()) {
                if (!RotationManager.isActive() || this.daamky$ownsLook) {
                    RotationManager.setActive(true);
                    this.daamky$ownsLook = true;
                    this.daamky$previousYaw = RotationManager.getServerYaw();
                    this.daamky$previousPitch = RotationManager.getServerPitch();
                }
            }
        }
    }

    @Inject(method = "onPlayerUpdate", at = @At("TAIL"), remap = false)
    private void daamky$keepModelLook(PlayerUpdateEvent event, CallbackInfo callback) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            this.daamky$ownsLook = this.daamky$requested = false;
        } else {
            if (this.daamky$ownsLook) {
                if (event.getState() == EventState.PRE) {
                    this.daamky$yaw = player.getYRot();
                    this.daamky$pitch = player.getXRot();
                    player.setYRot(this.daamky$previousYaw);
                    player.setXRot(this.daamky$previousPitch);
                    RotationManager.apply(Mth.wrapDegrees(this.daamky$yaw - RotationManager.getServerYaw()), this.daamky$pitch - RotationManager.getServerPitch());
                } else if (this.daamky$stillOwns()) {
                    player.setYRot(this.daamky$yaw);
                    player.setXRot(this.daamky$pitch);
                    player.yHeadRot = this.daamky$yaw;
                    player.yBodyRot = this.daamky$yaw;
                }
            }
            if (event.getState() == EventState.POST) {
                this.daamky$requested = false;
            }
        }
    }

    @Unique
    private boolean daamky$stillOwns() {
        return RotationManager.isActive() && 
            Math.abs(Mth.wrapDegrees(RotationManager.getServerYaw() - this.daamky$yaw)) < 0.001F && 
            Math.abs(RotationManager.getServerPitch() - this.daamky$pitch) < 0.001F;
    }
}
