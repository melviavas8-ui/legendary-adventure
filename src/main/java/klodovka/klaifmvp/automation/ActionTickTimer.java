package klodovka.klaifmvp.automation;

public final class ActionTickTimer {

    private long elapsedTicks;

    public void reset() {
        this.elapsedTicks = 0L;
    }

    long elapsedTicks() {
        return this.elapsedTicks;
    }

    public static long secondsToTicks(double var0) {
        return !Double.isFinite(var0) ? 1L : Math.max(1L, Math.round(var0 * 20.0));
    }

    public void actionPerformed() {
        this.reset();
    }

    public void advance() {
        if (this.elapsedTicks < Long.MAX_VALUE) {
            this.elapsedTicks++;
        }
    }

    public boolean isDue(long var1) {
        return this.elapsedTicks >= Math.max(1L, var1);
    }
}
