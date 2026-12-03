package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.dance.DanceController.Frame;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AvatarRenderState.class)
public interface AvatarDanceAccessor {

    @Invoker("daamky$dance")
    Frame daamky$dance();

    @Invoker("daamky$dance")
    void daamky$dance(Frame frame);
}
