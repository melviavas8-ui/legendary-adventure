package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.module.impl.visual.SwingAnimationModule;
import klodovka.klaifmvp.render.hands.BayonetRenderer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 1100)
public abstract class BayonetHandMixin {

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void daamky$m9(
        PlayerRenderState playerRenderState, 
        FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, 
        float var3, 
        float var4, 
        InteractionHand interactionHand, 
        float previousAttack, 
        ItemStack stack, 
        float previousHeight, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var11, 
        CallbackInfo callback) {
        if (!SwingAnimationModule.isHoldMyItemsActive()) {
            if (BayonetRenderer.INSTANCE.submit(
                this, 
                playerRenderState, 
                firstPersonHandsAndItemsRenderState, 
                var3, 
                var4, 
                interactionHand, 
                previousAttack, 
                stack, 
                previousHeight, 
                pose, 
                submitNodeCollector, 
                var11)) {
                callback.cancel();
            }
        }
    }
}
