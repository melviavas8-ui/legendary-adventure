package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.audio.Channel;
import klodovka.klaifmvp.module.impl.misc.BassSoundModule;
import klodovka.klaifmvp.module.impl.misc.BassSoundModule.AudioSettings;
import klodovka.klaifmvp.voice.VoiceAudioEffects;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Channel.class)
public abstract class ChannelMixin {

    @Shadow
    @Final
    private int source;

    @Unique
    private float daamky$originalPitch = 1.0F;

    @Unique
    private float daamky$originalVolume = 1.0F;

    @Unique
    private AudioSettings daamky$audioSettings;

    @WrapMethod(method = "setPitch")
    private void daamky$setPitch(float daamky$originalPitch, Operation<Void> operation) {
        this.daamky$originalPitch = daamky$originalPitch;
        operation.call(new Object[] { BassSoundModule.adjustPitch(daamky$originalPitch) });
    }

    @WrapMethod(method = "setVolume")
    private void daamky$setVolume(float daamky$originalVolume, Operation<Void> operation) {
        this.daamky$originalVolume = daamky$originalVolume;
        operation.call(new Object[] { BassSoundModule.adjustVolume(daamky$originalVolume) });
    }

    @Unique
    private void daamky$refreshSound() {
        AudioSettings daamky$audioSettings = BassSoundModule.settings();
        if (daamky$audioSettings != this.daamky$audioSettings) {
            AL10.alSourcef(this.source, 4099, daamky$audioSettings.pitch(this.daamky$originalPitch));
            AL10.alSourcef(this.source, 4106, daamky$audioSettings.volume(this.daamky$originalVolume));
            this.daamky$audioSettings = daamky$audioSettings;
        }
        VoiceAudioEffects.apply(this.source);
    }

    @Inject(method = "play", at = @At("HEAD"))
    private void daamky$attachBass(CallbackInfo callback) {
        this.daamky$refreshSound();
    }

    @Inject(method = "updateStream", at = @At("HEAD"))
    private void daamky$updateBass(CallbackInfo callback) {
        this.daamky$refreshSound();
    }

    @Inject(method = "deklaifmvp", at = @At("HEAD"))
    private void daamky$releaseBass(CallbackInfo callback) {
        VoiceAudioEffects.release(this.source);
    }

    @Inject(method = "linearAttenuation", at = @At("TAIL"))
    private void daamky$linearAttenuation(float var1, CallbackInfo callback) {
        VoiceAudioEffects.refreshAttenuation(this.source);
    }

    @Inject(method = "disableAttenuation", at = @At("TAIL"))
    private void daamky$disableAttenuation(CallbackInfo callback) {
        VoiceAudioEffects.refreshAttenuation(this.source);
    }
}
