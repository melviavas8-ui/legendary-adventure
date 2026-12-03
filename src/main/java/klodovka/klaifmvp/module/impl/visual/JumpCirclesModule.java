package klodovka.klaifmvp.module.impl.visual;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.player.PlayerJumpEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.world.JumpWaveRenderer;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import net.minecraft.world.phys.Vec3;

public final class JumpCirclesModule extends Module implements MinecraftAccess {

    public final ModeSetting colorMode;

    private final List<Circle> circles;

    public final NumberSetting intensity;

    public final NumberSetting lifetime = this.register(new NumberSetting("Lifetime", 1100.0, 200.0, 3000.0, 10.0, " ms"));

    public final NumberSetting radius;

    public final NumberSetting distortion;

    public final NumberSetting speed = this.register(new NumberSetting("Speed", 1.0, 0.25, 3.0, 0.05, "x"));

    private final JumpWaveRenderer renderer;

    public final ColorSetting color;

    public static JumpCirclesModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(JumpCirclesModule.class);
    }

    @Subscribe
    public void jump(PlayerJumpEvent event) {
        if (this.circles.size() >= 6) {
            this.circles.removeFirst();
        }
        this.circles.add(new Circle(event.getPosition(), System.nanoTime(), (float) (this.lifetime.getValue() / this.speed.getValue())));
    }

    @Override
    public void onDisable() {
        this.circles.clear();
        this.renderer.release();
    }

    public void renderWorld() {
        if (mc.level != null && mc.player != null) {
            long var1 = System.nanoTime();
            this.circles.removeIf(circle -> (var1 - circle.start) / 1000000.0 >= circle.duration);
            for (Circle circle2 : this.circles) {
                if (VisibilityVolumes.visible(circle2.position, this.radius.getValue() / 0.68)) {
                    float var5 = (float) ((var1 - circle2.start) / 1000000.0 / circle2.duration);
                    float var6 = 1.0F - (1.0F - var5) * (1.0F - var5) * (1.0F - var5);
                    float var7 = (float) (Math.min(1.0, var5 / 0.08) * (1.0F - var5) * (1.0F - var5));
                    this.renderer.render(
                        circle2.position, 
                        this.radius.getValue()
                        .floatValue() / 0.68F, 
                        var6, 
                        this.intensity.getValue()
                        .floatValue(), 
                        var7, 
                        SyncedColor.resolve(this.colorMode, this.color), 
                        this.distortion.getValue()
                        .floatValue());
                }
            }
        }
    }

    public JumpCirclesModule() {
        super("JumpCircles", "Flowing shader rings with soft energy glow", ModuleCategory.VISUAL, -1);
        this.radius = this.register(new NumberSetting("Radius", 1.5, 0.5, 5.0, 0.1, " blocks"));
        this.intensity = this.register(new NumberSetting("Glow Intensity", 1.0, 0.2, 2.0, 0.05, "x"));
        this.distortion = this.register(new NumberSetting("Distortion", 1.3, 0.0, 3.0, 0.05, "x"));
        this.colorMode = this.register(SyncedColor.setting());
        this.color = this.register(new ColorSetting("Color", -2578689).visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.circles = new ArrayList<>();
        this.renderer = new JumpWaveRenderer();
    }

    @Subscribe
    public void leave(WorldLeaveEvent event) {
        this.circles.clear();
        this.renderer.release();
    }

    record Circle(Vec3 position, long start, float duration) {
    }
}
