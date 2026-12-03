package klodovka.klaifmvp.voice;

import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;

public final class MicrophoneDevice {

    public static final String DEFAULT_LABEL = "По умолчанию";

    public static TargetDataLine openSelected() throws Exception {
        String var0 = "По умолчанию";
        try {
            GlobalsModule feature = ModuleManager.INSTANCE.getFeature(GlobalsModule.class);
            if (feature != null) {
                var0 = feature.ircMicrophone.getValue();
            }
        } catch (LinkageError | RuntimeException failure) {
        }
        return open(var0);
    }

    static AudioFormat format() {
        return new AudioFormat(16000.0F, 16, 1, true, false);
    }

    public static TargetDataLine open(String var0) throws LineUnavailableException {
        AudioFormat audioFormat = format();
        if (var0 != null && !var0.isBlank() && !"По умолчанию".equals(var0)) {
            for (javax.sound.sampled.Mixer.Info info : AudioSystem.getMixerInfo()) {
                String var6 = info.getName() == null ? "" : info.getName().trim();
                String var7 = var6.length() > 48 ? var6.substring(0, 48) : var6;
                if (var0.equals(var6) || var0.equals(var7)) {
                    try {
                        Mixer mixer = AudioSystem.getMixer(info);
                        javax.sound.sampled.DataLine.Info info2 = new javax.sound.sampled.DataLine.Info(TargetDataLine.class, audioFormat);
                        if (mixer.isLineSupported(info2)) {
                            return (TargetDataLine) mixer.getLine(info2);
                        }
                    } catch (LinkageError | RuntimeException failure) {
                        break;
                    }
                }
            }
            return AudioSystem.getTargetDataLine(audioFormat);
        } else {
            return AudioSystem.getTargetDataLine(audioFormat);
        }
    }

    private MicrophoneDevice() {
    }

    public static List<String> labels() {
        ArrayList<String> list = new ArrayList();
        list.add("По умолчанию");
        try {
            for (javax.sound.sampled.Mixer.Info info : AudioSystem.getMixerInfo()) {
                try {
                    Mixer mixer = AudioSystem.getMixer(info);
                    javax.sound.sampled.DataLine.Info info2 = new javax.sound.sampled.DataLine.Info(TargetDataLine.class, format());
                    if (mixer.isLineSupported(info2)) {
                        String var7 = info.getName() != null && !info.getName().isBlank() ? info.getName().trim() : info.getVendor();
                        if (var7 != null && !var7.isBlank()) {
                            if (var7.length() > 48) {
                                var7 = var7.substring(0, 48);
                            }
                            if (!list.contains(var7)) {
                                list.add(var7);
                            }
                        }
                    }
                } catch (LinkageError | RuntimeException failure) {
                }
            }
        } catch (LinkageError | RuntimeException failure2) {
        }
        return list;
    }
}
