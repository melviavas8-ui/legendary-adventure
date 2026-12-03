package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class TimerModule extends Module {

    public final NumberSetting speed;

    public final NumberSetting slowSpeed;

    private double rateAccumulator;

    public final NumberSetting balanceCap;

    private int balanceTicks;

    private double slowAccumulator;

    public final NumberSetting boostSpeed;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "Balance", "Classic", "Balance"));

    @Override
    public void onDisable() {
        this.rateAccumulator = 0.0;
        this.slowAccumulator = 0.0;
        this.balanceTicks = 0;
    }

    public static boolean shouldSkipBaseTick() {
        if (GrimGlideModule.hasTimerPriority()) {
            return false;
        } else {
            TimerModule enabled = ModuleManager.INSTANCE.getEnabled(TimerModule.class);
            LocalPlayer player = Minecraft.getInstance().player;
            if (enabled != null && player != null && enabled.mode.is("Balance") && !hasMovementInput(player)) {
                enabled.slowAccumulator = enabled.slowAccumulator + enabled.slowSpeed.getValue();
                if (enabled.slowAccumulator >= 1.0) {
                    enabled.slowAccumulator--;
                    return false;
                } else {
                    enabled.balanceTicks = Math.min(enabled.balanceTicks + 1, enabled.balanceCap.getValue().intValue());
                    return true;
                }
            } else {
                return false;
            }
        }
    }

    public static boolean consumeExtraTick() {
        if (GrimGlideModule.hasTimerPriority()) {
            return false;
        } else {
            TimerModule enabled = ModuleManager.INSTANCE.getEnabled(TimerModule.class);
            if (enabled == null) {
                return false;
            } else {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null && 
                    player.isFallFlying() && 
                    ModuleManager.INSTANCE.getEnabled(SpeedModule.class) != null && 
                    ModuleManager.INSTANCE.getEnabled(SpeedModule.class).mode.is("Holyworld")) {
                    return false;
                } else {
                    double var2 = enabled.mode.is("Balance") ? enabled.boostSpeed.getValue() : enabled.speed.getValue();
                    if (!enabled.mode.is("Balance") || enabled.balanceTicks != 0 && hasMovementInput(Minecraft.getInstance().player)) {
                        enabled.rateAccumulator += var2 - 1.0;
                        if (enabled.rateAccumulator < 1.0) {
                            return false;
                        } else {
                            enabled.rateAccumulator--;
                            if (enabled.mode.is("Balance")) {
                                enabled.balanceTicks--;
                            }
                            return true;
                        }
                    } else {
                        return false;
                    }
                }
            }
        }
    }

    public TimerModule() {
        super("Timer", "Changes the local tick rate", ModuleCategory.MOVEMENT, -1);
        this.speed = this.register(new NumberSetting("Speed", 1.05, 1.0, 1.2, 0.01, "x"));
        this.slowSpeed = this.register(new NumberSetting("Slow Speed", 0.6, 0.1, 0.99, 0.01, "x"));
        this.boostSpeed = this.register(new NumberSetting("Boost Speed", 1.2, 1.0, 1.2, 0.01, "x"));
        this.balanceCap = this.register(new NumberSetting("Balance Cap", 12.0, 1.0, 60.0, 1.0, " ticks"));
    }

    private static boolean hasMovementInput(LocalPlayer player) {
        return player != null && player.input.getMoveVector().lengthSquared() > 0.0F;
    }
}
