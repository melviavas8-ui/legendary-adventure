package klodovka.klaifmvp.optimization;

import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.world.phys.Vec3;

public final class ParticleTickBudget {

    public static long tick = -1L;

    private ParticleTickBudget() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static boolean keep(SingleQuadParticle singleQuadParticle, double var1, double var3, double var5, Vec3 vector) {
        if (!OptimizationOptions.particleLod()) {
            return true;
        } else {
            double var8 = var1 - vector.x;
            double var10 = var3 - vector.y;
            double var12 = var5 - vector.z;
            double var14 = var8 * var8 + var10 * var10 + var12 * var12;
            if (var14 < 256.0) {
                return true;
            } else {
                int var16 = System.identityHashCode(singleQuadParticle) >>> 4;
                return var14 < 1024.0 ? (var16 & 1) == 0 : (var16 & 3) == 0;
            }
        }
    }
}
