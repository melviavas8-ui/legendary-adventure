package klodovka.klaifmvp.automation.mining;

import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

public final class DungeonChestDetector {

    private static boolean isHomeBlock(BlockState blockState) {
        return blockState.getBlock() instanceof BedBlock || 
            blockState.getBlock() instanceof DoorBlock || 
            blockState.getBlock() instanceof SignBlock || 
            blockState.is(Blocks.CRAFTING_TABLE) || 
            blockState.is(Blocks.FURNACE) || 
            blockState.is(Blocks.BLAST_FURNACE) || 
            blockState.is(Blocks.SMOKER) || 
            blockState.is(Blocks.BARREL) || 
            blockState.is(Blocks.HOPPER) || 
            blockState.is(Blocks.ENCHANTING_TABLE) || 
            blockState.is(Blocks.ANVIL) || 
            blockState.is(Blocks.CHIPPED_ANVIL) || 
            blockState.is(Blocks.DAMAGED_ANVIL) || 
            blockState.is(Blocks.BREWING_STAND) || 
            blockState.is(Blocks.RESPAWN_ANCHOR) || 
            blockState.is(Blocks.BEACON);
    }

    public static boolean matches(BlockPos pos, Function<BlockPos, BlockState> function, Predicate<BlockPos> predicate) {
        BlockState blockState = (BlockState) function.apply(pos);
        if (blockState.is(Blocks.CHEST) && blockState.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
            BlockPos pos2 = null;
            boolean var5 = false;
            for (BlockPos pos3 : BlockPos.betweenClosed(pos.offset(-8, -4, -8), pos.offset(8, 4, 8))) {
                if (!predicate.test(pos3)) {
                    return false;
                }
                BlockState blockState2 = (BlockState) function.apply(pos3);
                if (isHomeBlock(blockState2)) {
                    return false;
                }
                if (Math.abs(pos3.getX() - pos.getX()) <= 5 && 
                    Math.abs(pos3.getZ() - pos.getZ()) <= 5 && 
                    Math.abs(pos3.getY() - pos.getY()) <= 1 && 
                    (blockState2.is(Blocks.SPAWNER) || 
                    blockState2.is(Blocks.TRIAL_SPAWNER)) && 
                    (pos2 == null || 
                    pos3.distSqr(pos) < pos2.distSqr(pos))) {
                    pos2 = pos3.immutable();
                    var5 = blockState2.is(Blocks.TRIAL_SPAWNER);
                }
            }
            if (pos2 == null) {
                return false;
            } else {
                int var11 = 0;
                int var12 = 0;
                for (BlockPos pos4 : BlockPos.betweenClosed(pos2.offset(-2, -1, -2), pos2.offset(2, -1, 2))) {
                    BlockState blockState3 = (BlockState) function.apply(pos4);
                    if (var5 ? blockState3.is(Blocks.TUFF_BRICKS) || 
                        blockState3.is(Blocks.POLISHED_TUFF) || 
                        blockState3.is(Blocks.CHISELED_TUFF_BRICKS) : blockState3.is(Blocks.COBBLESTONE) || 
                        blockState3.is(Blocks.MOSSY_COBBLESTONE)) {
                        var11++;
                    }
                    if (blockState3.is(Blocks.MOSSY_COBBLESTONE)) {
                        var12++;
                    }
                }
                return var11 >= 20 && (var5 || var12 >= 3);
            }
        } else {
            return false;
        }
    }
}
