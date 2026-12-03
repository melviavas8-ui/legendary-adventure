package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public final class CrystalChamsModule extends Module {

    public final BooleanSetting hideOriginal;

    public static final String SHADER_PLASMA = "Plasma";

    public final BooleanSetting glow;

    public static final String SHADER_MAGMA = "Magma";

    public final NumberSetting glowStrength;

    public final NumberSetting opacity;

    public final ColorSetting color;

    public final BooleanSetting throughWalls = this.register(new BooleanSetting("Through Walls", true).configKey("render.crystalchams.throughWalls"));

    public final BooleanSetting outline;

    public final BooleanSetting additiveGlow;

    public static final String SHADER_NEBULA = "Nebula";

    public final NumberSetting shaderSpeed;

    public final NumberSetting distance;

    public final NumberSetting glowRadius;

    public final ModeSetting shader;

    public static final String SHADER_HOLOGRAM = "Hologram";

    public final ModeSetting colorMode;

    public final NumberSetting outlineThickness;

    public int resolvedColor() {
        return SyncedColor.resolve(this.colorMode, this.color);
    }

    public static CrystalChamsModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(CrystalChamsModule.class);
    }

    public CrystalChamsModule() {
        super("CrystalChams", "Beautiful crystal silhouette visible through walls", ModuleCategory.VISUAL, -1);
        this.hideOriginal = this.register(new BooleanSetting("Hide Original", true).configKey("render.crystalchams.hideOriginal"));
        this.colorMode = this.register(SyncedColor.setting().configKey("render.crystalchams.colorMode"));
        this.color = this.register(new ColorSetting("Color", -4166401).configKey("render.crystalchams.color")
            .visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.shader = this.register(new ModeSetting(
            "Shader", 
            "Plasma", 
            "Plasma", 
            "Nebula", 
            "Hologram", 
            "Magma").configKey("render.crystalchams.shader"));
        this.shaderSpeed = this.register(new NumberSetting(
            "Shader Speed", 
            4.0, 
            0.1, 
            8.0, 
            0.1, 
            "x").configKey("render.crystalchams.shader.speed"));
        this.opacity = this.register(new NumberSetting("Opacity", 0.85, 0.05, 1.0, 0.01, "").configKey("render.crystalchams.opacity"));
        this.outline = this.register(new BooleanSetting("Outline", true).configKey("render.crystalchams.outline"));
        this.outlineThickness = this.register(new NumberSetting(
            "Outline Thickness", 
            1.5, 
            0.5, 
            5.0, 
            0.1, 
            "px").configKey("render.crystalchams.outlineThickness")
            .visibleWhen(this.outline::getValue));
        this.glow = this.register(new BooleanSetting("Glow", true).configKey("render.crystalchams.glow"));
        this.glowRadius = this.register(new NumberSetting(
            "Glow Radius", 
            2.5, 
            0.5, 
            8.0, 
            0.1, 
            "x").configKey("render.crystalchams.glowRadius")
            .visibleWhen(this.glow::getValue));
        this.glowStrength = this.register(new NumberSetting(
            "Glow Strength", 
            1.2, 
            0.0, 
            3.0, 
            0.01, 
            "x").configKey("render.crystalchams.glowStrength")
            .visibleWhen(this.glow::getValue));
        this.additiveGlow = this.register(new BooleanSetting("Additive Glow", true).configKey("render.crystalchams.additiveGlow")
            .visibleWhen(this.glow::getValue));
        this.distance = this.register(new NumberSetting(
            "Distance", 
            96.0, 
            8.0, 
            192.0, 
            1.0, 
            " blocks").configKey("render.crystalchams.distance"));
    }

    public boolean shouldRender(EndCrystal endCrystal) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && endCrystal != null && !endCrystal.isRemoved() && endCrystal.isAlive()) {
            double var3 = this.distance.getValue();
            return client.player.distanceToSqr(endCrystal) <= var3 * var3;
        } else {
            return false;
        }
    }
}
