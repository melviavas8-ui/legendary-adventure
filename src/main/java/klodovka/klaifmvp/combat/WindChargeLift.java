package klodovka.klaifmvp.combat;

public final class WindChargeLift {

    private static final int IMPULSE_TIMEOUT_TICKS = 30;

    private static final int FLIGHT_TIMEOUT_TICKS = 200;

    private int thrownAt;

    private boolean lifted;

    private boolean active;

    public void start(int thrownAt) {
        this.active = true;
        this.lifted = false;
        this.thrownAt = thrownAt;
    }

    public void observe(int var1, boolean var2, double var3) {
        if (this.active) {
            int var5 = var1 - this.thrownAt;
            if (var5 >= 0 && var5 < 200 && Double.isFinite(var3)) {
                if (!this.lifted) {
                    if (!var2 && var3 > 0.05) {
                        this.lifted = true;
                    } else if (var5 >= 30) {
                        this.reset();
                    }
                } else if (var2) {
                    this.reset();
                }
            } else {
                this.reset();
            }
        }
    }

    public boolean blocksAttacks() {
        return this.active;
    }

    public boolean waitingForImpulse() {
        return this.active && !this.lifted;
    }

    public void reset() {
        this.active = false;
        this.lifted = false;
    }
}
