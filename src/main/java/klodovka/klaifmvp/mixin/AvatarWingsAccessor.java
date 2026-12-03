package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.cosmetic.WingFrames.Frame;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AvatarRenderState.class)
public interface AvatarWingsAccessor {

    @Invoker("daamky$wings")
    Frame daamky$wings();

    @Invoker("daamky$wings")
    void daamky$wings(Frame frame);
}
