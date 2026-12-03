package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.api.PlayerAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class WaterSpeedModule extends Module implements PlayerAccess {

    public final NumberSetting boost = this.register(new NumberSetting("Boost", 1.05, 1.01, 1.2, 0.01, "x"));

    public WaterSpeedModule() {
        super("WaterSpeed", "Swim faster", ModuleCategory.MOVEMENT, -1);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player == null || !player.isSwimming() || !this.isMoving()) {
            return;
        }
        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(velocity.x * this.boost.getValue(), velocity.y, velocity.z * this.boost.getValue());
    }
}
