package klodovka.klaifmvp.optimization;

import com.mojang.renderpearl.api.commands.GpuFence;
import org.lwjgl.opengl.GL11C;

public final class SharedFrameFence implements GpuFence {

    private static Shared pending;

    private boolean closed;

    private final Shared shared;

    private SharedFrameFence(Shared shared) {
        this.shared = shared;
    }

    @Override
    public boolean awaitCompletion(long var1) {
        if (this.shared.real == null) {
            this.shared.real = FrameFenceFactory.create();
            GL11C.glFlush();
            if (pending == this.shared) {
                pending = null;
            }
        }
        return this.shared.real.awaitCompletion(var1);
    }

    public static boolean enabled() {
        return OptimizationOptions.frameFence();
    }

    public static GpuFence create() {
        if (pending == null) {
            pending = new Shared();
        }
        pending.refs++;
        return new SharedFrameFence(pending);
    }

    public static void endFrame() {
        if (pending != null) {
            if (pending.refs > 0) {
                pending.real = FrameFenceFactory.create();
            }
            pending = null;
        }
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            if (--this.shared.refs == 0 && this.shared.real != null) {
                this.shared.real.close();
            }
        }
    }

    static final class Shared {

        private int refs;

        private GpuFence real;

        private Shared() {
        }
    }
}
