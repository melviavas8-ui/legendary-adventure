package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.audio.Library;
import klodovka.klaifmvp.voice.VoiceAudioEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Library.class)
public abstract class LibraryMixin {

    @Inject(method = "cleanup", at = @At("HEAD"))
    private void daamky$releaseEqualizer(CallbackInfo callback) {
        VoiceAudioEffects.shutdown();
    }
}
