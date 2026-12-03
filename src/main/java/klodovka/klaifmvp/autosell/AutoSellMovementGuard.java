package klodovka.klaifmvp.autosell;

public final class AutoSellMovementGuard {

    private static final double MAX_DISTANCE_SQUARED = 1.0E-6;

    private int stoppedTicks;

    public boolean isReady() {
        return this.stoppedTicks >= 2;
    }

    public void tick(boolean var1, boolean var2, double var3, double var5) {
        if (!var1 && !var2 && Double.isFinite(var3) && Double.isFinite(var5) && !(var3 > 1.0E-6) && !(var5 > 1.0E-6)) {
            this.stoppedTicks = Math.min(2, this.stoppedTicks + 1);
        } else {
            this.reset();
        }
    }

    public void reset() {
        this.stoppedTicks = 0;
    }
}
