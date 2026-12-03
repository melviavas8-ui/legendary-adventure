package klodovka.klaifmvp.automation.mining;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;

final class TunnelSafety {

    private final int ceiling;

    static final int COVER = 6;

    boolean allows(int var1, int var2) {
        return var1 <= this.ceiling && var1 + 6 <= var2;
    }

    TunnelSafety(int ceiling) {
        this.ceiling = ceiling;
    }

    int descentY(int var1, int var2, int var3) {
        return Math.max(var3, Math.min(Math.min(var1, this.ceiling), var2 - 6 - 2));
    }

    static Optional<BlockPos> firstUnsafe(List<? extends BlockPos> list, int var1, Predicate<BlockPos> predicate) {
        for (int index = Math.max(0, var1); index < list.size(); index++) {
            BlockPos pos = (BlockPos) list.get(index);
            if (!predicate.test(pos)) {
                return Optional.of(pos.immutable());
            }
        }
        return Optional.empty();
    }
}
