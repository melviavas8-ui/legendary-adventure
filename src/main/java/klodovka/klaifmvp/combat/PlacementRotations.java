package klodovka.klaifmvp.combat;

import java.util.Arrays;
import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector2f;

public final class PlacementRotations implements MinecraftAccess {

    public static final PlacementRotations INSTANCE = new PlacementRotations();

    public static final double[] EYE_OFFSETS = new double[] { 1.62, 1.27, 0.4 };

    private final Vec3[] eyePoints = new Vec3[4];

    private static final double[] SUB_FACE_OFFSETS = new double[] { 0.5, 0.1, 0.9, 0.3, 0.7 };

    private static final double[][] WALL_FACE_SAMPLES = new double[][] { { 0.5, 0.5 }, { 0.25, 0.5 }, { 0.75, 0.5 }, { 0.5, 0.25 }, { 0.5, 0.75 } };

    public static Vec3 getLookVector(float var0, float var1) {
        float var2 = var0 * (float) (Math.PI / 180.0);
        float var3 = -var1 * (float) (Math.PI / 180.0);
        float var4 = Mth.cos(var3);
        float var5 = Mth.sin(var3);
        float var6 = Mth.cos(var2);
        float var7 = Mth.sin(var2);
        return new Vec3(var5 * var6, -var7, var4 * var6);
    }

    public Vector2f findBlockRotation(BlockPos pos, double var2, boolean var4) {
        if (mc.player != null && mc.level != null && pos != null) {
            Vec3 eyePosition = mc.player.getEyePosition();
            Vector2f vector = null;
            Vector2f vector2 = null;
            double var8 = Double.MAX_VALUE;
            double var10 = Double.MAX_VALUE;
            for (Direction direction : Direction.values()) {
                Vec3 facePoint = getFacePoint(pos, direction, 0.5, 0.5);
                double var17 = eyePosition.distanceToSqr(facePoint);
                Vector2f vector3 = var17 <= var2 * var2 && var17 < var8 ? this.sampleFaceRotation(pos, direction, var2) : null;
                if (vector3 != null) {
                    var8 = var17;
                    vector = vector3;
                } else if (var4) {
                    Vec3 vector4 = throughWallFacePoint(pos, direction, eyePosition, var2);
                    double var21 = vector4 == null ? Double.MAX_VALUE : eyePosition.distanceToSqr(vector4);
                    if (var21 < var10) {
                        var10 = var21;
                        vector2 = quantizeRotation(calculateRotationToPoint(eyePosition, vector4), mc.player.getYRot(), mc.player.getXRot());
                    }
                }
            }
            return vector != null ? vector : vector2;
        } else {
            return null;
        }
    }

    public boolean isWithinCrystalRange(Vec3 vector) {
        return mc.player != null && vector != null && mc.player.position().distanceToSqr(vector) <= 22.090000000000003;
    }

    private PlacementRotations() {
    }

    private MatrixPlacement findPlacementTargetUncached(BlockPos pos, double var2, boolean var4) {
        Vec3 eyePosition = mc.player.getEyePosition();
        this.eyePoints[0] = eyePosition;
        byte var6 = 1;
        MatrixPlacement matrixPlacement = null;
        MatrixPlacement matrixPlacement2 = null;
        double var9 = Double.MAX_VALUE;
        double var11 = Double.MAX_VALUE;
        for (Direction direction : Direction.values()) {
            BlockPos pos2 = pos.relative(direction.getOpposite());
            BlockState blockState = mc.level.getBlockState(pos2);
            if (!blockState.canBeReplaced() && 
                net.minecraft.world.level.block.Block.isFaceFull(blockState.getCollisionShape(mc.level, pos2), direction)) {
                Vec3 facePoint = getFacePoint(pos2, direction, 0.5, 0.5);
                double var20 = eyePosition.distanceToSqr(facePoint);
                MatrixPlacement matrixPlacement3 = var20 <= var2 * var2 && 
                    var20 < var9 ? this.samplePlacementFace(pos2, direction, var6, var2) : null;
                if (matrixPlacement3 != null) {
                    var9 = var20;
                    matrixPlacement = matrixPlacement3;
                } else if (var4) {
                    Vec3 vector = throughWallFacePoint(pos2, direction, eyePosition, var2);
                    double var24 = vector == null ? Double.MAX_VALUE : eyePosition.distanceToSqr(vector);
                    if (var24 < var11) {
                        var11 = var24;
                        Vector2f vector2 = quantizeRotation(calculateRotationToPoint(eyePosition, vector), mc.player.getYRot(), mc.player.getXRot());
                        matrixPlacement2 = new MatrixPlacement(vector2, pos2, direction, vector);
                    }
                }
            }
        }
        return matrixPlacement != null ? matrixPlacement : matrixPlacement2;
    }

