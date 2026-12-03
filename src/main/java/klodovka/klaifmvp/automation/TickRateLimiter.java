package klodovka.klaifmvp.automation;

public final class TickRateLimiter {

    private long nextTick;

    public boolean tryAcquire(long var1, long var3) {
        if (!this.ready(var1)) {
            return false;
        } else {
            this.nextTick = saturatedAdd(var1, Math.max(1L, var3));
            return true;
        }
    }

    public boolean ready(long var1) {
        return var1 >= this.nextTick;
    }

    public void defer(long var1, long var3) {
        this.nextTick = Math.max(this.nextTick, saturatedAdd(var1, Math.max(1L, var3)));
    }

    public long nextTick() {
        return this.nextTick;
    }

    private static long saturatedAdd(long var0, long var2) {
        return var0 > Long.MAX_VALUE - var2 ? Long.MAX_VALUE : var0 + var2;
    }

    public void reset() {
        this.nextTick = 0L;
    }
}
