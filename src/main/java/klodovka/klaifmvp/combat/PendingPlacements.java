package klodovka.klaifmvp.combat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;

public final class PendingPlacements {

    private final Map<BlockPos, Integer> pending = new HashMap<>();

    public boolean blocks(BlockPos pos) {
        for (BlockPos pos2 : this.pending.keySet()) {
            if (Math.abs(pos.getX() - pos2.getX()) <= 1 && 
                Math.abs(pos.getY() - pos2.getY()) <= 1 && 
                Math.abs(pos.getZ() - pos2.getZ()) <= 1) {
                return true;
            }
        }
        return false;
    }

    public void reset() {
        this.pending.clear();
    }

    public Set<BlockPos> blockedBases() {
        HashSet<BlockPos> posList = new HashSet();
        for (BlockPos pos : this.pending.keySet()) {
            for (int index = -1; index <= 1; index++) {
                for (int index2 = -1; index2 <= 1; index2++) {
                    for (int index3 = -1; index3 <= 1; index3++) {
                        posList.add(pos.offset(index, index2, index3));
                    }
                }
            }
        }
        return posList;
    }

    public void sent(BlockPos pos, int var2, int var3) {
        this.pending.put(pos.immutable(), var2 + Math.max(1, var3));
    }

    public void confirmed(BlockPos pos) {
        this.pending.remove(pos);
    }

    public Set<BlockPos> expire(int var1) {
        HashSet<BlockPos> posList = new HashSet();
        this.pending.entrySet().removeIf(entry -> {
            if (var1 < entry.getValue()) {
                return false;
            } else {
                posList.add(entry.getKey());
                return true;
            }
        });
        return posList;
    }
}
