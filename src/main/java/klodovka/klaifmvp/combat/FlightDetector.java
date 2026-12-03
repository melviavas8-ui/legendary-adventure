package klodovka.klaifmvp.combat;

public final class FlightDetector {

    private int steadyTicks;

    private int airborneTicks;

    private double lastY;

    private boolean flying;

    private int lastTick = Integer.MIN_VALUE;

    private double lastDy = Double.NaN;

    public boolean flyingAt(int var1) {
        return var1 == this.lastTick && this.flying;
    }

    public boolean observe(int lastTick, double lastY, boolean var4, boolean var5) {
        if (lastTick == this.lastTick) {
            return this.flying;
        } else {
            boolean var6 = this.lastTick != Integer.MIN_VALUE && lastTick == this.lastTick + 1;
            if (!var4 || !var6) {
                this.airborneTicks = this.steadyTicks = 0;
                this.lastDy = Double.NaN;
            }
            this.flying = var4 && var5;
            if (var4) {
                this.airborneTicks++;
                if (var6) {
                    double lastDy = lastY - this.lastY;
                    if (Math.abs(lastDy) > 2.0) {
                        this.airborneTicks = this.steadyTicks = 0;
                        this.lastDy = Double.NaN;
                    } else {
                        this.steadyTicks = Math.abs(lastDy) <= 1.25 && 
                            Double.isFinite(this.lastDy) && 
                            Math.abs(lastDy - this.lastDy) < 0.025 ? this.steadyTicks + 1 : 0;
                        this.lastDy = lastDy;
                    }
                }
                this.flying = this.flying | (this.airborneTicks >= 12 && this.steadyTicks >= 6);
            }
            this.lastTick = lastTick;
            this.lastY = lastY;
            return this.flying;
        }
    }
}
