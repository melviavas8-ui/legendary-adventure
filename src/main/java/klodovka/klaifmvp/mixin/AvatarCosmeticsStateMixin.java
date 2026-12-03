package klodovka.klaifmvp.mixin;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class AvatarCosmeticsStateMixin implements AvatarDanceAccessor, AvatarWingsAccessor, AvatarHatAccessor {

    @Unique
    private klodovka.klaifmvp.cosmetic.HatFrames.Frame daamky$hat;

    @Unique
    private klodovka.klaifmvp.cosmetic.WingFrames.Frame daamky$wings;

    @Unique
    private klodovka.klaifmvp.dance.DanceController.Frame daamky$dance;

    @Override
    public klodovka.klaifmvp.cosmetic.HatFrames.Frame daamky$hat() {
        return this.daamky$hat;
    }

    @Override
    public void daamky$hat(klodovka.klaifmvp.cosmetic.HatFrames.Frame daamky$hat) {
        this.daamky$hat = daamky$hat;
    }

    @Override
    public klodovka.klaifmvp.cosmetic.WingFrames.Frame daamky$wings() {
        return this.daamky$wings;
    }

    @Override
    public void daamky$wings(klodovka.klaifmvp.cosmetic.WingFrames.Frame daamky$wings) {
        this.daamky$wings = daamky$wings;
    }

    @Override
    public klodovka.klaifmvp.dance.DanceController.Frame daamky$dance() {
        return this.daamky$dance;
    }

    @Override
    public void daamky$dance(klodovka.klaifmvp.dance.DanceController.Frame daamky$dance) {
        this.daamky$dance = daamky$dance;
    }
}
