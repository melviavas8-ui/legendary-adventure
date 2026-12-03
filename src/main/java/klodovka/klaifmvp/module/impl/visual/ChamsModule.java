package klodovka.klaifmvp.module.impl.visual;

import java.util.List;
import java.util.Set;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

public final class ChamsModule extends Module {

    public final NumberSetting glassBlur;

    public static final String MODE_INTERNAL = "Internal";

    public static final String SHADER_PLASMA = "Plasma";

    public static final String MODE_EXTERNAL = "External";

    public static final String SHADER_MAGMA = "Magma";

    public final NumberSetting shaderSpeed;

    public final BooleanSetting hitGlass;

    public static final String TARGET_PLAYERS = "Players";

    public final BooleanSetting additiveBlending;

    public static final String EFFECT_SHADER_FILL = "Shader Fill";

    public final MultiSelectSetting targets = this.register(new MultiSelectSetting(
        "Targets", 
        Set.of("Players", "Hostile"), 
        "Players", 
        "Hostile", 
        "Passive", 
        "Items").configKey("render.chams.targets"));

    public final NumberSetting distance = this.register(new NumberSetting(
        "Distance", 
        96.0, 
        8.0, 
        192.0, 
        1.0, 
        " blocks").configKey("render.chams.distance"));

    public final ModeSetting shader;

    public static final String EFFECT_SOLID = "Solid";

    public static final String TARGET_HOSTILE = "Hostile";

    public static final String EFFECT_GLOW = "Glow";

    public static final String SHADER_HOLOGRAM = "Hologram";

    public static final String EFFECT_GLASS = "Glass";

    public final ColorSetting color;

    public static final String SHADER_NEBULA = "Nebula";

    public static final String TARGET_PASSIVE = "Passive";

    public static final String TARGET_ITEMS = "Items";

    public final NumberSetting outlineThickness;

    public final NumberSetting glowStrength;

    public final NumberSetting glowRadius;

    public final MultiSelectSetting effects = this.register(new MultiSelectSetting(
        "Effect", 
        List.of("Shader Fill", "Glow"), 
        "Shader Fill", 
        "Solid", 
        "Glass", 
        "Outline", 
        "Glow").configKey("render.chams.effect"));

    public final ModeSetting colorMode;

    public static final String MODE_BOTH = "Both";

    public final ModeSetting mode = this.register(new ModeSetting(
        "Mode", 
        "External", 
        "External", 
        "Internal", 
        "Both").configKey("render.chams.mode"));

    public static final String EFFECT_OUTLINE = "Outline";

    public static final String SHADER_SOLO = "Solo";

    public final BooleanSetting originalTexture = this.register(new BooleanSetting("Original Texture", false).configKey("render.chams.originalTexture"));

    public final BooleanSetting mirror;

    public final NumberSetting opacity;

    public boolean hasOutline() {
        return this.effects.isSelected("Outline");
    }

    public boolean keepsOriginalModel() {
        return this.originalTexture.getValue();
    }

    public ChamsModule() {
        super("Chams", "Replace selected entity models with shader silhouettes", ModuleCategory.VISUAL, -1);
        this.shader = this.register(new ModeSetting(
            "Shader", 
            "Plasma", 
            "Plasma", 
            "Nebula", 
            "Hologram", 
            "Magma", 
            "Solo").configKey("render.chams.shader")
            .visibleWhen(this::hasShaderFill));
        this.shaderSpeed = this.register(new NumberSetting(
            "Shader Speed", 
            4.0, 
            0.1, 
            8.0, 
            0.1, 
            "x").configKey("render.chams.shader.speed")
            .visibleWhen(() -> this.hasShaderFill() && 
            !this.shader.is("Solo")));
        this.hitGlass = this.register(new BooleanSetting("Hit glass", false).configKey("render.chams.hitGlass"));
        this.colorMode = this.register(SyncedColor.setting().configKey("render.chams.colorMode"));
        this.color = this.register(new ColorSetting("Visible Color", -8812853).configKey("render.chams.color")
            .visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.opacity = this.register(new NumberSetting("Opacity", 1.0, 0.0, 1.0, 0.01, "").configKey("render.chams.opacity"));
        this.outlineThickness = this.register(new NumberSetting(
            "Outline Thickness", 
            1.5, 
            0.5, 
            5.0, 
            0.1, 
            "px").configKey("render.chams.thickness")
            .visibleWhen(this::hasOutline));
        this.glowRadius = this.register(new NumberSetting(
            "Glow Radius", 
            1.3, 
            0.5, 
            8.0, 
            0.1, 
            "x").configKey("render.chams.glowRadius")
            .visibleWhen(this::hasGlow));
        this.glowStrength = this.register(new NumberSetting(
            "Glow Strength", 
            0.33, 
            0.0, 
            3.0, 
            0.01, 
            "x").configKey("render.chams.glowStrength")
            .visibleWhen(this::hasGlow));
        this.additiveBlending = this.register(new BooleanSetting("Additive Glow", true).configKey("render.chams.blending")
            .visibleWhen(this::hasGlow));
        this.glassBlur = this.register(new NumberSetting(
            "Glass Blur", 
            0.0, 
            0.0, 
            60.0, 
            1.0, 
            "px").configKey("render.chams.glassBlur")
            .visibleWhen(this::hasGlass));
        this.mirror = this.register(new BooleanSetting("Mirror", true).configKey("render.chams.mirror").visibleWhen(this::hasGlass));
    }

    public boolean hasShaderFill() {
        return this.effects.isSelected("Shader Fill");
    }

    public boolean shouldRender(Entity entity) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || 
            entity == null || 
            entity == client.player && 
            client.options.getCameraType()
            .isFirstPerson() || 
            entity.isRemoved() || 
            !entity.isAlive() || 
            client.player.distanceToSqr(entity) > this.distance.getValue() * this.distance.getValue()) {
            return false;
        } else if (entity instanceof Player) {
            return this.targets.isSelected("Players");
        } else if (entity instanceof Display || 
            entity instanceof Interaction || 
            entity instanceof Marker || 
            entity instanceof ArmorStand armorStand && 
            (armorStand.isMarker() || 
            armorStand.isInvisible())) {
            return false;
        } else if (!(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb)) {
            MobCategory category = entity.getType().getCategory();
            return category == MobCategory.MONSTER ? this.targets.isSelected("Hostile") : this.targets.isSelected("Passive");
        } else {
            return this.targets.isSelected("Items");
        }
    }

    public boolean usesInternal() {
        return this.mode.is("Internal") || this.mode.is("Both");
    }

    public boolean hasGlow() {
        return this.effects.isSelected("Glow") && this.usesExternal();
    }

    public int resolvedColor() {
        return SyncedColor.resolve(this.colorMode, this.color);
    }

    public boolean usesExternal() {
        return this.mode.is("External") || this.mode.is("Both");
    }

    public boolean hasSolid() {
        return this.effects.isSelected("Solid");
    }

    public boolean hasGlass() {
        return this.effects.isSelected("Glass");
    }

    public boolean hasAnyVisual() {
        return this.hasShaderFill() || this.hasSolid() || this.hasGlass() || this.hasOutline() || this.hasGlow() || this.usesInternal();
    }

    public static ChamsModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(ChamsModule.class);
    }
}
