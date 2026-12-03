package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class WaterBoostModule extends Module {

    private static final float ATTACK_CHARGE = 0.9F;

    private int liftTicks;

    private static final double LIFT_VELOCITY = 0.14;

    private static final double RELEASE_VELOCITY = -0.045;

    private static final double FIRST_LIFT_VELOCITY = 0.18;

    private static final double HOLD_VELOCITY = -0.03;

    private static final float LIFT_LEAD_TICKS = 3.0F;

    public float requiredAttackCharge() {
        return 0.9F;
    }

    public static WaterBoostModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(WaterBoostModule.class);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player != null && 
            event.getClient().level != null && 
            !player.isSpectator() && 
            !player.getAbilities().flying && 
            !player.isFallFlying() && 
            !player.isInLava() && 
            !player.isPassenger()) {
            boolean var3 = player.input != null && player.input.keyPresses.jump() || event.getClient().options.keyJump.isDown();
            if (!var3) {
                this.liftTicks = 0;
            } else if (player.isInWater() && !player.isUnderWater()) {
                AuraModule enabled = AuraModule.getEnabled();
                if (enabled != null && enabled.getTarget() != null && !FakePlayers.isFakePlayer(enabled.getTarget())) {
                    Vec3 deltaMovement = player.getDeltaMovement();
                    float attackStrengthScale = player.getAttackStrengthScale(0.0F);
                    if (attackStrengthScale < 0.2F) {
                        this.liftTicks = 0;
                    }
                    if (this.liftTicks == 0 && player.getAttackStrengthScale(3.0F) < 0.9F) {
                        player.setDeltaMovement(deltaMovement.x, -0.03, deltaMovement.z);
                    } else if (this.liftTicks >= 2 && attackStrengthScale >= 0.9F) {
                        player.setDeltaMovement(deltaMovement.x, -0.045, deltaMovement.z);
                    } else {
                        double var7 = this.liftTicks == 0 ? 0.18 : 0.14;
                        player.setDeltaMovement(deltaMovement.x, var7, deltaMovement.z);
                        this.liftTicks++;
                    }
                } else {
                    this.liftTicks = 0;
                }
            }
        }
    }

    public WaterBoostModule() {
        super("WaterBoost", "Gently boosts upward movement for faster water criticals", ModuleCategory.MOVEMENT, -1);
    }

    @Override
    public void onDisable() {
        this.liftTicks = 0;
    }
}
