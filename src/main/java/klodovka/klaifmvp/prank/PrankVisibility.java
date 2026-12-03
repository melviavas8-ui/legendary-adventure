package klodovka.klaifmvp.prank;

public final class PrankVisibility {

    private boolean running;

    private long requestedAt;

    private boolean pending;

    private long startedAt;

    public static final long REQUEST_TTL_MS = 60000L;

    public static final long DURATION_MS = 60000L;

    public boolean visible(long startedAt, boolean var3) {
        if (this.pending && startedAt - this.requestedAt >= 60000L) {
            this.pending = false;
        }
        if (!var3) {
            return false;
        } else {
            if (this.pending) {
                this.pending = false;
                this.running = true;
                this.startedAt = startedAt;
            }
            return this.active(startedAt);
        }
    }

    public boolean request(long requestedAt) {
        if (!this.active(requestedAt) && (!this.pending || requestedAt - this.requestedAt >= 60000L)) {
            this.pending = true;
            this.requestedAt = requestedAt;
            return true;
        } else {
            return false;
        }
    }

    public boolean active(long var1) {
        return this.running && var1 - this.startedAt < 60000L;
    }

    public void clear() {
        this.pending = this.running = false;
        this.requestedAt = this.startedAt = 0L;
    }
}
