package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.util.PowderSnow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class SpeedModule extends Module {

    public final ModeSetting mode = this.register(new ModeSetting(
        "Mode", 
        "HvH Hop", 
        "HvH Hop", 
        "HvH Fast", 
        "ReallyWorld", 
        "Custom", 
        "Holyworld"));

    private float holyworldPitch;

    private static final int HOLYWORLD_START_BOOST_TICKS = 12;

    public final BooleanSetting damageBoost;

    public final BooleanSetting waterBoost;

    private static final double HOLYWORLD_START_BOOST_MAX_SPEED = 1.65;

    private int holyworldFlightTicks;

    public final NumberSetting customSpeed = this.register(new NumberSetting("Speed", 1.2, 0.2, 5.0, 0.05, ""));

    private static final float HOLYWORLD_START_PITCH = 32.0F;

    public final NumberSetting waterSpeed;

    public final NumberSetting damageMultiplier;

    public final NumberSetting timerSpeed = this.register(new NumberSetting("Timer", 1.08, 1.0, 2.5, 0.02, "x"));

    public final BooleanSetting autoJump = this.register(new BooleanSetting("Auto Jump", true));

    private boolean holyworldSpoofed;

    private int ticks;

    private static final float HOLYWORLD_CRUISE_PITCH = 24.0F;

    private double timerAccumulator;

    @Override
    public void onEnable() {
        this.timerAccumulator = 0.0;
        this.ticks = 0;
        this.resetHolyworldState();
    }

    private void clearHolyworldRotation() {
        if (this.holyworldSpoofed) {
            RotationManager.clearToFreeLook();
            this.holyworldSpoofed = false;
        }
    }

    @Subscribe(priority = -100)
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            return;
        }
        if (PowderSnow.isInPowderSnow(player)) {
            this.timerAccumulator = 0.0;
            this.ticks = 0;
            this.clearHolyworldRotation();
            this.resetHolyworldState();
            return;
        }
        if (this.mode.is("Holyworld")) {
            this.handleHolyworld(player);
            return;
        }
        this.clearHolyworldRotation();
        if (player.isSpectator() || player.isInLava() || player.getAbilities().flying || player.isFallFlying()) {
            return;
        }
        Vec2 movement = player.input.getMoveVector();
        if (movement.lengthSquared() <= 0.0F) {
            return;
        }
        if (player.isInWater() && this.waterBoost.getValue()) {
            this.apply(player, movement, this.waterSpeed.getValue());
            return;
        }
        double speed;
        if (this.mode.is("ReallyWorld")) {
            if (player.onGround()) {
                player.jumpFromGround();
            }
            double addition = player.onGround() ? 0.085 : 0.03;
            Vec3 velocity = player.getDeltaMovement();
            speed = addition + Math.hypot(velocity.x, velocity.z);
            int previousTicks = this.ticks++;
            if ((previousTicks & 1) == 0 && !player.onGround()) {
                player.setDeltaMovement(velocity.x, velocity.y + 0.03, velocity.z);
            }
        } else {
            if (this.autoJump.getValue() && player.onGround()) {
                player.jumpFromGround();
            }
            double baseSpeed = StrafeModule.baseSpeed(player);
            if (this.mode.is("HvH Hop")) {
                Vec3 velocity = player.getDeltaMovement();
                double multiplier = player.onGround() ? 1.55 : 1.25;
                speed = Math.max(baseSpeed * multiplier, Math.hypot(velocity.x, velocity.z));
            } else {
                speed = this.customSpeed.getValue();
            }
        }
        this.apply(player, movement, speed);
    }

    private void resetHolyworldState() {
        this.holyworldSpoofed = false;
        this.holyworldPitch = 35.0F;
        this.holyworldFlightTicks = 0;
    }

    private void handleHolyworld(LocalPlayer player) {
        if (player.isSpectator() || player.getAbilities().flying || player.isInWater() || player.isInLava()) {
            this.clearHolyworldRotation();
            this.holyworldFlightTicks = 0;
            return;
        }
        if (!player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
            this.clearHolyworldRotation();
            this.holyworldFlightTicks = 0;
            return;
        }
        if (player.onGround()) {
            this.clearHolyworldRotation();
            this.holyworldFlightTicks = 0;
            player.jumpFromGround();
            return;
        }
        if (!player.isFallFlying()) {
            this.clearHolyworldRotation();
            player.startFallFlying();
            player.connection.send(new ServerboundPlayerCommandPacket(player, Action.START_FALL_FLYING));
            this.holyworldPitch = player.getXRot();
            this.holyworldFlightTicks = 0;
            return;
        }
        this.holyworldFlightTicks++;
        double speed = Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z);
        boolean startBoost = this.holyworldFlightTicks <= 12 && speed < 1.65;
        float targetPitch = startBoost ? 32.0F : 24.0F;
        float serverPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
        if (Math.abs(targetPitch - serverPitch) > 30.0F) {
            this.holyworldPitch = serverPitch;
        }
        this.holyworldPitch += Math.clamp(targetPitch - this.holyworldPitch, -6.0F, 6.0F);
        float yaw = RotationManager.isActive() ? RotationManager.getFreeYaw() : player.getYRot();
        RotationManager.setRotation(yaw, this.holyworldPitch);
        this.holyworldSpoofed = true;
    }

    public static boolean consumeExtraTick() {
        if (GrimGlideModule.hasTimerPriority()) {
            return false;
        }
        SpeedModule module = ModuleManager.INSTANCE.getEnabled(SpeedModule.class);
        LocalPlayer player = Minecraft.getInstance().player;
        if (module == null || player == null) {
            return false;
        }
        if (PowderSnow.isInPowderSnow(player)) {
            module.timerAccumulator = 0.0;
            return false;
        }
        if (!(player.input.getMoveVector().lengthSquared() > 0.0F) || module.mode.is("Holyworld")) {
            return false;
        }
        AuraModule aura = AuraModule.getEnabled();
        double timer;
        if (module.mode.is("ReallyWorld")) {
            timer = aura != null && 
                aura.getTarget() != null && 
                !FakePlayers.isFakePlayer(aura.getTarget()) && 
                player.getAttackStrengthScale(0.5F) >= 0.88F ? 1.0 : 1.7;
        } else {
            timer = module.timerSpeed.getValue();
        }
        module.timerAccumulator = timer - 1.0 + module.timerAccumulator;
        if (!(module.timerAccumulator < 1.0)) {
            module.timerAccumulator -= 1.0;
            return true;
        }
        return false;
    }

    @Override
    public void onDisable() {
        this.timerAccumulator = 0.0;
        this.ticks = 0;
        this.clearHolyworldRotation();
        this.resetHolyworldState();
    }

    private void apply(LocalPlayer player, Vec2 vector, double var3) {
        if (this.damageBoost.getValue() && player.hurtTime > 0) {
            var3 *= this.damageMultiplier.getValue();
        }
        StrafeModule.setHorizontal(player, StrafeModule.movementYaw(player, vector), var3);
    }

    public SpeedModule() {
        super("Speed", "Increases movement speed", ModuleCategory.MOVEMENT, -1);
        this.damageBoost = this.register(new BooleanSetting("Damage Boost", true));
        this.damageMultiplier = this.register(new NumberSetting("Boost Power", 1.5, 1.0, 3.5, 0.1, "x"));
        this.waterBoost = this.register(new BooleanSetting("Water Boost", true));
        this.waterSpeed = this.register(new NumberSetting("Water Speed", 0.65, 0.2, 2.5, 0.05, ""));
        this.holyworldPitch = 35.0F;
        this.customSpeed.visibleWhen(() -> this.mode.is("Custom") || this.mode.is("HvH Fast"));
        this.timerSpeed.visibleWhen(() -> !this.mode.is("ReallyWorld"));
        this.autoJump.visibleWhen(() -> !this.mode.is("ReallyWorld"));
        this.damageMultiplier.visibleWhen(this.damageBoost::getValue);
        this.waterSpeed.visibleWhen(this.waterBoost::getValue);
    }
}
