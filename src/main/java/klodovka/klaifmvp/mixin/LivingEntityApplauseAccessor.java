package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.applause.ApplauseFrames.Frame;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntityRenderState.class)
public interface LivingEntityApplauseAccessor {

    @Invoker("daamky$applause")
    Frame daamky$applause();

    @Invoker("daamky$applause")
    void daamky$applause(Frame frame);
}
