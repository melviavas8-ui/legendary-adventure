package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.movement.GlideCorrection;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

public final class GrimGlideModule extends Module {

    public final ModeSetting mode = this.register(new ModeSetting("Режим", "Reallyworld", "Reallyworld"));

    public final BooleanSetting useTimer = this.register(new BooleanSetting("Таймер", false));

    public final NumberSetting timerReset;

    private final GlideCorrection state;

    public final NumberSetting timerStrength = this.register(new NumberSetting("Сила таймера", 1.5, 1.0, 5.0, 0.1));

    public GrimGlideModule() {
        super("GrimGlide", "Ускорение на элитрах без фейерверков", ModuleCategory.MOVEMENT, -1);
        this.timerReset = this.register(new NumberSetting("Сброс таймера", 0.5, 0.0, 0.9, 1.0E-4));
        this.state = new GlideCorrection();
        this.timerStrength.visibleWhen(this.useTimer::getValue);
        this.timerReset.visibleWhen(this.useTimer::getValue);
        this.mode.setChangeListener(() -> {
            this.state.clear();
            this.onStateChanged();
        });
        this.useTimer.setChangeListener(() -> {
            this.state.timerSettingChanged();
            this.onStateChanged();
        });
    }

    public boolean shouldUseVanillaGlideLook() {
        Minecraft client = Minecraft.getInstance();
        return this.isEnabled() && client.level != null && client.player != null && client.player.isFallFlying();
    }

    public float timerMultiplier() {
        return this.ownsTimer() ? this.state.timerMultiplier() : 1.0F;
    }

    public boolean ownsTimer() {
        return this.shouldUseVanillaGlideLook() && this.useTimer.getValue();
    }

    public void correction() {
        Minecraft client = Minecraft.getInstance();
        if (this.isEnabled() && client.player != null && client.level != null) {
            this.state.correction(this.useTimer.getValue());
        }
    }

    @Subscribe
    public void tick(GameTickEvent event) {
        this.state.tick(this.ownsTimer(), this.timerStrength.getValue().floatValue(), this.timerReset.getValue().floatValue());
    }

    @Override
    public void onDisable() {
        this.state.clear();
    }

    @Override
    public void onEnable() {
        this.state.clear();
    }

    public Vec3 flightVelocity(LocalPlayer player, Vec3 vector) {
        if (player == Minecraft.getInstance().player && this.shouldUseVanillaGlideLook()) {
            Vec3 deltaMovement = player.getDeltaMovement();
            Vec3 lookAngle = player.getLookAngle();
            float var5 = player.getXRot() * (float) (Math.PI / 180.0);
            double var6 = Math.sqrt(lookAngle.x * lookAngle.x + lookAngle.z * lookAngle.z);
            double var8 = deltaMovement.horizontalDistance();
            double var10 = deltaMovement.y <= 0.0 && 
                player.hasEffect(MobEffects.SLOW_FALLING) ? Math.min(player.getGravity(), 0.01) : player.getGravity();
            double var12 = Mth.square(Math.cos(var5));
            Vec3 vector2 = deltaMovement.add(0.0, var10 * (-1.0 + var12 * 0.75), 0.0);
            if (vector2.y < 0.0 && var6 > 0.0) {
                double var14 = vector2.y * -0.1 * var12;
                vector2 = vector2.add(lookAngle.x * var14 / var6, var14, lookAngle.z * var14 / var6);
            }
            if (var5 < 0.0F && var6 > 0.0) {
                double var17 = var8 * -Mth.sin(var5) * 0.04;
                vector2 = vector2.add(-lookAngle.x * var17 / var6, var17 * 3.2, -lookAngle.z * var17 / var6);
            }
            if (var6 > 0.0) {
                vector2 = vector2.add((lookAngle.x / var6 * var8 - vector2.x) * 0.1, 0.0, (lookAngle.z / var6 * var8 - vector2.z) * 0.1);
            }
            if (this.state.correctionLift()) {
                double var18 = Math.toRadians(player.getYRot());
                return vector2.multiply(0.99, 0.98F, 0.99).add(-Math.sin(var18) * 0.09, 0.03, Math.cos(var18) * 0.09);
            } else {
                return vector2.multiply(0.3, 0.3, 0.3);
            }
        } else {
            return vector;
        }
    }

    @Subscribe
    public void leave(WorldLeaveEvent event) {
        this.state.clear();
    }

    public Packet<?> outgoing(Packet<?> packet) {
        Minecraft client = Minecraft.getInstance();
        if (this.isEnabled() && client.player != null && client.level != null && packet instanceof ServerboundMovePlayerPacket) {
            return (Packet<?>) (this.state.replaceMovement(client.player.isFallFlying()) ? new StatusOnly(true, true) : packet);
        } else {
            return packet;
        }
    }

    public static GrimGlideModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(GrimGlideModule.class);
    }

    public static boolean hasTimerPriority() {
        GrimGlideModule enabled = getEnabled();
        return enabled != null && enabled.ownsTimer();
    }
}
