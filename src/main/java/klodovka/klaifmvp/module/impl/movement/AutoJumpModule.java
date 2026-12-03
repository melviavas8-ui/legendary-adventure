package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.setting.BooleanSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

public final class AutoJumpModule extends Module {

    public final BooleanSetting negativeEffects;

    public final BooleanSetting aura = this.register(new BooleanSetting("Aura", true));

    private boolean hasNegativeEffects(LocalPlayer player) {
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                return true;
            }
        }
        return false;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player == null || event.getClient().level == null) {
            return;
        }
        if (AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.MOVEMENT) || 
            AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.NAVIGATION)) {
            return;
        }
        if (!player.onGround() || 
            event.getClient().options.keyJump.isDown() || 
            player.getAbilities().flying || 
            player.isFallFlying() || 
            player.isInWater() || 
            player.isInLava() || 
            player.onClimbable()) {
            return;
        }
        if (this.shouldJumpForAura(player) || this.shouldJumpForNegativeEffects(player)) {
            player.jumpFromGround();
        }
    }

    public AutoJumpModule() {
        super("AutoJump", "Automatically jumps from ground", ModuleCategory.MOVEMENT, -1);
        this.negativeEffects = this.register(new BooleanSetting("Negative Effects", true));
    }

    private boolean shouldJumpForAura(LocalPlayer player) {
        if (!this.aura.getValue()) {
            return false;
        }
        AuraModule auraModule = (AuraModule) ModuleManager.INSTANCE.getFeature(AuraModule.class);
        return auraModule != null && auraModule.shouldAutoJump(player);
    }

    private boolean shouldJumpForNegativeEffects(LocalPlayer player) {
        if (!this.negativeEffects.getValue()) {
            return false;
        }
        return player.input.getMoveVector().lengthSquared() > 0.0F && this.hasNegativeEffects(player);
    }
}