    private static double faceOffset(double var0) {
        float var2 = (float) Math.min(0.2F, 0.5 - Math.abs(var0 - 0.5) - 0.05);
        return var0 - 0.5 + ExplosionDamage.randomJitter(-var2, var2);
    }

    public static Vector2f quantizeRotation(Vector2f vector, float var1, float var2) {
        if (vector != null && mc.options != null) {
            double var3 = mc.options.sensitivity().get();
            double var5 = var3 * 0.6 + 0.2;
            float var7 = (float) (var5 * var5 * var5 * 1.2);
            if (!(var7 <= 0.0F) && !Float.isNaN(var1) && !Float.isNaN(var2)) {
                float var8 = Mth.wrapDegrees(vector.x - var1);
                float var9 = vector.y - var2;
                float var10 = var1 + Math.round(var8 / var7) * var7;
                float var11 = Mth.clamp(var2 + Math.round(var9 / var7) * var7, -90.0F, 90.0F);
                return new Vector2f(Mth.wrapDegrees(var10), var11);
            } else {
                return vector;
            }
        } else {
            return vector;
        }
    }

    public boolean isPointVisible(Vec3 vector) {
        return mc.player != null && 
            mc.level != null && 
            vector != null ? this.traceRay(mc.player.getEyePosition(), vector)
            .getType() == Type.MISS : false;
    }

    public BlockHitResult traceRay(Vec3 vector, Vec3 vector2) {
        BlockHitResult blockHitResult = mc.level.clip(new ClipContext(
            vector, 
            vector2, 
            net.minecraft.world.level.ClipContext.Block.OUTLINE, 
            Fluid.NONE, 
            mc.player));
        Vec3 vector3 = vector;
        for (int index = 0; index < 4 && blockHitResult.getType() == Type.BLOCK && blockHitResult.isInside(); index++) {
            Vec3 vector4 = ExplosionDamage.advanceRayThroughBlock(vector3, vector2, blockHitResult.getBlockPos());
            if (vector4 == null) {
                break;
            }
            vector3 = vector4;
            blockHitResult = mc.level.clip(new ClipContext(
                vector4, 
                vector2, 
                net.minecraft.world.level.ClipContext.Block.OUTLINE, 
                Fluid.NONE, 
                mc.player));
        }
        return blockHitResult;
    }

    public static Vector2f calculateRotationToPoint(Vec3 vector, Vec3 vector2) {
        Vec3 vector3 = vector2.subtract(vector);
        double var3 = Math.hypot(vector3.x, vector3.z);
        float var5 = (float) (Mth.atan2(vector3.z, vector3.x) * 180.0 / Math.PI) - 90.0F;
        float var6 = (float) (-(Mth.atan2(vector3.y, var3) * 180.0 / Math.PI));
        return new Vector2f(Mth.wrapDegrees(var5), Mth.clamp(var6, -90.0F, 90.0F));
    }

