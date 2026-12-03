package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.movement.NoClipState;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.component.DataComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {

    @Inject(method = "submit(FLnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;Z)V", at = @At("HEAD"), cancellable = true)
    private void daamky$stripOverlays(
        float var1, 
        SubmitNodeCollector submitNodeCollector, 
        PlayerRenderState playerRenderState, 
        CameraRenderState cameraRenderState, 
        boolean var5, 
        CallbackInfo callback) {
        if (HandsEditorScreen.active()) {
            callback.cancel();
        } else {
            try {
                LocalPlayer player = Minecraft.getInstance().player;
                boolean var8 = player != null && NoClipState.isActive(player);
                if (var8 || RemovalsModule.shouldRemoveCameraClip() || RemovalsModule.shouldRemoveBlocksOverlay()) {
                    playerRenderState.blockOverlay = null;
                }
            } catch (Throwable failure) {
            }
            try {
                if (RemovalsModule.shouldRemoveTotemOverlay() && 
                    playerRenderState.itemActivation != null && 
                    playerRenderState.itemActivation.item != null && 
                    playerRenderState.itemActivation.item.has(DataComponents.DEATH_PROTECTION)) {
                    playerRenderState.itemActivation = null;
                }
            } catch (Throwable failure2) {
            }
        }
    }

    @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    private static void onSubmitFire(PoseStack pose, SubmitNodeCollector submitNodeCollector, TextureAtlasSprite textureAtlasSprite, CallbackInfo callback) {
        if (RemovalsModule.shouldRemoveFireOverlay()) {
            callback.cancel();
        }
    }
}
