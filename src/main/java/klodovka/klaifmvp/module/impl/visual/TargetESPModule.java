package klodovka.klaifmvp.module.impl.visual;

import com.google.gson.JsonElement;
import java.util.Objects;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.BowAimbotModule;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;

public final class TargetESPModule extends Module {

    public static final String MODE_CIRCLE = "Circle";

    public static final String MODE_PENTAGRAM = "Пентаграмма";

    public final BooleanSetting effectHurtColor;

    public final ColorSetting color;

    public static final double PENTAGRAM_SIZE_MIN = 0.6;

    public static final String MODE_GHOSTS = "Ghosts";

    public static final double PENTAGRAM_SIZE_MAX = 1.8;

    public final ModeSetting mode = this.register(new ModeSetting(
        "Mode", 
        "Marker", 
        "Marker", 
        "Ghosts", 
        "Ghosts 2", 
        "Souls", 
        "Circle", 
        "Кристаллы", 
        "Сканирование", 
        "Пентаграмма", 
        "Молнии", 
        "Ghosts 3", 
        "Ghosts New") {

        @Override
        public String readValue(JsonElement element) {
            if (element != null && element.isJsonPrimitive()) {
                String asString = element.getAsString();
                if ("Lightning".equalsIgnoreCase(asString)) {
                    return "Молнии";
                }
                if ("Кристаллики".equalsIgnoreCase(asString)) {
                    return "Кристаллы";
                }
                if ("Test".equalsIgnoreCase(asString)) {
                    return "Ghosts 3";
                }
                if ("Test2".equalsIgnoreCase(asString)) {
                    return "Ghosts New";
                }
            }
            return super.readValue(element);
        }

        {
            Objects.requireNonNull(TargetESPModule.this);
        }
    });

    public final ModeSetting colorMode;

    public final BooleanSetting effectGlow;

    public static final String MODE_SOULS = "Souls";

    public final NumberSetting pentagramSize;

    public static final String MODE_SCAN = "Сканирование";

    public static final String MODE_TEST_2 = "Ghosts New";

    public static final String MODE_GHOSTS_2 = "Ghosts 2";

    public static final String MODE_CRYSTALS = "Кристаллы";

    public static final String MODE_LIGHTNING = "Молнии";

    public final BooleanSetting redOnHit;

    public static final String MODE_TEST = "Ghosts 3";

    public final BooleanSetting surfaceLighting = this.register(new BooleanSetting("Surface lighting", true).visibleWhen(() -> false));

    public static final String MODE_MARKER = "Marker";

    public boolean usesCircleTargetEsp() {
        return this.mode.is("Circle");
    }

    public int getSecondaryMarkerColor() {
        return this.getMarkerColor();
    }

    public boolean usesCrystalsTargetEsp() {
        return this.mode.is("Кристаллы");
    }

    public static TargetESPModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(TargetESPModule.class);
    }

    public boolean usesAdvancedTargetEsp() {
        return this.mode.is("Сканирование");
    }

    public boolean usesPentagramTargetEsp() {
        return this.mode.is("Пентаграмма");
    }

    public boolean usesGhostTargetEsp() {
        return this.mode.is("Ghosts");
    }

    public TargetESPModule() {
        super("TargetESP", "Displays ESP effect on the current target", ModuleCategory.VISUAL, -1);
        this.effectGlow = this.register(new BooleanSetting("Effect glow", true).visibleWhen(this::usesAdvancedTargetEsp));
        this.redOnHit = this.register(new BooleanSetting("Red on hit", true).visibleWhen(() -> !this.usesDonorTargetEsp()));
        this.effectHurtColor = this.register(new BooleanSetting("Hurt color", false).visibleWhen(this::usesAdvancedTargetEsp));
        this.pentagramSize = this.register(new NumberSetting("Size", 1.0, 0.6, 1.8, 0.05, "x").visibleWhen(this::usesPentagramTargetEsp));
        this.colorMode = this.register(SyncedColor.setting());
        this.color = this.register(new ColorSetting("Color", -16711800).visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
    }

    public boolean usesTest2TargetEsp() {
        return this.mode.is("Ghosts New");
    }

    public boolean usesGhosts2TargetEsp() {
        return this.mode.is("Ghosts 2");
    }

    public static TargetESPModule getForRendering() {
        TargetESPModule enabled = getEnabled();
        if (enabled != null) {
            return enabled;
        } else {
            BowAimbotModule enabled2 = BowAimbotModule.getEnabled();
            return enabled2 != null && 
                enabled2.targetRender.getValue() && 
                enabled2.getCurrentTarget() != null ? ModuleManager.INSTANCE.getFeature(TargetESPModule.class) : null;
        }
    }

    public boolean usesSoulsTargetEsp() {
        return this.mode.is("Souls");
    }

    public boolean usesMarkerTargetEsp() {
        return this.mode.is("Marker");
    }

    public boolean usesTestTargetEsp() {
        return this.mode.is("Ghosts 3");
    }

    public boolean usesDonorTargetEsp() {
        return this.usesCrystalsTargetEsp() || this.usesAdvancedTargetEsp();
    }

    public boolean usesLightningTargetEsp() {
        return this.mode.is("Молнии");
    }

    public int getMarkerColor() {
        return SyncedColor.resolve(this.colorMode, this.color);
    }
}
