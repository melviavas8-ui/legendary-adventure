package klodovka.klaifmvp.lifecycle;

import java.util.concurrent.locks.ReentrantReadWriteLock;

public final class CloseableGate {

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true);

    private boolean closed;

    public void close(Runnable runnable) {
        this.lock.writeLock().lock();
        try {
            if (!this.closed) {
                this.closed = true;
                runnable.run();
            }
        } finally {
            this.lock.writeLock().unlock();
        }
    }

    public void leave() {
        this.lock.readLock().unlock();
    }

    public void enter() {
        this.lock.readLock().lock();
        if (this.closed) {
            this.lock.readLock().unlock();
            throw new IllegalStateException("Shader compiler is closed");
        }
    }
}
