package klodovka.klaifmvp.mixin;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderState.class)
public abstract class GuiHudLayerMixin implements GuiHudLayerAccessor {

    @Shadow
    @Final
    private List<?> strata;

    @Shadow
    private int firstStratumAfterBlur;

    @Unique
    private int daamky$hudInsertion = -1;

    @Shadow
    public abstract void nextStratum();

    @Override
    public void daamky$reserveHudLayer() {
        this.daamky$hudInsertion = this.strata.size();
        this.nextStratum();
    }

    @Override
    public void daamky$extractInHudLayer(Runnable runnable) {
        if (this.daamky$hudInsertion >= 0) {
            int var2 = this.strata.size();
            this.nextStratum();
            try {
                runnable.run();
            } finally {
                int var5 = this.strata.size() - var2;
                Collections.rotate(this.strata.subList(this.daamky$hudInsertion, this.strata.size()), var5);
                if (this.firstStratumAfterBlur != Integer.MAX_VALUE && this.firstStratumAfterBlur >= this.daamky$hudInsertion) {
                    this.firstStratumAfterBlur += var5;
                }
                this.daamky$hudInsertion = -1;
            }
        }
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void daamky$resetHudLayer(CallbackInfo callback) {
        this.daamky$hudInsertion = -1;
    }
}
