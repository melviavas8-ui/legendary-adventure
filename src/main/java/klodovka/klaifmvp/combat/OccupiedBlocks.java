package klodovka.klaifmvp.combat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

public final class OccupiedBlocks {

    private final Map<BlockPos, Boolean> occupied = new HashMap<>();

    public boolean isEmpty() {
        return this.occupied.isEmpty();
    }

    public void confirm(BlockPos pos, boolean var2) {
        if (!var2) {
            this.occupied.remove(pos);
        }
    }

    public List<BlockPos> pickupPositions(List<AABB> boundsList) {
        return this.occupied.entrySet()
            .stream()
            .filter(entry -> entry.getValue() && 
            !intersects(entry.getKey(), boundsList))
            .map(Entry::getKey)
            .toList();
    }

    public boolean contains(BlockPos pos) {
        return this.occupied.containsKey(pos);
    }

    public void refresh(Predicate<BlockPos> predicate, Predicate<BlockPos> predicate2, List<AABB> boundsList, Predicate<BlockPos> predicate3) {
        this.occupied.entrySet()
            .removeIf(entry -> predicate.test(entry.getKey()) && 
            !predicate3.test(entry.getKey()) && 
            !predicate2.test(entry.getKey()));
        this.occupied.replaceAll((pos, var4x) -> var4x || predicate.test(pos) && predicate2.test(pos) && intersects(pos, boundsList));
    }

    private static boolean intersects(BlockPos pos, List<AABB> boundsList) {
        AABB bounds = new AABB(pos);
        return boundsList.stream().anyMatch(bounds::intersects);
    }

    public void placed(BlockPos pos, List<AABB> boundsList) {
        this.occupied.put(pos.immutable(), intersects(pos, boundsList));
    }

    public void clear() {
        this.occupied.clear();
    }
}
