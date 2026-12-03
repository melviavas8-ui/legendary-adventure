package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.SwingAnimationModule;
import klodovka.klaifmvp.module.impl.visual.ViewModelModule;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 1100)
public abstract class FirstPersonHandOffsetsMixin {

    @Unique
    private boolean daamky$mainOffsetPushed;

    @Unique
    private boolean daamky$offOffsetPushed;

    private static final String HAND_CALL = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V";

    @Inject(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V", ordinal = 0))
    private void pushMainHandOffset(
        float var1, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        PlayerRenderState playerRenderState, 
        FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, 
        CallbackInfo callback) {
        this.daamky$mainOffsetPushed = pushOffset(pose, mainArm(playerRenderState));
    }

    @Inject(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V", ordinal = 0, shift = Shift.AFTER))
    private void popMainHandOffset(
        float var1, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        PlayerRenderState playerRenderState, 
        FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, 
        CallbackInfo callback) {
        if (this.daamky$mainOffsetPushed) {
            this.daamky$mainOffsetPushed = false;
            pose.popPose();
            HandsEditorScreen.drawingArm = null;
        }
    }

    @Inject(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V", ordinal = 1))
    private void pushOffHandOffset(
        float var1, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        PlayerRenderState playerRenderState, 
        FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, 
        CallbackInfo callback) {
        HumanoidArm humanoidArm = mainArm(playerRenderState);
        this.daamky$offOffsetPushed = pushOffset(pose, humanoidArm == null ? null : humanoidArm.getOpposite());
    }

    @Inject(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V", ordinal = 1, shift = Shift.AFTER))
    private void popOffHandOffset(
        float var1, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        PlayerRenderState playerRenderState, 
        FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, 
        CallbackInfo callback) {
        if (this.daamky$offOffsetPushed) {
            this.daamky$offOffsetPushed = false;
            pose.popPose();
            HandsEditorScreen.drawingArm = null;
        }
    }

    private static boolean pushOffset(PoseStack pose, HumanoidArm drawingArm) {
        if (drawingArm != null && SwingAnimationModule.isHoldMyItemsActive()) {
            ViewModelModule enabled = ModuleManager.INSTANCE.getEnabled(ViewModelModule.class);
            if (HandsEditorScreen.active()) {
                enabled = ModuleManager.INSTANCE.getFeature(ViewModelModule.class);
            }
            if (enabled == null) {
                return false;
            } else {
                pose.pushPose();
                if (HandsEditorScreen.active()) {
                    HandsEditorScreen.drawingArm = drawingArm;
                    HandsEditorScreen.dragAxes(pose, drawingArm);
                }
                pose.translate(enabled.offsetX(drawingArm), enabled.offsetY(drawingArm), enabled.offsetZ(drawingArm));
                return true;
            }
        } else {
            return false;
        }
    }

    private static HumanoidArm mainArm(PlayerRenderState playerRenderState) {
        AvatarRenderState avatarRenderState = playerRenderState.avatarRenderState;
        return avatarRenderState == null ? null : avatarRenderState.mainArm;
    }
}
