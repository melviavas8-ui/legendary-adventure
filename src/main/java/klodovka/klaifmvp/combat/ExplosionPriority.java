package klodovka.klaifmvp.combat;

public final class ExplosionPriority {

    private static boolean anchorFallbackOnly;

    private int anchorExplosions;

    public void anchorSent() {
        this.anchorSent(true);
    }

    public boolean anchorFirst() {
        return this.anchorFirst(false);
    }

    public static void setAnchorFallbackOnly(boolean anchorFallbackOnly2) {
        anchorFallbackOnly = anchorFallbackOnly2;
    }

    public void crystalPrepared() {
    }

    public void crystalSent() {
        this.anchorExplosions = 0;
    }

    public void reset() {
        this.anchorExplosions = 0;
    }

    public void anchorSent(boolean var1) {
        if (var1) {
            this.anchorExplosions = Math.min(2, this.anchorExplosions + 1);
        }
    }

    public boolean anchorFirst(boolean var1) {
        return (!anchorFallbackOnly || var1) && this.anchorExplosions < (var1 ? 2 : 1);
    }

    public void anchorPrepared() {
    }
}
