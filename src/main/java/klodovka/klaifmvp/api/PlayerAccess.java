package klodovka.klaifmvp.api;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;

public interface PlayerAccess extends WorldAccess {

    double MOVEMENT_EPSILON = 1.0E-4;

    default Inventory inventory() {
        LocalPlayer player = this.localPlayer();
        return player != null ? player.getInventory() : null;
    }

    default boolean hasMovementInput() {
        LocalPlayer player = this.localPlayer();
        return player != null && 
            (player.input.keyPresses.forward() || 
            player.input.keyPresses.backward() || 
            player.input.keyPresses.left() || 
            player.input.keyPresses.right());
    }

    default boolean hasPlayer() {
        return this.localPlayer() != null;
    }

    default LocalPlayer localPlayer() {
        return this.player();
    }

    default boolean isMoving() {
        LocalPlayer player = this.localPlayer();
        if (player == null) {
            return false;
        } else {
            Vec3 deltaMovement = player.getDeltaMovement();
            return deltaMovement.horizontalDistanceSqr() > 1.0E-4;
        }
    }
}
