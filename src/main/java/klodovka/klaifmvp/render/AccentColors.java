package klodovka.klaifmvp.render;

import java.awt.Color;
import lombok.Generated;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.util.math.InterpolationMath;

public final class AccentColors {

    public static final int DEFAULT_ACCENT = klodovka.klaifmvp.util.Colors.rgb(216, 166, 255);

    private static int accentIndex;

    private static boolean interfaceAccentLoaded;

    public static final int RAINBOW_ACCENT = -4480;

    private static int interfaceAccent;

    private static final String ACCENT_CONFIG_KEY = "clickGuiAccent";

    public static int rainbowAccent() {
        double var0 = Math.floorMod(System.nanoTime(), 3000000000L) / 5.0E8;
        int var2 = (int) var0;
        double var3 = var0 - var2;
        float var5 = (float) ((var2 + var3 * var3 * (3.0 - 2.0 * var3)) / 6.0);
        return Color.HSBtoRGB(var5, 0.5F, 1.0F);
    }

    public static void setAccentIndex(int var0) {
        accentIndex = InterpolationMath.clamp(var0, 0, klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS.length - 1);
        setAccentColor(klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS[accentIndex]);
    }

    public static int accent(int var0) {
        return klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS[InterpolationMath.clamp(var0, 0, klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS.length - 1)];
    }

    public static boolean isRainbow() {
        getAccent();
        return interfaceAccent == -4480;
    }

    public static int accentIndex() {
        return accentIndex;
    }

    public static void resetToDefault() {
        accentIndex = 0;
        interfaceAccent = DEFAULT_ACCENT;
        interfaceAccentLoaded = true;
        MenuConfig.save(json -> json.addProperty("clickGuiAccent", DEFAULT_ACCENT));
        WindowIcon.refresh();
    }

    public static void saveAccentPreset(int var0, int var1) {
        klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS[InterpolationMath.clamp(var0, 0, klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS.length - 1)] = klodovka.klaifmvp.util.Colors.withAlpha(var1, 255);
        accentIndex = InterpolationMath.clamp(var0, 0, klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS.length - 1);
        setAccentColor(klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS[accentIndex]);
    }

    @Generated
    private AccentColors() {
    }

    public static void setAccentColor(int var0) {
        interfaceAccent = klodovka.klaifmvp.util.Colors.withAlpha(var0, 255);
        interfaceAccentLoaded = true;
        MenuConfig.save(json -> json.addProperty("clickGuiAccent", interfaceAccent));
        WindowIcon.refresh();
    }

    public static int getAccent() {
        if (!interfaceAccentLoaded) {
            int var0 = klodovka.klaifmvp.util.Colors.withAlpha(MenuConfig.getInt("clickGuiAccent", DEFAULT_ACCENT), 255);
            interfaceAccent = var0 == -2513409 ? DEFAULT_ACCENT : var0;
            interfaceAccentLoaded = true;
            if (var0 != interfaceAccent) {
                MenuConfig.save(json -> json.addProperty("clickGuiAccent", interfaceAccent));
            }
        }
        return interfaceAccent == -4480 ? rainbowAccent() : interfaceAccent;
    }

    public static int accentCount() {
        return klodovka.klaifmvp.render.AccentColors.Colors.ACCENTS.length;
    }

    public static final class Colors {

        public static final int PANEL = klodovka.klaifmvp.util.Colors.rgb(21, 21, 22);

        public static final int BACKGROUND_PRIMARY_50 = klodovka.klaifmvp.util.Colors.rgba(21, 21, 22, 128);

        public static final int PANEL_BORDER = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 8);

        public static final int PANEL_SHADOW = klodovka.klaifmvp.util.Colors.rgba(0, 0, 0, 38);

        public static final int PANEL_SHADOW_STRONG = klodovka.klaifmvp.util.Colors.rgba(0, 0, 0, 89);

        public static final int POPUP_SHADOW = klodovka.klaifmvp.util.Colors.rgba(0, 0, 0, 102);

        public static final int OVERLAY = klodovka.klaifmvp.util.Colors.rgb(17, 17, 18);

        public static final int CARD = klodovka.klaifmvp.util.Colors.rgb(29, 29, 30);

        public static final int CARD_HOVER = klodovka.klaifmvp.util.Colors.rgb(36, 36, 38);

        public static final int MODULE_CARD = klodovka.klaifmvp.util.Colors.rgb(27, 27, 29);

        public static final int MODULE_CARD_HOVER = klodovka.klaifmvp.util.Colors.rgb(32, 32, 35);

        public static final int BACKGROUND_SURFACE_S = klodovka.klaifmvp.util.Colors.rgb(27, 27, 28);

