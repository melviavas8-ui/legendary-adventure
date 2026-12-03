package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntityRenderer.class)
public interface LivingEntityTransformInvoker {

    @Invoker("setupRotations")
    void daamky$invokeSetupRotations(LivingEntityRenderState livingEntityRenderState, PoseStack pose, float var3, float var4);

    @Invoker("scale")
    void daamky$invokeScale(LivingEntityRenderState livingEntityRenderState, PoseStack pose);
}
