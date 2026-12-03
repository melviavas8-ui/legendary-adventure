package klodovka.klaifmvp.voice;

import java.util.Locale;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.SourceDataLine;

final class SpeakerDevice {

    private static volatile String selected = "";

    static void select(String var0) {
        selected = var0 == null ? "" : var0;
    }

    static SourceDataLine open() throws LineUnavailableException {
        String var0 = normalize(selected);
        if (var0.isEmpty()) {
            return AudioSystem.getSourceDataLine(VoiceSession.FORMAT);
        } else {
            for (javax.sound.sampled.Mixer.Info info : AudioSystem.getMixerInfo()) {
                String var5 = normalize(info.getName());
                if (!var5.isEmpty() && (var0.equals(var5) || var0.startsWith(var5))) {
                    Mixer mixer = AudioSystem.getMixer(info);
                    if (mixer.isLineSupported(new javax.sound.sampled.DataLine.Info(SourceDataLine.class, VoiceSession.FORMAT))) {
                        return AudioSystem.getSourceDataLine(VoiceSession.FORMAT, info);
                    }
                }
            }
            throw new LineUnavailableException("Minecraft output device is unavailable in Java Sound: " + selected);
        }
    }

    private SpeakerDevice() {
    }

    static String normalize(String var0) {
        String var1 = var0 == null ? "" : var0.trim();
        String var2 = "OpenAL Soft on ";
        if (var1.startsWith(var2)) {
            var1 = var1.substring(var2.length());
        }
        return var1.toLowerCase(Locale.ROOT);
    }
}
