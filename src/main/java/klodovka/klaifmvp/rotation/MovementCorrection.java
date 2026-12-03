package klodovka.klaifmvp.rotation;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

public final class MovementCorrection implements MinecraftAccess {

    private static double direction(float var0, double var1, double var3) {
        if (var1 < 0.0) {
            var0 += 180.0F;
        }
        float var5 = 1.0F;
        if (var1 < 0.0) {
            var5 = -0.5F;
        } else if (var1 > 0.0) {
            var5 = 0.5F;
        }
        if (var3 > 0.0) {
            var0 -= 90.0F * var5;
        }
        if (var3 < 0.0) {
            var0 += 90.0F * var5;
        }
        return Math.toRadians(var0);
    }

    public static void fixMovement(KeyboardMovementEvent event, float var1) {
        LocalPlayer player = mc.player;
        if (player != null) {
            Vec2 moveVector = event.getMoveVector();
            float var4 = moveVector.y;
            float var5 = moveVector.x;
            if (var4 != 0.0F || var5 != 0.0F) {
                double var6 = Mth.wrapDegrees((float) Math.toDegrees(direction(var1, var4, var5)));
                float var8 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
                float var9 = 0.0F;
                float var10 = 0.0F;
                double var11 = Double.MAX_VALUE;
                for (float var13 = -1.0F; var13 <= 1.0F; var13++) {
                    for (float var14 = -1.0F; var14 <= 1.0F; var14++) {
                        if (var14 != 0.0F || var13 != 0.0F) {
                            double var15 = Mth.wrapDegrees((float) Math.toDegrees(direction(var8, var13, var14)));
                            double var17 = Math.abs(Mth.wrapDegrees((float) (var6 - var15)));
                            if (var17 < var11) {
                                var11 = var17;
                                var9 = var13;
                                var10 = var14;
                            }
                        }
                    }
                }
                event.setMoveVector(new Vec2(var10, var9));
                Input keyPresses = event.getKeyPresses();
                event.setKeyPresses(new Input(
                    var9 > 0.0F, 
                    var9 < 0.0F, 
                    var10 > 0.0F, 
                    var10 < 0.0F, 
                    keyPresses.jump(), 
                    keyPresses.shift(), 
                    keyPresses.sprint()));
            }
        }
    }

    private MovementCorrection() {
    }
}
