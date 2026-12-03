package klodovka.klaifmvp.combat;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;

public final class PlacementDelay {

    private final IntSupplier delay;

    private int nextTick = Integer.MIN_VALUE;

    public void placed(int var1) {
        this.nextTick = var1 + this.delay.getAsInt();
    }

    public void reset() {
        this.nextTick = Integer.MIN_VALUE;
    }

    PlacementDelay(IntSupplier delay) {
        this.delay = delay;
    }

    public PlacementDelay() {
        this(() -> ThreadLocalRandom.current().nextInt(2));
    }

    public boolean ready(int var1) {
        return var1 >= this.nextTick;
    }
}
