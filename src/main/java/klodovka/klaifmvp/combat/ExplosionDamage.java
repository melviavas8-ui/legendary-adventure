package klodovka.klaifmvp.combat;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ExplosionDamage implements MinecraftAccess {

    public static final double DOUBLE_VALUE9 = 0.0;

    private static final double[] DOUBLE_VALUE3 = new double[] { 0.5, 0.05, 0.95 };

    private static final CollisionContext COLLISION_CONTEXT = CollisionContext.empty();

    private static final double[] DOUBLE_VALUE8 = new double[] { 0.5, 0.1, 0.9, 0.3, 0.7 };

    private static final AABB A_ABB = new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);

    private static final EquipmentSlot[] EQUIPMENT_SLOT = new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    private static final Int2IntOpenHashMap INT2_INT_OPEN_HASH_MAP = new Int2IntOpenHashMap();

    private static int intValue = Integer.MIN_VALUE;

    private static final Map<DamageExposureKey, Float> ENTRIES_BY_KEY = new HashMap<>();

    private static int intValue2 = Integer.MIN_VALUE;

    private static final PlanningCache planningCache = new PlanningCache();

    private static Object exposureLevel;

    public static boolean isCrystalPlacementValid(BlockPos pos, AABB bounds) {
        return isPlaceableSupport(mc.level.getBlockState(pos.below())) && !bounds.intersects(getCrystalBoundingBox(pos));
    }

    public static boolean isBreakableBlock(BlockState blockState) {
        if (blockState.isAir()) {
            return false;
        } else {
            return blockState.getBlock() instanceof LiquidBlock ? false : blockState.getBlock().defaultDeklaifmvpTime() >= 0.0F;
        }
    }

    private static AimSearchResult searchSupportAim(BlockPos pos, Vec3 vector, float range, List<BlockPos> posList) {
        SupportAimKey supportAimKey = new SupportAimKey(pos.immutable(), vector, range, List.copyOf(posList));
        return planningCache.get(supportAimKey, () -> searchSupportAimUncached(supportAimKey.pos(), vector, range, supportAimKey.removed()));
    }

    public static double distanceSquaredToBlock(Vec3 vector, BlockPos pos) {
        return vector.distanceToSqr(Mth.clamp(vector.x, (double) pos.getX(), pos.getX() + 1.0), Mth.clamp(vector.y, (double) pos.getY(), pos.getY() + 1.0), Mth.clamp(vector.z, (double) pos.getZ(), pos.getZ() + 1.0));
    }

    private static float reduceByResistance(LivingEntity entity, float var1) {
        MobEffectInstance effect = entity.getEffect(MobEffects.RESISTANCE);
        if (effect == null) {
            return var1;
        } else {
            float var3 = Mth.clamp((effect.getAmplifier() + 1) * 0.2F, 0.0F, 1.0F);
            return var1 * (1.0F - var3);
        }
    }

    public static Vec3 getVisibleSupportAimPoint(BlockPos pos, Vec3 vector, float range) {
        return searchSupportAim(pos, vector, range, List.of()).aim();
    }

    public static void endPlanning() {
        planningCache.end();
    }

    public static boolean isBlockingEntity(Entity entity) {
        return entity.isAlive() && !entity.isSpectator();
    }

    public static float calculateDamage(Vec3 vector, LivingEntity entity, AABB bounds, BlockPos pos, BlockPos pos2) {
        if (pos == null && pos2 == null) {
            return calculateDamage(vector, entity, bounds);
        } else {
            AABB bounds2 = pos == null ? null : new AABB(pos).deflate(1.0E-4);
            List<BlockPos> posList = pos2 == null ? List.of() : List.of(pos2);
            return calculateDamage(vector, entity, bounds, computeExposure(vector, bounds, bounds2, posList));
        }
    }

    public static float randomJitter(float var0, float var1) {
        return var0 + ThreadLocalRandom.current().nextFloat() * (var1 - var0);
    }

    public static Vec3 getFacePoint(AABB bounds, BlockPos pos, Direction direction, double var3, double var5) {
        double var7 = pos.getX() + Mth.lerp(direction.getAxis() == Axis.X ? 0.5 : var3, bounds.minX, bounds.maxX);
        double var9 = pos.getY() + Mth.lerp(direction.getAxis() == Axis.Y ? 0.5 : (direction.getAxis() == Axis.X ? var3 : var5), bounds.minY, bounds.maxY);
        double var11 = pos.getZ() + Mth.lerp(direction.getAxis() == Axis.Z ? 0.5 : var5, bounds.minZ, bounds.maxZ);
        switch(direction) {
            case UP:
                var9 = pos.getY() + bounds.maxY;
                break;
            case DOWN:
                var9 = pos.getY() + bounds.minY;
                break;
            case NORTH:
                var11 = pos.getZ() + bounds.minZ;
                break;
            case SOUTH:
                var11 = pos.getZ() + bounds.maxZ;
                break;
            case WEST:
                var7 = pos.getX() + bounds.minX;
                break;
            case EAST:
                var7 = pos.getX() + bounds.maxX;
        }
        return jitterFacePoint(new Vec3(var7, var9, var11), direction);
    }

    public static Vec3 getBlockAimPoint(BlockPos pos, Vec3 vector) {
        return new Vec3(Mth.clamp(vector.x, pos.getX() + 0.04, pos.getX() + 1.0 - 0.04) + aimJitter(), Mth.clamp(vector.y, pos.getY() + 0.04, pos.getY() + 1.0 - 0.04) + aimJitter(), Mth.clamp(vector.z, pos.getZ() + 0.04, pos.getZ() + 1.0 - 0.04) + aimJitter());
    }

    public static float calculateRawEntityDamage(Vec3 vector, Entity entity, BlockPos pos) {
        AABB boundingBox = entity.getBoundingBox();
        float var4 = pos == null ? -1.0F : computeExposure(vector, boundingBox, new AABB(pos).deflate(1.0E-4), List.of());
        return calculateRawDamage(vector, entity, boundingBox, var4, 12.0);
    }

    public static void beginPlanning() {
        planningCache.begin();
        ENTRIES_BY_KEY.clear();
        BlockRaycastCache.INSTANCE.invalidate();
    }

    private static AimSearchResult searchSupportAimUncached(BlockPos pos, Vec3 vector, float var2, List<BlockPos> posList) {
        double var4 = var2 * var2;
        BlockPos pos2 = null;
        double var7 = Double.MAX_VALUE;
        for (Direction direction : Direction.values()) {
            BlockPos pos3 = pos.relative(direction);
            if (posList.contains(pos3) || mc.level.getBlockState(pos3).canBeReplaced()) {
                for (double var17 : DOUBLE_VALUE8) {
                    for (double var22 : DOUBLE_VALUE8) {
                        Vec3 facePoint = getFacePoint(A_ABB, pos, direction, var17, var22);
                        double var25 = vector.distanceToSqr(facePoint);
                        if (!(var25 > var4)) {
                            BlockPos pos4 = traceToFace(vector, facePoint, pos, posList);
                            if (pos4 == null) {
                                return new AimSearchResult(facePoint, null);
                            }
                            if (var25 < var7) {
                                var7 = var25;
                                pos2 = pos4;
                            }
                        }
                    }
                }
            }
        }
        return new AimSearchResult(null, pos2);
    }

    public static boolean isCrystalVisible(BlockPos pos, Vec3 vector, float range, List<BlockPos> posList) {
        return getCrystalVisibility(pos, vector, range, posList).visible();
    }

    public static Vec3 clipEntityRay(AABB bounds, Vec3 vector, float var2, float var3, double var4) {
        if (var4 < 0.0 || !Double.isFinite(var4)) {
            return null;
        } else if (bounds.contains(vector)) {
            return vector;
        } else {
            Vec3 vector2 = vector.add(PlacementRotations.getLookVector(var3, var2).scale(var4));
            return bounds.clip(vector, vector2).orElse(null);
        }
    }

    public static PlacementFace findPlacementFace(BlockPos pos, Vec3 vector, float range, boolean throughWalls) {
        return findPlacementFace(pos, vector, range, throughWalls, List.of());
    }

    public static boolean isSupportVisible(BlockPos pos, Vec3 vector, float range) {
        return isSupportVisible(pos, vector, range, List.of());
    }

    static Vec3[] exposureSamples(AABB bounds) {
        double var1 = 1.0 / ((bounds.maxX - bounds.minX) * 2.0 + 1.0);
        double var3 = 1.0 / ((bounds.maxY - bounds.minY) * 2.0 + 1.0);
        double var5 = 1.0 / ((bounds.maxZ - bounds.minZ) * 2.0 + 1.0);
        double var7 = (1.0 - Math.floor(1.0 / var1) * var1) / 2.0;
        double var9 = (1.0 - Math.floor(1.0 / var5) * var5) / 2.0;
        if (!(var1 < 0.0) && !(var3 < 0.0) && !(var5 < 0.0)) {
            ArrayList<Vec3> vectors = new ArrayList<>();
            for (double var12 = 0.0; var12 <= 1.0; var12 += var1) {
                for (double var14 = 0.0; var14 <= 1.0; var14 += var3) {
                    for (double var16 = 0.0; var16 <= 1.0; var16 += var5) {
                        Vec3 vector = new Vec3(Mth.lerp(var12, bounds.minX, bounds.maxX) + var7, Mth.lerp(var14, bounds.minY, bounds.maxY), Mth.lerp(var16, bounds.minZ, bounds.maxZ) + var9);
                        vectors.add(vector);
                    }
                }
            }
            return vectors.toArray(Vec3[]::new);
        } else {
            return new Vec3[0];
        }
    }

    private static float calculateRawDamage(Vec3 vector, Entity entity, AABB bounds, float var3, double var4) {
        double var6 = getBoxBottomCenter(bounds).distanceTo(vector);
        if (var6 > var4) {
            return 0.0F;
        } else {
            double var8 = var3 >= 0.0F ? var3 : getCachedExposure(vector, bounds, entity);
            double var10 = (1.0 - var6 / var4) * var8;
            return (float) ((var10 * var10 + var10) / 2.0 * 7.0 * var4 + 1.0);
        }
    }

    private static FaceSearchResult searchPlacementFace(
        BlockPos pos, 
        Vec3 vector, 
        float range, 
        boolean throughWalls, 
        List<BlockPos> posList) {
        PlacementFaceKey placementFaceKey = new PlacementFaceKey(pos.immutable(), vector, range, throughWalls, List.copyOf(posList));
        return planningCache.get(placementFaceKey, () -> searchPlacementFaceUncached(
            placementFaceKey.pos(), 
            vector, 
            range, 
            throughWalls, 
            placementFaceKey.removed()));
    }

    public static float calculateDamageToEntities(Vec3 vector, List<? extends LivingEntity> list) {
        if (list != null && !list.isEmpty()) {
            float var2 = 0.0F;
            for (LivingEntity entity : list) {
                if (entity != null && entity != mc.player) {
                    var2 = Math.max(var2, calculateDamage(vector, entity, entity.getBoundingBox()));
                }
            }
            return var2;
        } else {
            return 0.0F;
        }
    }

    public static Vec3 getSupportAimPoint(BlockPos pos, Vec3 vector, float range, boolean var3) {
        Vec3 visibleSupportAimPoint = getVisibleSupportAimPoint(pos, vector, range);
        return visibleSupportAimPoint == null && var3 ? getBlockAimPoint(pos, vector) : visibleSupportAimPoint;
    }

    private static boolean isAimVisible(Vec3 vector, boolean var1) {
        return var1 ? PlacementRotations.INSTANCE.isPointVisible(vector) : isRayClearOfBlocks(mc.player.getEyePosition(), vector, null, List.of());
    }

    public static VisibilityResult getCrystalVisibility(BlockPos pos, Vec3 vector, float range, List<BlockPos> posList) {
        VisibilityKey visibilityKey = new VisibilityKey(pos.immutable(), vector, range, List.copyOf(posList));
        return planningCache.get(visibilityKey, () -> computeCrystalVisibility(visibilityKey.base(), vector, range, visibilityKey.removed()));
    }

    private static double faceJitter() {
        return randomJitter(-0.04F, 0.04F);
    }

    public static PlacementFace findPlacementFace(BlockPos pos, Vec3 vector, float range) {
        return findPlacementFace(pos, vector, range, false);
    }

    private static double aimJitter() {
        return randomJitter(-0.03F, 0.03F);
    }

    private static float reduceByArmor(LivingEntity entity, float var1) {
        float armorValue = entity.getArmorValue();
        if (armorValue <= 0.0F) {
            return var1;
        } else {
            float attributeValue = (float) entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            float var4 = 2.0F + attributeValue / 4.0F;
            float var5 = Mth.clamp(armorValue - var1 / var4, armorValue * 0.2F, 20.0F);
            return var1 * (1.0F - var5 / 25.0F);
        }
    }

    public static float getCachedExposure(Vec3 vector, AABB bounds, Entity entity) {
        int intValue22 = mc.player == null ? Integer.MIN_VALUE : mc.player.tickCount;
        if (intValue22 != intValue2 || exposureLevel != mc.level) {
            ENTRIES_BY_KEY.clear();
            intValue2 = intValue22;
            exposureLevel = mc.level;
        }
        DamageExposureKey damageExposureKey = new DamageExposureKey(entity.getId(), vector, bounds);
        Float var5 = ENTRIES_BY_KEY.get(damageExposureKey);
        if (var5 != null) {
            return var5;
        } else {
            float var6 = computeExposure(vector, bounds, null, List.of());
            ENTRIES_BY_KEY.put(damageExposureKey, var6);
            return var6;
        }
    }

    public static Vec3 getVisibleCrystalAimPoint(Entity entity, Vec3 vector, float var2) {
        return getCrystalAimPoint(entity, vector, var2, false);
    }

    public static float computeExposure(Vec3 vector, AABB bounds, AABB bounds2, List<BlockPos> posList) {
        ExposureKey exposureKey = new ExposureKey(vector, bounds, bounds2, List.copyOf(posList));
        return planningCache.get(exposureKey, () -> computeExposureUncached(vector, bounds, bounds2, exposureKey.removed()));
    }

    public static float calculateDamage(Vec3 vector, LivingEntity entity, AABB bounds, float var3) {
        return calculateDamage(vector, entity, bounds, var3, 12.0);
    }

    public static boolean isFallingBlockUnstable(BlockPos pos, BlockState blockState) {
        return mc.level != null && 
            blockState.getBlock() instanceof FallingBlock ? mc.level.getBlockState(pos.below())
            .canBeReplaced() : false;
    }

    public static float calculateSelfDamage(Vec3 vector, BlockPos pos, BlockPos pos2) {
        if (mc.player != null && mc.level != null) {
            List<AABB> boundsList = planningCache.get(new SelfBoxesKey(mc.player), () -> {
                ArrayList<AABB> boundsList2 = new ArrayList(4);
                boundsList2.add(mc.player.getBoundingBox());
                MovementPredictor movementPredictor = MovementPredictor.predict(mc.player, 0);
                for (int index = 0; index < 3; index++) {
                    movementPredictor.tick();
                    if (movementPredictor.boundingBox == null) {
                        return List.of();
                    }
                    if (!boundsList2.contains(movementPredictor.boundingBox)) {
                        boundsList2.add(movementPredictor.boundingBox);
                    }
                }
                return boundsList2;
            });
            if (boundsList.isEmpty()) {
                return Float.POSITIVE_INFINITY;
            } else {
                float var4 = 0.0F;
                for (AABB bounds : boundsList) {
                    var4 = Math.max(var4, calculateDamage(vector, mc.player, bounds, pos, pos2));
                }
                return var4;
            }
        } else {
            return Float.POSITIVE_INFINITY;
        }
    }

    public static boolean hasWaterAround(BlockPos pos) {
        if (mc.level.getFluidState(pos).isEmpty() && mc.level.getFluidState(pos.above()).isEmpty()) {
            for (Direction direction : Plane.HORIZONTAL) {
                if (!mc.level.getFluidState(pos.relative(direction)).isEmpty()) {
                    return true;
                }
            }
            return false;
        } else {
            return true;
        }
    }

    public static AABB getCrystalBoundingBox(BlockPos pos) {
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 2.0, pos.getZ() + 1.0);
    }

    public static boolean isFacingTowardEye(Vec3 vector, Vec3 vector2, Direction direction) {
        Vec3 vector3 = vector.subtract(vector2);
        double var4 = vector3.length();
        return var4 < 1.0E-6 ? false : vector3.dot(new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ())) / var4 >= 0.2;
    }

    private static int getEnchantmentLevel(ItemStack stack, ResourceKey<Enchantment> resourceKey) {
        for (Holder holder : stack.getEnchantments().keySet()) {
            if (holder.is(resourceKey)) {
                return stack.getEnchantments().getLevel(holder);
            }
        }
        return 0;
    }

    public static Vec3 getBestCrystalAimPoint(Entity entity, Vec3 vector, float var2, boolean var3) {
        return var3 ? getCrystalAimPointWithFallback(entity, vector, var2) : getVisibleCrystalAimPoint(entity, vector, var2);
    }

    public static PlacementFace findPlacementFace(BlockPos pos, Vec3 vector, float range, boolean throughWalls, List<BlockPos> posList) {
        return searchPlacementFace(pos, vector, range, throughWalls, posList).face();
    }

    public static boolean isSolidBreakableBlock(BlockState blockState) {
        return isBreakableBlock(blockState) && !blockState.is(Blocks.SWEET_BERRY_BUSH);
    }

    static BlockState planningBlockState(BlockPos pos) {
        return planningCache.active() ? BlockRaycastCache.INSTANCE.getBlockState(pos) : mc.level.getBlockState(pos);
    }

    public static Vec3 advanceRayThroughBlock(Vec3 vector, Vec3 vector2, BlockPos pos) {
        Vec3 vector3 = vector2.subtract(vector);
        double var4 = Double.POSITIVE_INFINITY;
        var4 = clipDelta(var4, vector3.x, pos.getX() - vector.x, pos.getX() + 1.0 - vector.x);
        var4 = clipDelta(var4, vector3.y, pos.getY() - vector.y, pos.getY() + 1.0 - vector.y);
        double var10 = clipDelta(var4, vector3.z, pos.getZ() - vector.z, pos.getZ() + 1.0 - vector.z);
        if (!Double.isFinite(var10)) {
            return null;
        } else {
            double var6 = var10 + 1.0E-4;
            return var6 >= 1.0 ? null : vector.add(vector3.scale(var6));
        }
    }

    private static int computeEpf(LivingEntity entity) {
        int intValue2 = mc.player == null ? Integer.MIN_VALUE : mc.player.tickCount;
        if (intValue2 != intValue) {
            INT2_INT_OPEN_HASH_MAP.clear();
            intValue = intValue2;
        }
        int var2 = INT2_INT_OPEN_HASH_MAP.get(entity.getId());
        if (var2 != -1) {
            return var2;
        } else {
            int var3 = 0;
            for (EquipmentSlot equipmentSlot : EQUIPMENT_SLOT) {
                ItemStack itemBySlot = entity.getItemBySlot(equipmentSlot);
                if (!itemBySlot.isEmpty()) {
                    var3 += getEnchantmentLevel(itemBySlot, Enchantments.PROTECTION);
                    var3 += getEnchantmentLevel(itemBySlot, Enchantments.BLAST_PROTECTION) * 2;
                }
            }
            var3 = Mth.clamp(var3, 0, 20);
            INT2_INT_OPEN_HASH_MAP.put(entity.getId(), var3);
            return var3;
        }
    }

    public static boolean isObsidianObstructed(BlockPos pos) {
        BlockPos pos2 = pos.immutable();
        return planningCache.get(new ObsidianObstructionKey(pos2), () -> !mc.level.isUnobstructed(Blocks.OBSIDIAN.defaultBlockState(), pos2, COLLISION_CONTEXT));
    }

    public static boolean isRayClearOfBlocks(Vec3 vector, Vec3 vector2, AABB bounds, List<BlockPos> posList) {
        if (bounds != null && bounds.clip(vector, vector2).isPresent()) {
            return false;
        } else {
            Vec3 vector3 = vector;
            for (int index = 0; index <= posList.size(); index++) {
                BlockPos pos = BlockRaycastCache.INSTANCE.rayBlock(vector3, vector2, COLLISION_CONTEXT);
                if (pos == null) {
                    return true;
                }
                if (!posList.contains(pos)) {
                    return false;
                }
                Vec3 vector4 = advanceRayThroughBlock(vector3, vector2, pos);
                if (vector4 == null) {
                    return true;
                }
                vector3 = vector4;
            }
            return false;
        }
    }

    public static BlockPos getPlacementOccluder(BlockPos pos, Vec3 vector, float range, boolean throughWalls) {
        return searchPlacementFace(pos, vector, range, throughWalls, List.of()).occluder();
    }

    public static Vec3 getBlockCenter(BlockPos pos) {
        return Vec3.atCenterOf(pos).add(aimJitter(), aimJitter(), aimJitter());
    }

    public static boolean canPlaceBlockDirectly(BlockPos pos) {
        return !isObsidianObstructed(pos);
    }

    private static FaceSearchResult searchPlacementFaceUncached(
        BlockPos pos, 
        Vec3 vector, 
        float var2, 
        boolean var3, 
        List<BlockPos> posList) {
        PlacementFace placementFace = null;
        double var6 = Double.MAX_VALUE;
        BlockPos pos2 = null;
        double var9 = Double.MAX_VALUE;
        label66: for (Direction direction : Direction.values()) {
            BlockPos pos3 = pos.relative(direction.getOpposite());
            if (!posList.contains(pos3)) {
                BlockState blockState = mc.level.getBlockState(pos3);
                if (!blockState.canBeReplaced() && isFullFace(blockState, pos3, direction)) {
                    VoxelShape collisionShape = blockState.getCollisionShape(mc.level, pos3);
                    AABB bounds = collisionShape.isEmpty() ? A_ABB : collisionShape.bounds();
                    for (double var22 : DOUBLE_VALUE8) {
                        for (double var27 : DOUBLE_VALUE8) {
                            Vec3 facePoint = getFacePoint(bounds, pos3, direction, var22, var27);
                            if (isFacingTowardEye(vector, facePoint, direction)) {
                                double var30 = vector.distanceToSqr(facePoint);
                                if (!(var30 > var2 * var2) && !(var30 >= var6)) {
                                    BlockPos pos4 = var3 ? null : traceToFace(vector, facePoint, pos3, posList);
                                    if (pos4 == null) {
                                        var6 = var30;
                                        placementFace = new PlacementFace(pos3, direction, facePoint);
                                        continue label66;
                                    }
                                    if (var30 < var9) {
                                        var9 = var30;
                                        pos2 = pos4;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return new FaceSearchResult(placementFace, placementFace == null ? pos2 : null);
    }

    public static double distanceSquaredToBox(Vec3 vector, AABB bounds) {
        return vector.distanceToSqr(Mth.clamp(vector.x, bounds.minX, bounds.maxX), Mth.clamp(vector.y, bounds.minY, bounds.maxY), Mth.clamp(vector.z, bounds.minZ, bounds.maxZ));
    }

    public static Vec3 getCrystalPosition(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
    }

    public static Vec3 getCrystalAimPoint(Entity entity, Vec3 vector, float var2, boolean var3) {
        double var4 = var2 * var2;
        Vec3 vector2 = entity.position().add(aimJitter(), 0.5 + aimJitter(), aimJitter());
        if (vector.distanceToSqr(vector2) <= var4 && isAimVisible(vector2, var3)) {
            return vector2;
        } else {
            AABB boundingBox = entity.getBoundingBox();
            Vec3 vector3 = null;
            double var9 = Double.MAX_VALUE;
            for (double var14 : DOUBLE_VALUE3) {
                double var16 = Mth.lerp(var14 + faceJitter(), boundingBox.minX, boundingBox.maxX);
                for (double var21 : DOUBLE_VALUE3) {
                    double var23 = Mth.lerp(var21 + faceJitter(), boundingBox.minY, boundingBox.maxY);
                    for (double var28 : DOUBLE_VALUE3) {
                        Vec3 vector4 = new Vec3(var16, var23, Mth.lerp(var28 + faceJitter(), boundingBox.minZ, boundingBox.maxZ));
                        if (!(vector.distanceToSqr(vector4) > var4)) {
                            double var31 = vector4.distanceToSqr(vector2);
                            if (!(var31 >= var9) && isAimVisible(vector4, var3)) {
                                var9 = var31;
                                vector3 = vector4;
                            }
                        }
                    }
                }
            }
            return vector3;
        }
    }

    public static BlockPos getSupportOccluder(BlockPos pos, Vec3 vector, float range) {
        AimSearchResult aimSearchResult = searchSupportAim(pos, vector, range, List.of());
        return aimSearchResult.aim() != null ? null : aimSearchResult.occluder();
    }

    static {
        INT2_INT_OPEN_HASH_MAP.defaultReturnValue(-1);
    }

    public static double distanceSquaredToCrystal(Vec3 vector, Vec3 vector2) {
        return vector.distanceToSqr(Mth.clamp(vector.x, vector2.x - 1.0, vector2.x + 1.0), Mth.clamp(vector.y, vector2.y, vector2.y + 2.0), Mth.clamp(vector.z, vector2.z - 1.0, vector2.z + 1.0));
    }

    public static boolean isFullFace(BlockState blockState, BlockPos pos, Direction direction) {
        return Block.isFaceFull(blockState.getCollisionShape(mc.level, pos), direction);
    }

    public static Vec3 getCrystalAimPointWithFallback(Entity entity, Vec3 vector, float var2) {
        Vec3 visibleCrystalAimPoint = getVisibleCrystalAimPoint(entity, vector, var2);
        return visibleCrystalAimPoint != null ? visibleCrystalAimPoint : entity.position().add(aimJitter(), 0.5 + aimJitter(), aimJitter());
    }

    public static boolean isPlaceableSupport(BlockState blockState) {
        return blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK);
    }

    private static VisibilityResult computeCrystalVisibility(BlockPos pos, Vec3 vector, float var2, List<BlockPos> posList) {
        double var4 = var2 * var2;
        AABB bounds = getCrystalExpandedBox(pos).deflate(0.05);
        var vectors = List.of(vector);
        BlockPos pos2 = null;
        double var9 = Double.MAX_VALUE;
        for (double var14 : DOUBLE_VALUE3) {
            double var16 = Mth.lerp(var14, bounds.minX, bounds.maxX);
            for (double var21 : DOUBLE_VALUE3) {
                double var23 = Mth.lerp(var21, bounds.minY, bounds.maxY);
                for (double var28 : DOUBLE_VALUE3) {
                    Vec3 vector2 = new Vec3(var16, var23, Mth.lerp(var28, bounds.minZ, bounds.maxZ));
                    double var31 = vector.distanceToSqr(vector2);
                    if (!(var31 > var4)) {
                        for (int index = 0; index < vectors.size(); index++) {
                            BlockPos pos3 = traceToFace((Vec3) vectors.get(index), vector2, null, posList);
                            if (pos3 == null) {
                                return new VisibilityResult(true, null);
                            }
                            if (var31 < var9) {
                                var9 = var31;
                                pos2 = pos3;
                            }
                        }
                    }
                }
            }
        }
        return new VisibilityResult(false, pos2);
    }

    private static BlockPos traceToFace(Vec3 vector, Vec3 vector2, BlockPos pos, List<BlockPos> posList) {
        Vec3 vector3 = vector;
        BlockPos pos2 = null;
        for (int index = 0; index <= posList.size(); index++) {
            pos2 = BlockRaycastCache.INSTANCE.rayBlock(vector3, vector2, COLLISION_CONTEXT, index == 0);
            if (pos2 == null || pos2.equals(pos)) {
                return null;
            }
            if (!posList.contains(pos2)) {
                return pos2;
            }
            Vec3 vector4 = advanceRayThroughBlock(vector3, vector2, pos2);
            if (vector4 == null) {
                return null;
            }
            vector3 = vector4;
        }
        return pos2;
    }

    public static boolean isSupportVisible(BlockPos pos, Vec3 vector, float range, List<BlockPos> posList) {
        return searchSupportAim(pos, vector, range, posList).aim() != null;
    }

    public static float calculateDamage(Vec3 vector, LivingEntity entity, AABB bounds) {
        return calculateDamage(vector, entity, bounds, -1.0F);
    }

    private ExplosionDamage() {
    }

    private static float reduceByProtection(LivingEntity entity, float var1) {
        return var1 * (1.0F - computeEpf(entity) / 25.0F);
    }

    public static float calculateDamage(Vec3 vector, LivingEntity entity, AABB bounds, float var3, double var4) {
        if (entity == null || bounds == null || mc.level == null) {
            return 0.0F;
        } else if (entity.isDeadOrDying()) {
            return 0.0F;
        } else {
            float var6 = calculateRawDamage(vector, entity, bounds, var3, var4);
            if (var6 <= 0.0F) {
                return 0.0F;
            } else {
                var6 = reduceByArmor(entity, var6);
                var6 = reduceByProtection(entity, var6);
                var6 = reduceByResistance(entity, var6);
                return Math.max(0.0F, var6);
            }
        }
    }

    public static Vec3 getBoxBottomCenter(AABB bounds) {
        return new Vec3((bounds.minX + bounds.maxX) / 2.0, bounds.minY, (bounds.minZ + bounds.maxZ) / 2.0);
    }

    public static Vec3 jitterFacePoint(Vec3 vector, Direction direction) {
        Axis axis = direction.getAxis();
        return new Vec3(axis == Axis.X ? vector.x : vector.x + aimJitter(), axis == Axis.Y ? vector.y : vector.y + aimJitter(), axis == Axis.Z ? vector.z : vector.z + aimJitter());
    }

    public static boolean isEntityBlocking(BlockPos pos) {
        return !mc.level.getEntitiesOfClass(Entity.class, getCrystalBoundingBox(pos), ExplosionDamage::isBlockingEntity).isEmpty();
    }

    private static double clipDelta(double var0, double var2, double var4, double var6) {
        if (var2 > 1.0E-8) {
            double var8 = var6 / var2;
            if (var8 >= 0.0 && var8 < var0) {
                return var8;
            }
        } else if (var2 < -1.0E-8) {
            double var10 = var4 / var2;
            if (var10 >= 0.0 && var10 < var0) {
                return var10;
            }
        }
        return var0;
    }

    private static float computeExposureUncached(Vec3 vector, AABB bounds, AABB bounds2, List<BlockPos> posList) {
        Vec3[] vectors = planningCache.get(new ExposureSamplesKey(bounds), () -> exposureSamples(bounds));
        int var5 = 0;
        for (Vec3 vector2 : vectors) {
            if (isRayClearOfBlocks(vector2, vector, bounds2, posList)) {
                var5++;
            }
        }
        return vectors.length == 0 ? 0.0F : (float) var5 / vectors.length;
    }

    static <T> T planningValue(Object var0, Supplier<T> supplier) {
        return planningCache.get(var0, supplier);
    }

    public static AABB getCrystalExpandedBox(BlockPos pos) {
        return new AABB(pos.getX() - 0.5, pos.getY() + 1.0, pos.getZ() - 0.5, pos.getX() + 1.5, pos.getY() + 3.0, pos.getZ() + 1.5);
    }

    public static float calculateDamage(Vec3 vector, LivingEntity entity) {
        return entity == null ? 0.0F : calculateDamage(vector, entity, entity.getBoundingBox());
    }

    record AimSearchResult(Vec3 aim, BlockPos occluder) {
    }

    record DamageExposureKey(int entityId, Vec3 explosion, AABB box) {
    }

    record ExposureKey(Vec3 explosion, AABB box, AABB added, List<BlockPos> removed) {
    }

    record ExposureSamplesKey(AABB box) {
    }

    public record FaceSearchResult(PlacementFace face, BlockPos occluder) {
    }

    record ObsidianObstructionKey(BlockPos pos) {
    }

    public record PlacementFace(BlockPos neighbor, Direction side, Vec3 aim) {
    }

    record PlacementFaceKey(BlockPos pos, Vec3 eye, float range, boolean throughWalls, List<BlockPos> removed) {
    }

    record SelfBoxesKey(Player player) {
    }

    record SupportAimKey(BlockPos pos, Vec3 eye, float range, List<BlockPos> removed) {
    }

    record VisibilityKey(BlockPos base, Vec3 eye, float range, List<BlockPos> removed) {
    }

    public record VisibilityResult(boolean visible, BlockPos occluder) {
    }
}
