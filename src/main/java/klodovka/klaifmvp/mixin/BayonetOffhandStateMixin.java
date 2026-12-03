package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.module.impl.visual.SwingAnimationModule;
import klodovka.klaifmvp.render.hands.BayonetRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.class)
public abstract class BayonetOffhandStateMixin {

    @Inject(method = "submit", at = @At("HEAD"))
    private void daamky$m9Offhand(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        int var4, 
        int var5, 
        CallbackInfo callback) {
        if (!SwingAnimationModule.isHoldMyItemsActive()) {
            BayonetRenderer.INSTANCE.offhand(this, pose, submitNodeCollector, var3);
        }
    }
}
