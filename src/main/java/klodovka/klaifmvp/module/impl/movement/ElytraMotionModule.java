package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.combat.ElytraTargetModule;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class ElytraMotionModule extends Module implements MinecraftAccess {

    private static final double TARGET_Y_PREDICT = 2.0;

    private final BooleanSetting restoreSpeed;

    private Vec3 savedVelocity;

    public static ElytraMotionModule INSTANCE;

    public final NumberSetting attackDistance = this.register(new NumberSetting("Distance", 3.0, 1.0, 5.0, 0.1, " blocks"));

    public ElytraMotionModule() {
        super("ElytraMotion", "Hovers on elytra in front of the opponent", ModuleCategory.MOVEMENT, -1);
        this.restoreSpeed = this.register(new BooleanSetting("Restore speed", true));
        INSTANCE = this;
    }

    @Override
    public void onDisable() {
        this.savedVelocity = null;
        super.onDisable();
    }

    public static Vec3 applyGlideVelocity(LocalPlayer player, Vec3 vector) {
        ElytraMotionModule elytraMotionModule = INSTANCE;
        return elytraMotionModule != null && elytraMotionModule.isEnabled() ? elytraMotionModule.handleGlide(player, vector) : vector;
    }

    private Vec3 handleGlide(LocalPlayer player, Vec3 savedVelocity) {
        if (this.shouldStop(player)) {
            if (this.restoreSpeed.getValue() && this.savedVelocity == null) {
                this.savedVelocity = savedVelocity;
            }
            return Vec3.ZERO;
        } else if (this.restoreSpeed.getValue() && this.savedVelocity != null) {
            Vec3 vector = this.savedVelocity;
            this.savedVelocity = null;
            return vector;
        } else {
            return savedVelocity;
        }
    }

    @Override
    public void onEnable() {
        this.savedVelocity = null;
        super.onEnable();
    }

    private boolean shouldStop(LocalPlayer player) {
        if (!player.isFallFlying()) {
            return false;
        }
        AuraModule aura = (AuraModule) ModuleManager.INSTANCE.getEnabled(AuraModule.class);
        if (aura == null) {
            return false;
        }
        LivingEntity target = aura.getTarget();
        if (target == null) {
            return false;
        }
        Vec3 center = target.getBoundingBox().getCenter();
        Vec3 predicted = center.add(0.0, (target.getY() - target.yo) * 2.0, 0.0);
        if (!(player.getEyePosition().distanceTo(predicted) < this.attackDistance.getValue())) {
            return false;
        }
        ElytraTargetModule pursuit = (ElytraTargetModule) ModuleManager.INSTANCE.getEnabled(ElytraTargetModule.class);
        return pursuit == null || !pursuit.isPursuing(target);
    }
}
