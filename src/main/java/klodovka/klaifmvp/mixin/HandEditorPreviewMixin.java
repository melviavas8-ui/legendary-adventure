package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItems.class)
public abstract class HandEditorPreviewMixin {

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void daamky$previewItems(LocalPlayer player, float var2, FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, CallbackInfo callback) {
        HandsEditorScreen.preview(player, firstPersonHandsAndItemsRenderState);
    }
}