        public static final int BACKGROUND_SURFACE_M = klodovka.klaifmvp.util.Colors.rgb(34, 34, 36);

        public static final int CONTROL = klodovka.klaifmvp.util.Colors.rgb(40, 40, 42);

        public static final int CONTROL_ALT = klodovka.klaifmvp.util.Colors.rgb(40, 40, 43);

        public static final int CONTROL_STRONG = klodovka.klaifmvp.util.Colors.rgb(41, 41, 44);

        public static final int CONTROL_HOVER = klodovka.klaifmvp.util.Colors.rgb(48, 48, 52);

        public static final int CONTROL_IDLE = klodovka.klaifmvp.util.Colors.rgb(39, 39, 42);

        public static final int TEXT_TITLE = -1;

        public static final int OUTLINES_SMALL = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 8);

        public static final int OUTLINES_MEDIUM = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 13);

        public static final int OUTLINES_LARGE = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 20);

        public static final int SYSTEM_INFORMATION = klodovka.klaifmvp.util.Colors.rgb(0, 145, 255);

        public static final int SYSTEM_RED = klodovka.klaifmvp.util.Colors.rgb(237, 106, 95);

        public static final int CONTROL_SHADOW = klodovka.klaifmvp.util.Colors.rgba(0, 0, 0, 26);

        public static final int TEXT_TEXT = klodovka.klaifmvp.util.Colors.rgb(224, 224, 233);

        public static final int TEXT = klodovka.klaifmvp.util.Colors.rgb(240, 240, 240);

        public static final int PRIMARY = klodovka.klaifmvp.util.Colors.rgb(243, 243, 244);

        public static final int PRIMARY_BRIGHT = klodovka.klaifmvp.util.Colors.rgb(244, 244, 244);

        public static final int SECONDARY = klodovka.klaifmvp.util.Colors.rgb(162, 162, 168);

        public static final int SECONDARY_DARK = klodovka.klaifmvp.util.Colors.rgb(143, 143, 150);

        public static final int SECTION = klodovka.klaifmvp.util.Colors.rgb(133, 133, 139);

        public static final int DIVIDER = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 18);

        public static final int DIVIDER_SUBTLE = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 15);

        public static final int DIVIDER_HEADER = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 8);

        public static final int SEPARATOR = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 20);

        public static final int SURFACE_ACTIVE = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 24);

        public static final int SURFACE_HOVER = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 12);

        public static final int FOCUS = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 128);

        public static final int ICON = klodovka.klaifmvp.util.Colors.rgb(134, 134, 139);

        public static final int ICON_MUTED = klodovka.klaifmvp.util.Colors.rgb(184, 184, 188);

        public static final int ICON_GHOST = klodovka.klaifmvp.util.Colors.rgb(80, 80, 83);

        public static final int TEXT_GHOST = ICON_GHOST;

        public static final int TRAFFIC_CLOSE = klodovka.klaifmvp.util.Colors.rgb(237, 106, 95);

        public static final int TRAFFIC_MINIMIZE = klodovka.klaifmvp.util.Colors.rgb(245, 191, 79);

        public static final int TRAFFIC_MAXIMIZE = klodovka.klaifmvp.util.Colors.rgb(97, 197, 84);

        public static final int RISK = TRAFFIC_MINIMIZE;

        public static final int EXTRA_RISK = TRAFFIC_CLOSE;

        public static final int DOCK = klodovka.klaifmvp.util.Colors.rgba(29, 29, 31, 194);

        public static final int DOCK_BORDER = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 36);

        public static final int DOCK_SHADOW = klodovka.klaifmvp.util.Colors.rgba(0, 0, 0, 56);

        public static final int[] ACCENTS = new int[] { 
            klodovka.klaifmvp.util.Colors.rgb(21, 154, 242), klodovka.klaifmvp.util.Colors.rgb(103, 71, 232), klodovka.klaifmvp.util.Colors.rgb(155, 67, 228), klodovka.klaifmvp.util.Colors.rgb(213, 68, 199), klodovka.klaifmvp.util.Colors.rgb(242, 77, 114), klodovka.klaifmvp.util.Colors.rgb(255, 108, 87), klodovka.klaifmvp.util.Colors.rgb(255, 141, 80), klodovka.klaifmvp.util.Colors.rgb(255, 189, 80), 
            klodovka.klaifmvp.util.Colors.rgb(255, 219, 101), klodovka.klaifmvp.util.Colors.rgb(143, 208, 93) };

        @Generated
        private Colors() {
        }
    }

    public static final class Sizes {

        public static final int COLOR_BLOCK_RADIUS = 4;

        public static final int SLIDER_TRACK_HEIGHT = 12;

        public static final int HEADER_CONTROL_BUTTON_SIZE = 24;

        public static final int HEADER_BRAND_HEIGHT = 32;

        public static final int MODULE_CARD_RADIUS = 8;

        public static final int DROPDOWN_VALUE_HEIGHT = 24;

        public static final int INPUT_PADDING_Y = 4;

        public static final int DROPDOWN_POPUP_TEXT_WIDTH = 108;

        public static final int INPUT_BIND_PADDING_X = 8;

        public static final int COLOR_PICKER_HEIGHT = 122;

        public static final int DROPDOWN_ICON_SIZE = 24;

        public static final int DROPDOWN_ICON_PADDING = 4;

        public static final int COLOR_PICKER_GRID_RADIUS = 10;

        public static final int INPUT_RADIUS = 4;

        public static final int COLOR_PICKER_OFFSET_Y = 4;

        public static final int DROPDOWN_POPUP_ITEM_RADIUS = 8;

        public static final int INPUT_TEXT_WIDTH = 112;

        public static final int HEADER_HEIGHT = 56;

        public static final int MODULE_CARD_PADDING = 16;

        public static final int COLOR_PREVIEW_PADDING = 2;

        public static final int MODULE_CARD_ACTION_ICON = 12;

        public static final int HEADER_DIVIDER_HEIGHT = 12;

        public static final int INPUT_BIND_TEXT_SIZE = 10;

        public static final int INPUT_WIDTH = 128;

        public static final int HEADER_CONTROL_BUTTON_PADDING = 4;

        public static final int HEADER_TRAFFIC_SIZE = 12;

        public static final int DROPDOWN_POPUP_GAP = 2;

        public static final int MODULE_CARD_SWITCH_WIDTH = 36;

        public static final int HEADER_ICON_SIZE = 16;

        public static final int[] PANEL_RADII = new int[] { 6, 12, 20 };

        public static final int INPUT_BIND_WIDTH = 44;

        public static final int HEADER_CONTROLS_X = 16;

        public static final int DROPDOWN_POPUP_PADDING = 6;

        public static final int DROPDOWN_POPUP_WIDTH = 144;

        public static final int HEADER_TRAFFIC_GAP = 10;

        public static final int COLOR_PICKER_GRID_HEIGHT = 110;

        public static final int HEADER_CONTROLS_Y = 12;

        public static final int COLOR_PICKER_GRID_WIDTH = 132;

        public static final float HEADER_BRAND_WIDTH = 330.66666F;

        public static final int DROPDOWN_VALUE_WIDTH = 112;

        public static final int INPUT_BIND_HEIGHT = 20;

        public static final int MODULE_CARD_SLIDER_WIDTH = 128;

        public static final int MODULE_CARD_SWITCH_HEIGHT = 16;

        public static final int SLIDER_PADDING = 2;

        public static final int COLOR_PREVIEW_WIDTH = 24;

        public static final int COLOR_PREVIEW_HEIGHT = 16;

        public static final int COLOR_PICKER_RADIUS = 12;

        public static final int HEADER_PROFILE_ICON_SIZE = 20;

        public static final int COLOR_PICKER_PADDING = 6;

        public static final int SLIDER_HEIGHT = 16;

        public static final int SLIDER_WIDTH = 128;

        public static final int DROPDOWN_POPUP_OFFSET_Y = 4;

        public static final int DEFAULT_PANEL_RADIUS_INDEX = 1;

        public static final int COLOR_PREVIEW_RADIUS = 6;

        public static final int COLOR_PICKER_COLUMNS = 12;

        public static final int MODULE_CARD_SLIDER_HEIGHT = 16;

        public static final int INPUT_PADDING_X = 8;

        public static final int DROPDOWN_POPUP_RADIUS = 12;

        public static final int MODULE_CARD_ROW_HEIGHT = 40;

        public static final int INPUT_TEXT_SIZE = 10;

        public static final int HEADER_BRAND_RADIUS = 8;

        public static final int MODULE_CARD_HEADER_HEIGHT = 64;

        public static final float SLIDER_SHADOW_BLUR = 7.5F;

        public static final int HEADER_CONTROLS_GAP = 8;

        public static final int DROPDOWN_POPUP_ITEM_HEIGHT = 32;

        public static final int HEADER_NAV_GROUP_WIDTH = 48;

        public static final int SLIDER_KNOB_SIZE = 14;

        public static final int INPUT_BIND_RADIUS = 4;

        public static final int COLOR_PICKER_CELL_SIZE = 11;

        public static final int INPUT_HEIGHT = 24;

        public static final int COLOR_PICKER_WIDTH = 144;

        public static final int HEADER_CONTROLS_HEIGHT = 32;

        public static final int DROPDOWN_GAP = 4;

        @Generated
        private Sizes() {
        }
    }
}
