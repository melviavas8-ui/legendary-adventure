package klodovka.klaifmvp.optimization;

import org.lwjgl.system.MemoryStack;

public final class RenderThreadStack {

    private static ThreadStack cached = new ThreadStack(null, null);

    private RenderThreadStack() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static MemoryStack push() {
        ThreadStack cached2 = cached;
        Thread thread = Thread.currentThread();
        if (cached2.thread != thread) {
            cached2 = new ThreadStack(thread, MemoryStack.stackGet());
            cached = cached2;
        }
        return cached2.stack.push();
    }

    record ThreadStack(Thread thread, MemoryStack stack) {
    }
}
