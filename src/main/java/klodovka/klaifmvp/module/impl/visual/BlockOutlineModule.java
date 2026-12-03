package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;

public final class BlockOutlineModule extends Module {

    public final ColorSetting tint;

    public static final String VARIANT_EMBER = "Ember";

    public final NumberSetting shaderSpeed;

    public static final String VARIANT_CRYSTAL = "Лёд";

    public final NumberSetting shaderIntensity;

    public final NumberSetting opacity;

    public static final String VARIANT_MERCURY = "Жидкий металл";

    public final ModeSetting colorMode;

    public final ModeSetting variant = this.register(new ModeSetting(
        "Шейдер", 
        "Ember", 
        "Ember", 
        "Жидкий металл", 
        "Лёд").configKey("blockoutline.v2.shader"));

    public boolean usesShader() {
        return true;
    }

    public int resolvedTint() {
        return SyncedColor.resolve(this.colorMode, this.tint);
    }

    public static BlockOutlineModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(BlockOutlineModule.class);
    }

    public BlockOutlineModule() {
        super("BlockOutline", "Шейдерная подсветка выбранного блока", ModuleCategory.VISUAL, -1);
        this.colorMode = this.register(SyncedColor.setting().configKey("blockoutline.v2.colorMode"));
        this.tint = this.register(new ColorSetting("Цвет", -2578689).configKey("blockoutline.v2.color")
            .visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.opacity = this.register(new NumberSetting("Заливка", 85.0, 0.0, 100.0, 1.0, "%").configKey("blockoutline.v2.opacity"));
        this.shaderIntensity = this.register(new NumberSetting(
            "Яркость", 
            100.0, 
            25.0, 
            200.0, 
            5.0, 
            "%").configKey("blockoutline.v2.brightness"));
        this.shaderSpeed = this.register(new NumberSetting("Скорость", 1.0, 0.0, 3.0, 0.05, "x").configKey("blockoutline.v2.speed"));
    }
}
