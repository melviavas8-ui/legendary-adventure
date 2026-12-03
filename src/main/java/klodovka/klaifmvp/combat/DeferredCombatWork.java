package klodovka.klaifmvp.combat;

import java.util.ArrayList;
import java.util.List;

final class DeferredCombatWork {

    private boolean deferring;

    private final List<Runnable> work = new ArrayList<>();

    DeferredCombatWork(boolean deferring) {
        this.deferring = deferring;
    }

    boolean deferring() {
        return this.deferring;
    }

    void defer(Runnable runnable) {
        this.work.add(runnable);
    }

    // $VF: Removed empty exception range
    void finish(boolean var1) {
        this.deferring = false;
        try {
            if (!var1) {
                for (Runnable runnable : this.work) {
                    runnable.run();
                }
            }
        } finally {
            this.work.clear();
        }
    }
}
