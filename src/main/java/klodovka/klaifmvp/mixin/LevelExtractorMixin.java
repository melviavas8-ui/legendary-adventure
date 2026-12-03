package klodovka.klaifmvp.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {

    @Shadow
    private ClientLevel level;

    @Inject(method = "extract", at = @At("HEAD"), cancellable = true)
    private void daamky$skipWhenLevelCleared(DeltaTracker deltaTracker, Camera camera, float var3, CallbackInfo callback) {
        if (this.level == null) {
            callback.cancel();
        }
    }
}
