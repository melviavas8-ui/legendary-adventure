package klodovka.klaifmvp.movement;

import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;

public final class NoClipState {

    public static boolean isInsideBlocks(LocalPlayer player) {
        return NoClipModule.isInsideBlocks(player);
    }

    private NoClipState() {
    }

    public static boolean isActive(LocalPlayer player) {
        return NoClipModule.isBlockMoveActive(player);
    }

    public static boolean isCollidingOrNear(LocalPlayer player, double var1) {
        return NoClipModule.isCollidingOrNear(player, var1);
    }

    public static boolean hasSolidBlocks(LocalPlayer player, AABB bounds) {
        return NoClipModule.hasSolidBlocks(player, bounds);
    }
}
