package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.NumberSetting;

public final class MotionBlurModule extends Module {

    public final NumberSetting strength = this.register(new NumberSetting("Strength", 0.4, 0.0, 0.8, 0.01, ""));

    public MotionBlurModule() {
        super("MotionBlur", "Размытие кадра при движении камеры", ModuleCategory.VISUAL, -1);
    }

    public static MotionBlurModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(MotionBlurModule.class);
    }
}
