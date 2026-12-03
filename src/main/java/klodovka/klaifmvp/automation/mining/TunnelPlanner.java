package klodovka.klaifmvp.automation.mining;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

public final class TunnelPlanner {

    private final LinkedHashMap<Long, Integer> visits;

    private int turns;

    private final Deque<Exclusion> excluded = new ArrayDeque<>();

    private static boolean blocksApproach(BlockPos pos, BlockPos pos2, BlockPos pos3) {
        return horizontalDistanceSqr(pos, pos2) < 36.0 ? ((double) pos3.getX() - pos2.getX()) * ((double) pos2.getX() - pos.getX()) + ((double) pos3.getZ() - pos2.getZ()) * ((double) pos2.getZ() - pos.getZ()) < 0.0 : horizontalDistanceSqr(pos, pos3) < 36.0;
    }

    public void avoid(BlockPos pos, long var2) {
        this.excluded.addLast(new Exclusion(pos.immutable(), var2 + 6000L));
        while (this.excluded.size() > 128) {
            this.excluded.removeFirst();
        }
        this.turns++;
    }

    public Optional<BlockPos> next(
        BlockPos pos, 
        int var2, 
        int var3, 
        double var4, 
        double var6, 
        double var8, 
        double var10, 
        long var12, 
        Predicate<BlockPos> predicate) {
        this.excluded.removeIf(exclusion -> exclusion.until <= var12);
        double var37 = Math.max(var4 + 4.0, -2.999998E7);
        double var38 = Math.min(var6 - 4.0, 2.999998E7);
        double var39 = Math.max(var8 + 4.0, -2.999998E7);
        double var40 = Math.min(var10 - 4.0, 2.999998E7);
        if (!(var37 >= var38) && !(var39 >= var40)) {
            double var15 = Math.atan2(pos.getZ(), pos.getX());
            double var17 = -Double.MAX_VALUE;
            BlockPos pos2 = null;
            for (int index = 0; index < 16; index++) {
                int var21 = index == 0 ? 0 : (index + 1) / 2 * (index % 2 == 1 ? 1 : -1);
                double var22 = var15 + (var21 + this.turns) * Math.PI / 8.0;
                BlockPos pos3 = BlockPos.containing(Mth.clamp(pos.getX() + Math.cos(var22) * var3, var37, var38), var2, Mth.clamp(pos.getZ() + Math.sin(var22) * var3, var39, var40));
                double var25 = pos3.getX() - pos.getX();
                double var27 = pos3.getZ() - pos.getZ();
                double var29 = Math.hypot(var25, var27);
                if (!(var29 < 12.0)) {
                    boolean var31 = true;
                    int var32 = Math.max(1, (int) Math.ceil(var29 / 4.0));
                    for (int index2 = 1; index2 <= var32; index2++) {
                        double var34 = (double) index2 / var32;
                        BlockPos pos4 = BlockPos.containing(pos.getX() + var25 * var34, pos.getY() + (var2 - pos.getY()) * var34, pos.getZ() + var27 * var34);
                        if (!predicate.test(pos4) || !this.allows(pos, pos4, var12)) {
                            var31 = false;
                            break;
                        }
                    }
                    if (var31) {
                        long var41 = chunk(pos3);
                        double var35 = Math.hypot(pos3.getX(), pos3.getZ()) - Math.hypot(pos.getX(), pos.getZ()) - this.visits.getOrDefault(var41, 0) * var3 - index * 0.01;
                        if (var35 > var17) {
                            var17 = var35;
                            pos2 = pos3;
                        }
                    }
                }
            }
            if (pos2 == null) {
                return Optional.empty();
            } else {
                this.visits.merge(chunk(pos2), 1, Integer::sum);
                while (this.visits.size() > 512) {
                    this.visits.remove(this.visits.keySet().iterator().next());
                }
                return Optional.of(pos2);
            }
        } else {
            return Optional.empty();
        }
    }

    public TunnelPlanner() {
        this.visits = new LinkedHashMap<>();
    }

    public boolean allows(BlockPos pos, BlockPos pos2, long var3) {
        return this.excluded.stream().noneMatch(exclusion -> exclusion.until > var3 && blocksApproach(exclusion.pos, pos, pos2));
    }

    private static long chunk(BlockPos pos) {
        return pos.getX() >> 4 & 4294967295L | (long) (pos.getZ() >> 4) << 32;
    }

    private static double horizontalDistanceSqr(BlockPos pos, BlockPos pos2) {
        double var2 = (double) pos.getX() - pos2.getX();
        double var4 = (double) pos.getZ() - pos2.getZ();
        return var2 * var2 + var4 * var4;
    }

    record Exclusion(BlockPos pos, long until) {
    }
}
