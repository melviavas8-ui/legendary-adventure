package klodovka.klaifmvp.module.impl.misc;

import com.google.gson.JsonObject;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.voice.VoiceEqualizer;

public final class BassSoundModule extends Module {

    public final NumberSetting depth;

    public final NumberSetting bassFrequency;

    public final NumberSetting bass = this.register(new NumberSetting("Бас", 6.0, -12.0, 12.0, 0.5, " dB").configKey("eq.lowDb"));

    public final ModeSetting preset;

    public final NumberSetting volume;

    private boolean applyingPreset;

    public final NumberSetting lowMid = this.register(new NumberSetting(
        "Низкая середина", 
        0.0, 
        -12.0, 
        12.0, 
        0.5, 
        " dB").configKey("eq.mid1Db"));

    public final NumberSetting treble;

    public final NumberSetting highMid = this.register(new NumberSetting(
        "Высокая середина", 
        -1.0, 
        -12.0, 
        12.0, 
        0.5, 
        " dB").configKey("eq.mid2Db"));

    private static volatile AudioSettings settings = AudioSettings.OFF;

    public final ButtonSetting applyPreset;

    private void publishSettings() {
        if (!this.isEnabled()) {
            settings = AudioSettings.OFF;
        } else {
            settings = new AudioSettings(
                true, 
                gain(this.bass.getValue()), 
                gain(this.lowMid.getValue()), 
                gain(this.highMid.getValue()), 
                gain(this.treble.getValue()), 
                this.bassFrequency.getValue()
                .floatValue(), 
                VoiceEqualizer.gain(
                this.bass.getValue(), 
                this.lowMid.getValue(), 
                this.highMid.getValue(), 
                this.treble.getValue(), 
                this.bassFrequency.getValue()), 
                1.0F - this.depth.getValue()
                .floatValue() * 0.0015F, 
                gain(this.volume.getValue()));
        }
    }

    public void readLegacySettings(JsonObject json) {
        if (!json.has("eq.lowDb") && json.has("Bass")) {
            double var2 = Math.clamp(json.get("Bass").getAsDouble() / 100.0, 0.0, 1.0);
            double var4 = 1.0 + (1.0 + var2 * 3.0) * (0.25 + var2 * 0.35) * 0.32;
            this.bass.setValue(var2 == 0.0 ? 0.0 : 20.0 * Math.log10(var4));
            if (!json.has("eq.mid1Db")) {
                this.lowMid.setValue(0.0);
            }
            if (!json.has("eq.mid2Db")) {
                this.highMid.setValue(0.0);
            }
            if (!json.has("eq.highDb")) {
                this.treble.setValue(0.0);
            }
        }
        if (!json.has("eq.volumeDb") && json.has("Volume Boost")) {
            double var6 = 1.0 + Math.clamp(json.get("Volume Boost").getAsDouble(), 0.0, 50.0) / 100.0;
            this.volume.setValue(20.0 * Math.log10(var6));
        }
    }

    public static float adjustPitch(float var0) {
        return settings.pitch(var0);
    }

    private static float gain(double var0) {
        return (float) Math.pow(10.0, var0 / 20.0);
    }

    public static float adjustVolume(float var0) {
        return settings.volume(var0);
    }

    @Override
    public void onDisable() {
        this.publishSettings();
    }

    public void applySelectedPreset() {
        String var2 = this.preset.getValue();
        double[] values = switch(var2) {
            case "Balanced" ->
                new double[] { 0.0, 0.0, 0.0, 0.0, 180.0, 0.0, 0.0 };
            case "Clear" ->
                new double[] { -3.0, -1.0, 3.0, 2.0, 140.0, 0.0, 0.0 };
            case "Cinema" ->
                new double[] { 5.0, 1.0, -1.0, 2.0, 120.0, 10.0, 0.0 };
            case "Night" ->
                new double[] { -4.0, 1.0, -1.0, -4.0, 200.0, 0.0, -3.0 };
            default ->
                new double[] { 6.0, 0.0, -1.0, -2.0, 180.0, 0.0, 0.0 };
        };
        this.applyingPreset = true;
        try {
            this.bass.setValue(values[0]);
            this.lowMid.setValue(values[1]);
            this.highMid.setValue(values[2]);
            this.treble.setValue(values[3]);
            this.bassFrequency.setValue(values[4]);
            this.depth.setValue(values[5]);
            this.volume.setValue(values[6]);
        } finally {
            this.applyingPreset = false;
            this.onStateChanged();
        }
    }

    @Override
    public void onStateChanged() {
        if (!this.applyingPreset) {
            this.publishSettings();
            super.onStateChanged();
        }
    }

    @Override
    public void onEnable() {
        this.publishSettings();
    }

    public static AudioSettings settings() {
        return settings;
    }

    public static boolean active() {
        return settings.enabled();
    }

    public BassSoundModule() {
        super("Bass Sound", "Четырёхполосный эквалайзер, глубина звучания и готовые пресеты", ModuleCategory.MISC, -1);
        this.treble = this.register(new NumberSetting("Высокие частоты", -2.0, -12.0, 12.0, 0.5, " dB").configKey("eq.highDb"));
        this.bassFrequency = this.register(new NumberSetting("Частота баса", 180.0, 50.0, 400.0, 10.0, " Hz").configKey("eq.lowFrequency"));
        this.depth = this.register(new NumberSetting("Глубина", 0.0, 0.0, 100.0, 5.0, "%").configKey("Depth"));
        this.volume = this.register(new NumberSetting("Громкость", 0.0, -12.0, 6.0, 0.5, " dB").configKey("eq.volumeDb"));
        this.preset = this.register(new ModeSetting("Пресет", "Bass", "Bass", "Balanced", "Clear", "Cinema", "Night"));
        this.applyPreset = this.register(new ButtonSetting("Применить пресет", "Применить", this::applySelectedPreset));
        this.publishSettings();
    }

    public record AudioSettings(boolean enabled, float lowGain, float mid1Gain, float mid2Gain, float highGain, float lowFrequency, float headroom, float pitchScale, float volumeScale) {

        public static final AudioSettings OFF = new AudioSettings(false, 1.0F, 1.0F, 1.0F, 1.0F, 180.0F, 1.0F, 1.0F, 1.0F);

        public float volume(float var1) {
            return this.enabled ? Math.clamp(var1 * this.volumeScale, 0.0F, 2.0F) : var1;
        }

        public boolean equalizes() {
            return this.enabled && (this.lowGain != 1.0F || this.mid1Gain != 1.0F || this.mid2Gain != 1.0F || this.highGain != 1.0F);
        }

        public float pitch(float var1) {
            return this.enabled ? Math.clamp(var1 * this.pitchScale, 0.5F, 2.0F) : var1;
        }
    }
}
