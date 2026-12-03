package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.combat.AttackInputFreeze;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;

public final class SprintModule extends Module {

    public final BooleanSetting keepSprint;

    public final BooleanSetting omniDirectional = this.register(new BooleanSetting("Omni Directional", false));

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (pveControlsMovement()) {
            return;
        }
        LocalPlayer player = event.getClient().player;
        if (player == null || 
            player.isSpectator() || 
            player.isUsingItem() || 
            player.isFallFlying() || 
            isFluid(player) || 
            AttackInputFreeze.shouldFreezeMovementInput() || 
            AuraModule.isSprintResetPending() || 
            isHolyworldGliding()) {
            return;
        }
        if (this.hasSprintMovement(player) && (this.keepSprint.getValue() || !player.isSprinting())) {
            player.setSprinting(true);
        }
    }

    private static boolean isFluid(LocalPlayer player) {
        return player.isInWater() || player.isInLava();
    }

    private static boolean pveControlsMovement() {
        return AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.MOVEMENT) || 
            AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.NAVIGATION);
    }

    public static boolean shouldForceSprintKey() {
        SprintModule enabled = getEnabled();
        LocalPlayer player = Minecraft.getInstance().player;
        if (enabled == null || 
            player == null || 
            player.isFallFlying() || 
            AuraModule.isSprintResetPending() || 
            isHolyworldGliding() || 
            pveControlsMovement()) {
            return false;
        } else {
            return isFluid(player) ? enabled.hasSwimMovement(player) : enabled.hasSprintMovement(player);
        }
    }

    private boolean hasSprintMovement(LocalPlayer player) {
        Input input = player.input.keyPresses;
        return this.omniDirectional.getValue() ? player.input.getMoveVector().lengthSquared() > 0.0F : input.forward() && !input.backward();
    }

    public SprintModule() {
        super("Sprint", "Automatically sprints while moving", ModuleCategory.MOVEMENT, -1);
        this.keepSprint = this.register(new BooleanSetting("Keep Sprint", true));
    }

    public static SprintModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(SprintModule.class);
    }

    private boolean hasSwimMovement(LocalPlayer player) {
        Input input = player.input.keyPresses;
        return input.forward() && !input.backward();
    }

    public static boolean isHolyworldGliding() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.isFallFlying()) {
            SpeedModule enabled = ModuleManager.INSTANCE.getEnabled(SpeedModule.class);
            return enabled != null && enabled.mode.is("Holyworld");
        } else {
            return false;
        }
    }
}
