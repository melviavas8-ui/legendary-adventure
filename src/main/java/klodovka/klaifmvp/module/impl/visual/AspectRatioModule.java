package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;

public final class AspectRatioModule extends Module {

    public final ModeSetting mode = this.register(new ModeSetting(
        "Mode", 
        "4:3", 
        "16:10", 
        "16:9", 
        "4:3", 
        "1:1", 
        "Custom").configKey("render.aspectRatio.mode"));

    public final NumberSetting stretch = this.register(new NumberSetting(
        "Stretch", 
        1.0, 
        1.0, 
        10.0, 
        0.1, 
        "x").configKey("render.aspectRatio.stretch")
        .visibleWhen(() -> this.mode.is("Custom")));

    public static final String CUSTOM = "Custom";

    public AspectRatioModule() {
        super("AspectRatio", "Changes the world aspect ratio at native resolution", ModuleCategory.VISUAL, -1);
    }

    public static float aspect(float var0) {
        if (Float.isFinite(var0) && !(var0 <= 0.0F)) {
            AspectRatioModule enabled = ModuleManager.INSTANCE.getEnabled(AspectRatioModule.class);
            if (enabled == null) {
                return var0;
            } else {
                String var2 = enabled.mode.getValue();
                return switch(var2) {
                    case "16:10" ->
                        1.6F;
                    case "16:9" ->
                        1.7777778F;
                    case "4:3" ->
                        1.3333334F;
                    case "1:1" ->
                        1.0F;
                    case "Custom" ->
                        {
                            float var4 = enabled.stretch.getValue().floatValue();
                            yield Float.isFinite(var4) ? var0 / Math.clamp(var4, 1.0F, 10.0F) : var0;
                        }
                    default ->
                        var0;
                };
            }
        } else {
            return var0;
        }
    }

    public static float projectionWidth(float var0, float var1) {
        if (Float.isFinite(var0) && Float.isFinite(var1) && !(var0 <= 0.0F) && !(var1 <= 0.0F)) {
            float var2 = var0 / var1;
            float var3 = aspect(var2);
            return var3 == var2 ? var0 : var3 * var1;
        } else {
            return var0;
        }
    }
}
