package klodovka.klaifmvp.movement;

import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

public final class LavaSafety {

    public static boolean isLavaSafe(AABB bounds, Function<BlockPos, BlockState> function, Predicate<BlockPos> predicate) {
        AABB bounds2 = new AABB(
            bounds.minX - 0.75, 
            bounds.minY - 1.0, 
            bounds.minZ - 0.75, 
            bounds.maxX + 0.75, 
            bounds.maxY + 0.25, 
            bounds.maxZ + 0.75);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(bounds2.minX, bounds2.minY, bounds2.minZ), BlockPos.containing(bounds2.maxX, bounds2.maxY, bounds2.maxZ))) {
            if (!predicate.test(pos) || ((BlockState) function.apply(pos)).getFluidState().getType().isSame(Fluids.LAVA)) {
                return false;
            }
        }
        return true;
    }

    private LavaSafety() {
    }
}
