package klodovka.klaifmvp.module.impl.player;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class FullBrightModule extends Module {

    public final NumberSetting minBrightness;

    public final BooleanSetting dynamic = this.register(new BooleanSetting("Dynamic", true).configKey("render.fullbright.dynamic"));

    public final NumberSetting maxBrightness;

    public final NumberSetting brightness = this.register(new NumberSetting(
        "Brightness", 
        0.5, 
        0.0, 
        10.0, 
        0.1, 
        "").configKey("render.fullbright.brightness")
        .visibleWhen(() -> !this.dynamic.getValue()));

    private double smoothedGamma;

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.smoothedGamma = Double.NaN;
    }

    public static double modifyGamma(double var0) {
        FullBrightModule enabled = getEnabled();
        return enabled != null && Double.isFinite(enabled.smoothedGamma) ? Math.max(var0, enabled.smoothedGamma) : var0;
    }

    public FullBrightModule() {
        super("FullBright", "Adaptive brightness", ModuleCategory.PLAYER, -1);
        this.minBrightness = this.register(new NumberSetting(
            "Min Brightness", 
            0.0, 
            0.0, 
            10.0, 
            0.1, 
            "").configKey("render.fullbright.minBrightness")
            .visibleWhen(() -> this.dynamic.getValue()));
        this.maxBrightness = this.register(new NumberSetting(
            "Max Brightness", 
            10.0, 
            0.0, 
            10.0, 
            0.1, 
            "").configKey("render.fullbright.maxBrightness")
            .visibleWhen(() -> this.dynamic.getValue()));
        this.smoothedGamma = Double.NaN;
    }

    private double adaptiveGamma(ClientLevel level, LocalPlayer player) {
        float var3 = level.getMaxLocalRawBrightness(player.blockPosition()) / 15.0F;
        float var4 = 1.0F - Mth.clamp(var3, 0.0F, 1.0F);
        float var5 = var4 * var4 * (3.0F - 2.0F * var4);
        double var6 = Math.min(this.minBrightness.getValue(), this.maxBrightness.getValue());
        double var8 = Math.max(this.minBrightness.getValue(), this.maxBrightness.getValue());
        return Mth.lerp((double) var5, var6, var8);
    }

    public static boolean shouldSuppressDarkness() {
        return getEnabled() != null;
    }

    public static FullBrightModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(FullBrightModule.class);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player != null && level != null) {
            double var5 = this.dynamic.getValue() ? this.adaptiveGamma(level, player) : this.brightness.getValue();
            double var7 = client.options.gamma().get();
            double smoothedGamma = Math.max(var7, var5);
            if (!Double.isFinite(this.smoothedGamma)) {
                this.smoothedGamma = smoothedGamma;
            } else {
                this.smoothedGamma = this.smoothedGamma + (smoothedGamma - this.smoothedGamma) * 0.18;
            }
        } else {
            this.smoothedGamma = Double.NaN;
        }
    }

    @Override
    public void onDisable() {
        this.smoothedGamma = Double.NaN;
    }

    @Override
    public void onEnable() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.level != null && client.player != null) {
            this.smoothedGamma = this.dynamic.getValue() ? this.adaptiveGamma(client.level, client.player) : this.brightness.getValue();
        } else {
            this.smoothedGamma = this.brightness.getValue();
        }
    }
}
