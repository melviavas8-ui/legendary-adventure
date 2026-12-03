package klodovka.klaifmvp.optimization;

import com.google.common.collect.MapMaker;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction.Axis;
import org.joml.Vector3fc;

public final class FlatItemGeometry {

    private static final float EDGE = 0.0626F;

    private static final Map<BakedQuad, Flat> FLAT = new MapMaker().weakKeys().makeMap();

    private static List<BakedQuad> compute(List<BakedQuad> bakedQuads) {
        if (bakedQuads.size() < 8) {
            return null;
        } else {
            for (BakedQuad bakedQuad : bakedQuads) {
                if (bakedQuad.direction().getAxis() != Axis.Z && !thin(bakedQuad)) {
                    return null;
                }
            }
            var bakedQuads2 = List.copyOf(bakedQuads.stream().filter(bakedQuad2 -> bakedQuad2.direction().getAxis() == Axis.Z).toList());
            return bakedQuads2.isEmpty() ? null : bakedQuads2;
        }
    }

    private static boolean thin(BakedQuad bakedQuad) {
        float var1 = Float.MAX_VALUE;
        float var2 = -Float.MAX_VALUE;
        for (int index = 0; index < 4; index++) {
            Vector3fc vector = bakedQuad.position(index);
            var1 = Math.min(var1, vector.z());
            var2 = Math.max(var2, vector.z());
        }
        return var2 - var1 <= 0.0626F;
    }

    public static List<BakedQuad> flat(List<BakedQuad> bakedQuads) {
        if (bakedQuads.isEmpty()) {
            return bakedQuads;
        } else {
            Flat flat = FLAT.get(bakedQuads.getFirst());
            if (flat == null || flat.sourceSize != bakedQuads.size()) {
                flat = new Flat(bakedQuads.size(), compute(bakedQuads));
                FLAT.put((BakedQuad) bakedQuads.getFirst(), flat);
            }
            return flat.quads == null ? bakedQuads : flat.quads;
        }
    }

    public static boolean enabled() {
        return false;
    }

    public static void clear() {
        FLAT.clear();
    }

    private FlatItemGeometry() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static float distanceSq() {
        float var0 = OptimizationOptions.itemLodDistance();
        return var0 * var0;
    }

    record Flat(int sourceSize, List<BakedQuad> quads) {
    }
}
