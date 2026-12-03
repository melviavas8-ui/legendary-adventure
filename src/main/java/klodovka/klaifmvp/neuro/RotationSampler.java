package klodovka.klaifmvp.neuro;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class RotationSampler {

    private float previousStepYaw;

    private float stepYaw;

    private float errorYaw;

    private float targetPitch;

    private float previousErrorPitch;

    private static final float DEFAULT_GCD = 0.15F;

    private boolean hasPrediction;

    private float targetYaw;

    private double distance;

    private float lastSinceFeature;

    private float previousErrorYaw;

    private float angularHeight;

    private float angularWidth;

    private float ticksSinceAttack;

    private float errorPitch;

    private boolean pendingAttack;

    private float frozenTicks;

    private RotationNetwork stateModel;

    private float predictedPitch;

    private static final float DESYNC_DEGREES = 0.5F;

    private float previousStepPitch;

    private float stepPitch;

    private boolean onTarget;

    private float predictedYaw;

    private float[] state;

    private final float[] featureBuf = new float[17];

    private boolean drifted(float var1, float var2) {
        if (this.state != null) {
            for (float var6 : this.state) {
                if (!Float.isFinite(var6)) {
                    return true;
                }
            }
        }
        return !this.hasPrediction ? false : Math.abs(Mth.wrapDegrees(var1 - this.predictedYaw)) > 0.5F || 
            Math.abs(var2 - this.predictedPitch) > 0.5F;
    }

    static float compress(float var0) {
        if (!Float.isFinite(var0)) {
            return 0.0F;
        } else {
            double var1 = Math.abs((double) var0);
            return (float) Math.copySign(Math.log(var1 + Math.hypot(var1, 1.0)) / 3.0, (double) var0);
        }
    }

    float lastSinceFeature() {
        return this.lastSinceFeature;
    }

    public RotationSampler() {
        this.ticksSinceAttack = 20.0F;
        this.angularWidth = 5.0F;
        this.angularHeight = 15.0F;
        this.distance = 3.0;
    }

    float attackAge() {
        return this.ticksSinceAttack;
    }

    public void onAttack() {
        this.pendingAttack = true;
    }

    public static float mouseGcd() {
        try {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.options != null) {
                double var1 = client.options.sensitivity().get();
                double var3 = var1 * 0.6 + 0.2;
                float var5 = (float) (var3 * var3 * var3 * 1.2);
                return Float.isFinite(var5) && var5 > 0.0F ? var5 : 0.15F;
            } else {
                return 0.15F;
            }
        } catch (Throwable failure) {
            return 0.15F;
        }
    }

    private float[] features(RotationNetwork rotationNetwork, float var2, float var3) {
        int var4 = Math.max(1, rotationNetwork.freezeCut());
        this.featureBuf[0] = compress(this.errorYaw);
        this.featureBuf[1] = compress(this.errorPitch);
        this.featureBuf[2] = compress(Mth.wrapDegrees(this.errorYaw - this.previousErrorYaw));
        this.featureBuf[3] = compress(this.errorPitch - this.previousErrorPitch);
        this.featureBuf[4] = compress(var2);
        this.featureBuf[5] = compress(var3);
        this.featureBuf[6] = compress(this.stepYaw);
        this.featureBuf[7] = compress(this.stepPitch);
        this.featureBuf[8] = compress(this.previousStepYaw);
        this.featureBuf[9] = compress(this.previousStepPitch);
        this.featureBuf[10] = compress(this.errorYaw / this.angularWidth);
        this.featureBuf[11] = compress(this.errorPitch / this.angularHeight);
        this.featureBuf[12] = (float) Math.log(Math.max(this.distance, 0.05) + 0.5) / 2.0F;
        this.featureBuf[13] = (float) Math.log(this.angularWidth) / 3.0F;
        this.featureBuf[14] = this.onTarget ? 1.0F : 0.0F;
        this.featureBuf[15] = this.ticksSinceAttack / 20.0F;
        this.featureBuf[16] = this.frozenTicks / var4;
        this.lastSinceFeature = this.featureBuf[15];
        return this.featureBuf;
    }

    public boolean next(
        RotationNetwork rotationNetwork, 
        float var2, 
        float var3, 
        float targetYaw, 
        float targetPitch, 
        float var6, 
        float var7, 
        double distance, 
        float var10, 
        float var11, 
        int var12, 
        float var13, 
        float[] values) {
        if (values != null && values.length >= 2) {
            values[0] = values[1] = 0.0F;
            if (rotationNetwork != null && 
                Float.isFinite(var2) && 
                Float.isFinite(var3) && 
                Float.isFinite(targetYaw) && 
                Float.isFinite(targetPitch) && 
                Float.isFinite(var6) && 
                Float.isFinite(var7) && 
                Double.isFinite(distance) && 
                Float.isFinite(var10) && 
                Float.isFinite(var11) && 
                Float.isFinite(var13) && 
                !(Math.abs(var3) > 90.0F) && 
                !(Math.abs(targetPitch) > 90.0F)) {
                if (this.state == null || this.stateModel != rotationNetwork || this.drifted(var2, var3)) {
                    boolean pendingAttack = this.stateModel == rotationNetwork && this.pendingAttack;
                    this.initialize(rotationNetwork, var2, var3, targetYaw, targetPitch);
                    this.pendingAttack = pendingAttack;
                }
                this.angularWidth = Math.max(var6, 0.5F);
                this.angularHeight = Math.max(var7, 0.5F);
                this.distance = distance;
                float var36 = Mth.wrapDegrees(targetYaw - this.targetYaw);
                float var16 = targetPitch - this.targetPitch;
                this.targetYaw = targetYaw;
                this.targetPitch = targetPitch;
                float var17 = Mth.wrapDegrees(targetYaw - var2);
                float var18 = targetPitch - var3;
                float[] values2 = rotationNetwork.forward(this.features(rotationNetwork, var36, var16), this.state);
                for (float var23 : values2) {
                    if (!Float.isFinite(var23)) {
                        this.reset();
                        return false;
                    }
                }
                float stepYaw = 0.0F;
                float stepPitch = 0.0F;
                int var40 = Math.max(1, rotationNetwork.freezeCut());
                boolean var41 = this.frozenTicks >= var40;
                ThreadLocalRandom random = ThreadLocalRandom.current();
                float var25 = mouseGcd();
                if (var41 || random.nextFloat() >= RotationNetwork.freezeProbability(values2[0])) {
                    float var26 = Float.MAX_VALUE;
                    for (int index = Math.max(1, var12); index > 0; index--) {
                        int var28 = 1 + 6 * rotationNetwork.pickMixture(values2, random.nextFloat());
                        float var29 = RotationNetwork.correlation(values2[var28 + 5]);
                        float var30 = (float) Math.sqrt(Math.max(0.0F, 1.0F - var29 * var29));
                        float var31 = (float) random.nextGaussian();
                        float var32 = var29 * var31 + var30 * (float) random.nextGaussian();
                        float var33 = quantize(var13 * rotationNetwork.sampleStep(
                            values2[var28 + 1], 
                            values2[var28 + 3], 
                            true, 
                            var31, 
                            var11), var25);
                        float var34 = quantize(var13 * rotationNetwork.sampleStep(
                            values2[var28 + 2], 
                            values2[var28 + 4], 
                            false, 
                            var32, 
                            var11), var25);
                        float var35 = Math.abs((float) Math.hypot(Mth.wrapDegrees(var17 - var33) / this.angularWidth, (var18 - var34) / this.angularHeight) - var10);
                        if (var35 < var26) {
                            var26 = var35;
                            stepYaw = var33;
                            stepPitch = var34;
                        }
                    }
                }
                if (var41 && stepYaw == 0.0F && stepPitch == 0.0F) {
                    if (Math.abs(var17) >= Math.abs(var18)) {
                        stepYaw = Math.copySign(var25, var17);
                    } else {
                        stepPitch = Math.copySign(var25, var18);
                    }
                }
                float predictedPitch = Mth.clamp(var3 + stepPitch, -90.0F, 90.0F);
                stepPitch = predictedPitch - var3;
                this.frozenTicks = stepYaw == 0.0F && stepPitch == 0.0F ? Math.min((float) var40, this.frozenTicks + 1.0F) : 0.0F;
                this.previousStepYaw = this.stepYaw;
                this.previousStepPitch = this.stepPitch;
                this.stepYaw = stepYaw;
                this.stepPitch = stepPitch;
                this.previousErrorYaw = this.errorYaw;
                this.previousErrorPitch = this.errorPitch;
                this.errorYaw = Mth.wrapDegrees(targetYaw - (var2 + stepYaw));
                this.errorPitch = targetPitch - predictedPitch;
                this.onTarget = Math.abs(this.errorYaw) <= this.angularWidth && Math.abs(this.errorPitch) <= this.angularHeight;
                values[0] = stepYaw;
                values[1] = stepPitch;
                this.predictedYaw = var2 + stepYaw;
                this.predictedPitch = predictedPitch;
                this.hasPrediction = true;
                this.ticksSinceAttack = this.pendingAttack ? 0.0F : Math.min(20.0F, this.ticksSinceAttack + 1.0F);
                this.pendingAttack = false;
                return true;
            } else {
                this.reset();
                return false;
            }
        } else {
            throw new IllegalArgumentException("Two output angles required");
        }
    }

    private static float quantize(float var0, float var1) {
        return var1 <= 0.0F ? var0 : Math.round(var0 / var1) * var1;
    }

    public void reset() {
        this.state = null;
        this.stateModel = null;
        this.frozenTicks = 0.0F;
        this.ticksSinceAttack = 20.0F;
        this.pendingAttack = false;
        this.hasPrediction = false;
        this.onTarget = false;
        this.targetYaw = this.targetPitch = 0.0F;
        this.errorYaw = this.errorPitch = this.previousErrorYaw = this.previousErrorPitch = 0.0F;
        this.stepYaw = this.stepPitch = this.previousStepYaw = this.previousStepPitch = 0.0F;
        this.predictedYaw = this.predictedPitch = 0.0F;
    }

    public void initialize(RotationNetwork stateModel, float var2, float var3, float targetYaw, float targetPitch) {
        this.state = stateModel.newState();
        this.stateModel = stateModel;
        this.targetYaw = targetYaw;
        this.targetPitch = targetPitch;
        this.frozenTicks = 0.0F;
        this.ticksSinceAttack = 20.0F;
        this.pendingAttack = false;
        this.onTarget = false;
        this.hasPrediction = false;
        this.previousStepYaw = this.previousStepPitch = this.stepYaw = this.stepPitch = 0.0F;
        this.errorYaw = this.previousErrorYaw = Mth.wrapDegrees(targetYaw - var2);
        this.errorPitch = this.previousErrorPitch = targetPitch - var3;
    }

    boolean awaitingAttack() {
        return this.pendingAttack;
    }

    float[] hiddenState() {
        return this.state;
    }
}
