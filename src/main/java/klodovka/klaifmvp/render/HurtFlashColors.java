package klodovka.klaifmvp.render;

import java.util.HashMap;
import java.util.Map;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class HurtFlashColors {

    private static final long FLASH_NANOS = 500000000L;

    private static final float HURT_TICKS = 10.0F;

    private static final long TICK_NANOS = 50000000L;

    private static final Map<Integer, FlashTrack> FLASH_TRACKS = new HashMap<>();

    private static final int HURT_COLOR = -44459;

    private static final float FLASH_ATTACK = 0.12F;

    public static int blend(int var0, float var1, float var2) {
        float var5 = Mth.clamp(var1, 0.0F, 1.0F);
        int var3 = Colors.multiplyAlpha(var0, var2);
        if (var5 <= 0.0F) {
            return var3;
        } else {
            int var4 = Colors.multiplyAlpha(-44459, var2);
            return Colors.lerp(var3, var4, var5);
        }
    }

    private static void cleanup(long var0) {
        var iterator = FLASH_TRACKS.values().iterator();
        while (iterator.hasNext()) {
            FlashTrack flashTrack = (FlashTrack) iterator.next();
            if (var0 - flashTrack.seenNanos > 2000000000L) {
                iterator.remove();
            }
        }
    }

    public static float factor(Entity entity) {
        return entity instanceof LivingEntity entity2 && entity2.hurtTime > 0 ? Mth.clamp(entity2.hurtTime / 10.0F, 0.0F, 1.0F) : 0.0F;
    }

    public static float flash(Entity entity) {
        if (entity instanceof LivingEntity entity2) {
            long seenNanos = System.nanoTime();
            int lastHurt = entity2.hurtTime;
            FlashTrack flashTrack = FLASH_TRACKS.computeIfAbsent(entity.getId(), var0x -> new FlashTrack());
            if (lastHurt > flashTrack.lastHurt) {
                long var6 = (long) Math.max(0.0F, 10.0F - lastHurt) * 50000000L;
                flashTrack.startNanos = seenNanos - var6;
                flashTrack.active = true;
            }
            flashTrack.lastHurt = lastHurt;
            flashTrack.seenNanos = seenNanos;
            if (FLASH_TRACKS.size() > 256) {
                cleanup(seenNanos);
            }
            if (!flashTrack.active) {
                return 0.0F;
            } else {
                float var9 = (float) (seenNanos - flashTrack.startNanos) / 5.0E8F;
                if (var9 >= 1.0F) {
                    flashTrack.active = false;
                    return 0.0F;
                } else {
                    var9 = Math.max(0.0F, var9);
                    float var7 = smoothstep(0.0F, 0.12F, var9);
                    float var8 = 1.0F - smoothstep(0.12F, 1.0F, var9);
                    return var7 * var8;
                }
            }
        } else {
            return 0.0F;
        }
    }

    private static float smoothstep(float var0, float var1, float var2) {
        float var3 = Mth.clamp((var2 - var0) / (var1 - var0), 0.0F, 1.0F);
        return var3 * var3 * (3.0F - 2.0F * var3);
    }

    public static float scale(Entity entity, float var1) {
        return 1.0F + easedFactor(entity) * Math.max(0.0F, var1);
    }

    public static float easedFactor(Entity entity) {
        float var1 = factor(entity);
        return 1.0F - (1.0F - var1) * (1.0F - var1);
    }

    public static int blend(int var0, Entity entity, float var2) {
        return blend(var0, easedFactor(entity), var2);
    }

    private HurtFlashColors() {
    }

    static final class FlashTrack {

        long startNanos;

        int lastHurt;

        boolean active;

        long seenNanos;

        private FlashTrack() {
        }
    }
}
