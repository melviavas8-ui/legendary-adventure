package klodovka.klaifmvp.event.player;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

public final class BlockAttackEvent extends CancellableEvent {

    private final BlockPos pos;

    private final Block block;

    public BlockAttackEvent(Block block, BlockPos pos) {
        this.block = block;
        this.pos = pos;
    }

    @Generated
    public Block getBlock() {
        return this.block;
    }

    @Generated
    public BlockPos getPos() {
        return this.pos;
    }
}
