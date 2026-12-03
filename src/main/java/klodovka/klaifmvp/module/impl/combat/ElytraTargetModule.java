package klodovka.klaifmvp.module.impl.combat;

import com.google.gson.JsonElement;
import java.util.Objects;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.AuraAimOptions;
import klodovka.klaifmvp.combat.TargetTimers;
import klodovka.klaifmvp.combat.elytra.ElytraPursuit;
import klodovka.klaifmvp.combat.elytra.PredictiveElytraTargeting;
import klodovka.klaifmvp.combat.elytra.SmartElytraTargeting;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent.Phase;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.Setting;
import klodovka.klaifmvp.util.time.MillisecondTimer;
import net.minecraft.world.entity.LivingEntity;

public final class ElytraTargetModule extends Module implements MinecraftAccess {

    public static ElytraTargetModule INSTANCE;

    private final MillisecondTimer hurtTimer;

    public final BooleanSetting predictCube;

    public final BooleanSetting visualReverse;

    private boolean visualReverseWasActive;

    private final AuraAimOptions bravo;

    public final NumberSetting predictFillAlpha;

    public final NumberSetting bravoStrength;

    public boolean disableForward;

    public final ModeSetting predictMode = this.register(new ModeSetting(
        "Predict mode", 
        "RwNew", 
        "ReallyWorld", 
        "RwNew", 
        "Bravo", 
        "TestRW") {

        {
            Objects.requireNonNull(ElytraTargetModule.this);
        }

        @Override
        public String readValue(JsonElement element) {
            return "ReallyWorld New".equalsIgnoreCase(element.getAsString()) ? "RwNew" : super.readValue(element);
        }
    });

    private final SmartElytraTargeting rwNew;

    private final PredictiveElytraTargeting testRw;

    public final NumberSetting distance;

    public final NumberSetting pursuitdistance;

