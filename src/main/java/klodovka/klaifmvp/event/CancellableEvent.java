package klodovka.klaifmvp.event;

public abstract class CancellableEvent extends Event {

    private boolean cancelled;

    @Override
    protected void reset() {
        super.reset();
        this.cancelled = false;
    }

    @Override
    public final boolean isCancelled() {
        return this.cancelled;
    }

    public final void cancel() {
        if (this.isCompleted()) {
            throw new IllegalStateException("Cannot cancel an event that has already been completed.");
        } else {
            this.cancelled = true;
        }
    }
}
