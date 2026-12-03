package klodovka.klaifmvp.autosell;

import java.util.Queue;
import java.util.function.IntPredicate;

public final class SellMenuActions {

    public static void drainSlots(Queue<Integer> queue, IntPredicate intPredicate) {
        while (!queue.isEmpty()) {
            if (!intPredicate.test((Integer) queue.peek())) {
                return;
            }
            queue.remove();
        }
    }

    public static Result evaluate(int var0, int var1, long var2, long var4, boolean var6, int var7, int var8) {
        if (var1 > var0 && var2 >= 150L && var4 >= 100L) {
            return var8 != 0 && (!var6 || var8 >= var7) ? Result.REJECTED : Result.ACCEPTED;
        } else {
            return Result.WAITING;
        }
    }

    private SellMenuActions() {
    }

    public static enum Result {

        WAITING, ACCEPTED, REJECTED
    }
}
