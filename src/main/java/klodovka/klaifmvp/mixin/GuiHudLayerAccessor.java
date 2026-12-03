package klodovka.klaifmvp.mixin;

import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiRenderState.class)
public interface GuiHudLayerAccessor {

    @Invoker("daamky$reserveHudLayer")
    void daamky$reserveHudLayer();

    @Invoker("daamky$extractInHudLayer")
    void daamky$extractInHudLayer(Runnable runnable);
}
