package klodovka.klaifmvp.render.world;

public final class OrbitTrailHistory {

    private double previousY;

    private double accumulator;

    private final double[][] historyX = new double[4][85];

    private static final double TRAIL_SWEEP = Math.toRadians(130.0);

    public static final int POINTS = 85;

    private static final double STEP = 0.008333333333333333;

    private boolean initialized;

    private double phase;

    private final double[] centerZ;

    private final double[][] historyZ;

    private double previousZ;

    private static final double TAU = Math.PI * 2;

    private double previousX;

    public static final int ORBS = 4;

    private final double[] centerY;

    private double age;

    private int newest;

    private double orbitRadius;

    private final double[][] y;

    private static final double PHASE_OFFSET = Math.toRadians(144.0);

    private final double[][] z;

    private final double[] centerX;

    private final double[][] x;

    private double bodyHeight;

    private final double[][] historyY = new double[4][85];

    private double angularSpeed;

    private int samples;

    public double y(int index, int index2) {
        return this.y[index][index2];
    }

    public int pointCount() {
        int var1 = Math.max(2, Math.min(85, 1 + (int) Math.ceil(TRAIL_SWEEP / Math.max(0.01, this.angularSpeed) / 0.008333333333333333)));
        return Math.min(this.samples, var1);
    }

    public float fade() {
        float var1 = (float) Math.clamp(this.age / 0.25, 0.0, 1.0);
        return var1 * var1 * (3.0F - 2.0F * var1);
    }

    private static double lerp(double var0, double var2, double var4) {
        return var0 + (var2 - var0) * var4;
    }

    public OrbitTrailHistory() {
        this.historyZ = new double[4][85];
        this.centerX = new double[85];
        this.centerY = new double[85];
        this.centerZ = new double[85];
        this.x = new double[4][85];
        this.y = new double[4][85];
        this.z = new double[4][85];
        this.newest = -1;
    }

    private int index(int var1) {
        return (this.newest - var1 + 85) % 85;
    }

    public float time() {
        return (float) (this.phase + this.angularSpeed * this.accumulator);
    }

    public void update(
        double var1, 
        double previousX, 
        double previousY, 
        double previousZ, 
        double bodyHeight, 
        double orbitRadius, 
        double angularSpeed) {
        double var15 = previousX - this.previousX;
        double var17 = previousY - this.previousY;
        double var19 = previousZ - this.previousZ;
        double var21 = angularSpeed;
        if (!this.initialized || var1 > 0.4 || var15 * var15 + var17 * var17 + var19 * var19 > 16.0) {
            this.reset();
            this.initialized = true;
            this.previousX = previousX;
            this.previousY = previousY;
            this.previousZ = previousZ;
            this.orbitRadius = orbitRadius;
            this.bodyHeight = bodyHeight;
            this.angularSpeed = angularSpeed;
            this.sample(previousX, previousY, previousZ);
        }
        double var23 = Math.clamp(var1, 0.0, 0.1);
        this.age = Math.min(1.0, this.age + var23);
        double var25 = this.accumulator;
        double var27 = var25 + var23;
        int var29 = Math.min(12, (int) ((var27 + 1.0E-10) / 0.008333333333333333));
        double var30 = 1.0 - Math.exp(-0.06666666666666667);
        for (int index = 0; index < var29; index++) {
            double var33 = var23 > 0.0 ? Math.clamp((0.008333333333333333 * (index + 1) - var25) / var23, 0.0, 1.0) : 1.0;
            this.angularSpeed = this.angularSpeed + (var21 - this.angularSpeed) * var30;
            this.orbitRadius = this.orbitRadius + (orbitRadius - this.orbitRadius) * var30;
            this.bodyHeight = this.bodyHeight + (bodyHeight - this.bodyHeight) * var30;
            this.phase = (this.phase + this.angularSpeed * 0.008333333333333333) % (Math.PI * 2);
            this.sample(lerp(this.previousX, previousX, var33), lerp(this.previousY, previousY, var33), lerp(this.previousZ, previousZ, var33));
        }
        this.accumulator = Math.max(0.0, var27 - var29 * 0.008333333333333333);
        double var39 = Math.clamp(this.accumulator / 0.008333333333333333, 0.0, 1.0);
        this.orbit(this.phase + this.angularSpeed * this.accumulator, previousX, previousY, previousZ, this.x, this.y, this.z, 0);
        int var34 = this.pointCount();
        for (int index2 = 0; index2 < 4; index2++) {
            for (int index3 = 1; index3 < var34; index3++) {
                int index4 = this.index(index3 - 1);
                int index5 = this.index(index3);
                this.x[index2][index3] = lerp(this.historyX[index2][index5], this.historyX[index2][index4], var39) + (previousX - lerp(this.centerX[index5], this.centerX[index4], var39)) * 0.9;
                this.y[index2][index3] = lerp(this.historyY[index2][index5], this.historyY[index2][index4], var39) + (previousY - lerp(this.centerY[index5], this.centerY[index4], var39)) * 0.9;
                this.z[index2][index3] = lerp(this.historyZ[index2][index5], this.historyZ[index2][index4], var39) + (previousZ - lerp(this.centerZ[index5], this.centerZ[index4], var39)) * 0.9;
            }
        }
        this.previousX = previousX;
        this.previousY = previousY;
        this.previousZ = previousZ;
    }

    public void reset() {
        this.initialized = false;
        this.newest = -1;
        this.samples = 0;
        this.accumulator = 0.0;
        this.phase = 0.0;
        this.age = 0.0;
    }

    public double x(int index, int index2) {
        return this.x[index][index2];
    }

    private void sample(double var1, double var3, double var5) {
        this.newest = (this.newest + 1) % 85;
        this.samples = Math.min(85, this.samples + 1);
        this.centerX[this.newest] = var1;
        this.centerY[this.newest] = var3;
        this.centerZ[this.newest] = var5;
        this.orbit(this.phase, var1, var3, var5, this.historyX, this.historyY, this.historyZ, this.newest);
    }

    private void orbit(
        double var1, 
        double var3, 
        double var5, 
        double var7, 
        double[][] matrix, 
        double[][] matrix2, 
        double[][] matrix3, 
        int index) {
        double var13 = Math.min(this.orbitRadius, this.bodyHeight * 0.45);
        double var15 = var5 + this.bodyHeight * 0.5;
        for (int index2 = 0; index2 < 4; index2++) {
            double var18 = -var1 - index2 * PHASE_OFFSET;
            double var20 = (index2 - 1) * this.bodyHeight * 0.22222222222222224;
            matrix[index2][index] = var3 + Math.cos(var18) * var13;
            matrix2[index2][index] = var15 + Math.sin(var18 + 2.0) * var20;
            matrix3[index2][index] = var7 + Math.sin(var18) * var13;
        }
    }

    public double z(int index, int index2) {
        return this.z[index][index2];
    }
}
