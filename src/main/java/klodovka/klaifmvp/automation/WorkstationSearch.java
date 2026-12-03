package klodovka.klaifmvp.automation;

import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;

public final class WorkstationSearch {

    public static BlockPos nearestSignedChest(ClientLevel level, LocalPlayer player, int var2, String var3) {
        String values = ServerAmounts.normalize(var3);
        return values.isEmpty() ? null : nearest(
            level, 
            player, 
            var2, 
            Math.min(16, var2), 
            blockState -> blockState.is(Blocks.CHEST) || 
            blockState.is(Blocks.TRAPPED_CHEST) || 
            blockState.is(Blocks.BARREL), 
            values);
    }

    private static BlockPos nearest(
        ClientLevel level, 
        LocalPlayer player, 
        int var2, 
        int var3, 
        Predicate<BlockState> predicate, 
        String values) {
        if (level != null && player != null) {
            int var6 = Math.max(1, Math.min(32, var2));
            int var7 = Math.max(1, Math.min(16, var3));
            BlockPos pos = player.blockPosition();
            MutableBlockPos pos2 = new MutableBlockPos();
            BlockPos pos3 = null;
            double var11 = Double.POSITIVE_INFINITY;
            for (int index = -var7; index <= var7; index++) {
                for (int index2 = -var6; index2 <= var6; index2++) {
                    for (int index3 = -var6; index3 <= var6; index3++) {
                        if (index2 * index2 + index3 * index3 <= var6 * var6) {
                            pos2.set(pos.getX() + index2, pos.getY() + index, pos.getZ() + index3);
                            if (level.hasChunk(pos2.getX() >> 4, pos2.getZ() >> 4)) {
                                BlockState blockState = level.getBlockState(pos2);
                                if (predicate.test(blockState) && (values == null || adjacentSignContains(level, pos2, values))) {
                                    double var17 = pos2.distToCenterSqr(player.getX(), player.getY() + player.getEyeHeight(), player.getZ());
                                    if (var17 < var11) {
                                        var11 = var17;
                                        pos3 = pos2.immutable();
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return pos3;
        } else {
            return null;
        }
    }

    private static boolean contains(SignText signText, String values) {
        if (signText == null) {
            return false;
        } else {
            for (Component text : signText.getMessages(false)) {
                if (text != null && ServerAmounts.containsAny(text.getString(), values)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static boolean adjacentSignContains(ClientLevel level, BlockPos pos, String values) {
        if (level != null && pos != null && !ServerAmounts.normalize(values).isEmpty()) {
            for (Direction direction : Direction.values()) {
                if (level.getBlockEntity(pos.relative(direction)) instanceof SignBlockEntity signBlockEntity && 
                    (contains(signBlockEntity.getText(SignTextSlot.FRONT), values) || 
                    contains(signBlockEntity.getText(SignTextSlot.BACK), values))) {
                    return true;
                }
            }
            BlockState blockState = level.getBlockState(pos);
            if (blockState.getBlock() instanceof ChestBlock && 
                blockState.hasProperty(BlockStateProperties.CHEST_TYPE) && 
                blockState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                ChestType chestType = blockState.getValue(BlockStateProperties.CHEST_TYPE);
                if (chestType != ChestType.SINGLE) {
                    Direction direction2 = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
                    Direction direction3 = chestType == ChestType.LEFT ? direction2.getClockWise() : direction2.getCounterClockWise();
                    BlockPos pos2 = pos.relative(direction3);
                    for (Direction direction4 : Direction.values()) {
                        if (level.getBlockEntity(pos2.relative(direction4)) instanceof SignBlockEntity signBlockEntity2 && 
                            (contains(signBlockEntity2.getText(SignTextSlot.FRONT), values) || 
                            contains(signBlockEntity2.getText(SignTextSlot.BACK), values))) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } else {
            return false;
        }
    }

    private WorkstationSearch() {
    }

    public static BlockPos nearestCraftingTable(ClientLevel level, LocalPlayer player, int var2) {
        return nearest(level, player, var2, Math.min(16, var2), blockState -> blockState.is(Blocks.CRAFTING_TABLE));
    }

    private static BlockPos nearest(ClientLevel level, LocalPlayer player, int var2, int var3, Predicate<BlockState> predicate) {
        return nearest(level, player, var2, var3, predicate, null);
    }
}
