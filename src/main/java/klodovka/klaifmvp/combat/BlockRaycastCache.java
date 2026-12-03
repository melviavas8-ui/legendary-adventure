package klodovka.klaifmvp.combat;

import it.unimi.dsi.fastutil.HashCommon;
import java.util.Arrays;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockRaycastCache implements BlockGetter, MinecraftAccess {

    private int lastTick;

    private final long[] blockStateKeys = new long[8192];

    private Object lastLevel;

    private static final int MASK = 8191;

    private boolean ignoreInside;

    private CollisionContext traversalContext;

    private static final long MIX_SEED = -7046029254386353131L;

    private final int[] shapeVersion;

    private final long[] shapeKeys;

    public static final BlockRaycastCache INSTANCE = new BlockRaycastCache();

    private Vec3 rayStart;

    private Vec3 rayEnd;

    private final BlockState[] blockStateValues = new BlockState[8192];

    private static final int CACHE_SIZE = 8192;

    private CollisionContext currentContext;

    private int currentVersion;

    private final VoxelShape[] shapeValues;

    public BlockPos rayBlock(Vec3 rayStart, Vec3 rayEnd, CollisionContext currentContext, boolean ignoreInside) {
        if (mc.level == null) {
            return null;
        } else {
            this.refresh();
            if (this.currentContext != currentContext) {
                this.currentContext = currentContext;
                this.currentVersion++;
            }
            this.rayStart = rayStart;
            this.rayEnd = rayEnd;
            this.traversalContext = currentContext;
            this.ignoreInside = ignoreInside;
            return BlockGetter.traverseBlocks(rayStart, rayEnd, this, BlockRaycastCache::firstSolid, blockRaycastCache -> null);
        }
    }

    public VoxelShape getCollisionShapeCached(BlockPos pos) {
        long var2 = pos.asLong();
        int index = (int) HashCommon.mix(var2 ^ -7046029254386353131L) & 8191;
        if (this.shapeVersion[index] == this.currentVersion && this.shapeKeys[index] == var2 && this.shapeValues[index] != null) {
            return this.shapeValues[index];
        } else {
            VoxelShape collisionShape = this.getBlockState(pos).getCollisionShape(this, pos, this.traversalContext);
            this.shapeKeys[index] = var2;
            this.shapeValues[index] = collisionShape;
            this.shapeVersion[index] = this.currentVersion;
            return collisionShape;
        }
    }

    private BlockRaycastCache() {
        this.shapeKeys = new long[8192];
        this.shapeValues = new VoxelShape[8192];
        this.shapeVersion = new int[8192];
        this.lastTick = Integer.MIN_VALUE;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (mc.level == null) {
            return Blocks.AIR.defaultBlockState();
        } else {
            this.refresh();
            long var2 = pos.asLong();
            int index = (int) HashCommon.mix(var2) & 8191;
            BlockState blockState = this.blockStateValues[index];
            if (blockState != null && this.blockStateKeys[index] == var2) {
                return blockState;
            } else {
                BlockState blockState2 = mc.level.getBlockState(pos);
                this.blockStateKeys[index] = var2;
                this.blockStateValues[index] = blockState2;
                return blockState2;
            }
        }
    }

    public void invalidate() {
        Arrays.fill(this.blockStateValues, null);
        this.currentVersion++;
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return mc.level == null ? null : mc.level.getBlockEntity(pos);
    }

    public BlockPos rayBlock(Vec3 vector, Vec3 vector2, CollisionContext collisionContext) {
        return this.rayBlock(vector, vector2, collisionContext, false);
    }

    private static BlockPos firstSolid(BlockRaycastCache blockRaycastCache, BlockPos pos) {
        VoxelShape collisionShapeCached = blockRaycastCache.getCollisionShapeCached(pos);
        if (collisionShapeCached.isEmpty()) {
            return null;
        } else if (collisionShapeCached == Shapes.block()) {
            return blockRaycastCache.hitsFullCube(pos) ? pos.immutable() : null;
        } else {
            BlockHitResult blockHitResult = collisionShapeCached.clip(blockRaycastCache.rayStart, blockRaycastCache.rayEnd, pos);
            if (blockHitResult == null) {
                return null;
            } else {
                return blockRaycastCache.ignoreInside && blockHitResult.isInside() ? null : pos.immutable();
            }
        }
    }

    private boolean hitsFullCube(BlockPos pos) {
        Vec3 vector = this.rayStart;
        double var3 = this.rayEnd.x - vector.x;
        double var5 = this.rayEnd.y - vector.y;
        double var7 = this.rayEnd.z - vector.z;
        if (var3 * var3 + var5 * var5 + var7 * var7 < 1.0E-7) {
            return false;
        } else {
            double x = pos.getX();
            double y = pos.getY();
            double z = pos.getZ();
            if (insideUnit(vector.x + var3 * 0.001 - x) && 
                insideUnit(vector.y + var5 * 0.001 - y) && 
                insideUnit(vector.z + var7 * 0.001 - z)) {
                return !this.ignoreInside;
            } else {
                double var15 = x + 1.0;
                double var17 = y + 1.0;
                double var19 = z + 1.0;
                if (var3 > 1.0E-7 ? !crossesFace(
                    x, 
                    vector.x, 
                    var3, 
                    vector.y, 
                    var5, 
                    y, 
                    var17, 
                    vector.z, 
                    var7, 
                    z, 
                    var19) : !(var3 < -1.0E-7) || 
                    !crossesFace(
                    var15, 
                    vector.x, 
                    var3, 
                    vector.y, 
                    var5, 
                    y, 
                    var17, 
                    vector.z, 
                    var7, 
                    z, 
                    var19)) {
                    if (var5 > 1.0E-7 ? !crossesFace(
                        y, 
                        vector.y, 
                        var5, 
                        vector.z, 
                        var7, 
                        z, 
                        var19, 
                        vector.x, 
                        var3, 
                        x, 
                        var15) : !(var5 < -1.0E-7) || 
                        !crossesFace(
                        var17, 
                        vector.y, 
                        var5, 
                        vector.z, 
                        var7, 
                        z, 
                        var19, 
                        vector.x, 
                        var3, 
                        x, 
                        var15)) {
                        return var7 > 1.0E-7 ? crossesFace(
                            z, 
                            vector.z, 
                            var7, 
                            vector.x, 
                            var3, 
                            x, 
                            var15, 
                            vector.y, 
                            var5, 
                            y, 
                            var17) : var7 < -1.0E-7 && 
                            crossesFace(
                            var19, 
                            vector.z, 
                            var7, 
                            vector.x, 
                            var3, 
                            x, 
                            var15, 
                            vector.y, 
                            var5, 
                            y, 
                            var17);
                    } else {
                        return true;
                    }
                } else {
                    return true;
                }
            }
        }
    }

    private static boolean crossesFace(
        double var0, 
        double var2, 
        double var4, 
        double var6, 
        double var8, 
        double var10, 
        double var12, 
        double var14, 
        double var16, 
        double var18, 
        double var20) {
        double var22 = (var0 - var2) / var4;
        double var24 = var6 + var22 * var8;
        double var26 = var14 + var22 * var16;
        return var22 > 0.0 && 
            var22 < 1.0 && 
            var24 > var10 - 1.0E-7 && 
            var24 < var12 + 1.0E-7 && 
            var26 > var18 - 1.0E-7 && 
            var26 < var20 + 1.0E-7;
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    @Override
    public int getHeight() {
        return mc.level == null ? 0 : mc.level.getHeight();
    }

    private static boolean insideUnit(double var0) {
        return Mth.floor(Mth.clamp(var0, -1.0, 1.0)) == 0;
    }

    private void refresh() {
        int lastTick = mc.player == null ? Integer.MIN_VALUE : mc.player.tickCount;
        if (lastTick != this.lastTick || this.lastLevel != mc.level) {
            this.lastTick = lastTick;
            this.lastLevel = mc.level;
            this.invalidate();
        }
    }

    @Override
    public int getMinY() {
        return mc.level == null ? 0 : mc.level.getMinY();
    }
}
