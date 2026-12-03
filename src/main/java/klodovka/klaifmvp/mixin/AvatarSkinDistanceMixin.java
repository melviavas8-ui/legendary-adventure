package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.RenderDistanceLod;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarSkinDistanceMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void daamky$optimization$farSkinLayer(Avatar avatar, AvatarRenderState avatarRenderState, float var3, CallbackInfo callback) {
        if (RenderDistanceLod.farPlayer(avatarRenderState.distanceToCameraSq)) {
            avatarRenderState.showHat = false;
            avatarRenderState.showJacket = false;
            avatarRenderState.showLeftPants = false;
            avatarRenderState.showRightPants = false;
            avatarRenderState.showLeftSleeve = false;
            avatarRenderState.showRightSleeve = false;
            avatarRenderState.showCape = false;
        }
    }
}
