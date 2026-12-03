package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.cosmetic.HatFrames.Frame;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AvatarRenderState.class)
public interface AvatarHatAccessor {

    @Invoker("daamky$hat")
    Frame daamky$hat();

    @Invoker("daamky$hat")
    void daamky$hat(Frame frame);
}