    public boolean shouldTarget(LivingEntity entity) {
        return this.isPursuing(entity) && (this.isRwNew() || !this.disableForward);
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.getPhase() == Phase.PRE) {
            if (mc.player == null) {
                ElytraPursuit.resetState();
                this.disableForward = false;
            } else if (this.isRwNew()) {
                this.disableForward = false;
                this.rwNew.tick();
            } else if (this.isTestRw()) {
                this.disableForward = false;
                AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                if (enabled != null) {
                    LivingEntity target = enabled.getTarget();
                    if (target instanceof LivingEntity && this.testRw.overtaking(target)) {
                        return;
                    }
                }
                this.testRw.reset();
            } else if (this.isBravo()) {
                this.disableForward = false;
                AuraModule enabled2 = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                if (enabled2 != null) {
                    LivingEntity target2 = enabled2.getTarget();
                    if (target2 instanceof LivingEntity && this.shouldTarget(target2)) {
                        this.bravo.aimPoint(target2);
                        return;
                    }
                }
                this.bravo.reset();
            } else {
                AuraModule enabled3 = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                if (enabled3 != null) {
                    LivingEntity target3 = enabled3.getTarget();
                    if (target3 instanceof LivingEntity) {
                        if (mc.player.hurtTime > 0 && TargetTimers.hasRecentSwing(target3, 500L)) {
                            this.disableForward = true;
                            this.hurtTimer.reset();
                        }
                        if (this.hurtTimer.finished(500L)) {
                            this.disableForward = false;
                        }
                        ElytraPursuit.updateTarget(target3);
                        ElytraPursuit.processTargetLogic(this);
                        ElytraPursuit.setVector(ElytraPursuit.getVector3d(mc.player, target3));
                        return;
                    }
                }
                this.disableForward = false;
                ElytraPursuit.resetState();
            }
        }
    }

    @Subscribe
    public void onRender3D(Render3DEvent event) {
        if (this.isTestRw()) {
            this.testRw.render(event);
        } else {
            ElytraPursuit.renderPredictCube(event, this);
        }
    }

    public SmartElytraTargeting rwNew() {
        return this.rwNew;
    }

    public AuraAimOptions bravo() {
        return this.bravo;
    }

    public PredictiveElytraTargeting testRw() {
        return this.testRw;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.rwNew.reset();
        this.bravo.reset();
        this.testRw.reset();
        ElytraPursuit.resetState();
        this.disableForward = false;
        this.visualReverseWasActive = false;
    }

    public boolean isRwNew() {
        return this.predictMode.is("RwNew");
    }

    public <S extends Setting<?>> S addBravo(S setting) {
        return this.register((S) setting);
    }

    public boolean usesNewPredictor() {
        return this.isRwNew() || this.isBravo();
    }

    public static ElytraTargetModule active() {
        return ModuleManager.INSTANCE.getEnabled(ElytraTargetModule.class);
    }

    public <S extends Setting<?>> S addTestRw(S setting) {
        return this.register((S) setting);
    }

    public void rwNewSettingChanged() {
        this.onStateChanged();
    }

    @Override
    public void onDisable() {
        this.rwNew.reset();
        this.bravo.reset();
        this.testRw.reset();
        ElytraPursuit.resetState();
        this.disableForward = false;
        this.visualReverseWasActive = false;
        super.onDisable();
    }

    public ElytraTargetModule() {
        super("ElytraTarget", "Chases the target on elytra", ModuleCategory.COMBAT, -1);
        this.predictCube = this.register(new BooleanSetting("Draw predict", true));
        this.predictFillAlpha = this.register(new NumberSetting("Opacity", 40.0, 0.0, 255.0, 1.0).visibleWhen(this.predictCube::getValue));
        this.visualReverse = this.register(new BooleanSetting("180 turn", false));
        this.distance = this.register(new NumberSetting(
            "Predict strength", 
            2.7, 
            1.0, 
            5.0, 
            0.1).visibleWhen(() -> this.predictMode.is("ReallyWorld")));
        this.pursuitdistance = this.register(new NumberSetting("Chase distance", 30.0, 10.0, 100.0, 5.0));
        this.bravoStrength = this.register(new NumberSetting("Bravo predict strength", 3.0, 0.0, 10.0, 0.5).visibleWhen(this::isBravo));
        this.hurtTimer = new MillisecondTimer();
        INSTANCE = this;
        this.rwNew = new SmartElytraTargeting(this);
        this.bravo = new AuraAimOptions(this);
        this.testRw = new PredictiveElytraTargeting(this);
        this.distance.visibleWhen(() -> !this.isRwNew() && !this.isBravo() && !this.isTestRw());
        this.pursuitdistance.visibleWhen(() -> !this.isRwNew() && !this.isBravo() && !this.isTestRw());
        this.visualReverse.visibleWhen(() -> !this.isRwNew() && !this.isBravo() && !this.isTestRw());
        this.predictCube.visibleWhen(() -> !this.isTestRw());
        this.predictMode.setChangeListener(() -> {
            this.rwNew.reset();
            this.bravo.reset();
            this.testRw.reset();
            ElytraPursuit.resetState();
            this.onStateChanged();
        });
    }

    public boolean isBravo() {
        return this.predictMode.is("Bravo");
    }

    public <S extends Setting<?>> S addRwNew(S setting) {
        setting.configKey("RwNew/" + setting.getName());
        setting.visibleWhen(this::isRwNew);
        return this.register((S) setting);
    }

    public float getPredictDistance() {
        return this.distance.getValue().floatValue();
    }

    public boolean isTestRw() {
        return this.predictMode.is("TestRW");
    }

    public boolean isPursuing(LivingEntity entity) {
        if (!this.isEnabled() || entity == null || mc.player == null || mc.level == null) {
            return false;
        } else if (this.isRwNew()) {
            return this.rwNew.flightActive() && mc.player.distanceTo(entity) <= this.rwNew.detectionRange(0.0);
        } else if (this.isBravo()) {
            return this.bravo.active() && entity.isAlive() && mc.player.distanceTo(entity) <= this.bravo.range.getValue();
        } else {
            return this.isTestRw() ? this.testRw.overtaking(entity) && 
                mc.player.distanceTo(entity) <= this.testRw.range() : mc.player != null && 
                mc.player.isFallFlying() && 
                entity.isFallFlying() && 
                mc.player.distanceTo(entity) <= this.pursuitdistance.getValue();
        }
    }

    public boolean isReverseActive() {
        if (!this.isRwNew() && 
            !this.isBravo() && 
            !this.isTestRw() && 
            this.isEnabled() && 
            this.visualReverse.getValue() && 
            !this.disableForward && 
            mc.player != null) {
            LivingEntity entity;
            label38: {
                AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                if (enabled != null) {
                    LivingEntity target = enabled.getTarget();
                    if (target instanceof LivingEntity) {
                        entity = target;
                        break label38;
                    }
                }
                entity = null;
            }
            LivingEntity entity2 = entity;
            if (entity2 != null && this.shouldTarget(entity2)) {
                float var3 = mc.player.distanceTo(entity2);
                float var6 = Math.max(2.5F, this.distance.getValue().floatValue());
                float var5 = var6 + 3.0F;
                if (!this.visualReverseWasActive && var3 <= 2.5F) {
                    this.visualReverseWasActive = true;
                }
                if (this.visualReverseWasActive && var3 >= var5) {
                    this.visualReverseWasActive = false;
                }
                return this.visualReverseWasActive;
            } else {
                this.visualReverseWasActive = false;
                return false;
            }
        } else {
            this.visualReverseWasActive = false;
            return false;
        }
    }

    public <S extends Setting<?>> S addRwNew(String var1, S setting) {
        return this.addRwNew((S) setting);
    }

    public boolean isOvertakeEnabled() {
        return this.isEnabled();
    }
}
