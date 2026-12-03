package klodovka.klaifmvp.applause;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ApplauseHitTracker {

    private final Map<UUID, Long> hits = new HashMap<>();

    public void clear() {
        this.hits.clear();
    }

    public boolean death(UUID uUID, long var2) {
        Long var4 = this.hits.remove(uUID);
        return var4 != null && var2 >= var4 && var2 - var4 <= 8000000000L;
    }

    public Set<UUID> pending() {
        return Set.copyOf(this.hits.keySet());
    }

    public void damage(UUID uUID, boolean var2, long var3) {
        if (var2) {
            this.hits.put(uUID, var3);
        } else {
            this.hits.remove(uUID);
        }
    }

    public void prune(long var1) {
        this.hits.values().removeIf(var2 -> var1 - var2 > 8000000000L);
    }
}
