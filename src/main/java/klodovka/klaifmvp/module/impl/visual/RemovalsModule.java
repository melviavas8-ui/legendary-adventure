package klodovka.klaifmvp.module.impl.visual;

import java.util.Set;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;

public final class RemovalsModule extends Module {

    private final NumberSetting eatVolume;

    private final NumberSetting fireworkVolume;

    private boolean cobwebHidden;

    private final NumberSetting hurtVolume;

    private final NumberSetting totemVolume;

    private final MultiSelectSetting world;

    private static RemovalsModule instance;

    private final NumberSetting hitVolume;

    private final NumberSetting wardenVolume;

    private final NumberSetting stepVolume;

    private final MultiSelectSetting sounds;

    private final MultiSelectSetting overlay = this.register(new MultiSelectSetting(
        "Overlay", 
        Set.of("Fire", "Bad Effects"), 
        "Fire", 
        "Bad Effects", 
        "Shaking", 
        "Totem Overlay", 
        "Scoreboard", 
        "Boss Bar", 
        "Camera Clip", 
        "Blocks"));

    public static boolean shouldRemoveTotemOverlay() {
        return active() && instance.overlay.isSelected("Totem Overlay");
    }

    public static boolean shouldRemoveWeather() {
        return active() && instance.world.isSelected("Weather");
    }

    public static boolean shouldRemoveArmorStand(EntityRenderState entityRenderState) {
        return active() && 
            instance.world.isSelected("Armor Stands") && 
            entityRenderState instanceof ArmorStandRenderState armorStandRenderState && 
            !armorStandRenderState.isInvisible;
    }

    private void updateCobwebVisibility() {
        boolean cobwebHidden = shouldRemoveCobweb();
        if (this.cobwebHidden != cobwebHidden) {
            this.cobwebHidden = cobwebHidden;
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                client.levelExtractor.allChanged();
            }
        }
    }

    public static boolean shouldRemoveFireOverlay() {
        return active() && instance.overlay.isSelected("Fire");
    }

    public static boolean shouldRemoveScoreboard() {
        return active() && instance.overlay.isSelected("Scoreboard");
    }

    public static boolean shouldRemoveBadEffectsVisuals() {
        return active() && instance.overlay.isSelected("Bad Effects");
    }

    private static boolean active() {
        return instance != null && instance.isEnabled();
    }

    public RemovalsModule() {
        super("Removals", "Hides distracting overlays, world effects, particles, and sounds.", ModuleCategory.VISUAL, -1);
        this.world = this.register(new MultiSelectSetting(
            "World", 
            Set.of("Weather"), 
            "Weather", 
            "Cobweb", 
            "Armor Stands", 
            "Totem Particles", 
            "Effects"));
        this.sounds = this.register(new MultiSelectSetting(
            "Sounds", 
            Set.of(), 
            "Hit", 
            "Hurt", 
            "Totem", 
            "Step", 
            "Eat", 
            "Firework", 
            "Warden"));
        this.hitVolume = this.register(new NumberSetting(
            "Hit Volume", 
            0.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.sounds.isSelected("Hit")));
        this.hurtVolume = this.register(new NumberSetting(
            "Hurt Volume", 
            0.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.sounds.isSelected("Hurt")));
        this.totemVolume = this.register(new NumberSetting(
            "Totem Volume", 
            0.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.sounds.isSelected("Totem")));
        this.stepVolume = this.register(new NumberSetting(
            "Step Volume", 
            0.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.sounds.isSelected("Step")));
        this.eatVolume = this.register(new NumberSetting(
            "Eat Volume", 
            0.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.sounds.isSelected("Eat")));
        this.fireworkVolume = this.register(new NumberSetting(
            "Firework Volume", 
            0.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.sounds.isSelected("Firework")));
        this.wardenVolume = this.register(new NumberSetting(
            "Warden Volume", 
            0.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.sounds.isSelected("Warden")));
        instance = this;
    }

    @Override
    public void onStateChanged() {
        this.updateCobwebVisibility();
        super.onStateChanged();
    }

    public static boolean shouldRemoveShaking() {
        return active() && instance.overlay.isSelected("Shaking");
    }

    public static boolean shouldRemoveSound(SoundEvent event) {
        return getSoundVolume(event) <= 0.0F;
    }

    @Override
    public void onDisable() {
        this.updateCobwebVisibility();
    }

    public static boolean shouldRemoveCameraClip() {
        return active() && instance.overlay.isSelected("Camera Clip");
    }

    public static boolean shouldRemoveBossBar() {
        return active() && instance.overlay.isSelected("Boss Bar");
    }

    public static boolean shouldRemoveCobweb() {
        return active() && instance.world.isSelected("Cobweb");
    }

    public static boolean shouldRemoveParticle(ParticleOptions particleOptions) {
        if (active() && particleOptions != null) {
            return instance.world.isSelected("Totem Particles") && 
                particleOptions.getType() == ParticleTypes.TOTEM_OF_UNDYING ? true : instance.world.isSelected("Effects");
        } else {
            return false;
        }
    }

    public static boolean shouldRemoveBlocksOverlay() {
        return active() && instance.overlay.isSelected("Blocks");
    }

    public static float getSoundVolume(SoundEvent event) {
        if (active() && event != null) {
            String path = event.location().getPath();
            if (instance.sounds.isSelected("Totem") && path.contains("totem")) {
                return instance.totemVolume.getValue().floatValue() / 100.0F;
            } else if (instance.sounds.isSelected("Firework") && path.contains("firework")) {
                return instance.fireworkVolume.getValue().floatValue() / 100.0F;
            } else if (instance.sounds.isSelected("Step") && path.contains("step")) {
                return instance.stepVolume.getValue().floatValue() / 100.0F;
            } else if (!instance.sounds.isSelected("Eat") || !path.contains("eat") && !path.contains("drink") && !path.contains("burp")) {
                if (!instance.sounds.isSelected("Hit") || !path.contains("attack") && !path.contains("hit")) {
                    if (!instance.sounds.isSelected("Warden") || 
                        !path.contains("warden") && 
                        !path.contains("sculk_sensor") && 
                        !path.contains("sculk_shrieker") && 
                        !path.contains("shriek")) {
                        return instance.sounds.isSelected("Hurt") && 
                            path.contains("hurt") ? instance.hurtVolume.getValue()
                            .floatValue() / 100.0F : 1.0F;
                    } else {
                        return instance.wardenVolume.getValue().floatValue() / 100.0F;
                    }
                } else {
                    return instance.hitVolume.getValue().floatValue() / 100.0F;
                }
            } else {
                return instance.eatVolume.getValue().floatValue() / 100.0F;
            }
        } else {
            return 1.0F;
        }
    }

    @Override
    public void onEnable() {
        this.updateCobwebVisibility();
    }
}