    public static Vec3 throughWallFacePoint(BlockPos pos, Direction direction, Vec3 vector, double var3) {
        if (mc.level != null && pos != null && direction != null && vector != null && !(var3 <= 0.0)) {
            VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
            if (shape.isEmpty()) {
                return null;
            } else {
                AABB bounds = shape.bounds().move(pos);
                double var7 = var3 * var3;
                if (bounds.contains(vector)) {
                    Vec3 vector2 = vector.add(-direction.getStepX() * 0.1, -direction.getStepY() * 0.1, -direction.getStepZ() * 0.1);
                    BlockHitResult blockHitResult = shape.clip(vector, vector2, pos);
                    if (blockHitResult != null && 
                        blockHitResult.isInside() && 
                        blockHitResult.getDirection() == direction && 
                        vector.distanceToSqr(blockHitResult.getLocation()) <= var7) {
                        return blockHitResult.getLocation();
                    }
                }
                double var28 = 1.0E-7;
                boolean var11 = switch(direction) {
                    case UP ->
                        vector.y >= bounds.maxY - var28;
                    case DOWN ->
                        vector.y <= bounds.minY + var28;
                    case EAST ->
                        vector.x >= bounds.maxX - var28;
                    case WEST ->
                        vector.x <= bounds.minX + var28;
                    case SOUTH ->
                        vector.z >= bounds.maxZ - var28;
                    case NORTH ->
                        vector.z <= bounds.minZ + var28;
                };
                if (!bounds.contains(vector) && !var11) {
                    return null;
                } else {
                    for (AABB bounds2 : shape.toAabbs()) {
                        AABB bounds3 = bounds2.move(pos);
                        for (double[] values : WALL_FACE_SAMPLES) {
                            double var19 = values[0];
                            double var21 = values[1];
                            Vec3 vector3 = switch(direction) {
                                case UP ->
                                    new Vec3(Mth.lerp(var19, bounds3.minX, bounds3.maxX), bounds3.maxY, Mth.lerp(var21, bounds3.minZ, bounds3.maxZ));
                                case DOWN ->
                                    new Vec3(Mth.lerp(var19, bounds3.minX, bounds3.maxX), bounds3.minY, Mth.lerp(var21, bounds3.minZ, bounds3.maxZ));
                                case EAST ->
                                    new Vec3(bounds3.maxX, Mth.lerp(var21, bounds3.minY, bounds3.maxY), Mth.lerp(var19, bounds3.minZ, bounds3.maxZ));
                                case WEST ->
                                    new Vec3(bounds3.minX, Mth.lerp(var21, bounds3.minY, bounds3.maxY), Mth.lerp(var19, bounds3.minZ, bounds3.maxZ));
                                case SOUTH ->
                                    new Vec3(Mth.lerp(var19, bounds3.minX, bounds3.maxX), Mth.lerp(var21, bounds3.minY, bounds3.maxY), bounds3.maxZ);
                                case NORTH ->
                                    new Vec3(Mth.lerp(var19, bounds3.minX, bounds3.maxX), Mth.lerp(var21, bounds3.minY, bounds3.maxY), bounds3.minZ);
                            };
                            Vec3 vector4 = vector3.subtract(vector);
                            double var25 = vector4.lengthSqr();
                            if (!(var25 < 1.0E-10) && !(var25 > var7)) {
                                BlockHitResult blockHitResult2 = shape.clip(vector, vector3.add(vector4.normalize().scale(0.001)), pos);
                                if (blockHitResult2 != null && 
                                    blockHitResult2.getDirection() == direction && 
                                    vector.distanceToSqr(blockHitResult2.getLocation()) <= var7 && 
                                    (blockHitResult2.isInside() || 
                                    blockHitResult2.getLocation()
                                    .distanceToSqr(vector3) <= 1.0E-6)) {
                                    return blockHitResult2.getLocation();
                                }
                            }
                        }
                    }
                    return null;
                }
            }
        } else {
            return null;
        }
    }

    private int collectEyePoints(Vec3[] vectors) {
        if (mc.player == null) {
            return 0;
        } else {
            Vec3 eyePosition = mc.player.getEyePosition();
            vectors[0] = eyePosition;
            Vec3 vector = mc.player.position();
            int var4 = 1;
            for (double var8 : EYE_OFFSETS) {
                if (Math.abs(vector.y + var8 - eyePosition.y) >= 1.0E-4) {
                    vectors[var4++] = new Vec3(vector.x, vector.y + var8, vector.z);
                }
            }
            return var4;
        }
    }

    public Vector2f calculateCrystalRotation(Entity entity, Vec3 vector, double var3) {
        if (mc.player != null && entity != null && vector != null) {
            this.eyePoints[0] = mc.player.getEyePosition();
            byte var5 = 1;
            AABB boundingBox = entity.getBoundingBox();
            for (int index = 0; index < var5; index++) {
                Vec3 vector2 = this.eyePoints[index];
                Vector2f vector3 = quantizeRotation(calculateRotationToPoint(vector2, vector), mc.player.getYRot(), mc.player.getXRot());
                Vec3 vector4 = getLookVector(vector3.y, vector3.x).scale(var3);
                var optional = boundingBox.clip(vector2, vector2.add(vector4));
                if (boundingBox.contains(vector2) || 
                    optional.isPresent() && 
                    this.traceRay(vector2, (Vec3) optional.get())
                    .getType() == Type.MISS) {
                    return vector3;
                }
            }
            return null;
        } else {
            return null;
        }
    }

    private MatrixPlacement samplePlacementFace(BlockPos pos, Direction direction, int var3, double var4) {
        Vec3 eyePosition = mc.player.getEyePosition();
        for (double var10 : SUB_FACE_OFFSETS) {
            for (double var15 : SUB_FACE_OFFSETS) {
                Vec3 facePoint = getFacePoint(pos, direction, var10, var15);
                if (!(eyePosition.distanceToSqr(facePoint) > var4 * var4)) {
                    for (int index = 0; index < var3; index++) {
                        Vec3 vector = this.eyePoints[index];
                        Vector2f vector2 = quantizeRotation(calculateRotationToPoint(vector, facePoint), mc.player.getYRot(), mc.player.getXRot());
                        Vec3 lookVector = getLookVector(vector2.y, vector2.x);
                        BlockHitResult blockHitResult = this.traceRay(vector, vector.add(lookVector.scale(6.0)));
                        if (blockHitResult.getType() == Type.BLOCK && 
                            blockHitResult.getBlockPos()
                            .equals(pos) && 
                            blockHitResult.getDirection() == direction) {
                            return new MatrixPlacement(vector2, pos, direction, blockHitResult.getLocation());
                        }
                    }
                }
            }
        }
        return null;
    }

