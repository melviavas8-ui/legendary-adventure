package klodovka.klaifmvp.lifecycle;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class ResourceTransition {
    public static final ResourceTransition INSTANCE = new ResourceTransition();
    private final AtomicInteger transitions = new AtomicInteger();

    public Scope enter() {
        this.transitions.incrementAndGet();
        return new Scope();
    }

    public void trackReload(CompletableFuture<?> completableFuture, Scope scope) {
        completableFuture.whenComplete((var1x, failure) -> scope.close());
    }

    public boolean isTransitioning() {
        return this.transitions.get() > 0;
    }

    public final class Scope implements AutoCloseable {
        private final AtomicBoolean closed;

        public Scope() {
            Objects.requireNonNull(ResourceTransition.this);
            super();
            this.closed = new AtomicBoolean();
        }

        @Override
        public void close() {
            if (this.closed.compareAndSet(false, true)) {
                ResourceTransition.this.transitions.decrementAndGet();
            }
        }
    }
}
