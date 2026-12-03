package klodovka.klaifmvp.combat;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class MovementHistory {

    private static int head;

    private static final Snapshot[] BUFFER = new Snapshot[16];

    private static int size;

    private static final int CAPACITY = 16;

    public static void record(LocalPlayer player) {
        head = (head + 1) % 16;
        BUFFER[head] = new Snapshot(
            player.position(), 
            player.getDeltaMovement(), 
            player.onGround(), 
            player.verticalCollision, 
            player.verticalCollisionBelow, 
            (float) player.fallDistance);
        size = Math.min(size + 1, 16);
    }

    public static boolean verticalCollisionBelow(int var0, boolean var1) {
        Snapshot snapshot = get(var0);
        return snapshot == null ? var1 : snapshot.verticalCollisionBelow();
    }

    public static void reset() {
        for (int index = 0; index < 16; index++) {
            BUFFER[index] = null;
        }
        head = 0;
        size = 0;
    }

    public static boolean verticalCollision(int var0, boolean var1) {
        Snapshot snapshot = get(var0);
        return snapshot == null ? var1 : snapshot.verticalCollision();
    }

    private MovementHistory() {
    }

    public static Snapshot get(int var0) {
        return var0 >= 0 && var0 < size ? BUFFER[(head - var0 % 16 + 16) % 16] : null;
    }

    public record Snapshot(Vec3 pos, Vec3 motion, boolean onGround, boolean verticalCollision, boolean verticalCollisionBelow, float fallDistance) {
    }
}
