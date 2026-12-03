package klodovka.klaifmvp.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class PendingCrystalAttacks {

    private final Map<Integer, Integer> pending = new HashMap<>();

    public Set<Integer> pending(int var1) {
        this.pending.values().removeIf(var1x -> var1 >= var1x);
        return this.pending.keySet();
    }

    public void reset() {
        this.pending.clear();
    }

    public void sent(int var1, int var2, int var3) {
        this.pending.put(var1, var2 + Math.max(1, var3));
    }
}
