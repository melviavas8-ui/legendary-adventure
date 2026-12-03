package klodovka.klaifmvp.setting;

import klodovka.klaifmvp.render.AccentColors;

public final class SyncedColor {

    public static final String CUSTOM = "Custom";

    public static final String SYNC = "Sync";

    public static ModeSetting setting() {
        return new ModeSetting("Color Mode", "Sync", "Sync", "Custom");
    }

    public static int resolve(ModeSetting modeSetting, ColorSetting colorSetting) {
        return isCustom(modeSetting) ? colorSetting.getValue() : AccentColors.getAccent();
    }

    private SyncedColor() {
    }

    public static boolean isCustom(ModeSetting modeSetting) {
        return modeSetting != null && modeSetting.is("Custom");
    }
}
