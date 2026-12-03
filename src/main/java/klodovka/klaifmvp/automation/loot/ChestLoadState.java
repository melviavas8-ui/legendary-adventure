package klodovka.klaifmvp.automation.loot;

public final class ChestLoadState {

    private long pendingSince;

    private boolean movedAny;

    private long updatedAt;

    private long openedAt;

    private long emptySince;

    private int inventoryBefore;

    private boolean loaded;

    private int containerId = -1;

    private int failures;

    private int sourceBefore;

    public int failures() {
        return this.failures;
    }

    public boolean loadTimedOut(long var1) {
        return !this.loaded && var1 - this.openedAt >= 5000L;
    }

    public void reset() {
        this.containerId = -1;
        this.loaded = this.movedAny = false;
        this.pendingSince = this.emptySince = -1L;
        this.failures = 0;
    }

    public void content(int var1, boolean var2, long updatedAt) {
        if (var1 == this.containerId) {
            this.loaded |= var2;
            this.updatedAt = updatedAt;
            this.emptySince = -1L;
        }
    }

    public boolean drained(boolean var1, long emptySince) {
        if (this.loaded && !this.pending() && !var1) {
            if (this.emptySince < 0L) {
                this.emptySince = emptySince;
            }
            long var4 = this.movedAny ? 350L : 1200L;
            return emptySince - this.emptySince >= var4 && emptySince - this.updatedAt >= var4;
        } else {
            this.emptySince = -1L;
            return false;
        }
    }

    public boolean ready(long var1) {
        return this.loaded && var1 - this.openedAt >= 100L;
    }

    public void open(int containerId, long updatedAt) {
        this.reset();
        this.containerId = containerId;
        this.openedAt = this.updatedAt = updatedAt;
    }

    public Transfer settle(int var1, int var2, long var3, long var5) {
        if (!this.pending()) {
            return Transfer.NONE;
        } else {
            long var7 = var3 - this.pendingSince;
            if (var7 >= var5 && var3 - this.updatedAt >= 100L && var1 < this.sourceBefore && var2 > this.inventoryBefore) {
                this.pendingSince = -1L;
                this.failures = 0;
                this.movedAny = true;
                return Transfer.MOVED;
            } else if (var7 >= Math.max(1500L, var5 * 3L)) {
                this.pendingSince = -1L;
                this.failures++;
                return Transfer.RETRY;
            } else {
                return Transfer.WAITING;
            }
        }
    }

    public void begin(int sourceBefore, int inventoryBefore, long pendingSince) {
        this.sourceBefore = sourceBefore;
        this.inventoryBefore = inventoryBefore;
        this.pendingSince = pendingSince;
        this.emptySince = -1L;
    }

    public ChestLoadState() {
        this.emptySince = -1L;
        this.pendingSince = -1L;
    }

    public boolean pending() {
        return this.pendingSince >= 0L;
    }

    public static enum Transfer {

        NONE, WAITING, MOVED, RETRY
    }
}
