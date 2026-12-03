package klodovka.klaifmvp.combat;

public final class ExplosionPacing {

    private int explosions;

    private int nextAttempt = Integer.MIN_VALUE;

    private int aimStarted = Integer.MIN_VALUE;

    public void reset() {
        this.nextAttempt = this.aimStarted = Integer.MIN_VALUE;
        this.explosions = 3;
    }

    public ExplosionPacing() {
        this.explosions = 3;
    }

    public void meleeSent(int var1) {
        this.aimStarted = Integer.MIN_VALUE;
        this.explosions = 0;
        this.nextAttempt = var1 + 16;
    }

    public boolean request(int aimStarted, boolean var2) {
        if (!var2) {
            this.aimStarted = Integer.MIN_VALUE;
            return false;
        } else if (aimStarted >= this.nextAttempt && (this.explosions >= 3 || aimStarted >= this.nextAttempt + 24L)) {
            if (this.aimStarted == Integer.MIN_VALUE) {
                this.aimStarted = aimStarted;
            }
            if (aimStarted - this.aimStarted >= 3) {
                this.aimStarted = Integer.MIN_VALUE;
                this.nextAttempt = aimStarted + 8;
                return false;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    public void explosionSent() {
        this.explosions = Math.min(3, this.explosions + 1);
    }
}
