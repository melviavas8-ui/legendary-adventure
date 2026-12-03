package klodovka.klaifmvp.automation.loot;

import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class ChestApproach {

    private static BlockHitResult visibleHit(ClientLevel level, LocalPlayer player, BlockPos pos, Vec3 vector) {
        if (level != null && pos != null && level.hasChunkAt(pos)) {
            BlockHitResult blockHitResult = hitHalf(level, player, pos, vector);
            if (blockHitResult != null) {
                return blockHitResult;
            } else {
                BlockState blockState = level.getBlockState(pos);
                if (blockState.getBlock() instanceof ChestBlock && blockState.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                    BlockPos pos2 = pos.relative(ChestBlock.getConnectedDirection(blockState));
                    BlockState blockState2 = level.getBlockState(pos2);
                    if (blockState2.is(blockState.getBlock()) && 
                        blockState2.getValue(ChestBlock.TYPE) != ChestType.SINGLE && 
                        pos2.relative(ChestBlock.getConnectedDirection(blockState2))
                        .equals(pos)) {
                        return hitHalf(level, player, pos2, vector);
                    }
                }
                return null;
            }
        } else {
            return null;
        }
    }

    public static BlockPos standPosition(ClientLevel level, LocalPlayer player, BlockPos pos) {
        BlockPos pos2 = null;
        double var4 = Double.POSITIVE_INFINITY;
        for (int index = -2; index <= 2; index++) {
            for (int index2 = -2; index2 <= 2; index2++) {
                for (int index3 = -1; index3 <= 1; index3++) {
                    BlockPos pos3 = pos.offset(index, index3, index2);
                    if (canStand(level, pos3)) {
                        Vec3 vector = Vec3.atBottomCenterOf(pos3).add(0.0, player.getEyeHeight(), 0.0);
                        double var11 = player.position().distanceToSqr(Vec3.atBottomCenterOf(pos3));
                        if (var11 < var4 && visibleHit(level, player, pos, vector) != null) {
                            pos2 = pos3;
                            var4 = var11;
                        }
                    }
                }
            }
        }
        return pos2;
    }

    private static boolean canStand(ClientLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) && 
            level.getBlockState(pos)
            .isAir() && 
            level.getBlockState(pos.above())
            .isAir() && 
            level.getBlockState(pos.below())
            .isCollisionShapeFullBlock(level, pos.below());
    }

    public static BlockHitResult visibleHit(ClientLevel level, LocalPlayer player, BlockPos pos) {
        return visibleHit(level, player, pos, player.getEyePosition());
    }

    private static BlockHitResult hitHalf(ClientLevel level, LocalPlayer player, BlockPos pos, Vec3 vector) {
        double var4 = Math.pow(Math.min(4.5, player.blockInteractionRange()), 2.0);
        for (double var9 : new double[] { 0.5, 0.85, 0.15 }) {
            for (double var14 : new double[] { 0.5, 0.15, 0.85 }) {
                for (double var19 : new double[] { 0.5, 0.15, 0.85 }) {
                    Vec3 vector2 = new Vec3(pos.getX() + var14, pos.getY() + var9, pos.getZ() + var19);
                    if (!(vector.distanceToSqr(vector2) > var4)) {
                        BlockHitResult blockHitResult = level.clip(new ClipContext(vector, vector2, Block.OUTLINE, Fluid.NONE, player));
                        if (blockHitResult.getType() == Type.BLOCK && blockHitResult.getBlockPos().equals(pos)) {
                            return blockHitResult;
                        }
                    }
                }
            }
        }
        return null;
    }

    public static BlockPos escapePosition(ClientLevel level, LocalPlayer player, List<Vec3> vectors) {
        BlockPos pos = null;
        double var4 = -1.0;
        boolean var6 = player.getX() >= -2070.0 && player.getX() <= -1921.0 && player.getZ() >= -2076.0 && player.getZ() <= -1929.0;
        for (byte var7 = 0; var7 < 360; var7 += 30) {
            int var8 = (int) Math.floor(player.getX() + Math.cos(Math.toRadians(var7)) * 25.0);
            int var9 = (int) Math.floor(player.getZ() + Math.sin(Math.toRadians(var7)) * 25.0);
            if (var6) {
                var8 = Math.clamp((long) var8, -2060, -1931);
                var9 = Math.clamp((long) var9, -2066, -1939);
            }
            for (int index = -3; index <= 3; index++) {
                BlockPos pos2 = new BlockPos(var8, player.blockPosition().getY() + index, var9);
                if (canStand(level, pos2)) {
                    Vec3 vector = Vec3.atBottomCenterOf(pos2);
                    double var13 = vectors.stream().mapToDouble(vector::distanceToSqr).min().orElse(0.0);
                    if (var13 > var4) {
                        var4 = var13;
                        pos = pos2;
                    }
                }
            }
        }
        return pos;
    }

    private ChestApproach() {
    }
}
