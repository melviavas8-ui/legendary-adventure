package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;

public final class ParkourModule extends Module {

    private static final double EDGE_PROBE_DEPTH = 0.001;

    public ParkourModule() {
        super("Parkour", "Automatically jumps at block edges", ModuleCategory.MOVEMENT, -1);
    }

    private boolean isAtEdge(GameTickEvent event, LocalPlayer player) {
        AABB bounds = player.getBoundingBox().move(0.0, -0.001, 0.0);
        return !event.getClient().level.getBlockCollisions(player, bounds).iterator().hasNext();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player != null && event.getClient().level != null) {
            if (player.onGround() && !player.isShiftKeyDown() && !player.getAbilities().flying) {
                if (this.isAtEdge(event, player)) {
                    player.jumpFromGround();
                }
            }
        }
    }
}
