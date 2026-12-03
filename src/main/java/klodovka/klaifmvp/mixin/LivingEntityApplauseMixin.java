package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.applause.ApplauseFrames.Frame;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityApplauseMixin implements LivingEntityApplauseAccessor {

    @Unique
    private Frame daamky$applause;

    @Override
    public Frame daamky$applause() {
        return this.daamky$applause;
    }

    @Override
    public void daamky$applause(Frame daamky$applause) {
        this.daamky$applause = daamky$applause;
    }
}
