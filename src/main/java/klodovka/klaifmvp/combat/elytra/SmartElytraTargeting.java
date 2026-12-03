package klodovka.klaifmvp.combat.elytra;

import klodovka.klaifmvp.combat.CombatItemUse;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.combat.ElytraTargetModule;
import klodovka.klaifmvp.module.impl.player.FreeCamModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class SmartElytraTargeting {

    private LocalPlayer attackPlayer;

    private final ElytraTargetModule owner;

    private LocalPlayer slowdownPlayer;

    private final BooleanSetting smart;

    private final BooleanSetting overtake;

    private final ModeSetting predictionMode;

    private LivingEntity slowdownTarget;

    private static final double SMART_MINIMUM_BPS = 15.0;

    private final NumberSetting detectionRange;

    private final BooleanSetting autoRocket;

    private int slowdownTick;

    private long lastRocketMillis = System.currentTimeMillis();

    public final NumberSetting attackRange;

    private final NumberSetting strength;

    private int lastAttackTick;

    private final ModeSetting attackMode;

    private final BooleanSetting slowdown;

    public boolean isEnabled() {
        return this.owner.isEnabled() && this.owner.isRwNew();
    }

    public boolean isPredicting(LivingEntity entity) {
        return this.flightActive() && this.overtake.getValue() && entity != null && entity.isFallFlying() && this.passesSpeedGate(entity);
    }

    private static double bps(LivingEntity entity) {
        return entity.position().subtract(entity.xo, entity.yo, entity.zo).length() * 20.0;
    }

    public SmartElytraTargeting(ElytraTargetModule owner) {
        this.owner = owner;
        this.attackRange = owner.addRwNew(new NumberSetting("Дистанция атаки", 3.0, 1.0, 5.0, 0.1));
        this.detectionRange = owner.addRwNew(new NumberSetting("Дистанция обнаружения", 30.0, 15.0, 120.0, 0.1));
        this.overtake = owner.addRwNew("Элитра перегон", new BooleanSetting("Перегон", false));
        this.predictionMode = owner.addRwNew(new ModeSetting("Режим предикта", "От ротации", "От ротации", "От скорости"));
        this.strength = owner.addRwNew(new NumberSetting("Сила предикта", 3.0, 1.5, 10.0, 0.5));
        this.predictionMode.visibleWhen(() -> owner.isRwNew() && this.overtake.getValue());
        this.strength.visibleWhen(() -> owner.isRwNew() && this.overtake.getValue());
        this.attackMode = owner.addRwNew(new ModeSetting("Бить когда", "Перегнал", "Перегнал", "Всегда"));
        this.smart = owner.addRwNew(new BooleanSetting("Умный", true));
        this.slowdown = owner.addRwNew(new BooleanSetting("Замедление рядом с целью", true));
        this.autoRocket = owner.addRwNew(new BooleanSetting("Автоматически использовать фейверк", true));
        this.slowdown.setChangeListener(() -> {
            this.clearSlowdown();
            owner.rwNewSettingChanged();
        });
    }

    public void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!this.flightActive() || 
            !this.slowdown.getValue() || 
            player != this.slowdownPlayer || 
            this.target() != this.slowdownTarget || 
            player.tickCount < this.slowdownTick || 
            (long) player.tickCount - this.slowdownTick > 1L) {
            this.clearSlowdown();
        }
        if (this.flightActive() && 
            this.target() != null && 
            this.autoRocket.getValue() && 
            System.currentTimeMillis() - this.lastRocketMillis >= 1000L) {
            CombatItemUse.use();
            this.lastRocketMillis = System.currentTimeMillis();
        }
    }

    public static SmartElytraTargeting active() {
        ElytraTargetModule elytraTargetModule = ElytraTargetModule.active();
        return elytraTargetModule != null && elytraTargetModule.isRwNew() ? elytraTargetModule.rwNew() : null;
    }

    public double detectionRange(double var1) {
        return this.flightActive() ? this.attackRange.getValue() + this.detectionRange.getValue() : var1;
    }

    public void rocketBoost(float var1, float var2) {
    }

    public void notifyFirework() {
        this.clearSlowdown();
        if (this.flightActive() && this.slowdown.getValue()) {
            LocalPlayer slowdownPlayer = Minecraft.getInstance().player;
            LivingEntity slowdownTarget = this.target();
            if (slowdownTarget != null && 
                slowdownTarget.isAlive() && 
                !slowdownTarget.isRemoved() && 
                slowdownTarget.level() == slowdownPlayer.level()) {
                if (slowdownTarget.isFallFlying() || 
                    slowdownPlayer.getEyePosition()
                    .distanceTo(ElytraPrediction.closest(slowdownPlayer.getEyePosition(), slowdownTarget.getBoundingBox())) >= 2.6) {
                    this.slowdownPlayer = slowdownPlayer;
                    this.slowdownTarget = slowdownTarget;
                    this.slowdownTick = slowdownPlayer.tickCount;
                }
            }
        }
    }

    public void rotate(LivingEntity entity) {
        if (this.flightActive() && entity != null) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            Vec3 vector = this.aimPoint(entity, entity.getBoundingBox().getCenter()).subtract(player.getEyePosition()).normalize();
            float var5 = (float) Math.toDegrees(Math.atan2(-vector.x, vector.z));
            float var6 = -((float) Math.toDegrees(Math.asin(vector.y)));
            var5 = player.getYRot() + (float) Math.clamp((double) Mth.wrapDegrees(var5 - player.getYRot()), -999.0, 999.0);
            var6 = Mth.clamp(player.getXRot() + (float) Math.clamp((double) (var6 - player.getXRot()), -999.0, 999.0), -90.0F, 90.0F);
            double var7 = client.options.sensitivity().get() * 0.6F + 0.2F;
            var7 = var7 * var7 * var7 * (!client.options.smoothCamera && 
                client.options.getCameraType()
                .isFirstPerson() && 
                player.isScoping() ? 1 : 8);
            float var9 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
            float var10 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
            RotationManager.apply(Mth.wrapDegrees(quantize(var5, var7) - var9), quantize(var6, var7) - var10);
        }
    }

    public Vec3 aimPoint(LivingEntity entity, Vec3 vector) {
        LocalPlayer player = Minecraft.getInstance().player;
        return this.isEnabled() && 
            player != null && 
            entity != null ? this.predict(entity, entity.position()
            .add(0.0, entity.getBbHeight() / 2.0F + (player.isFallFlying() ? 0.5F : 0.0F), 0.0)) : vector;
    }

    public boolean attackInRange(LivingEntity entity, double var2) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (this.flightActive() && entity != null) {
            Vec3 vector = this.attackMode.getValue()
                .equals("Перегнал") && 
                entity.isFallFlying() && 
                this.passesSpeedGate(entity) ? this.predict(entity, entity.position()
                .add(0.0, entity.getBbHeight() / 2.0F, 0.0)) : entity.position();
            float var6 = this.isPredicting(entity) ? this.attackRange.getValue().floatValue() : (float) var2;
            return player.position().distanceTo(vector) <= var6;
        } else {
            return false;
        }
    }

    private void clearSlowdown() {
        this.slowdownPlayer = null;
        this.slowdownTarget = null;
        this.slowdownTick = 0;
    }

    public Setting<?> setting(String var1) {
        return this.owner.getSettings().stream().filter(setting -> setting.getConfigKey().equals("RwNew/" + var1)).findFirst().orElse(null);
    }

    public boolean attackInRange(LivingEntity entity) {
        return this.attackInRange(entity, this.attackRange.getValue());
    }

    public boolean flightActive() {
        Minecraft client = Minecraft.getInstance();
        return this.isEnabled() && 
            client.player != null && 
            client.level != null && 
            client.player.isFallFlying() && 
            ModuleManager.INSTANCE.getEnabled(FreeCamModule.class) == null;
    }

    private LivingEntity target() {
        AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
        LivingEntity entity;
        if (enabled == null) {
            entity = null;
        } else {
            LivingEntity target = enabled.getTarget();
            entity = target instanceof LivingEntity ? target : null;
        }
        return entity;
    }

    public Vec3 predict(LivingEntity entity, Vec3 vector) {
        if (!this.isPredicting(entity)) {
            return vector;
        } else {
            Vec3 vector2 = this.predictionMode.getValue()
                .equals("От ротации") ? LivingEntity.calculateViewVector(ElytraPrediction.pitch(entity), ElytraPrediction.yaw(entity))
                .scale(this.strength.getValue()
                .floatValue()) : ElytraPrediction.predictOffset(entity, this.strength.getValue()
                .floatValue());
            return vector.add(vector2);
        }
    }

    private boolean passesSpeedGate(LivingEntity entity) {
        return !this.smart.getValue() || bps(entity) > 15.0;
    }

    public LivingEntity renderTarget() {
        return this.target();
    }

    public Vec3 applyFlightVelocity(LocalPlayer player, Vec3 vector) {
        LivingEntity entity = this.target();
        boolean var4 = player == this.slowdownPlayer && 
            entity == this.slowdownTarget && 
            player.tickCount >= this.slowdownTick && 
            (long) player.tickCount - this.slowdownTick <= 1L;
        this.clearSlowdown();
        if (var4 && 
            this.slowdown.getValue() && 
            this.flightActive() && 
            player == Minecraft.getInstance().player && 
            entity != null && 
            entity.isAlive() && 
            !entity.isRemoved() && 
            entity.level() == player.level()) {
            Vec3 deltaMovement = entity.getDeltaMovement();
            return player.getEyePosition()
                .distanceTo(entity.getEyePosition()
                .add(deltaMovement)) >= 2.0 ? vector : ElytraPrediction.flightStep(player, Vec3.directionFromRotation(player.getXRot(), player.getYRot())
                .scale(deltaMovement.length()), 1.0);
        } else {
            return vector;
        }
    }

    public Vec3 aim(LivingEntity entity, double var2, boolean var4) {
        return this.flightActive() && 
            entity != null ? this.aimPoint(entity, entity.getBoundingBox()
            .getCenter())
            .subtract(Minecraft.getInstance().player.getEyePosition()) : Vec3.ZERO;
    }

    public void reset() {
        this.clearSlowdown();
        this.attackPlayer = null;
        this.lastAttackTick = 0;
    }

    public boolean attackReady(LivingEntity entity, double var2) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && 
            this.attackInRange(entity, var2) && 
            player.getAttackStrengthScale(1.5F) > 0.92F && 
            (player != this.attackPlayer || 
            player.tickCount < this.lastAttackTick || 
            (long) player.tickCount - this.lastAttackTick >= 10L);
    }

    private static float quantize(float var0, double var1) {
        return (float) (Math.round(var0 / (var1 * 0.15F)) * var1) * 0.15F;
    }

    public void attacked() {
        LocalPlayer attackPlayer = Minecraft.getInstance().player;
        if (attackPlayer != null) {
            this.attackPlayer = attackPlayer;
            this.lastAttackTick = attackPlayer.tickCount;
        }
    }

    public Vec3 renderPosition(float var1) {
        LivingEntity entity = this.target();
        return this.owner.predictCube.getValue() && 
            entity != null && 
            this.isPredicting(entity) ? this.aimPoint(entity, entity.getBoundingBox()
            .getCenter())
            .add(new Vec3(entity.xo, entity.yo, entity.zo).subtract(entity.position())
            .scale(1.0 - Math.clamp(var1, 0.0F, 1.0F))) : Vec3.ZERO;
    }
}
