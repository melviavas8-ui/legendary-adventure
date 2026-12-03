package klodovka.klaifmvp.automation.loot;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class LootTargetScheduler {

    private static final double FAILED_CYCLE_COST = 8.0;

    private int tieCursor;

    private final Map<Integer, MutableMetrics> metrics = new HashMap<>();

    private int active = -1;

    private static final double DEATH_COST = 24.0;

    public boolean isAvoided(int var1, long var2) {
        MutableMetrics mutableMetrics = this.metrics.get(var1);
        return mutableMetrics != null && mutableMetrics.avoidUntil > var2;
    }

    public void onChestLooted(int var1) {
        if (var1 >= 0) {
            this.mutable(var1).lootedChests++;
        }
    }

    public double score(int var1, double var2, long var4) {
        MutableMetrics mutableMetrics = this.mutable(var1);
        double var7 = mutableMetrics.crowdSamples == 0 ? 0.0 : (double) mutableMetrics.crowdTotal / mutableMetrics.crowdSamples;
        double var9 = 12.0 / (mutableMetrics.visits + 1.0);
        double var11 = this.isAvoided(var1, var4) ? 1000000.0 : 0.0;
        return mutableMetrics.depositedItems * 4.0 + mutableMetrics.lootedChests * 2.0 + var9 - mutableMetrics.deaths * 24.0 - mutableMetrics.failedCycles * 8.0 - var7 * Math.max(0.0, var2) - var11;
    }

    public int pickNext(List<Integer> list, double var2, long var4) {
        Objects.requireNonNull(list, "candidates");
        if (list.isEmpty()) {
            this.active = -1;
            return -1;
        } else {
            boolean var6 = list.stream().anyMatch(var3 -> !this.isAvoided(var3, var4));
            int var7 = list.size();
            int active = -1;
            double var9 = Double.NEGATIVE_INFINITY;
            for (int index = 0; index < var7; index++) {
                int var12 = Math.floorMod(this.tieCursor + index, var7);
                int var13 = (Integer) list.get(var12);
                if (!var6 || !this.isAvoided(var13, var4)) {
                    double var14 = this.score(var13, var2, var4);
                    if (var14 > var9) {
                        active = var13;
                        var9 = var14;
                    }
                }
            }
            this.active = active;
            if (active >= 0) {
                this.tieCursor = Math.floorMod(list.indexOf(active) + 1, var7);
                this.mutable(active).visits++;
            }
            return active;
        }
    }

    public void observeCrowd(int var1, int var2) {
        if (var1 >= 0) {
            MutableMetrics mutableMetrics = this.mutable(var1);
            mutableMetrics.crowdTotal = mutableMetrics.crowdTotal + Math.max(0, var2);
            mutableMetrics.crowdSamples++;
        }
    }

    public Map<Integer, Snapshot> snapshots(Collection<Integer> list) {
        LinkedHashMap<Integer, Snapshot> map = new LinkedHashMap();
        for (Integer var4 : list) {
            if (var4 != null) {
                map.put(var4, this.snapshot(var4));
            }
        }
        return Map.copyOf(map);
    }

    public int active() {
        return this.active;
    }

    public Snapshot snapshot(int var1) {
        MutableMetrics mutableMetrics = this.mutable(var1);
        return new Snapshot(
            mutableMetrics.visits, 
            mutableMetrics.deaths, 
            mutableMetrics.lootedChests, 
            mutableMetrics.depositedItems, 
            mutableMetrics.completedCycles, 
            mutableMetrics.failedCycles, 
            mutableMetrics.crowdSamples == 0 ? 0.0 : (double) mutableMetrics.crowdTotal / mutableMetrics.crowdSamples, 
            mutableMetrics.avoidUntil);
    }

    public void onDeath(int var1) {
        if (var1 >= 0) {
            this.mutable(var1).deaths++;
        }
    }

    private MutableMetrics mutable(int var1) {
        return this.metrics.computeIfAbsent(var1, var0 -> new MutableMetrics());
    }

    public void reset() {
        this.metrics.clear();
        this.active = -1;
        this.tieCursor = 0;
    }

    public void onDeposited(int var1, int var2) {
        if (var1 >= 0 && var2 > 0) {
            MutableMetrics mutableMetrics = this.mutable(var1);
            mutableMetrics.depositedItems += var2;
            mutableMetrics.completedCycles++;
        }
    }

    public void avoidFor(int var1, long var2, long var4) {
        if (var1 >= 0) {
            this.mutable(var1).avoidUntil = Math.max(this.mutable(var1).avoidUntil, var4 + Math.max(0L, var2));
        }
    }

    public void onFailedCycle(int var1) {
        if (var1 >= 0) {
            this.mutable(var1).failedCycles++;
        }
    }

    static final class MutableMetrics {

        private int depositedItems;

        private int crowdSamples;

        private int failedCycles;

        private long crowdTotal;

        private int lootedChests;

        private int completedCycles;

        private int deaths;

        private int visits;

        private long avoidUntil;

        private MutableMetrics() {
        }
    }

    public record Snapshot(int visits, int deaths, int lootedChests, int depositedItems, int completedCycles, int failedCycles, double averageCrowd, long avoidUntilMillis) {
    }
}
