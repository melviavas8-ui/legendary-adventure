package klodovka.klaifmvp.automation.navigation;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

public interface Navigator {

    String diagnostics();

    Optional<BlockPos> currentGoal();

    void mine(int var1, Block... blocks);

    void setMineBounds(BlockPos pos, BlockPos pos2);

    default void setMineAoeLevel(int var1) {
    }

    void pathTo(BlockPos pos, int var2);

    void end();

    void cancel();

    boolean isPathing();

    void pathToAny(List<BlockPos> posList);

    Optional<Double> estimatedTicksToGoal();

    boolean isAvailable();

    void begin(NavigationPolicy navigationPolicy);

    default void beginParkour() {
        this.begin(NavigationPolicy.walking());
    }

    boolean isMining();

    List<BlockPos> miningTargets();

    default void setMineRenderColor(int var1) {
    }
}
