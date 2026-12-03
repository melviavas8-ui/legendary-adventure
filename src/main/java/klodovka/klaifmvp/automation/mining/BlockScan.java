package klodovka.klaifmvp.automation.mining;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.Block;

public final class BlockScan {

    private int verticalRadius;

    private Set<Block> targets = Set.of();

    private final List<BlockPos> matches = new ArrayList<>();

    private int volume;

    private BlockPos center;

    private int radius;

    private int cursor;

    public Optional<Result> scan(ClientLevel level, int var2) {
        if (level != null && this.center != null && !this.targets.isEmpty()) {
            int var3 = this.radius * 2 + 1;
            int var4 = this.verticalRadius * 2 + 1;
            int var5 = Math.max(1, var2);
            MutableBlockPos pos = new MutableBlockPos();
            while (this.cursor < this.volume && var5-- > 0) {
                int var7 = this.cursor++;
                int var8 = var7 % var3;
                int var9 = var7 / var3 % var3;
                int var10 = var7 / (var3 * var3) % var4;
                pos.set(this.center.getX() + var8 - this.radius, this.center.getY() + var10 - this.verticalRadius, this.center.getZ() + var9 - this.radius);
                if (level.hasChunkAt(pos) && this.targets.contains(level.getBlockState(pos).getBlock())) {
                    this.matches.add(pos.immutable());
                }
            }
            return this.cursor < this.volume ? Optional.empty() : Optional.of(new Result(this.center, List.copyOf(this.matches)));
        } else {
            return Optional.empty();
        }
    }

    public void reset() {
        this.center = null;
        this.cursor = 0;
        this.volume = 0;
        this.targets = Set.of();
        this.matches.clear();
    }

    public boolean isRunning() {
        return this.center != null && this.cursor < this.volume;
    }

    public void begin(BlockPos pos, int var2, Set<Block> blocks) {
        this.center = pos == null ? null : pos.immutable();
        this.radius = Math.max(1, var2);
        this.verticalRadius = Math.min(12, this.radius);
        int var4 = this.radius * 2 + 1;
        int var5 = this.verticalRadius * 2 + 1;
        this.volume = var4 * var4 * var5;
        this.cursor = 0;
        this.targets = blocks == null ? Set.of() : Set.copyOf(blocks);
        this.matches.clear();
    }

    public record Result(BlockPos scanCenter, List<BlockPos> matches) {

        public Optional<BlockPos> nearestTo(BlockPos pos) {
            return pos == null ? Optional.empty() : this.matches.stream()
                .min((pos2, pos3) -> Double.compare(pos2.distSqr(pos), pos3.distSqr(pos)));
        }
    }
}
