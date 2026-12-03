package klodovka.klaifmvp.combat.elytra;

import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.module.impl.combat.ElytraTargetModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.Setting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PredictiveElytraTargeting implements MinecraftAccess {

    public final NumberSetting attackDistance;

    private final ElytraTargetModule owner;

    public final NumberSetting predictTicks;

    private static final float NORMAL_OVERTAKE = 3.7F;

    private AABB hitbox;

    public final BooleanSetting checkAim;

    public final BooleanSetting showHitbox;

    public final ModeSetting overtakeMode;

    public final BooleanSetting overtake;

    public final BooleanSetting hitAfterOvertake;

    public final ModeSetting rotation;

    public final NumberSetting distance;

    public double range() {
        return this.distance.getValue() + this.attackDistance.getValue();
    }

    public boolean overtaking(LivingEntity entity) {
        return this.active() && 
            this.overtake.getValue() && 
            entity != null && 
            entity.isAlive() && 
            entity.level() == mc.level && 
            entity.isFallFlying() && 
            entity.getItemBySlot(EquipmentSlot.CHEST)
            .is(Items.ELYTRA);
    }

    public boolean active() {
        return this.owner.isEnabled() && 
            this.owner.isTestRw() && 
            mc.player != null && 
            mc.level != null && 
            mc.player.isFallFlying() && 
            mc.player.getItemBySlot(EquipmentSlot.CHEST)
            .is(Items.ELYTRA);
    }

    public boolean canHit(LivingEntity entity) {
        Vec3 vector = this.aimPoint(entity);
        if (vector == null) {
            return false;
        } else {
            AABB bounds = boxAt(entity, vector);
            double var4 = this.distance.getValue();
            boolean var6 = !this.overtake.getValue() || !this.checkAim.getValue() || lookHits(bounds, var4 * 2.0);
            boolean var7 = !this.overtake.getValue() || !this.hitAfterOvertake.getValue() || mc.player.distanceToSqr(vector) <= var4 * var4;
            return var6 && var7;
        }
    }

    private static Vec3 normalPoint(LivingEntity entity, float var1) {
        return entity.position()
            .add(0.0, entity.getBbHeight() / 2.0F + 0.5F, 0.0)
            .add(LivingEntity.calculateViewVector(viewPitch(entity), viewYaw(entity))
            .scale(var1));
    }

    private static Vec3 predictPosition(LivingEntity entity, int var1) {
        boolean var2 = entity == mc.player;
        Vec3 vector = var2 ? entity.position() : serverPosition(entity);
        AABB bounds = entity.getBoundingBox().move(vector.subtract(entity.position()));
        Vec3 vector2 = var2 ? entity.getDeltaMovement() : new Vec3(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo);
        float var6 = interpolationYaw(entity);
        float var7 = interpolationPitch(entity);
        float var8 = Mth.wrapDegrees(entity.getYRot() - entity.yRotO);
        float var9 = entity.getXRot() - entity.xRotO;
        double attributeValue = entity.getAttributeValue(Attributes.GRAVITY);
        boolean hasEffect = entity.hasEffect(MobEffects.SLOW_FALLING);
        boolean var13 = true;
        for (int index = 0; index < var1; index++) {
            double var15 = hasEffect && vector2.y <= 0.0 ? Math.min(attributeValue, 0.01) : attributeValue;
            if (var13) {
                var6 += var8;
                var7 = Mth.clamp(var7 + var9, -90.0F, 90.0F);
                var8 *= 0.8F;
                var9 *= 0.8F;
                vector2 = glide(vector2, var6, var7, var15);
            } else {
                vector2 = new Vec3(vector2.x * 0.546, -var15 * 0.98, vector2.z * 0.546);
            }
            Vec3 vector3 = Entity.collideBoundingBox(entity, vector2, bounds, entity.level(), List.of());
            bounds = bounds.move(vector3);
            vector = vector.add(vector3);
            boolean var18 = vector2.x != vector3.x;
            boolean var19 = vector2.y != vector3.y;
            boolean var20 = vector2.z != vector3.z;
            boolean var21 = var19 && vector2.y < 0.0;
            vector2 = new Vec3(var18 ? 0.0 : vector2.x, var19 ? 0.0 : vector2.y, var20 ? 0.0 : vector2.z);
            if (var21) {
                var13 = false;
            }
        }
        return vector;
    }

    private static float interpolationPitch(LivingEntity entity) {
        if (entity == mc.player) {
            return entity.getXRot();
        } else {
            InterpolationHandler interpolation = entity.getInterpolation();
            PositionAndRotation positionAndRotation = interpolation == null ? null : interpolation.target();
            return positionAndRotation != null ? positionAndRotation.xRot() : entity.getXRot();
        }
    }

    public PredictiveElytraTargeting(ElytraTargetModule owner) {
        this.owner = owner;
        this.rotation = this.add(new ModeSetting("Ротация", "Быстрая", "Быстрая", "Текущая"));
        this.overtake = this.add(new BooleanSetting("Перегон", true));
        this.checkAim = this.add(new BooleanSetting("Проверять наводку перегона", true));
        this.hitAfterOvertake = this.add(new BooleanSetting("Бить после перегона", false));
        this.showHitbox = this.add(new BooleanSetting("Отображать хитбокс", false));
        this.overtakeMode = this.add(new ModeSetting("Мод перегона", "Обычный", "Обычный", "Умный"));
        this.distance = this.add(new NumberSetting("Дистанция", 3.0, 1.0, 5.0, 0.1));
        this.attackDistance = this.add(new NumberSetting("Дистанция перед аттакой", 30.0, 1.0, 60.0, 1.0));
        this.predictTicks = this.add(new NumberSetting("Тики предикта", 3.0, 1.0, 20.0, 1.0));
        this.checkAim.visibleWhen(() -> owner.isTestRw() && this.overtake.getValue());
        this.hitAfterOvertake.visibleWhen(() -> owner.isTestRw() && this.overtake.getValue());
        this.overtakeMode.visibleWhen(() -> owner.isTestRw() && this.overtake.getValue());
        this.predictTicks.visibleWhen(() -> owner.isTestRw() && this.overtake.getValue() && this.overtakeMode.is("Умный"));
    }

    private static float viewYaw(LivingEntity entity) {
        if (entity == mc.player) {
            return entity.getYRot();
        } else {
            return entity instanceof Player ? ElytraPrediction.yaw(entity) : entity.getYRot();
        }
    }

    public boolean rotate(LivingEntity entity, LocalPlayer player) {
        Vec3 vector = this.aimPoint(entity);
        if (vector == null) {
            return false;
        } else {
            Vec3 vector2 = vector.add(0.0, entity.getBbHeight() / 2.0F, 0.0);
            Vec3 vector3 = vector2.subtract(player.getEyePosition());
            float var6 = (float) Math.toDegrees(Math.atan2(vector3.z, vector3.x)) - 90.0F;
            float var7 = (float) (-Math.toDegrees(Math.atan2(vector3.y, Math.hypot(vector3.x, vector3.z))));
            float var8 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
            float var9 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
            float var10 = Mth.wrapDegrees(var6 - var8);
            float var11 = var7 - var9;
            if (this.rotation.is("Текущая")) {
                var10 = Mth.clamp(var10, -45.0F, 45.0F);
                var11 = Mth.clamp(var11, -22.0F, 22.0F);
            }
            RotationManager.setRotation(var8 + var10, Mth.clamp(var9 + var11, -90.0F, 90.0F));
            return true;
        }
    }

    public void render(Render3DEvent event) {
        AABB bounds = this.hitbox;
        if (bounds != null && this.showHitbox.getValue() && this.active()) {
            ElytraPursuit.renderBox(event, bounds, -1);
        }
    }

    private static Vec3 serverPosition(LivingEntity entity) {
        InterpolationHandler interpolation = entity.getInterpolation();
        PositionAndRotation positionAndRotation = interpolation == null ? null : interpolation.target();
        return positionAndRotation != null ? positionAndRotation.position() : entity.position();
    }

    public void reset() {
        this.hitbox = null;
    }

    public Vec3 aimPoint(LivingEntity entity) {
        if (entity == null) {
            return null;
        } else {
            Vec3 vector = this.overtakeMode.is("Обычный") ? normalPoint(entity, 3.7F) : predictPosition(entity, (int) this.predictTicks.getValue()
                .doubleValue());
            if (vector != null && this.showHitbox.getValue()) {
                this.hitbox = boxAt(entity, vector);
            }
            return vector;
        }
    }

    private static AABB boxAt(LivingEntity entity, Vec3 vector) {
        double var2 = entity.getBbWidth() / 2.0F;
        return new AABB(vector.x - var2, vector.y, vector.z - var2, vector.x + var2, vector.y + entity.getBbHeight(), vector.z + var2);
    }

    private <S extends Setting<?>> S add(S setting) {
        setting.configKey("TestRW/" + setting.getName());
        setting.visibleWhen(this.owner::isTestRw);
        return this.owner.addTestRw((S) setting);
    }

    private static Vec3 glide(Vec3 vector, float var1, float var2, double var3) {
        Vec3 vector2 = Vec3.directionFromRotation(var2, var1);
        float var6 = var2 * (float) (Math.PI / 180.0);
        double var7 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
        double var9 = vector.horizontalDistance();
        double var11 = Mth.square(Math.cos(var6));
        Vec3 vector3 = vector.add(0.0, var3 * (-1.0 + var11 * 0.75), 0.0);
        if (vector3.y < 0.0 && var7 > 0.0) {
            double var13 = vector3.y * -0.1 * var11;
            vector3 = vector3.add(vector2.x * var13 / var7, var13, vector2.z * var13 / var7);
        }
        if (var6 < 0.0F && var7 > 0.0) {
            double var16 = var9 * -Mth.sin(var6) * 0.04;
            vector3 = vector3.add(-vector2.x * var16 / var7, var16 * 3.2, -vector2.z * var16 / var7);
        }
        if (var7 > 0.0) {
            vector3 = vector3.add((vector2.x / var7 * var9 - vector3.x) * 0.1, 0.0, (vector2.z / var7 * var9 - vector3.z) * 0.1);
        }
        return vector3.multiply(0.99F, 0.98F, 0.99F);
    }

    private static boolean lookHits(AABB bounds, double var1) {
        LocalPlayer player = mc.player;
        float gameTimeDeltaPartialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 eyePosition = player.getEyePosition(gameTimeDeltaPartialTick);
        float var6 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
        float var7 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
        float var8 = var7 * (float) (Math.PI / 180.0);
        float var9 = -var6 * (float) (Math.PI / 180.0);
        float var10 = Mth.cos(var9);
        float var11 = Mth.sin(var9);
        float var12 = Mth.cos(var8);
        float var13 = Mth.sin(var8);
        Vec3 vector = new Vec3(var11 * var12, -var13, var10 * var12);
        double var15 = var1 * var1;
        Vec3 vector2 = eyePosition.add(vector.multiply(var1, var1, var1));
        if (bounds.contains(eyePosition)) {
            return var15 >= 0.0;
        } else {
            var optional = bounds.clip(eyePosition, vector2);
            if (optional.isEmpty()) {
                return false;
            } else {
                double var19 = eyePosition.distanceToSqr((Vec3) optional.get());
                return var19 < var15 || var15 == 0.0;
            }
        }
    }

    public boolean unlimitedAttackRange() {
        return this.overtake.getValue() && this.hitAfterOvertake.getValue();
    }

    private static float interpolationYaw(LivingEntity entity) {
        if (entity == mc.player) {
            return entity.getYRot();
        } else {
            InterpolationHandler interpolation = entity.getInterpolation();
            PositionAndRotation positionAndRotation = interpolation == null ? null : interpolation.target();
            return positionAndRotation != null ? positionAndRotation.yRot() : entity.getYRot();
        }
    }

    private static float viewPitch(LivingEntity entity) {
        if (entity == mc.player) {
            return entity.getXRot();
        } else {
            return entity instanceof Player ? ElytraPrediction.pitch(entity) : entity.getXRot();
        }
    }
}
