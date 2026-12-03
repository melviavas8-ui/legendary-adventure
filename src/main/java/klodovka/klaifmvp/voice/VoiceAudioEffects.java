package klodovka.klaifmvp.voice;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import klodovka.klaifmvp.module.impl.misc.BassSoundModule;
import klodovka.klaifmvp.module.impl.misc.BassSoundModule.AudioSettings;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

public final class VoiceAudioEffects {

    private static int effect;

    private static long context;

    private static boolean unsupported;

    private static int filter;

    private static final Set<Integer> attachedSources = new HashSet<>();

    private static AudioSettings configured;

    private static int slot;

    private static final Map<Integer, Float> originalRoomRolloff = new HashMap<>();

    private VoiceAudioEffects() {
    }

    public static void refreshAttenuation(int var0) {
        if (attachedSources.contains(var0) && context == ALC10.alcGetCurrentContext()) {
            AL10.alSourcef(var0, 131080, Math.clamp(AL10.alGetSourcef(var0, 4129), 0.0F, 10.0F));
        }
    }

    private static void dispose() {
        if (slot != 0) {
            EXTEfx.alAuxiliaryEffectSloti(slot, 1, 0);
            EXTEfx.alDeleteAuxiliaryEffectSlots(slot);
            slot = 0;
        }
        if (effect != 0) {
            EXTEfx.alDeleteEffects(effect);
            effect = 0;
        }
        if (filter != 0) {
            EXTEfx.alDeleteFilters(filter);
            filter = 0;
        }
        configured = null;
    }

    // $VF: Removed empty exception range
    private static boolean initialize(long var0) {
        long var2 = ALC10.alcGetContextsDevice(var0);
        if (var2 != 0L && ALC10.alcIsExtensionPresent(var2, "ALC_EXT_EFX") && ALC10.alcGetInteger(var2, 131075) >= 1) {
            try {
                effect = EXTEfx.alGenEffects();
                EXTEfx.alEffecti(effect, 32769, 12);
                slot = EXTEfx.alGenAuxiliaryEffectSlots();
                filter = EXTEfx.alGenFilters();
                EXTEfx.alFilteri(filter, 32769, 1);
                EXTEfx.alFilterf(filter, 1, 0.0F);
                EXTEfx.alFilterf(filter, 2, 1.0F);
                if (AL10.alGetError() != 0) {
                    throw new IllegalStateException("OpenAL EFX unavailable");
                } else {
                    return true;
                }
            } catch (RuntimeException failure) {
                dispose();
                unsupported = true;
                return false;
            }
        } else {
            unsupported = true;
            return false;
        }
    }

    public static void apply(int var0) {
        long context2 = ALC10.alcGetCurrentContext();
        if (context2 != 0L) {
            if (context != context2) {
                context = context2;
                filter = 0;
                slot = 0;
                effect = 0;
                configured = null;
                unsupported = false;
                attachedSources.clear();
                originalRoomRolloff.clear();
            }
            AudioSettings configured2 = BassSoundModule.settings();
            if (!configured2.equalizes()) {
                detach(var0);
            } else if (!unsupported) {
                if (effect != 0 || initialize(context2)) {
                    if (!configured2.equals(configured)) {
                        EXTEfx.alEffectf(effect, 1, configured2.lowGain());
                        EXTEfx.alEffectf(effect, 2, configured2.lowFrequency());
                        EXTEfx.alEffectf(effect, 3, configured2.mid1Gain());
                        EXTEfx.alEffectf(effect, 4, 500.0F);
                        EXTEfx.alEffectf(effect, 5, 1.0F);
                        EXTEfx.alEffectf(effect, 6, configured2.mid2Gain());
                        EXTEfx.alEffectf(effect, 7, 3000.0F);
                        EXTEfx.alEffectf(effect, 8, 1.0F);
                        EXTEfx.alEffectf(effect, 9, configured2.highGain());
                        EXTEfx.alEffectf(effect, 10, 6000.0F);
                        EXTEfx.alAuxiliaryEffectSlotf(slot, 2, configured2.headroom());
                        EXTEfx.alAuxiliaryEffectSloti(slot, 1, effect);
                        if (AL10.alGetError() != 0) {
                            fail(context2);
                            return;
                        }
                        configured = configured2;
                    }
                    if (!attachedSources.contains(var0)) {
                        float var4 = AL10.alGetSourcef(var0, 131080);
                        AL10.alSourcef(var0, 131080, Math.clamp(AL10.alGetSourcef(var0, 4129), 0.0F, 10.0F));
                        AL11.alSource3i(var0, 131078, slot, 0, 0);
                        AL10.alSourcei(var0, 131077, filter);
                        if (AL10.alGetError() != 0) {
                            AL10.alSourcei(var0, 131077, 0);
                            AL10.alSourcef(var0, 131080, var4);
                            AL11.alSource3i(var0, 131078, 0, 0, 0);
                            fail(context2);
                            return;
                        }
                        attachedSources.add(var0);
                        originalRoomRolloff.put(var0, var4);
                    }
                }
            }
        }
    }

    private static void detach(int var0) {
        if (attachedSources.remove(var0)) {
            Float var1 = originalRoomRolloff.remove(var0);
            if (var1 != null) {
                AL10.alSourcef(var0, 131080, var1);
            }
            AL10.alSourcei(var0, 131077, 0);
            AL11.alSource3i(var0, 131078, 0, 0, 0);
        }
    }

    public static void release(int var0) {
        if (context != 0L && context == ALC10.alcGetCurrentContext()) {
            detach(var0);
        } else {
            attachedSources.remove(var0);
            originalRoomRolloff.remove(var0);
        }
    }

    public static void shutdown() {
        if (context != 0L && context == ALC10.alcGetCurrentContext()) {
            while (!attachedSources.isEmpty()) {
                detach(attachedSources.iterator().next());
            }
            dispose();
        }
        attachedSources.clear();
        originalRoomRolloff.clear();
        filter = 0;
        slot = 0;
        effect = 0;
        configured = null;
        context = 0L;
        unsupported = false;
    }

    private static void fail(long context2) {
        shutdown();
        context = context2;
        unsupported = true;
    }
}
