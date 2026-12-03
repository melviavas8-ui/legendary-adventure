package klodovka.klaifmvp.automation.mining;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class HalloweenTargets {

    public static final List<BlockPos> POSITIONS = List.of(
        new BlockPos(-90, 87, 1), 
        new BlockPos(219, 78, -44), 
        new BlockPos(-37, 69, 36), 
        new BlockPos(-25, 72, 48), 
        new BlockPos(-22, 168, 0), 
        new BlockPos(-22, 152, 0), 
        new BlockPos(-20, 113, -38), 
        new BlockPos(-19, 72, -68), 
        new BlockPos(-5, 97, 0), 
        new BlockPos(-4, 69, 63), 
        new BlockPos(5, 69, 0), 
        new BlockPos(9, 68, -74), 
        new BlockPos(19, 69, 143), 
        new BlockPos(20, 86, 18), 
        new BlockPos(24, 115, 39), 
        new BlockPos(31, 65, 6), 
        new BlockPos(45, 86, -75), 
        new BlockPos(45, 90, -52), 
        new BlockPos(62, 69, -9), 
        new BlockPos(63, 89, -45), 
        new BlockPos(67, 101, 6), 
        new BlockPos(68, 64, 0), 
        new BlockPos(72, 80, 0), 
        new BlockPos(73, 126, 98), 
        new BlockPos(76, 71, 46), 
        new BlockPos(77, 163, 38), 
        new BlockPos(79, 142, -16), 
        new BlockPos(89, 128, -59), 
        new BlockPos(92, 67, 33), 
        new BlockPos(112, 68, 23), 
        new BlockPos(117, 64, 11), 
        new BlockPos(123, 79, -57), 
        new BlockPos(142, 228, -107), 
        new BlockPos(170, 178, -9));

    private static final Set<BlockPos> ALLOWED = Set.copyOf(HalloweenTargets.POSITIONS);

    private HalloweenTargets() {
    }

    public static boolean contains(BlockPos pos) {
        return ALLOWED.contains(pos);
    }

    public static Optional<BlockPos> nextTarget(Vec3 vector, Predicate<BlockPos> predicate) {
        return POSITIONS.stream().filter(predicate).min(Comparator.comparingDouble(pos -> vector.distanceToSqr(Vec3.atCenterOf(pos))));
    }

    public static String key(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }
}