    private static Vec3 getFacePoint(BlockPos pos, Direction direction, double var2, double var4) {
        Axis axis = direction.getAxis();
        double var7 = pos.getX() + 0.5 + direction.getStepX() * 0.5;
        double var9 = pos.getY() + 0.5 + direction.getStepY() * 0.5;
        double var11 = pos.getZ() + 0.5 + direction.getStepZ() * 0.5;
        if (axis != Axis.X) {
            var7 += faceOffset(var2);
        }
        if (axis != Axis.Y) {
            var9 += faceOffset(axis == Axis.X ? var2 : var4);
        }
        if (axis != Axis.Z) {
            var11 += faceOffset(var4);
        }
        return new Vec3(var7, var9, var11);
    }

    public boolean canReachCrystal(Entity entity, double var2) {
        if (mc.player != null && entity != null) {
            this.eyePoints[0] = mc.player.getEyePosition();
            byte var4 = 1;
            AABB boundingBox = entity.getBoundingBox();
            for (int index = 0; index < var4; index++) {
                Vec3 vector = this.eyePoints[index];
                if (boundingBox.contains(vector)) {
                    return true;
                }
                Vec3 vector2 = getLookVector(mc.player.getXRot(), mc.player.getYRot()).scale(var2);
                var optional = boundingBox.clip(vector, vector.add(vector2));
                if (optional.isPresent()) {
                    BlockHitResult blockHitResult = this.traceRay(vector, (Vec3) optional.get());
                    if (blockHitResult.getType() == Type.MISS) {
                        return true;
                    }
                }
            }
            return false;
        } else {
            return false;
        }
    }

    public List<Vec3> getEyePoints() {
        int eyePoints = this.collectEyePoints(this.eyePoints);
        return List.copyOf(Arrays.asList(this.eyePoints).subList(0, eyePoints));
    }

    private Vector2f checkFaceVisibility(BlockPos pos, Direction direction, Vec3 vector) {
        this.eyePoints[0] = mc.player.getEyePosition();
        byte var4 = 1;
        for (int index = 0; index < var4; index++) {
            Vec3 vector2 = this.eyePoints[index];
            Vector2f vector3 = quantizeRotation(calculateRotationToPoint(vector2, vector), mc.player.getYRot(), mc.player.getXRot());
            Vec3 lookVector = getLookVector(vector3.y, vector3.x);
            BlockHitResult blockHitResult = this.traceRay(vector2, vector2.add(lookVector.scale(6.0)));
            if (blockHitResult.getType() == Type.BLOCK && 
                blockHitResult.getBlockPos()
                .equals(pos) && 
                (direction == null || 
                blockHitResult.getDirection() == direction)) {
                return vector3;
            }
        }
        return null;
    }

    public MatrixPlacement findPlacementTarget(BlockPos pos, double range, boolean throughWalls) {
        if (mc.player != null && mc.level != null && pos != null) {
            PlacementKey placementKey = new PlacementKey(
                pos.immutable(), 
                mc.player.getEyePosition(), 
                range, 
                throughWalls, 
                mc.player.getYRot(), 
                mc.player.getXRot(), 
                mc.options.sensitivity()
                .get());
            return ExplosionDamage.planningValue(placementKey, () -> this.findPlacementTargetUncached(placementKey.pos(), range, throughWalls));
        } else {
            return null;
        }
    }

    private Vector2f sampleFaceRotation(BlockPos pos, Direction direction, double var3) {
        Vec3 eyePosition = mc.player.getEyePosition();
        for (double var9 : SUB_FACE_OFFSETS) {
            for (double var14 : SUB_FACE_OFFSETS) {
                Vec3 facePoint = getFacePoint(pos, direction, var9, var14);
                if (!(eyePosition.distanceToSqr(facePoint) > var3 * var3)) {
                    Vector2f vector = this.checkFaceVisibility(pos, direction, facePoint);
                    if (vector != null) {
                        return vector;
                    }
                }
            }
        }
        return null;
    }

    public record MatrixPlacement(Vector2f rotation, BlockPos neighbor, Direction side, Vec3 aim) {
    }

    record PlacementKey(BlockPos pos, Vec3 eye, double range, boolean throughWalls, float yaw, float pitch, double sensitivity) {
    }
}
