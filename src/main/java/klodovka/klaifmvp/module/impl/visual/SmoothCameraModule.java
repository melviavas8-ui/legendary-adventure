package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.world.SpawnCameraAnimation;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class SmoothCameraModule extends Module {

    private Entity teleportPlayer;

    private final SpawnCameraAnimation teleport = new SpawnCameraAnimation();

    private Object teleportLevel;

    public final NumberSetting smooth = this.register(new NumberSetting("Smooth", 0.08, 0.01, 0.3, 0.01, ""));

    public static SmoothCameraModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(SmoothCameraModule.class);
    }

    public float smoothingFactor() {
        return this.smooth.getValue().floatValue();
    }

    public SmoothCameraModule() {
        super("Smooth Camera", "Плавная камера и быстрые плавные переходы при телепортации в любом виде", ModuleCategory.VISUAL, -1);
    }

    @Override
    public void onDisable() {
        this.teleport.reset();
        this.teleportPlayer = null;
        this.teleportLevel = null;
    }

    public Vec3 teleportPosition(Entity entity, Vec3 vector) {
        if (entity == this.teleportPlayer && Minecraft.getInstance().level == this.teleportLevel && entity.isAlive()) {
            Vec3 vector2 = this.teleport.sample(vector, System.nanoTime());
            if (vector2 == null) {
                this.teleportPlayer = null;
                this.teleportLevel = null;
            }
            return vector2;
        } else {
            this.teleport.reset();
            this.teleportPlayer = null;
            this.teleportLevel = null;
            return null;
        }
    }

    public void onTeleport(Entity teleportPlayer, Vec3 vector) {
        this.teleportPlayer = teleportPlayer;
        this.teleportLevel = Minecraft.getInstance().level;
        this.teleport.start(vector, System.nanoTime());
    }
}
