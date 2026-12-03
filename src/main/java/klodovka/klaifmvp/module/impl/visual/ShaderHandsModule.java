package klodovka.klaifmvp.module.impl.visual;

import java.util.List;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;

public final class ShaderHandsModule extends Module {

    public final NumberSetting flameTrail;

    public final NumberSetting electricGlowRadius;

    public final NumberSetting plasmaSpeed;

    public final ModeSetting colorMode;

    public final ModeSetting fillType;

    public static final String SOLID = "Solid";

    public final MultiSelectSetting effects;

    public final ColorSetting color;

    public final NumberSetting flameSpeed;

    public final NumberSetting fillOpacity;

    public final ModeSetting glowType = this.register(new ModeSetting("Glow Type", "Classic", "Classic", "Electric").configKey("render.armtweaks.fill.glow.type")
        .visibleWhen(this::hasGlow));

    public final NumberSetting outlineThickness;

    public final NumberSetting electricSpeed;

    public static final String PLASMA = "Plasma";

    public final BooleanSetting mirror;

    public static final String AURORA = "Aurora";

    public static final String ELECTRIC = "Electric";

    public final BooleanSetting bothHands;

    public final NumberSetting glowStrength;

    public final NumberSetting glowRadius;

    public static final String OUTLINE = "Outline";

    public static final String FILL = "Fill";

    public static final String GLASS = "Glass";

    public final NumberSetting electricStrength;

    public final NumberSetting glassBlur;

    public final BooleanSetting electricTrail = this.register(new BooleanSetting("Electric swing trail", true).visibleWhen(this::hasElectric));

    public static final String GLOW = "Glow";

    public final BooleanSetting flame;

    public boolean hasGlow() {
        return this.effects.isSelected("Glow");
    }

    public boolean hasElectric() {
        return this.hasGlow() && this.glowType.is("Electric");
    }

    public boolean electricGlassBlur() {
        return this.hasGlass() && this.glassBlur.getValue() > 0.0;
    }

    public boolean hasPlasma() {
        return this.hasFill() && this.fillType.is("Plasma");
    }

    public int resolvedColor() {
        return SyncedColor.resolve(this.colorMode, this.color);
    }

    public boolean hasFlame() {
        return this.hasGlow() && !this.hasElectric() && this.flame.getValue();
    }

    public float electricRadius() {
        return this.electricGlowRadius.getValue().floatValue();
    }

    public boolean hasGlass() {
        return this.hasFill() && this.fillType.is("Glass");
    }

    public boolean hasAurora() {
        return this.hasFill() && this.fillType.is("Aurora");
    }

    public boolean hasOutline() {
        return this.effects.isSelected("Outline");
    }

    public boolean hasFill() {
        return this.effects.isSelected("Fill");
    }

    public ShaderHandsModule() {
        super("ShaderHands", "Renders a colored silhouette over your first-person hands", ModuleCategory.VISUAL, -1);
        this.electricSpeed = this.register(new NumberSetting("Electric speed", 0.7, 0.1, 2.0, 0.05, "x").visibleWhen(this::hasElectric));
        this.electricStrength = this.register(new NumberSetting(
            "Electric strength", 
            0.65, 
            0.0, 
            1.0, 
            0.05, 
            "").visibleWhen(this::hasElectric));
        this.electricGlowRadius = this.register(new NumberSetting(
            "Electric radius", 
            18.0, 
            3.0, 
            24.0, 
            1.0, 
            "px").visibleWhen(this::hasElectric));
        this.bothHands = this.register(new BooleanSetting("Обе руки", true).configKey("render.armtweaks.bothHands"));
        this.effects = this.register(new MultiSelectSetting(
            "Effects", 
            List.of("Fill", "Glow"), 
            "Fill", 
            "Outline", 
            "Glow").configKey("render.armtweaks.fill.effects"));
        this.colorMode = this.register(SyncedColor.setting().configKey("render.armtweaks.fill.colorMode"));
        this.color = this.register(new ColorSetting("Color", 7964363).configKey("render.armtweaks.fill.color")
            .visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.fillOpacity = this.register(new NumberSetting(
            "Fill Opacity", 
            0.19, 
            0.0, 
            1.0, 
            0.01, 
            "").configKey("render.armtweaks.fill.opacity")
            .visibleWhen(this::hasFill));
        this.fillType = this.register(new ModeSetting(
            "Fill Type", 
            "Glass", 
            "Glass", 
            "Solid", 
            "Plasma", 
            "Aurora").configKey("render.armtweaks.fill.type")
            .visibleWhen(this::hasFill));
        this.plasmaSpeed = this.register(new NumberSetting(
            "Shader Speed", 
            1.0, 
            0.1, 
            5.0, 
            0.1, 
            "x").configKey("render.armtweaks.fill.plasma.speed")
            .visibleWhen(() -> this.hasPlasma() || 
            this.hasAurora()));
        this.glassBlur = this.register(new NumberSetting(
            "Glass Blur", 
            19.0, 
            0.0, 
            60.0, 
            1.0, 
            "px").configKey("render.armtweaks.fill.glass.blur")
            .visibleWhen(this::hasGlass));
        this.mirror = this.register(new BooleanSetting("Mirror", true).configKey("render.armtweaks.fill.glass.mirror")
            .visibleWhen(() -> this.hasGlass() && 
            !this.hasElectric()));
        this.glowRadius = this.register(new NumberSetting(
            "Glow Radius", 
            18.0, 
            1.0, 
            50.0, 
            1.0, 
            "px").configKey("render.armtweaks.fill.glow.radius")
            .visibleWhen(() -> this.hasGlow() && 
            !this.hasElectric()));
        this.glowStrength = this.register(new NumberSetting(
            "Glow Strength", 
            1.0, 
            0.0, 
            1.0, 
            0.01, 
            "").configKey("render.armtweaks.fill.glow.strength")
            .visibleWhen(this::hasGlow));
        this.flame = this.register(new BooleanSetting("Flame", true).configKey("render.armtweaks.fill.glow.flame")
            .visibleWhen(() -> this.hasGlow() && 
            !this.hasElectric()));
        this.flameSpeed = this.register(new NumberSetting(
            "Flame Speed", 
            1.1, 
            0.1, 
            5.0, 
            0.1, 
            "x").configKey("render.armtweaks.fill.glow.flameSpeed")
            .visibleWhen(this::hasFlame));
        this.flameTrail = this.register(new NumberSetting(
            "Flame Trail", 
            1.0, 
            0.0, 
            1.0, 
            0.01, 
            "").configKey("render.armtweaks.fill.glow.flameTrail")
            .visibleWhen(this::hasFlame));
        this.outlineThickness = this.register(new NumberSetting(
            "Outline Thickness", 
            1.5, 
            0.1, 
            5.0, 
            0.1, 
            "px").configKey("render.armtweaks.fill.outline.thickness")
            .visibleWhen(this::hasOutline));
    }
}
