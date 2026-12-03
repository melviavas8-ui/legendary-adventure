package klodovka.klaifmvp.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PredictedBlockCandidates {

    private PredictedBlockCandidates() {
    }

    public static Vec3 prediction(Vec3 vector, int var1) {
        double var2 = vector.horizontalDistance();
        if (Double.isFinite(var2) && !(var2 < 0.015) && !(var2 > 1.5)) {
            double var4 = Mth.clamp(1.5 + Math.max(0, var1) / 100.0, 1.5, 4.0);
            Vec3 vector2 = new Vec3(vector.x, 0.0, vector.z).scale(var4);
            return vector2.horizontalDistance() > 1.5 ? vector2.normalize().scale(1.5) : vector2;
        } else {
            return Vec3.ZERO;
        }
    }

    private static void addLayer(LinkedHashSet<BlockPos> posList, AABB bounds, double var2) {
        ArrayList<BlockPos> posList2 = new ArrayList();
        int var5 = Mth.floor(var2);
        for (int index = Mth.floor(bounds.minX + 0.001); index <= Mth.floor(bounds.maxX - 0.001); index++) {
            for (int index2 = Mth.floor(bounds.minZ + 0.001); index2 <= Mth.floor(bounds.maxZ - 0.001); index2++) {
                posList2.add(new BlockPos(index, var5, index2));
            }
        }
        Vec3 center = bounds.getCenter();
        posList2.sort(Comparator.comparingDouble(pos -> Vec3.atCenterOf(pos).distanceToSqr(center)));
        posList.addAll(posList2);
    }

    public static List<BlockPos> positions(AABB bounds, Vec3 vector, boolean var2) {
        LinkedHashSet set = new LinkedHashSet();
        addLayer(set, bounds, bounds.minY + 0.02);
        addLayer(set, bounds.move(vector), bounds.minY + 0.02);
        int var4 = Math.min(6, (int) Math.ceil(vector.horizontalDistance() / 0.3));
        for (int index = 1; index < var4; index++) {
            addLayer(set, bounds.move(vector.scale((double) index / var4)), bounds.minY + 0.02);
        }
        if (!var2) {
            addLayer(set, bounds, bounds.maxY - 0.1);
            addLayer(set, bounds.move(vector), bounds.maxY - 0.1);
        }
        return List.copyOf(set);
    }
}
