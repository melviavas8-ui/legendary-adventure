package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.combat.MaceHelperModule;
import klodovka.klaifmvp.module.impl.visual.SwingAnimationModule;
import klodovka.klaifmvp.module.impl.visual.ViewModelModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private float capturedSwingProgress;

    @WrapMethod(method = "submitArmWithItem")
    private void daamky$editorHand(
        PlayerRenderState playerRenderState, 
        FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, 
        float var3, 
        float var4, 
        InteractionHand interactionHand, 
        float var6, 
        ItemStack stack, 
        float var8, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var11, 
        Operation<Void> operation) {
        if (HandsEditorScreen.active() && playerRenderState.avatarRenderState != null) {
            AvatarRenderState avatarRenderState = playerRenderState.avatarRenderState;
            boolean isUsingItem = avatarRenderState.isUsingItem;
            avatarRenderState.isUsingItem = false;
            HandsEditorScreen.drawingArm = interactionHand == InteractionHand.MAIN_HAND ? avatarRenderState.mainArm : avatarRenderState.mainArm.getOpposite();
            try {
                operation.call(new Object[] { 
                    playerRenderState, firstPersonHandsAndItemsRenderState, var3, var4, interactionHand, 0.0F, stack, 0.0F, 
                    pose, submitNodeCollector, var11 });
            } finally {
                avatarRenderState.isUsingItem = isUsingItem;
                HandsEditorScreen.drawingArm = null;
            }
        } else {
            operation.call(new Object[] { 
                playerRenderState, firstPersonHandsAndItemsRenderState, var3, var4, interactionHand, var6, stack, var8, 
                pose, submitNodeCollector, var11 });
        }
    }

    @Shadow
    private void applyItemArmTransform(PoseStack pose, HumanoidArm humanoidArm, float var3) {
        throw new AssertionError();
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = Shift.AFTER))
    private void applyViewModelOffset(
        PlayerRenderState playerRenderState, 
        FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, 
        float var3, 
        float var4, 
        InteractionHand interactionHand, 
        float capturedSwingProgress, 
        ItemStack stack, 
        float var8, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var11, 
        CallbackInfo callback) {
        this.capturedSwingProgress = capturedSwingProgress;
        AvatarRenderState avatarRenderState = playerRenderState.avatarRenderState;
        if (avatarRenderState != null) {
            ViewModelModule enabled = ModuleManager.INSTANCE.getEnabled(ViewModelModule.class);
            if (HandsEditorScreen.active()) {
                enabled = ModuleManager.INSTANCE.getFeature(ViewModelModule.class);
            }
            if (enabled != null && 
                !stack.isEmpty() && 
                (!avatarRenderState.isUsingItem || 
                avatarRenderState.useItemHand != interactionHand)) {
                HumanoidArm humanoidArm = interactionHand == InteractionHand.MAIN_HAND ? avatarRenderState.mainArm : avatarRenderState.mainArm.getOpposite();
                HandsEditorScreen.dragAxes(pose, humanoidArm);
                pose.translate(enabled.offsetX(humanoidArm), enabled.offsetY(humanoidArm), enabled.offsetZ(humanoidArm));
            }
        }
    }

    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
    private void customSwingArm(float var1, PoseStack pose, int var3, HumanoidArm humanoidArm, CallbackInfo callback) {
        SwingAnimationModule enabled = ModuleManager.INSTANCE.getEnabled(SwingAnimationModule.class);
        if (enabled != null && this.minecraft.player != null && humanoidArm == this.minecraft.player.getMainArm()) {
            if (!enabled.mode.is("Mode 8")) {
                if (!enabled.onlyAura.getValue() || HandsEditorScreen.active() || AuraModule.target != null) {
                    if (HandsEditorScreen.active() || 
                        !SwingAnimationModule.keepVanillaRangedPose(this.minecraft.player, this.minecraft.player.getMainHandItem())) {
                        callback.cancel();
                    }
                }
            }
        }
    }

    private static void applyMode6(PoseStack pose, float var1, float var2, float var3) {
        float var4 = Mth.sin(var1 * var1 * (float) Math.PI);
        pose.mulPose(new Matrix4f().rotate(Axis.YP.rotationDegrees(var3 * (45.0F + var4 * -20.0F))));
        float var5 = Mth.sin(Mth.sqrt(var1) * (float) Math.PI);
        pose.mulPose(new Matrix4f().rotate(Axis.ZP.rotationDegrees(var3 * var5 * -20.0F)));
        pose.mulPose(new Matrix4f().rotate(Axis.XP.rotationDegrees(var5 * -var2 * 10.0F)));
        pose.mulPose(new Matrix4f().rotate(Axis.YP.rotationDegrees(var3 * -45.0F)));
    }

    @Redirect(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V"))
    private void applyOriginalSwingHeight(FirstPersonHandsAndItemsRenderer firstPersonHandsAndItemsRenderer, PoseStack pose, HumanoidArm humanoidArm, float var4) {
        SwingAnimationModule enabled = ModuleManager.INSTANCE.getEnabled(SwingAnimationModule.class);
        if (enabled == null || 
            enabled.mode.is("Mode 8") || 
            this.minecraft.player == null || 
            humanoidArm != this.minecraft.player.getMainArm()) {
            this.applyItemArmTransform(pose, humanoidArm, var4);
        } else if (enabled.onlyAura.getValue() && !HandsEditorScreen.active() && AuraModule.target == null) {
            this.applyItemArmTransform(pose, humanoidArm, var4);
        } else if (!HandsEditorScreen.active() && 
            this.minecraft.player != null && 
            SwingAnimationModule.keepVanillaRangedPose(this.minecraft.player, this.minecraft.player.getMainHandItem())) {
            this.applyItemArmTransform(pose, humanoidArm, var4);
        } else {
            float var6 = humanoidArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            float var7 = enabled.swingDown.getValue().floatValue();
            pose.translate(var6 * 0.56F, -0.52F - var4 * var7, -0.72F);
            float var8 = this.capturedSwingProgress;
            float var9 = Mth.sin(Mth.sqrt(var8) * (float) Math.PI);
            float var10 = enabled.swipePower.getValue().floatValue();
            float var11 = enabled.angle.getValue().floatValue();
            boolean var12 = this.minecraft.player.getMainArm() == HumanoidArm.LEFT;
            String var13 = enabled.mode.getValue();
            switch(var13) {
                case "Mode 1":
                    float var15 = Mth.sqrt(var8);
                    pose.rotateDegrees(Axis.YP, var6 * (45.0F + Mth.sin(var8 * var8 * (float) Math.PI) / 4.0F * -20.0F));
                    pose.rotateDegrees(Axis.ZP, var6 * Mth.sin(var15 * (float) Math.PI) * -20.0F);
                    pose.rotateDegrees(Axis.XP, Mth.sin(var15 * (float) Math.PI) * -var10 * 10.0F);
                    pose.rotateDegrees(Axis.YP, var6 * -45.0F);
                    break;
                case "Mode 2":
                    pose.translate(0.0F, 0.15F, -0.3F);
                    pose.rotateDegrees(Axis.YP, var12 ? -90.0F : 90.0F);
                    pose.rotateDegrees(Axis.ZP, var12 ? 60.0F : -60.0F);
                    pose.rotateDegrees(Axis.XP, -var11 - var10 * 10.0F * var9);
                    break;
                case "Mode 3":
                    pose.rotateDegrees(Axis.XP, var8 * (float) Math.PI - var10 * 10.0F * var9);
                    break;
                case "Mode 4":
                    pose.translate(0.0F, 0.15F, -0.3F);
                    pose.rotateDegrees(Axis.YP, var12 ? -70.0F : 70.0F);
                    pose.rotateDegrees(Axis.ZP, var12 ? 30.0F : -30.0F);
                    pose.rotateDegrees(Axis.XP, -var11 - var10 * 10.0F * var9);
                    break;
                case "Mode 5":
                    pose.rotateDegrees(Axis.YP, var6 * 45.0F);
                    pose.rotateDegrees(Axis.XP, var9 * -20.0F);
                    pose.rotateDegrees(Axis.ZP, var6 * var9 * -20.0F);
                    pose.rotateDegrees(Axis.XP, var9 * -80.0F);
                    pose.translate(var6 * 0.4F, 0.2F, 0.2F);
                    pose.translate(var6 * -0.5F, 0.08F, 0.0F);
                    pose.rotateDegrees(Axis.YP, var6 * 20.0F);
                    pose.rotateDegrees(Axis.XP, -80.0F);
                    pose.rotateDegrees(Axis.YP, var6 * 20.0F);
                    break;
                case "Mode 6":
                    applyMode6(pose, var8, var10, var6);
                    break;
                case "Mode 7":
                    pose.translate(0.4F, 0.0F, -0.5F);
                    pose.rotateDegrees(Axis.XP, var9 * -(var10 * 5.0F) - 5.0F);
                    pose.rotateDegrees(Axis.YP, 90.0F);
                    pose.rotateDegrees(Axis.ZP, -60.0F);
                    pose.rotateDegrees(Axis.YN, -var10 * 2.0F * var9);
                    pose.rotateDegrees(Axis.XP, -40.0F + var10 * 2.0F * var9);
                    applyMode6(pose, var8, var10, var6);
            }
        }
    }

    @ModifyExpressionValue(method = "submitHandsWithItems", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;xRot:F"))
    private float useFreeLookPitch(float var1) {
        LocalPlayer player = this.minecraft.player;
        if (player == null) {
            return var1;
        } else {
            MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
            if (enabled != null) {
                float var4 = enabled.windChargeCameraPitch(player);
                if (Float.isFinite(var4)) {
                    return var4;
                }
            }
            if (RotationManager.isActive()) {
                AuraModule enabled2 = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                return enabled2 != null && enabled2.clientLook.getValue() ? var1 : RotationManager.getFreePitch();
            } else {
                return var1;
            }
        }
    }

    @ModifyExpressionValue(method = "submitHandsWithItems", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;viewXRot:F"))
    private float useCameraPitch(float var1) {
        return this.minecraft.gameRenderer.mainCamera().xRot();
    }

    @ModifyExpressionValue(method = "submitHandsWithItems", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;viewYRot:F"))
    private float useCameraYaw(float var1) {
        return this.minecraft.gameRenderer.mainCamera().yRot();
    }
}
