package klodovka.klaifmvp.movement;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;

public final class JumpDelay {

    private final BooleanSupplier delayThisJump;

    private boolean groundedJump;

    public int nextDelay(boolean var1, boolean var2) {
        boolean groundedJump = var1 && var2;
        boolean var4 = groundedJump && !this.groundedJump;
        this.groundedJump = groundedJump;
        return var4 && this.delayThisJump.getAsBoolean() ? 2 : 0;
    }

    public void reset() {
        this.groundedJump = false;
    }

    public JumpDelay() {
        this(() -> ThreadLocalRandom.current().nextInt(4) == 0);
    }

    public JumpDelay(BooleanSupplier delayThisJump) {
        this.delayThisJump = delayThisJump;
    }
}
