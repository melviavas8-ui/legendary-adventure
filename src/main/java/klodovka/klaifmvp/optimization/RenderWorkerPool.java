package klodovka.klaifmvp.optimization;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.IntConsumer;

public final class RenderWorkerPool {

    static final int COUNT = Math.max(1, Math.min(8, Runtime.getRuntime().availableProcessors() - 2));

    private static final AtomicInteger THREAD_ID = new AtomicInteger();

    private static final ExecutorService POOL = Executors.newFixedThreadPool(COUNT, var0 -> {
        Thread var1 = new Thread(var0, "daamky$optimization-worker-" + THREAD_ID.incrementAndGet());
        var1.setDaemon(true);
        return var1;
    });

    public static Throwable run(int blocks, IntConsumer intConsumer) {
        Job job = new Job(blocks, intConsumer);
        for (int index = Math.min(COUNT, blocks - 1); index > 0; index--) {
            POOL.execute(job::run);
        }
        job.run();
        while (job.completed.get() < blocks) {
            Thread.onSpinWait();
        }
        return job.error.get();
    }

    private RenderWorkerPool() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static Stream stream(IntConsumer intConsumer) {
        Stream stream = new Stream(intConsumer);
        for (int index = COUNT; index > 0; index--) {
            POOL.execute(stream::work);
        }
        return stream;
    }

    static final class Job {

        final AtomicReference<Throwable> error;

        final AtomicInteger next = new AtomicInteger();

        final int blocks;

        final AtomicInteger completed = new AtomicInteger();

        final IntConsumer task;

        Job(int blocks, IntConsumer task) {
            this.error = new AtomicReference<>();
            this.blocks = blocks;
            this.task = task;
        }

        void run() {
            int var1;
            while ((var1 = this.next.getAndIncrement()) < this.blocks) {
                try {
                    if (this.error.get() == null) {
                        this.task.accept(var1);
                    }
                } catch (Throwable failure) {
                    this.error.compareAndSet(null, failure);
                } finally {
                    this.completed.incrementAndGet();
                }
            }
        }
    }

    public static final class Stream {

        volatile int total;

        final AtomicInteger completed;

        final AtomicReference<Throwable> error;

        final IntConsumer task;

        final AtomicInteger next = new AtomicInteger();

        volatile int ready;

        public Throwable await(int var1) {
            this.ready = Math.max(this.ready, var1);
            while (this.completed.get() < var1) {
                int var2 = this.next.get();
                if (var2 < var1 && this.next.compareAndSet(var2, var2 + 1)) {
                    try {
                        if (this.error.get() == null) {
                            this.task.accept(var2);
                        }
                    } catch (Throwable failure) {
                        this.error.compareAndSet(null, failure);
                    } finally {
                        this.completed.incrementAndGet();
                    }
                } else {
                    Thread.onSpinWait();
                }
            }
            return this.error.get();
        }

        Stream(IntConsumer task) {
            this.completed = new AtomicInteger();
            this.error = new AtomicReference<>();
            this.total = -1;
            this.task = task;
        }

        public void publish(int ready) {
            this.ready = ready;
        }

        void work() {
            while (true) {
                int var1 = this.next.get();
                if (var1 < this.ready) {
                    if (this.next.compareAndSet(var1, var1 + 1)) {
                        try {
                            if (this.error.get() == null) {
                                this.task.accept(var1);
                            }
                        } catch (Throwable failure) {
                            this.error.compareAndSet(null, failure);
                        } finally {
                            this.completed.incrementAndGet();
                        }
                    }
                } else {
                    int var2 = this.total;
                    if (var2 >= 0 && var1 >= var2) {
                        return;
                    }
                    LockSupport.parkNanos(10000L);
                }
            }
        }

        public Throwable finish(int ready) {
            this.ready = ready;
            this.total = ready;
            this.work();
            while (this.completed.get() < ready) {
                Thread.onSpinWait();
            }
            return this.error.get();
        }
    }
}
