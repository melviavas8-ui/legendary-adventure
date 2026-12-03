package klodovka.klaifmvp.render.world;

public final class SphereTrailHistory {

    private double length;

    private double previousTime;

    private final double[] hx = new double[1502];

    private double previousY;

    private final double[] z;

    private final double[] y;

    private double remainder;

    private int count;

    private double previousX;

    private int drawPoints;

    private int stored;

    private final double[] time;

    private static final int CAPACITY = 1502;

    private final double[] hy = new double[1502];

    private final double[] hz = new double[1502];

    private double previousZ;

    private boolean initialized;

    private final double[] ht = new double[1502];

    private final double[] x = new double[1500];

    public static final int MAX_POINTS = 1500;

    private int oldest;

    public double x(int index) {
        return this.x[index];
    }

    public int drawPoints() {
        return this.drawPoints;
    }

    private int index(int var1) {
        return (this.oldest + var1) % 1502;
    }

    public int count() {
        return this.count;
    }

    private static double lerp(double var0, double var2, double var4) {
        return var0 + (var2 - var0) * var4;
    }

    public double length() {
        return this.length;
    }

    public double y(int index) {
        return this.y[index];
    }

    private void append(double var1, double var3, double var5, double var7) {
        if (this.stored == 1502) {
            this.removeFirst();
        }
        int index = this.index(this.stored++);
        this.hx[index] = var1;
        this.hy[index] = var3;
        this.hz[index] = var5;
        this.ht[index] = var7;
    }

    public void reset() {
        this.initialized = false;
        this.oldest = this.stored = this.count = this.drawPoints = 0;
        this.remainder = this.length = 0.0;
    }

    public double z(int index) {
        return this.z[index];
    }

    public void update(double previousX, double previousY, double previousZ, double previousTime, int var9) {
        int var26 = Math.clamp((long) var9, 2, 1500);
        double var10 = previousX - this.previousX;
        double var12 = previousY - this.previousY;
        double var14 = previousZ - this.previousZ;
        double var16 = var10 * var10 + var12 * var12 + var14 * var14;
        if (this.initialized && (previousTime < this.previousTime || previousTime - this.previousTime >= 0.8 || var16 > 256.0)) {
            this.reset();
        }
        this.drawPoints = Math.clamp((long) (var26 / 5), 2, 300);
        if (!this.initialized) {
            this.initialized = true;
            this.append(previousX, previousY, previousZ, previousTime);
        } else {
            double var18 = Math.max(Math.sqrt(var16) / 0.03, (previousTime - this.previousTime) / 0.05);
            if (var18 > 0.0) {
                double var20 = this.remainder + var18;
                int var22 = (int) Math.floor(var20);
                for (int index = 1; index <= var22; index++) {
                    double var24 = (index - this.remainder) / var18;
                    this.append(lerp(this.previousX, previousX, var24), lerp(this.previousY, previousY, var24), lerp(this.previousZ, previousZ, var24), lerp(this.previousTime, previousTime, var24));
                }
                this.remainder = var20 - var22;
            }
            while (this.stored > 1 && this.ht[this.index(1)] <= previousTime - 0.8) {
                this.removeFirst();
            }
            while (this.stored > var26 + 1) {
                this.removeFirst();
            }
        }
        this.previousX = previousX;
        this.previousY = previousY;
        this.previousZ = previousZ;
        this.previousTime = previousTime;
        double var27 = 0.0;
        if (this.stored > 1 && this.ht[this.oldest] < previousTime - 0.8) {
            double var28 = this.ht[this.index(1)] - this.ht[this.oldest];
            var27 = var28 > 0.0 ? Math.clamp((previousTime - 0.8 - this.ht[this.oldest]) / var28, 0.0, 1.0) : 0.0;
        }
        double var29 = Math.max(0.0, Math.min((double) (var26 - 1), this.stored - 1 + this.remainder - var27));
        this.count = Math.min(this.stored, (int) var29 + 1);
        this.length = var29 + 1.0;
        this.x[0] = previousX;
        this.y[0] = previousY;
        this.z[0] = previousZ;
        this.time[0] = previousTime;
        for (int index2 = 1; index2 < this.count; index2++) {
            int index3 = this.index(this.stored - 1 - index2);
            int index4 = this.index(this.stored - index2);
            this.x[index2] = lerp(this.hx[index3], this.hx[index4], this.remainder);
            this.y[index2] = lerp(this.hy[index3], this.hy[index4], this.remainder);
            this.z[index2] = lerp(this.hz[index3], this.hz[index4], this.remainder);
            this.time[index2] = lerp(this.ht[index3], this.ht[index4], this.remainder);
        }
    }

    public double time(int index) {
        return this.time[index];
    }

    public SphereTrailHistory() {
        this.y = new double[1500];
        this.z = new double[1500];
        this.time = new double[1500];
    }

    private void removeFirst() {
        this.oldest = (this.oldest + 1) % 1502;
        this.stored--;
    }
}
