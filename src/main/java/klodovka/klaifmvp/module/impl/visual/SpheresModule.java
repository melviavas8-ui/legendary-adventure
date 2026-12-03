package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.animation.AnimationClock;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.world.SphereTrailHistory;
import klodovka.klaifmvp.render.world.SphereTrailRenderer;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

public final class SpheresModule extends Module implements MinecraftAccess {

    private ClientLevel world;

    private final AnimationClock clock;

    public final ColorSetting color;

    private final SphereTrailRenderer renderer;

    public final NumberSetting particleSize;

    public final NumberSetting speed;

    private final SphereTrailHistory motion;

    public final ModeSetting colorMode;

    public final NumberSetting trailLength = this.register(new NumberSetting("Длина шлейфа", 40.0, 10.0, 50.0, 1.0));

    private void clear() {
        this.motion.reset();
        this.clock.reset();
        this.world = null;
        this.renderer.release();
    }

    @Override
    public void onDisable() {
        this.clear();
    }

    public SpheresModule() {
        super("Spheres", "Три светящихся шлейфа вокруг игрока", ModuleCategory.VISUAL, -1);
        this.particleSize = this.register(new NumberSetting("Размер частиц", 0.6, 0.3, 1.2, 0.05));
        this.speed = this.register(new NumberSetting("Скорость призраков", 3.0, 1.0, 10.0, 0.5));
        this.colorMode = this.register(SyncedColor.setting());
        this.color = this.register(new ColorSetting("Color", -21952).visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.motion = new SphereTrailHistory();
        this.renderer = new SphereTrailRenderer();
        this.clock = new AnimationClock();
    }

    public static SpheresModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(SpheresModule.class);
    }

    public void renderWorld(float var1) {
        if (mc.level != null && mc.player != null && mc.gameRenderer != null && !mc.options.getCameraType().isFirstPerson()) {
            if (this.world != mc.level) {
                this.motion.reset();
                this.clock.reset();
                this.world = mc.level;
            }
            double previousTime = this.clock.advance(System.nanoTime(), mc.isPaused());
            Vec3 vector = WorldProjection.interpolatedPosition(mc.player, var1);
            this.motion.update(vector.x, vector.y, vector.z, previousTime, this.trailLength.getValue().intValue() * 30);
            this.renderer.render(
                this.motion, 
                previousTime, 
                this.speed.getValue()
                .floatValue(), 
                this.particleSize.getValue()
                .floatValue(), 
                SyncedColor.resolve(this.colorMode, this.color));
        } else {
            this.motion.reset();
            this.clock.reset();
            this.world = null;
        }
    }

    @Subscribe
    public void onResourceReload(ResourceReloadEvent event) {
        this.clear();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clear();
    }
}
