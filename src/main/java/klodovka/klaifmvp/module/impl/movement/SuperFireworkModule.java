package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.elytra.SmartElytraTargeting;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.player.FireworkBoostEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class SuperFireworkModule extends Module implements MinecraftAccess {

    private final NumberSetting xz10_15;

    private final NumberSetting xz40_45;

    private final NumberSetting[] yFurtherDegreeSliders;

    private static final int ACCELERATION_PHASE_TICKS = 30;

    private final NumberSetting xz30_35;

    private final NumberSetting xz35_40;

    private final NumberSetting xz20_25;

    private final BooleanSetting renderAngles;

    private final NumberSetting xz15_20;

    private final BooleanSetting slow = this.register(new BooleanSetting("Замедление", false));

    private static final float REALLY_WORLD_121_MIN_YAW_ANGLE = 5.0F;

    private final NumberSetting y20_25;

    private final NumberSetting y5_10;

    private final ModeSetting mode = this.register(new ModeSetting(
        "Boost mode", 
        "ReallyWorld", 
        "ReallyWorld", 
        "ReallyWorld 1.21", 
        "Bravo", 
        "BravoGrief", 
        "Custom"));

    private static final float[] BRAVO_GRIEF_XZ = new float[] { 1.67F, 1.68F, 1.69F, 1.72F, 1.72F, 1.73F, 1.74F, 1.75F, 1.76F };

    private final NumberSetting y25_30;

    private final NumberSetting y30_35;

    private final NumberSetting y15_20;

    private static final float[] BRAVO_GRIEF_Y = new float[] { 1.72F, 1.72F, 1.72F, 1.72F, 1.72F, 1.73F, 1.74F, 1.76F, 1.8F };

    private final NumberSetting y0_5;

    public static SuperFireworkModule INSTANCE;

    private final NumberSetting xz0_5;

    private final NumberSetting xz25_30;

    private static final float[] REALLY_WORLD_XZ = new float[] { 1.6F, 1.63F, 1.66F, 1.71F, 1.73F, 1.81F, 1.81F, 1.81F, 1.81F };

    private final BooleanSetting customAcceleration;

    private final NumberSetting y35_40;

    private final NumberSetting[] xzSliders;

    private final BooleanSetting individualY;

    private final NumberSetting[] yStartDegreeSliders;

    private final NumberSetting y50_55;

    private final NumberSetting[] individualYSettings;

    private final NumberSetting y45_50;

    private final NumberSetting xz5_10;

    private static final int Y_DEGREE_COUNT = 56;

    private final NumberSetting y40_45;

    private final NumberSetting y10_15;

    private final NumberSetting[] yGroupSliders;

    private static final float[] REALLY_WORLD_Y = new float[] { 1.6F, 1.62F, 1.6F, 1.62F, 1.64F, 1.68F, 1.75F, 1.9F, 2.16F };

    @Subscribe
    public void onFirework(FireworkBoostEvent event) {
        if (mc.player != null && mc.player.isFallFlying()) {
            AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
            float var3 = Mth.wrapDegrees(mc.player.getYRot());
            float xRot = mc.player.getXRot();
            if (enabled != null && enabled.getTarget() != null && RotationManager.isActive()) {
                var3 = Mth.wrapDegrees(RotationManager.getServerYaw());
                xRot = RotationManager.getServerPitch();
            }
            this.configureBoost(event, var3, xRot);
        }
    }

    private void applyPursuitSlow(FireworkBoostEvent event) {
        SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
        if (smartElytraTargeting == null || !smartElytraTargeting.flightActive()) {
            if (this.slow.getValue() && mc.player != null && mc.player.isFallFlying()) {
                AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                if (enabled != null) {
                    LivingEntity target = enabled.getTarget();
                    if (target instanceof LivingEntity) {
                        Vec3 deltaMovement = mc.player.getDeltaMovement();
                        double var6 = deltaMovement.horizontalDistance();
                        if (var6 <= 0.1) {
                            return;
                        }
                        Vec3 vector = deltaMovement.normalize();
                        Vec3 vector2 = target.position().subtract(mc.player.position());
                        if (vector2.dot(vector) < -2.5) {
                            event.setSpeed(1.0F);
                            event.setYSpeed(1.0F);
                        }
                        return;
                    }
                }
            }
        }
    }

    private static float convertAngleStatic(float var0) {
        float var1 = Math.abs(var0);
        if (var1 > 90.0F) {
            var1 = 180.0F - var1;
        }
        if (var1 > 45.0F) {
            var1 = 90.0F - var1;
        }
        return var1;
    }

    public void configureBoost(FireworkBoostEvent event, float var2, float var3) {
        if (this.mode.is("Custom")) {
            boolean var4 = this.customAcceleration.getValue() && event.getFireworkAge() < 30;
            float customSpeed = this.getCustomSpeed(var2, this.xzSliders);
            float ySpeed;
            if (this.individualY.getValue()) {
                ySpeed = this.getIndividualYSpeed(var3, var4);
            } else {
                ySpeed = this.getCustomSpeed(var3, this.yGroupSliders);
            }
            if (ySpeed > customSpeed) {
                customSpeed = ySpeed;
            }
            event.setSpeed(customSpeed);
            event.setYSpeed(ySpeed);
        } else if (this.mode.is("Bravo")) {
            event.setSpeed(this.getBravoSpeedXZ(var3, var2));
            event.setYSpeed(this.getBravoSpeedY(var3));
        } else if (this.mode.is("BravoGrief")) {
            event.setSpeed(getTableSpeed(BRAVO_GRIEF_XZ, var2, 9));
            event.setYSpeed(getTableSpeed(BRAVO_GRIEF_Y, var3, 9));
        } else if (this.mode.is("ReallyWorld") || this.mode.is("ReallyWorld 1.21")) {
            if (convertAngleStatic(var2) < 5.0F) {
                event.cancel();
                return;
            }
            float tableSpeed = getTableSpeed(REALLY_WORLD_XZ, var2, 9);
            float tableSpeed2 = getTableSpeed(REALLY_WORLD_Y, var3, 9);
            if (tableSpeed2 > tableSpeed) {
                tableSpeed = tableSpeed2;
            }
            event.setSpeed(tableSpeed);
            event.setYSpeed(tableSpeed2);
        }
        this.applyPursuitSlow(event);
    }

    private float getCustomSpeed(float var1, NumberSetting[] numberSettings) {
        float var3 = this.convertAngle(var1);
        int index = (int) (var3 / 5.0F);
        if (index >= numberSettings.length) {
            index = numberSettings.length - 1;
        }
        if (index < 0) {
            index = 0;
        }
        return numberSettings[index].getValue().floatValue();
    }

    private float getBravoSpeedY(float var1) {
        float var2 = Math.abs(var1);
        if (var2 >= 37.0F && var2 <= 38.0F) {
            return 2.03F;
        } else if (var2 >= 25.0F && var2 <= 30.0F) {
            return 2.0F;
        } else if (var2 >= 35.0F && var2 <= 45.0F) {
            return 1.99F;
        } else if (var2 >= 40.0F && var2 <= 50.0F) {
            return 1.97F;
        } else if (var2 >= 50.0F && var2 <= 60.0F) {
            return 1.96F;
        } else if (var2 >= 51.0F && var2 <= 61.0F) {
            return 1.85F;
        } else {
            return var2 >= 52.0F && var2 <= 65.0F ? 1.8F : 1.59F;
        }
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (mc.player != null && mc.level != null && (mc.getDebugOverlay() == null || !mc.getDebugOverlay().showDebugScreen())) {
            if (this.mode.is("Custom") && this.renderAngles.getValue()) {
                float var2 = mc.getWindow().getGuiScaledWidth() / 2.0F;
                String var3 = String.valueOf((int) mc.player.getXRot());
                String var4 = "Pitch: " + var3;
                float x = var2 - 25.0F;
                float y = mc.getWindow().getGuiScaledHeight() / 2.0F + 25.0F;
                GuiRenderer.text(x, y, 12.0F, var4).color(-1).draw();
            }
        }
    }

    private float convertAngle(float var1) {
        float var2 = Math.abs(var1);
        if (var2 > 90.0F) {
            var2 = 180.0F - var2;
        }
        if (var2 > 45.0F) {
            var2 = 90.0F - var2;
        }
        return var2;
    }

    private float convertAngleForIndividual(float var1) {
        float var2 = Math.abs(var1);
        if (var2 > 90.0F) {
            var2 = 180.0F - var2;
        }
        return var2;
    }

    private static float getTableSpeed(float[] values, float var1, int var2) {
        int index = (int) (convertAngleStatic(var1) / 5.0F);
        if (index >= var2) {
            index = var2 - 1;
        }
        if (index < 0) {
            index = 0;
        }
        return values[index];
    }

    private float getBravoSpeedXZ(float var1, float var2) {
        float var3 = Math.abs(var1);
        float var4 = Math.abs(Mth.wrapDegrees(var2) % 90.0F);
        float var5 = var3 >= 38.0F && 
            var3 <= 52.0F ? 2.0F : (var3 >= 32.0F && 
            var3 <= 58.0F ? 1.96F : (var3 >= 28.0F && 
            var3 <= 62.0F ? 1.95F : ((!(var4 >= 29.0F) || 
            !(var4 <= 61.0F)) && 
            (!(var3 >= 29.0F) || 
            !(var3 <= 61.0F)) ? ((!(var4 >= 28.0F) || 
            !(var4 <= 60.0F)) && 
            (!(var3 >= 28.0F) || 
            !(var3 <= 60.0F)) ? ((!(var4 >= 26.0F) || 
            !(var4 <= 64.0F)) && 
            (!(var3 >= 26.0F) || 
            !(var3 <= 64.0F)) ? ((!(var4 >= 24.0F) || 
            !(var4 <= 66.0F)) && 
            (!(var3 >= 24.0F) || 
            !(var3 <= 66.0F)) ? ((!(var4 >= 15.0F) || 
            !(var4 <= 75.0F)) && 
            (!(var3 >= 15.0F) || 
            !(var3 <= 75.0F)) ? ((!(var4 >= 13.0F) || 
            !(var4 <= 77.0F)) && 
            (!(var3 >= 13.0F) || 
            !(var3 <= 77.0F)) ? ((!(var4 >= 12.0F) || 
            !(var4 <= 78.0F)) && 
            (!(var3 >= 12.0F) || 
            !(var3 <= 78.0F)) ? ((!(var4 >= 8.0F) || 
            !(var4 <= 82.0F)) && 
            (!(var3 >= 11.0F) || 
            !(var3 <= 79.0F)) ? ((!(var4 >= 5.0F) || 
            !(var4 <= 85.0F)) && 
            (!(var3 >= 8.0F) || 
            !(var3 <= 82.0F)) ? (!(var4 <= 90.0F) && 
            !(var3 <= 90.0F) ? 1.66F : 1.67F) : 1.67F) : 1.75F) : 1.75F) : 1.75F) : 1.75F) : 1.75F) : 1.874F) : 1.954F) : 1.963F)));
        return var1 > 15.0F ? var5 - 0.068F : var5;
    }

    public SuperFireworkModule() {
        super("SuperFirework", "Speeds up elytra flight", ModuleCategory.MOVEMENT, -1);
        this.renderAngles = this.register(new BooleanSetting("Angles", false).visibleWhen(() -> this.mode.is("Custom")));
        this.individualY = this.register(new BooleanSetting("Individual Y", false).visibleWhen(() -> this.mode.is("Custom")));
        this.customAcceleration = this.register(new BooleanSetting("Custom acceleration", false).visibleWhen(() -> this.mode.is("Custom") && 
            this.individualY.getValue()));
        this.xz0_5 = this.register(new NumberSetting("XZ 0-5", 1.52, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.xz5_10 = this.register(new NumberSetting("XZ 5-10", 1.53, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.xz10_15 = this.register(new NumberSetting("XZ 10-15", 1.54, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.xz15_20 = this.register(new NumberSetting("XZ 15-20", 1.55, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.xz20_25 = this.register(new NumberSetting("XZ 20-25", 1.56, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.xz25_30 = this.register(new NumberSetting("XZ 25-30", 1.57, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.xz30_35 = this.register(new NumberSetting("XZ 30-35", 1.58, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.xz35_40 = this.register(new NumberSetting("XZ 35-40", 1.59, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.xz40_45 = this.register(new NumberSetting("XZ 40-45", 1.6, 1.5, 3.0, 0.01).visibleWhen(() -> this.mode.is("Custom")));
        this.y0_5 = this.register(new NumberSetting(
            "Y 0-5", 
            1.51, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y5_10 = this.register(new NumberSetting(
            "Y 5-10", 
            1.52, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y10_15 = this.register(new NumberSetting(
            "Y 10-15", 
            1.53, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y15_20 = this.register(new NumberSetting(
            "Y 15-20", 
            1.54, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y20_25 = this.register(new NumberSetting(
            "Y 20-25", 
            1.55, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y25_30 = this.register(new NumberSetting(
            "Y 25-30", 
            1.56, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y30_35 = this.register(new NumberSetting(
            "Y 30-35", 
            1.57, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y35_40 = this.register(new NumberSetting(
            "Y 35-40", 
            1.58, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y40_45 = this.register(new NumberSetting(
            "Y 40-45", 
            1.59, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y45_50 = this.register(new NumberSetting(
            "Y 45-50", 
            1.6, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.y50_55 = this.register(new NumberSetting(
            "Y 50-55", 
            1.61, 
            1.5, 
            3.0, 
            0.01).visibleWhen(() -> this.mode.is("Custom") && 
            !this.individualY.getValue()));
        this.individualYSettings = new NumberSetting[56];
        this.yStartDegreeSliders = new NumberSetting[56];
        this.yFurtherDegreeSliders = new NumberSetting[56];
        INSTANCE = this;
        this.xzSliders = new NumberSetting[] { 
            this.xz0_5, this.xz5_10, this.xz10_15, this.xz15_20, this.xz20_25, this.xz25_30, this.xz30_35, this.xz35_40, 
            this.xz40_45 };
        this.yGroupSliders = new NumberSetting[] { 
            this.y0_5, this.y5_10, this.y10_15, this.y15_20, this.y20_25, this.y25_30, this.y30_35, this.y35_40, 
            this.y40_45, this.y45_50, this.y50_55 };
        for (int index = 0; index < 56; index++) {
            double defaultValue = 1.5 + index / 55.0 * 0.11;
            this.individualYSettings[index] = this.register(new NumberSetting(
                "Y " + index, 
                defaultValue, 
                1.5, 
                3.0, 
                0.01).visibleWhen(() -> this.mode.is("Custom") && 
                this.individualY.getValue() && 
                !this.customAcceleration.getValue()));
            this.yStartDegreeSliders[index] = this.register(new NumberSetting(
                "Y start " + index, 
                defaultValue, 
                1.5, 
                3.0, 
                0.01).visibleWhen(() -> this.mode.is("Custom") && 
                this.individualY.getValue() && 
                this.customAcceleration.getValue()));
            this.yFurtherDegreeSliders[index] = this.register(new NumberSetting(
                "Y further " + index, 
                defaultValue, 
                1.5, 
                3.0, 
                0.01).visibleWhen(() -> this.mode.is("Custom") && 
                this.individualY.getValue() && 
                this.customAcceleration.getValue()));
        }
    }

    private float getIndividualYSpeed(float var1, boolean var2) {
        float var3 = this.convertAngleForIndividual(var1);
        int index = Math.round(var3);
        if (index < 0) {
            index = 0;
        }
        if (index > 55) {
            index = 55;
        }
        if (this.customAcceleration.getValue()) {
            return var2 ? this.yStartDegreeSliders[index].getValue()
                .floatValue() : this.yFurtherDegreeSliders[index].getValue()
                .floatValue();
        } else {
            return this.individualYSettings[index].getValue().floatValue();
        }
    }
}
