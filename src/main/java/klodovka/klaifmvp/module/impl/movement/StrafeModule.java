package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.util.PowderSnow;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class StrafeModule extends Module {

    public final NumberSetting strafeRadius;

    public final NumberSetting waterSpeed;

    public final BooleanSetting waterStrafe;

    public final BooleanSetting targetStrafe;

    public final NumberSetting enemyAuraDistance;

    public final BooleanSetting autoJump;

    public final NumberSetting customSpeed;

    public final BooleanSetting evadeAura;

    public final BooleanSetting damageBoost;

    private int strafeDirection;

    private double oldSpeed;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "HvH", "HvH", "Matrix", "Custom"));

    public final NumberSetting boostPower;

    static void setHorizontal(LocalPlayer player, float var1, double var2) {
        double var4 = Math.toRadians(var1);
        Vec3 deltaMovement = player.getDeltaMovement();
        player.setDeltaMovement(-Math.sin(var4) * var2, deltaMovement.y, Math.cos(var4) * var2);
    }

    static float movementYaw(LocalPlayer player, Vec2 movement) {
        float forward = movement.y;
        float strafe = movement.x;
        float yaw = player.getYRot();
        if (forward == 0.0F) {
            if (strafe > 0.0F) {
                yaw -= 90.0F;
            } else if (strafe < 0.0F) {
                yaw += 90.0F;
            }
        } else {
            if (strafe > 0.0F) {
                yaw += forward > 0.0F ? -45.0F : 45.0F;
            } else if (strafe < 0.0F) {
                yaw += forward > 0.0F ? 45.0F : -45.0F;
            }
            if (forward < 0.0F) {
                yaw += 180.0F;
            }
        }
        return yaw;
    }

    @Override
    public void onEnable() {
        this.oldSpeed = 0.0;
    }

    private float targetStrafeYaw(LocalPlayer player, LivingEntity target) {
        double deltaX = target.getX() - player.getX();
        double deltaZ = target.getZ() - player.getZ();
        double distance = Math.hypot(deltaX, deltaZ);
        float yaw = (float) Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0F;
        if (player.horizontalCollision) {
            this.strafeDirection = -this.strafeDirection;
        }
        double radius;
        if (this.evadeAura.getValue()) {
            radius = player.getAttackStrengthScale(0.5F) < 0.88F ? this.enemyAuraDistance.getValue() : this.strafeRadius.getValue();
        } else {
            radius = this.strafeRadius.getValue();
        }
        if (distance > radius + 0.3) {
            return yaw + 45.0F * this.strafeDirection;
        }
        if (distance < radius - 0.3) {
            yaw += 180.0F;
            return yaw + 35.0F * this.strafeDirection;
        }
        return yaw + 90.0F * this.strafeDirection;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player == null || event.getClient().level == null) {
            this.oldSpeed = 0.0;
            return;
        }
        if (player.isSpectator() || 
            player.isInLava() || 
            player.isFallFlying() || 
            player.getAbilities().flying || 
            PowderSnow.isInPowderSnow(player)) {
            this.oldSpeed = 0.0;
            return;
        }
        Vec2 movement = player.input.getMoveVector();
        if (movement.lengthSquared() <= 0.0F) {
            this.oldSpeed = 0.0;
            Vec3 velocity = player.getDeltaMovement();
            player.setDeltaMovement(0.0, velocity.y, 0.0);
            return;
        }
        if (this.autoJump.getValue() && player.onGround() && !player.isInWater()) {
            player.jumpFromGround();
        }
        double speed;
        if (player.isInWater()) {
            if (this.waterStrafe.getValue()) {
                speed = this.waterSpeed.getValue();
            } else if (this.mode.is("Custom")) {
                speed = this.customSpeed.getValue();
            } else if (this.mode.is("Matrix")) {
                Vec3 velocity = player.getDeltaMovement();
                speed = Math.max(Math.hypot(velocity.x, velocity.z), 0.26);
            } else {
                Vec3 velocity = player.getDeltaMovement();
                speed = player.onGround() ? baseSpeed(player) : Math.max(Math.hypot(velocity.x, velocity.z), this.oldSpeed * 0.985);
                this.oldSpeed = speed;
            }
        } else if (this.mode.is("Custom")) {
            speed = this.customSpeed.getValue();
        } else if (this.mode.is("Matrix")) {
            Vec3 velocity = player.getDeltaMovement();
            speed = Math.max(Math.hypot(velocity.x, velocity.z), 0.26);
        } else {
            Vec3 velocity = player.getDeltaMovement();
            speed = player.onGround() ? baseSpeed(player) : Math.max(Math.hypot(velocity.x, velocity.z), this.oldSpeed * 0.985);
            this.oldSpeed = speed;
        }
        if (this.damageBoost.getValue() && player.hurtTime > 0) {
            speed *= this.boostPower.getValue();
        }
        float yaw = movementYaw(player, movement);
        if (this.targetStrafe.getValue()) {
            AuraModule aura = AuraModule.getEnabled();
            if (aura != null) {
                LivingEntity target = aura.getTarget();
                if (target != null && target.isAlive() && !FakePlayers.isFakePlayer(target)) {
                    yaw = this.targetStrafeYaw(player, target);
                }
            }
        }
        setHorizontal(player, yaw, speed);
    }

    @Override
    public void onDisable() {
        this.oldSpeed = 0.0;
    }

    static double baseSpeed(LocalPlayer player) {
        double speed = 0.2873;
        MobEffectInstance effect = player.getEffect(MobEffects.SPEED);
        if (effect != null) {
            speed *= 0.2 * (effect.getAmplifier() + 1) + 1.0;
        }
        return speed;
    }

    public StrafeModule() {
        super("Strafe", "Improves air and water strafing", ModuleCategory.MOVEMENT, -1);
        this.customSpeed = this.register(new NumberSetting("Speed", 0.55, 0.2, 2.5, 0.05, ""));
        this.damageBoost = this.register(new BooleanSetting("Damage Boost", true));
        this.boostPower = this.register(new NumberSetting("Boost Power", 1.4, 1.0, 3.0, 0.1, "x"));
        this.autoJump = this.register(new BooleanSetting("Auto Jump", true));
        this.targetStrafe = this.register(new BooleanSetting("Target Strafe", false));
        this.strafeRadius = this.register(new NumberSetting("Strafe Radius", 2.2, 0.5, 5.0, 0.1, ""));
        this.evadeAura = this.register(new BooleanSetting("Evade Aura", false));
        this.enemyAuraDistance = this.register(new NumberSetting("Enemy Aura Distance", 5.0, 1.0, 7.0, 0.1, ""));
        this.waterStrafe = this.register(new BooleanSetting("Water Strafe", true));
        this.waterSpeed = this.register(new NumberSetting("Water Speed", 0.55, 0.2, 2.0, 0.05, ""));
        this.strafeDirection = 1;
        this.customSpeed.visibleWhen(() -> this.mode.is("Custom"));
        this.boostPower.visibleWhen(this.damageBoost::getValue);
        this.strafeRadius.visibleWhen(this.targetStrafe::getValue);
        this.evadeAura.visibleWhen(this.targetStrafe::getValue);
        this.enemyAuraDistance.visibleWhen(() -> this.targetStrafe.getValue() && this.evadeAura.getValue());
        this.waterSpeed.visibleWhen(this.waterStrafe::getValue);
    }
}
