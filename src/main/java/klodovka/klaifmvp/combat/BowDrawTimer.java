package klodovka.klaifmvp.combat;

public final class BowDrawTimer {

    private long lastSample;

    private double elapsedServerTicks;

    private boolean drawing;

    public void reset() {
        this.drawing = false;
        this.lastSample = 0L;
        this.elapsedServerTicks = 0.0;
    }

    public boolean isDrawing() {
        return this.drawing;
    }

    public void start(long lastSample) {
        this.drawing = true;
        this.lastSample = lastSample;
        this.elapsedServerTicks = 0.0;
    }

    public boolean ready(long lastSample, long var3, int var5, int var6) {
        if (!this.drawing) {
            return false;
        } else {
            long var7 = Math.max(0L, lastSample - this.lastSample);
            this.lastSample = lastSample;
            if (var3 > 0L && var3 != Long.MAX_VALUE) {
                this.elapsedServerTicks += (double) var7 / var3;
                double var9 = (double) Math.min(2000000L, var3 / 20L) / var3;
                return var5 >= var6 && this.elapsedServerTicks + var9 >= var6;
            } else {
                return false;
            }
        }
    }
}
