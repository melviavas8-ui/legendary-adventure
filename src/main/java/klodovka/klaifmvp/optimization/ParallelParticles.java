package klodovka.klaifmvp.optimization;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map.Entry;
import java.util.Queue;
import klodovka.klaifmvp.mixin.ParticlePositionAccessor;
import klodovka.klaifmvp.mixin.QuadParticleRenderStateAccessor;
import klodovka.klaifmvp.mixin.StorageAccessor;
import net.minecraft.CrashReport;
import net.minecraft.ReportedException;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SingleQuadParticle.Layer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.world.phys.Vec3;

public final class ParallelParticles {

    private static final int MIN_PARTICLES = 1024;

    private static final List<QuadParticleRenderState> LOCAL = new ArrayList<>();

    private static final int BLOCK = 256;

    private static SingleQuadParticle[] scratch = new SingleQuadParticle[0];

    private static void extractRange(
        SingleQuadParticle[] singleQuadParticles, 
        int var1, 
        int var2, 
        QuadParticleRenderState quadParticleRenderState, 
        Frustum frustum, 
        Camera camera, 
        Vec3 vector, 
        float var7) {
        for (int index = var1; index < var2; index++) {
            SingleQuadParticle singleQuadParticle = singleQuadParticles[index];
            ParticlePositionAccessor particlePositionAccessor = (ParticlePositionAccessor) singleQuadParticle;
            double var11 = particlePositionAccessor.daamky$optimization$x();
            double var13 = particlePositionAccessor.daamky$optimization$y();
            double var15 = particlePositionAccessor.daamky$optimization$z();
            if (frustum.pointInFrustum(var11, var13, var15) && ParticleTickBudget.keep(singleQuadParticle, var11, var13, var15, vector)) {
                singleQuadParticle.extract(quadParticleRenderState, camera, var7);
            }
        }
    }

    private static boolean enabled() {
        return OptimizationOptions.parallelParticles();
    }

    private static void merge(QuadParticleRenderState quadParticleRenderState, QuadParticleRenderState quadParticleRenderState2) {
        QuadParticleRenderStateAccessor quadParticleRenderStateAccessor = (QuadParticleRenderStateAccessor) quadParticleRenderState2;
        for (Entry entry : ((QuadParticleRenderStateAccessor) quadParticleRenderState).daamky$optimization$particles().entrySet()) {
            StorageAccessor storageAccessor = (StorageAccessor) entry.getValue();
            int var6 = storageAccessor.daamky$optimization$count();
            if (var6 != 0) {
                Object storageAccessor2 = quadParticleRenderStateAccessor.daamky$optimization$particles().get(entry.getKey());
                if (storageAccessor2 == null) {
                    float[] values = storageAccessor.daamky$optimization$floats();
                    int[] values2 = storageAccessor.daamky$optimization$ints();
                    quadParticleRenderState2.add(
                        (Layer) entry.getKey(), 
                        values[0], 
                        values[1], 
                        values[2], 
                        values[3], 
                        values[4], 
                        values[5], 
                        values[6], 
                        values[7], 
                        values[8], 
                        values[9], 
                        values[10], 
                        values[11], 
                        values2[0], 
                        values2[1]);
                    copy(storageAccessor, 1, var6 - 1, (StorageAccessor) quadParticleRenderStateAccessor.daamky$optimization$particles()
                        .get(entry.getKey()));
                } else {
                    copy(storageAccessor, 0, var6, (StorageAccessor) storageAccessor2);
                }
                quadParticleRenderStateAccessor.daamky$optimization$setParticleCount(quadParticleRenderStateAccessor.daamky$optimization$particleCount() + var6 - (storageAccessor2 == null ? 1 : 0));
            }
        }
    }

    public static void clear() {
        LOCAL.clear();
        scratch = new SingleQuadParticle[0];
    }

    private static void copy(StorageAccessor storageAccessor, int var1, int var2, StorageAccessor storageAccessor2) {
        if (var2 > 0) {
            int var4 = storageAccessor2.daamky$optimization$count();
            while (storageAccessor2.daamky$optimization$capacity() < var4 + var2) {
                storageAccessor2.daamky$optimization$grow();
            }
            System.arraycopy(
                storageAccessor.daamky$optimization$floats(), 
                var1 * 12, 
                storageAccessor2.daamky$optimization$floats(), 
                var4 * 12, 
                var2 * 12);
            System.arraycopy(
                storageAccessor.daamky$optimization$ints(), 
                var1 * 2, 
                storageAccessor2.daamky$optimization$ints(), 
                var4 * 2, 
                var2 * 2);
            storageAccessor2.daamky$optimization$setCount(var4 + var2);
        }
    }

    private ParallelParticles() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static boolean extract(
        Queue<SingleQuadParticle> queue, 
        QuadParticleRenderState quadParticleRenderState, 
        Frustum frustum, 
        Camera camera, 
        float var4) {
        int var5 = queue.size();
        if (var5 >= 1024 && enabled()) {
            SingleQuadParticle[] scratch2 = queue.toArray(scratch);
            scratch = scratch2;
            for (int index = 0; index < var5; index++) {
                if (!scratch2[index].getClass().getPackageName().equals("net.minecraft.client.particle")) {
                    Arrays.fill(scratch2, 0, var5, null);
                    return false;
                }
            }
            int blocks = (var5 + 256 - 1) / 256;
            while (LOCAL.size() < blocks) {
                LOCAL.add(new QuadParticleRenderState());
            }
            Vec3 vector = camera.position();
            Throwable failure;
            try {
                failure = RenderWorkerPool.run(blocks, var6x -> extractRange(
                    scratch2, 
                    var6x * 256, 
                    Math.min(var5, (var6x + 1) * 256), 
                    LOCAL.get(var6x), 
                    frustum, 
                    camera, 
                    vector, 
                    var4));
            } finally {
                Arrays.fill(scratch2, 0, var5, null);
            }
            if (failure != null) {
                throw new ReportedException(CrashReport.forThrowable(failure, "Rendering Particle (daamky$optimization parallel)"));
            } else {
                for (int index2 = 0; index2 < blocks; index2++) {
                    QuadParticleRenderState quadParticleRenderState2 = LOCAL.get(index2);
                    merge(quadParticleRenderState2, quadParticleRenderState);
                    quadParticleRenderState2.clear();
                }
                return true;
            }
        } else {
            return false;
        }
    }
}
