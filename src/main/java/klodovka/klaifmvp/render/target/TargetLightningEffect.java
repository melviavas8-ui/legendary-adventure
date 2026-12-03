package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import klodovka.klaifmvp.animation.Animation;
import klodovka.klaifmvp.animation.Animation.Easing;
import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class TargetLightningEffect {

    private final Vector3f scratch;

    private float clock;

    private int lastHurtTime;

    private long lastFrameNanos;

    private LivingEntity lastTarget;

    private static final long LEADER_MS = 120L;

    private BufferBuilder coreBuffer;

    private long nextStrike;

    private static final int CROWN_ARCS = 3;

    private long nextArc;

    private static final float CROWN_SPAN = 1.85F;

    private static final float CORE_HALF = 0.011F;

    private static final long SHOCK_MS = 520L;

    private final List<Bolt> bolts;

    private final Animation appear;

    private final Random random;

    private float pixelScale;

    private final List<Shock> shocks;

    private final TargetMeshRenderer mesh = new TargetMeshRenderer();

    private final float[][][] crackle;

    private Vec3 anchor;

    private static final int SHOCK_POINTS = 44;

    private static final int CROWN_SEGMENTS = 22;

    private static final long FLASH_MS = 430L;

    private static final float GLOW_HALF = 0.06F;

    private long flareUntil;

    private long nextCrackle;

    private boolean animationTarget;

    private BufferBuilder glowBuffer;

    private final Matrix4f view;

    private void rollCrackle() {
        for (float[][] matrix : this.crackle) {
            for (float[] values : matrix) {
                values[0] = (this.random.nextFloat() - 0.5F) * 0.16F;
                values[1] = (this.random.nextFloat() - 0.5F) * 0.2F;
            }
        }
    }

    public void release() {
        this.lastTarget = null;
        this.animationTarget = false;
        this.appear.animate(0.0F, 0.0F, 1L, Easing.EASE_OUT_QUAD);
        this.bolts.clear();
        this.shocks.clear();
        this.mesh.release();
    }

    private void strike(long born, float var3, float var4) {
        Vec3 vector = new Vec3((this.random.nextFloat() - 0.5F) * 1.4F, var3 + 2.6F, (this.random.nextFloat() - 0.5F) * 1.4F);
        Vec3 vector2 = new Vec3(0.0, var3 + 0.04, 0.0);
        var vectors = this.fractal(vector, vector2, 5, 0.16F);
        long seed = this.random.nextLong();
        this.bolts.add(new Bolt(vectors, born, 120L, 550L, 1.6F, true, seed));
        int var10 = 2 + this.random.nextInt(3);
        for (int index = 0; index < var10; index++) {
            int var12 = vectors.size() / 6 + this.random.nextInt(Math.max(1, vectors.size() / 2));
            Vec3 vector3 = (Vec3) vectors.get(var12);
            Vec3 vector4 = new Vec3(this.random.nextFloat() - 0.5F, -0.45F - this.random.nextFloat() * 0.5F, this.random.nextFloat() - 0.5F).normalize()
                .scale(0.45F + this.random.nextFloat() * 0.55F);
            long born2 = born + 120L * var12 / (vectors.size() - 1);
            this.bolts.add(new Bolt(
                this.fractal(vector3, vector3.add(vector4), 3, 0.3F), 
                born2, 
                60L, 
                320L, 
                0.8F, 
                false, 
                this.random.nextLong()));
        }
        long born3 = born + 120L;
        float var27 = var4 * 0.55F + 0.07F;
        double var28 = this.random.nextDouble() * Math.PI * 2.0;
        for (int index2 = 0; index2 < 3; index2++) {
            ArrayList<Vec3> vectors2 = new ArrayList(24);
            double var18 = var28 + index2 * (Math.PI * 2.0 / 3.0);
            for (int index3 = 0; index3 <= 22; index3++) {
                float var21 = index3 / 22.0F;
                double var22 = var18 + var21 * 1.3;
                double var24 = var27 * (0.35 + 0.65 * Math.min(1.0, var21 * 4.0)) + (this.random.nextDouble() - 0.5) * 0.06;
                vectors2.add(new Vec3(Math.cos(var22) * var24, (var3 + 0.04) * (1.0 - var21) + 0.03, Math.sin(var22) * var24));
            }
            this.bolts.add(new Bolt(vectors2, born3, 170L, 400L, 0.9F, false, this.random.nextLong()));
        }
        this.shocks.add(new Shock(born3 + 150L, var4 * 0.9F + 1.0F));
    }

    private void drawBolt(Bolt bolt, long var2, float var4, int var5, int var6, int var7) {
        Vec3[] vectors = bolt.points;
        float var9 = bolt.grow > 0L ? Math.min(1.0F, (float) var2 / (float) bolt.grow) : 1.0F;
        float var11 = 1.0F;
        float var10;
        if (var2 < bolt.grow) {
            var10 = 0.6F;
        } else {
            float var12 = (float) (var2 - bolt.grow) / (float) Math.max(1L, bolt.life - bolt.grow);
            if (bolt.strike) {
                float var13 = (float) Math.exp(-3.4F * var12) + 0.55F * bump(var12, 0.3F) + 0.32F * bump(var12, 0.56F);
                var10 = Math.min(1.0F, var13) * (1.0F - var12);
                var11 = 1.0F + 0.7F * (float) Math.exp(-7.0F * var12);
            } else {
                float var20 = Math.min(1.0F, var12 / 0.12F);
                float var14 = 0.72F + 0.28F * Mth.sin((float) var2 * 0.11F + (float) bolt.seed);
                var10 = var20 * (float) Math.pow(1.0F - var12, 1.4) * var14;
            }
        }
        float var18 = var10 * var4;
        if (!(var18 <= 0.01F)) {
            float var19 = var9 * (vectors.length - 1);
            int index = (int) var19;
            int index2 = Math.min(vectors.length, index + 1);
            Vec3[] vectors2 = vectors;
            if (var9 < 1.0F) {
                vectors2 = new Vec3[index2 + 1];
                System.arraycopy(vectors, 0, vectors2, 0, index2);
                Vec3 vector = vectors[index];
                Vec3 vector2 = vectors[Math.min(vectors.length - 1, index + 1)];
                vectors2[index2] = vector.lerp(vector2, var19 - index);
                index2++;
            }
            if (index2 >= 2) {
                this.ribbon(vectors2, index2, bolt.width * var11, var18, !bolt.strike, var5, var6, var7);
                if (var9 < 1.0F) {
                    this.spark(vectors2[index2 - 1], 0.075F * bolt.width, 1.0F * var4, bolt.seed + var2 / 16L, var7);
                } else if (bolt.strike && var2 - bolt.grow < 90L) {
                    this.spark(vectors[vectors.length - 1], 0.16F, var18, bolt.seed, var7);
                }
            }
        }
    }

    public TargetLightningEffect() {
        this.appear = new Animation(600L, Easing.EASE_OUT_EXPO);
        this.bolts = new ArrayList<>();
        this.shocks = new ArrayList<>();
        this.random = new Random();
        this.crackle = new float[3][23][2];
        this.view = new Matrix4f();
        this.scratch = new Vector3f();
        this.anchor = Vec3.ZERO;
    }

    private void spark(Vec3 vector, float var2, float var3, long var4, int var6) {
        if (!(var3 <= 0.01F)) {
            Random random = new Random(var4 * -7046029254386353131L);
            Vec3[] vectors = new Vec3[2];
            for (int index = 0; index < 3; index++) {
                Vec3 vector2 = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).normalize()
                    .scale(var2 * (0.6 + random.nextDouble() * 0.6));
                vectors[0] = vector.subtract(vector2);
                vectors[1] = vector.add(vector2);
                this.ribbon(vectors, 2, 0.8F, var3, true, var6, var6, -1);
            }
        }
    }

    private static float bump(float var0, float var1) {
        return Math.max(0.0F, 1.0F - Math.abs(var0 - var1) / 0.06F);
    }

    private List<Vec3> fractal(Vec3 vector, Vec3 vector2, int var3, float var4) {
        ArrayList<Vec3> vectors = new ArrayList();
        vectors.add(vector);
        vectors.add(vector2);
        double var6 = vector.distanceTo(vector2) * var4;
        for (int index = 0; index < var3; index++) {
            ArrayList<Vec3> vectors2 = new ArrayList(vectors.size() * 2);
            for (int index2 = 0; index2 < vectors.size() - 1; index2++) {
                Vec3 vector3 = (Vec3) vectors.get(index2);
                Vec3 vector4 = (Vec3) vectors.get(index2 + 1);
                vectors2.add(vector3);
                vectors2.add(vector3.add(vector4)
                    .scale(0.5)
                    .add((this.random.nextDouble() - 0.5) * 2.0 * var6, (this.random.nextDouble() - 0.5) * var6, (this.random.nextDouble() - 0.5) * 2.0 * var6));
            }
            vectors2.add((Vec3) vectors.get(vectors.size() - 1));
            vectors = vectors2;
            var6 *= 0.5;
        }
        return vectors;
    }

    private void spawn(long born, float var3, float var4, float var5) {
        int lastHurtTime = this.lastTarget.hurtTime;
        boolean var7 = lastHurtTime > this.lastHurtTime && lastHurtTime >= 8;
        this.lastHurtTime = lastHurtTime;
        if (born >= this.nextArc) {
            double var8 = this.random.nextDouble() * Math.PI * 2.0;
            float var10 = var3 * (0.55F + 0.33F * Mth.sin(this.clock * 1.35F));
            Vec3 vector = new Vec3(Math.cos(var8) * var5, var10, Math.sin(var8) * var5);
            this.bolts.add(new Bolt(
                this.fractal(vector, this.bodyPoint(var3, var4), 4, 0.24F), 
                born, 
                0L, 
                120L + this.random.nextInt(110), 
                0.75F, 
                false, 
                this.random.nextLong()));
            this.nextArc = born + 70L + this.random.nextInt(120);
        }
        if (var7 || born >= this.nextStrike) {
            this.strike(born, var3, var4);
            if (var7) {
                this.flareUntil = born + 320L;
                for (int index = 0; index < 5; index++) {
                    Vec3 vector2 = this.bodyPoint(var3, var4);
                    double var14 = this.random.nextDouble() * Math.PI * 2.0;
                    Vec3 vector3 = vector2.add(Math.cos(var14) * (0.45 + this.random.nextDouble() * 0.4), (this.random.nextDouble() - 0.3) * 0.5, Math.sin(var14) * (0.45 + this.random.nextDouble() * 0.4));
                    this.bolts.add(new Bolt(this.fractal(vector2, vector3, 3, 0.3F), born, 0L, 200L, 0.85F, false, this.random.nextLong()));
                }
            }
            this.nextStrike = born + 1500L + this.random.nextInt(800);
        }
    }

    private Vec3 bodyPoint(float var1, float var2) {
        return new Vec3((this.random.nextFloat() - 0.5F) * var2 * 0.45F, var1 * (0.2F + this.random.nextFloat() * 0.7F), (this.random.nextFloat() - 0.5F) * var2 * 0.45F);
    }

    private void strip(
        BufferBuilder builder, 
        Vec3[] vectors, 
        int var3, 
        float var4, 
        float var5, 
        boolean var6, 
        int var7, 
        int var8, 
        float var9) {
        if (builder != null && var3 >= 2 && !(var9 <= 0.003F)) {
            float[] values = new float[var3];
            float[] values2 = new float[var3];
            float[] values3 = new float[var3];
            float[] values4 = new float[var3];
            float[] values5 = new float[var3];
            float[] values6 = new float[var3];
            float[] values7 = new float[var3];
            float[] values8 = new float[var3];
            int[] values9 = new int[var3];
            for (int index = 0; index < var3; index++) {
                Vec3 vector = this.anchor.add(vectors[index]);
                Vec3 vector2 = this.anchor.add(vectors[Math.max(0, index - 1)]);
                Vec3 vector3 = this.anchor.add(vectors[Math.min(var3 - 1, index + 1)]);
                Vec3 vector4 = vector3.subtract(vector2);
                Vec3 vector5 = vector4.cross(vector);
                double var25 = vector5.length();
                if (var25 < 1.0E-6) {
                    vector5 = new Vec3(0.0, 1.0E-4, 0.0);
                } else {
                    vector5 = vector5.scale(1.0 / var25);
                }
                this.view.transformPosition((float) vector.x, (float) vector.y, (float) vector.z, this.scratch);
                float var27 = Math.max(0.05F, -this.scratch.z);
                float var28 = this.pixelScale / var27;
                float var29 = (float) index / (var3 - 1);
                float var30 = var6 ? 0.3F + 0.7F * Mth.sin(var29 * (float) Math.PI) : 1.0F - 0.35F * var29;
                float var31 = Math.max(var5, var4 * var30 * var28);
                float var32 = var31 + 1.5F;
                double var33 = var32 / var28;
                values[index] = (float) (vector.x - vector5.x * var33);
                values2[index] = (float) (vector.y - vector5.y * var33);
                values3[index] = (float) (vector.z - vector5.z * var33);
                values4[index] = (float) (vector.x + vector5.x * var33);
                values5[index] = (float) (vector.y + vector5.y * var33);
                values6[index] = (float) (vector.z + vector5.z * var33);
                values7[index] = var32;
                values8[index] = var31;
                values9[index] = Colors.multiplyAlpha(Colors.lerp(var7, var8, var29), var9);
            }
            for (int index2 = 0; index2 < var3 - 1; index2++) {
                int index3 = index2 + 1;
                builder.addVertex(this.view, values[index2], values2[index2], values3[index2])
                    .setUv(-values7[index2], values8[index2])
                    .setColor(values9[index2]);
                builder.addVertex(this.view, values4[index2], values5[index2], values6[index2])
                    .setUv(values7[index2], values8[index2])
                    .setColor(values9[index2]);
                builder.addVertex(this.view, values4[index3], values5[index3], values6[index3])
                    .setUv(values7[index3], values8[index3])
                    .setColor(values9[index3]);
                builder.addVertex(this.view, values[index3], values2[index3], values3[index3])
                    .setUv(-values7[index3], values8[index3])
                    .setColor(values9[index3]);
            }
        }
    }

    private static boolean valid(LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isRemoved();
    }

    private void drawCrown(float var1, float var2, float var3, float var4, int var5, int var6, int var7) {
        float var8 = var1 * (0.55F + 0.33F * Mth.sin(this.clock * 1.35F));
        float var9 = 0.09F + 0.05F * Mth.sin(this.clock * 0.8F);
        Vec3[] vectors = new Vec3[23];
        for (int index = 0; index < 3; index++) {
            double var12 = this.clock * 2.3 + index * (Math.PI * 2.0 / 3.0);
            for (int index2 = 0; index2 <= 22; index2++) {
                float var15 = index2 / 22.0F;
                float var16 = Mth.sin(var15 * (float) Math.PI);
                double var17 = var12 + 1.85F * var15;
                double var19 = var2 + this.crackle[index][index2][0] * var16;
                double var21 = var8 + var9 * Math.sin(var17 - this.clock * 0.7) + this.crackle[index][index2][1] * var16;
                vectors[index2] = new Vec3(Math.cos(var17) * var19, var21, Math.sin(var17) * var19);
            }
            float var23 = 0.6F + 0.22F * Mth.sin(this.clock * 9.0F + index * 2.1F) + 0.8F * var4;
            float var24 = Math.min(1.0F, var23) * var3;
            this.ribbon(vectors, vectors.length, 1.0F + 0.5F * var4, var24, true, var5, var6, var7);
            this.spark(vectors[22], 0.05F + 0.03F * var4, var24, index * 31L + (long) (this.clock * 25.0F), var7);
        }
    }

    private void ribbon(Vec3[] vectors, int var2, float var3, float var4, boolean var5, int var6, int var7, int var8) {
        this.strip(this.coreBuffer, vectors, var2, 0.011F * var3, 0.9F, var5, var8, var8, Math.min(1.0F, var4));
        this.strip(this.glowBuffer, vectors, var2, 0.06F * var3, 2.5F, var5, var6, var7, Math.min(1.0F, var4 * 0.9F));
    }

    private void drawShock(Shock shock, float var2, float var3, int var4, int var5, int var6) {
        float var7 = 1.0F - (float) Math.pow(1.0F - var2, 3.0);
        float var8 = 0.22F + var7 * shock.reach();
        float var9 = (float) Math.pow(1.0F - var2, 1.3) * var3;
        if (!(var9 <= 0.01F)) {
            Vec3[] vectors = new Vec3[45];
            for (int index = 0; index <= 44; index++) {
                int var12 = index % 44;
                double var13 = (Math.PI * 2) * var12 / 44.0;
                double var15 = var8 + (var12 == 0 ? 0.0 : (this.random.nextDouble() - 0.5) * 0.09 * (1.0F - var2 * 0.5F));
                vectors[index] = new Vec3(Math.cos(var13) * var15, 0.04 + (var12 == 0 ? 0.0 : this.random.nextDouble() * 0.05), Math.sin(var13) * var15);
            }
            vectors[44] = vectors[0];
            this.ribbon(vectors, vectors.length, 1.05F, var9, false, var5, var4, var6);
        }
    }

    public void render(LivingEntity lastTarget, float var2, int var3, boolean var4) {
        Minecraft client = Minecraft.getInstance();
        long lastFrameNanos = System.nanoTime();
        long born = System.currentTimeMillis();
        float var10 = this.lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (float) (lastFrameNanos - this.lastFrameNanos) / 1.0E9F);
        this.lastFrameNanos = lastFrameNanos;
        boolean animationTarget = valid(lastTarget) && 
            lastTarget != client.player && 
            client.level != null && 
            lastTarget.level() == client.level;
        if (animationTarget) {
            if (this.lastTarget != lastTarget) {
                this.bolts.clear();
                this.shocks.clear();
                this.nextStrike = born + 180L;
                this.lastHurtTime = lastTarget.hurtTime;
            }
            this.lastTarget = lastTarget;
        }
        if (this.lastTarget != null && (client.level == null || this.lastTarget.level() != client.level)) {
            this.lastTarget = null;
        }
        if (animationTarget != this.animationTarget) {
            this.animationTarget = animationTarget;
            this.appear.animate(this.appear.getValue(), animationTarget ? 1.0F : 0.0F, animationTarget ? 600L : 420L, animationTarget ? Easing.EASE_OUT_EXPO : Easing.EASE_OUT_QUAD);
        }
        float var12 = this.appear.getValue();
        if (this.lastTarget != null && !(var12 <= 0.01F)) {
            this.clock += var10;
            float bbHeight = this.lastTarget.getBbHeight();
            float var14 = Math.max(0.6F, this.lastTarget.getBbWidth());
            float var15 = var14 * 0.72F + 0.32F;
            if (born >= this.nextCrackle) {
                this.rollCrackle();
                this.nextCrackle = born + 38L + this.random.nextInt(40);
            }
            if (animationTarget) {
                this.spawn(born, bbHeight, var14, var15);
            }
            int var16 = var4 ? HurtFlashColors.blend(var3, this.lastTarget, 1.0F) : var3;
            float[] values = Colors.hsv(var16);
            int var18 = Colors.fromHsv(values[0] + 0.1F, Math.min(1.0F, values[1] * 0.85F + 0.1F), Math.max(0.75F, values[2]), 255);
            int var19 = Colors.lerp(var16, -1, 0.82F);
            Camera camera = client.gameRenderer.mainCamera();
            this.anchor = WorldProjection.interpolatedPosition(this.lastTarget, var2).subtract(camera.position());
            this.view.set(WorldProjection.cameraViewPose(camera));
            Matrix4fc matrix = WorldProjection.levelProjection();
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            float var23 = renderTarget == null ? 1080.0F : renderTarget.height;
            this.pixelScale = (matrix != null ? Math.abs(matrix.m11()) : 1.43F) * var23 * 0.5F;
            this.mesh.beginFrame();
            this.coreBuffer = this.mesh.begin();
            this.glowBuffer = this.mesh.begin();
            float var24 = born < this.flareUntil ? (float) (this.flareUntil - born) / 320.0F : 0.0F;
            this.drawCrown(bbHeight, var15, var12, var24, var16, var18, var19);
            Iterator<?> iterator = this.bolts.iterator();
            while (iterator.hasNext()) {
                Bolt bolt = (Bolt) iterator.next();
                long var27 = born - bolt.born;
                if (var27 >= bolt.life) {
                    iterator.remove();
                } else if (var27 >= 0L) {
                    this.drawBolt(bolt, var27, var12, var16, var18, var19);
                }
            }
            iterator = this.shocks.iterator();
            while (iterator.hasNext()) {
                Shock shock = (Shock) iterator.next();
                long var31 = born - shock.born();
                if (var31 >= 520L) {
                    iterator.remove();
                } else if (var31 >= 0L) {
                    this.drawShock(shock, (float) var31 / 520.0F, var12, var16, var18, var19);
                }
            }
            this.mesh.drawLightningLines(this.coreBuffer, this.glowBuffer, true, var16, 5.5F, 0.3F);
            this.coreBuffer = null;
            this.glowBuffer = null;
        } else {
            if (!animationTarget) {
                this.lastTarget = null;
                this.bolts.clear();
                this.shocks.clear();
            }
        }
    }

    static final class Bolt {

        final long life;

        final long born;

        final long grow;

        final Vec3[] points;

        final long seed;

        final boolean strike;

        final float width;

        Bolt(List<Vec3> vectors, long born, long grow, long life, float width, boolean strike, long seed) {
            this.points = vectors.toArray(new Vec3[0]);
            this.born = born;
            this.grow = grow;
            this.life = life;
            this.width = width;
            this.strike = strike;
            this.seed = seed;
        }
    }

    record Shock(long born, float reach) {
    }
}
