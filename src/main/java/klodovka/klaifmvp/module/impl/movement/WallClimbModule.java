package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class WallClimbModule extends Module {

    public final NumberSetting speed = this.register(new NumberSetting("Speed", 0.6, 0.1, 1.0, 0.05, ""));

    public WallClimbModule() {
        super("WallClimb", "Climb walls like a ladder", ModuleCategory.MOVEMENT, -1);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player != null && !player.isSpectator() && player.horizontalCollision) {
            Vec3 deltaMovement = player.getDeltaMovement();
            player.setDeltaMovement(deltaMovement.x, this.speed.getValue(), deltaMovement.z);
        }
    }
}
