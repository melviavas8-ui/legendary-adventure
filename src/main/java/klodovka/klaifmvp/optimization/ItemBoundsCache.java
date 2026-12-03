package klodovka.klaifmvp.optimization;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3fc;

public final class ItemBoundsCache {

    private static final Map<Supplier<Vector3fc[]>, Entry> BOUNDS = new IdentityHashMap<>();

    public static void clear() {
        BOUNDS.clear();
    }

    private ItemBoundsCache() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static AABB get(Supplier<Vector3fc[]> supplier, ItemTransform itemTransform, Supplier<AABB> supplier2) {
        Entry entry = BOUNDS.get(supplier);
        if (entry != null && entry.transform == itemTransform) {
            return entry.bounds;
        } else {
            AABB bounds = (AABB) supplier2.get();
            if (BOUNDS.size() > 4096) {
                BOUNDS.clear();
            }
            BOUNDS.put(supplier, new Entry(itemTransform, bounds));
            return bounds;
        }
    }

    record Entry(ItemTransform transform, AABB bounds) {
    }
}
