package klodovka.klaifmvp.combat;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;

public final class FailedPlacementCache {

    private final Map<BlockPos, Failure> failures = new HashMap<>();

    public void confirmed(BlockPos pos) {
        this.failures.remove(pos);
    }

    public void reset() {
        this.failures.clear();
    }

    public void expire(int var1) {
        this.failures.values().removeIf(failure -> var1 < failure.tick() || var1 - failure.tick() > 40);
    }

    public boolean failed(BlockPos pos, int tick) {
        Failure failure = this.failures.get(pos);
        int count = failure != null && tick - failure.tick() <= 40 ? failure.count() + 1 : 1;
        if (count >= 6) {
            this.failures.remove(pos);
            return true;
        } else {
            this.failures.put(pos.immutable(), new Failure(count, tick));
            return false;
        }
    }

    record Failure(int count, int tick) {
    }
}
