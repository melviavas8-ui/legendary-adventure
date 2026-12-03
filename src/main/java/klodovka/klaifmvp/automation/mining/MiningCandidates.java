package klodovka.klaifmvp.automation.mining;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class MiningCandidates {

    public static List<BlockPos> candidates(
        BlockPos pos, 
        Vec3 vector, 
        double var2, 
        double var4, 
        Predicate<Vec3> predicate, 
        Predicate<Vec3> predicate2) {
        ArrayList<BlockPos> posList = new ArrayList();
        Vec3 vector2 = Vec3.atBottomCenterOf(pos).add(0.0, 0.25, 0.0);
        for (int index = -4; index <= 1; index++) {
            for (int index2 = -4; index2 <= 4; index2++) {
                for (int index3 = -4; index3 <= 4; index3++) {
                    BlockPos pos2 = pos.offset(index2, index, index3);
                    Vec3 vector3 = Vec3.atBottomCenterOf(pos2);
                    if (!(vector3.add(0.0, var2, 0.0)
                        .distanceToSqr(vector2) > var4 * var4) && 
                        predicate.test(vector3) && 
                        predicate2.test(vector3.add(0.0, var2, 0.0))) {
                        posList.add(pos2);
                    }
                }
            }
        }
        posList.sort(Comparator.comparingDouble(pos3 -> vector.distanceToSqr(Vec3.atBottomCenterOf(pos3))));
        return posList;
    }

    private MiningCandidates() {
    }
}
