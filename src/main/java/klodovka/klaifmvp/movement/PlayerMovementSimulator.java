package klodovka.klaifmvp.movement;

import java.util.List;
import java.util.Objects;
import klodovka.klaifmvp.mixin.LivingEntityPhysicsAccessor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PlayerMovementSimulator {

    private static final double BELOW_OFFSET = 0.5000001;

    private static final double COLLISION_EPSILON = 1.0E-7;

    private static final float DEFAULT_FRICTION = 0.6F;

    private static boolean hasEffect(SimState simState, Holder<MobEffect> holder) {
        return simState.source.hasEffect(holder);
    }

    private static void updateFluidState(SimState simState, Level level) {
        AABB bounds = simState.boundingBox.deflate(0.001);
        simState.waterHeight = fluidHeight(level, bounds, FluidTags.WATER);
        simState.lavaHeight = fluidHeight(level, bounds, FluidTags.LAVA);
        simState.inWater = simState.waterHeight > 0.0;
        simState.inLava = simState.lavaHeight > 0.0;
        double var3 = simState.pos.y + simState.source.getEyeHeight();
        simState.submergedInWater = simState.inWater && bounds.minY + simState.waterHeight > var3;
        if (simState.inWater) {
            simState.fallDistance = 0.0F;
        }
    }

    public static int ticksUntilCriticalWindow(LivingEntity entity, int var1, Level level) {
        SimState simState = entity instanceof LocalPlayer player ? new SimState(player).withLocalInput(player) : new SimState(entity);
        if (!simState.mobilityRestricted && !simState.passenger) {
            for (int index = 0; index <= var1; index++) {
                if (simState.isFallingCriticalWindow()) {
                    return index;
                }
                if (index < var1) {
                    simulateNextTick(simState, level);
                }
            }
            return -1;
        } else {
            return -1;
        }
    }

    private static void jumpOutOfFluid(SimState simState, Level level, double var2) {
        if (simState.horizontalCollision) {
            Vec3 vector = simState.motion;
            Vec3 vector2 = new Vec3(vector.x, vector.y + 0.6 - simState.pos.y + var2, vector.z);
            Vec3 vector3 = Entity.collideBoundingBox(simState.source, vector2, simState.boundingBox, level, List.of());
            if (vector3.equals(vector2)) {
                simState.motion = new Vec3(vector.x, 0.3, vector.z);
            }
        }
    }

    private static boolean isClimbing(SimState simState, Level level) {
        BlockState blockState = level.getBlockState(BlockPos.containing(simState.pos));
        return blockState.is(BlockTags.CLIMBABLE);
    }

    private static void clampSmallMovement(SimState simState) {
        double var1 = simState.motion.x;
        double var3 = simState.motion.y;
        double var5 = simState.motion.z;
        if (simState.source instanceof Player) {
            if (simState.motion.horizontalDistanceSqr() < 9.0E-6) {
                var1 = 0.0;
                var5 = 0.0;
            }
        } else {
            if (Math.abs(var1) < 0.003) {
                var1 = 0.0;
            }
            if (Math.abs(var5) < 0.003) {
                var5 = 0.0;
            }
        }
        if (Math.abs(var3) < 0.003) {
            var3 = 0.0;
        }
        simState.motion = new Vec3(var1, var3, var5);
    }

    private static double attribute(SimState simState, Holder<Attribute> holder) {
        return simState.source.getAttributeValue(holder);
    }

    public static void simulateNextTick(SimState simState, Level level) {
        Objects.requireNonNull(simState, "state");
        Objects.requireNonNull(level, "level");
        if (simState.noJumpDelay > 0) {
            simState.noJumpDelay--;
        }
        updateFluidState(simState, level);
        clampSmallMovement(simState);
        tickJump(simState, level);
        if (hasEffect(simState, MobEffects.SLOW_FALLING) || hasEffect(simState, MobEffects.LEVITATION)) {
            simState.fallDistance = 0.0F;
        }
        boolean var2 = (simState.inWater || simState.inLava) && !simState.flying && !canStandOnFluid(simState);
        if (var2) {
            if (simState.inWater) {
                travelInWater(simState, level);
            } else {
                travelInLava(simState, level);
            }
        } else {
            travelInAir(simState, level);
        }
    }

    private PlayerMovementSimulator() {
    }

    private static void jumpFromGround(SimState simState, Level level) {
        float var2 = (float) attribute(simState, Attributes.JUMP_STRENGTH) * blockJumpFactor(simState, level) + jumpBoostPower(simState);
        if (!(var2 <= 1.0E-5F)) {
            simState.motion = new Vec3(simState.motion.x, Math.max((double) var2, simState.motion.y), simState.motion.z);
            if (simState.isSprinting) {
                float var3 = simState.yaw * (float) (Math.PI / 180.0);
                simState.motion = simState.motion.add(-Mth.sin(var3) * 0.2, 0.0, Mth.cos(var3) * 0.2);
            }
            simState.onGround = false;
        }
    }

    private static Vec3 fluidFallingAdjustedMovement(SimState simState, double var1, boolean var3, Vec3 vector) {
        if (var1 != 0.0 && !simState.isSprinting) {
            double var5;
            if (var3 && Math.abs(vector.y - 0.005) >= 0.003 && Math.abs(vector.y - var1 / 16.0) < 0.003) {
                var5 = -0.003;
            } else {
                var5 = vector.y - var1 / 16.0;
            }
            return new Vec3(vector.x, var5, vector.z);
        } else {
            return vector;
        }
    }

    private static float modifiedFriction(float var0, float var1) {
        return Mth.clamp(1.0F - (1.0F - var0) * var1, 0.0F, 1.0F);
    }

    private static void move(SimState simState, Level level) {
        Vec3 vector = simState.motion;
        if (simState.stuckSpeedMultiplier.lengthSqr() > 1.0E-7) {
            vector = vector.multiply(simState.stuckSpeedMultiplier);
            simState.stuckSpeedMultiplier = Vec3.ZERO;
            simState.motion = Vec3.ZERO;
        }
        Vec3 vector2 = Entity.collideBoundingBox(simState.source, vector, simState.boundingBox, level, List.of());
        boolean var4 = differs(vector.x, vector2.x);
        boolean verticalCollision = differs(vector.y, vector2.y);
        boolean var6 = differs(vector.z, vector2.z);
        simState.horizontalCollision = var4 || var6;
        simState.verticalCollision = verticalCollision;
        simState.verticalCollisionBelow = verticalCollision && vector.y < 0.0;
        simState.onGround = simState.verticalCollisionBelow;
        simState.boundingBox = simState.boundingBox.move(vector2);
        simState.pos = simState.pos.add(vector2);
        if (!simState.inWater && vector2.y < 0.0) {
            simState.fallDistance = simState.fallDistance + (float) (-vector2.y);
        }
        if (simState.onGround) {
            simState.fallDistance = 0.0F;
        }
        simState.motion = new Vec3(var4 ? 0.0 : vector.x, verticalCollision ? 0.0 : vector.y, var6 ? 0.0 : vector.z);
        float var7 = blockSpeedFactor(simState, level);
        simState.motion = simState.motion.multiply(var7, 1.0, var7);
        applyStuckBlocks(simState, level);
        simState.climbing = isClimbing(simState, level);
    }

    private static void tickJump(SimState simState, Level level) {
        if (!simState.jumpHeld) {
            simState.noJumpDelay = 0;
        } else {
            double var2 = simState.inLava ? simState.lavaHeight : simState.waterHeight;
            boolean var4 = simState.inWater && var2 > 0.0;
            double var5 = fluidJumpThreshold(simState);
            if (!var4 || simState.onGround && !(var2 > var5)) {
                if (!simState.inLava || simState.onGround && !(var2 > var5)) {
                    if ((simState.onGround || var4 && var2 <= var5) && simState.noJumpDelay == 0) {
                        jumpFromGround(simState, level);
                        simState.noJumpDelay = 10;
                    }
                } else {
                    simState.motion = simState.motion.add(0.0, 0.04, 0.0);
                }
            } else {
                simState.motion = simState.motion.add(0.0, 0.04, 0.0);
            }
        }
    }

    private static float jumpBoostPower(SimState simState) {
        MobEffectInstance mobEffectInstance = effect(simState, MobEffects.JUMP_BOOST);
        return mobEffectInstance == null ? 0.0F : 0.1F * (mobEffectInstance.getAmplifier() + 1.0F);
    }

    private static float blockSpeedFactor(SimState simState, Level level) {
        if (simState.flying) {
            return 1.0F;
        } else {
            BlockState blockState = level.getBlockState(BlockPos.containing(simState.pos));
            float speedFactor = blockState.getBlock().getSpeedFactor();
            if (!blockState.is(Blocks.WATER) && !blockState.is(Blocks.BUBBLE_COLUMN) && speedFactor == 1.0F) {
                speedFactor = level.getBlockState(blockPosBelow(simState)).getBlock().getSpeedFactor();
            }
            float var4 = (float) attribute(simState, Attributes.MOVEMENT_EFFICIENCY);
            return Mth.lerp(var4, speedFactor, 1.0F);
        }
    }

    public static SimState getPredictedState(LivingEntity entity, int var1, Level level) {
        if (var1 < 0) {
            throw new IllegalArgumentException("Prediction tick count cannot be negative");
        } else {
            Objects.requireNonNull(level, "level");
            SimState simState = new SimState(entity);
            for (int index = 0; index < var1; index++) {
                simulateNextTick(simState, level);
            }
            return simState;
        }
    }

    private static void travelInLava(SimState simState, Level level) {
        boolean var2 = simState.motion.y <= 0.0;
        double var3 = simState.pos.y;
        double var5 = effectiveGravity(simState, simState.motion.y);
        moveRelative(simState, 0.02F);
        move(simState, level);
        if (simState.lavaHeight <= fluidJumpThreshold(simState)) {
            simState.motion = simState.motion.multiply(0.5, 0.8, 0.5);
            simState.motion = fluidFallingAdjustedMovement(simState, var5, var2, simState.motion);
        } else {
            simState.motion = simState.motion.scale(0.5);
        }
        if (var5 != 0.0) {
            simState.motion = simState.motion.add(0.0, -var5 / 4.0, 0.0);
        }
        jumpOutOfFluid(simState, level, var3);
    }

    private static double fluidHeight(Level level, AABB bounds, TagKey<Fluid> tagKey) {
        int var3 = Mth.floor(bounds.minX);
        int var4 = Mth.ceil(bounds.maxX);
        int var5 = Mth.floor(bounds.minY);
        int var6 = Mth.ceil(bounds.maxY);
        int var7 = Mth.floor(bounds.minZ);
        int var8 = Mth.ceil(bounds.maxZ);
        double var9 = 0.0;
        MutableBlockPos pos = new MutableBlockPos();
        for (int index = var3; index < var4; index++) {
            for (int index2 = var5; index2 < var6; index2++) {
                for (int index3 = var7; index3 < var8; index3++) {
                    pos.set(index, index2, index3);
                    FluidState fluidState = level.getFluidState(pos);
                    if (fluidState.is(tagKey)) {
                        double var16 = index2 + fluidState.getHeight(level, pos);
                        if (var16 >= bounds.minY) {
                            var9 = Math.max(var9, var16 - bounds.minY);
                        }
                    }
                }
            }
        }
        return var9;
    }

    private static double effectiveGravity(SimState simState, double var1) {
        double var3 = attribute(simState, Attributes.GRAVITY);
        boolean var5 = var1 <= 0.0;
        if (var5 && hasEffect(simState, MobEffects.SLOW_FALLING)) {
            simState.fallDistance = 0.0F;
            return Math.min(var3, 0.01);
        } else {
            return var3;
        }
    }

    private static float speedAttribute(SimState simState) {
        return (float) attribute(simState, Attributes.MOVEMENT_SPEED);
    }

    private static void moveRelative(SimState simState, float var1) {
        Vec3 vector = new Vec3(simState.impulseX, 0.0, simState.impulseZ);
        double var3 = vector.lengthSqr();
        if (!(var3 < 1.0E-7)) {
            Vec3 vector2 = (var3 > 1.0 ? vector.normalize() : vector).scale(var1);
            float var6 = Mth.sin(simState.yaw * (float) (Math.PI / 180.0));
            float var7 = Mth.cos(simState.yaw * (float) (Math.PI / 180.0));
            simState.motion = simState.motion.add(vector2.x * var7 - vector2.z * var6, vector2.y, vector2.z * var7 + vector2.x * var6);
        }
    }

    private static void travelInAir(SimState simState, Level level) {
        BlockPos pos = blockPosBelow(simState);
        float var3 = simState.onGround ? modifiedFriction(level.getBlockState(pos)
            .getBlock()
            .getFriction(), (float) attribute(simState, Attributes.FRICTION_MODIFIER)) : 1.0F;
        moveRelative(simState, frictionInfluencedSpeed(simState, var3));
        simState.motion = handleOnClimbable(simState, level);
        move(simState, level);
        Vec3 vector = simState.motion;
        if ((simState.horizontalCollision || simState.jumpHeld) && simState.climbing) {
            vector = new Vec3(vector.x, 0.2, vector.z);
        }
        double var5 = vector.y;
        MobEffectInstance mobEffectInstance = effect(simState, MobEffects.LEVITATION);
        if (mobEffectInstance != null) {
            var5 += (0.05 * (mobEffectInstance.getAmplifier() + 1) - vector.y) * 0.2;
            simState.fallDistance = 0.0F;
        } else {
            var5 -= effectiveGravity(simState, vector.y);
        }
        float var8 = (float) attribute(simState, Attributes.AIR_DRAG_MODIFIER);
        float var9 = modifiedFriction(0.91F, var8);
        float var10 = var3 * var9;
        float var11 = modifiedFriction(0.98F, var8);
        simState.motion = new Vec3(vector.x * var10, var5 * var11, vector.z * var10);
    }

    private static boolean differs(double var0, double var2) {
        return Math.abs(var0 - var2) > 1.0E-7;
    }

    private static Vec3 handleOnClimbable(SimState simState, Level level) {
        Vec3 vector = simState.motion;
        if (!simState.climbing) {
            return vector;
        } else {
            simState.fallDistance = 0.0F;
            double var3 = Mth.clamp(vector.x, -0.15, 0.15);
            double var5 = Mth.clamp(vector.z, -0.15, 0.15);
            double var7 = Math.max(vector.y, -0.15);
            if (var7 < 0.0 && 
                simState.source instanceof Player player && 
                player.isSuppressingSlidingDownLadder() && 
                !level.getBlockState(BlockPos.containing(simState.pos))
                .is(Blocks.SCAFFOLDING)) {
                var7 = 0.0;
            }
            return new Vec3(var3, var7, var5);
        }
    }

    public static SimState simulateLocalPlayer(LocalPlayer player, int var1, Level level) {
        if (var1 < 0) {
            throw new IllegalArgumentException("Prediction tick count cannot be negative");
        } else {
            Objects.requireNonNull(level, "level");
            SimState simState = new SimState(player).withLocalInput(player);
            for (int index = 0; index < var1; index++) {
                simulateNextTick(simState, level);
            }
            return simState;
        }
    }

    private static MobEffectInstance effect(SimState simState, Holder<MobEffect> holder) {
        return simState.source.getEffect(holder);
    }

    private static void travelInWater(SimState simState, Level level) {
        boolean var2 = simState.motion.y <= 0.0;
        double var3 = simState.pos.y;
        double var5 = effectiveGravity(simState, simState.motion.y);
        float var7 = simState.isSprinting ? 0.9F : 0.8F;
        float var8 = 0.02F;
        float var9 = (float) attribute(simState, Attributes.WATER_MOVEMENT_EFFICIENCY);
        if (!simState.onGround) {
            var9 *= 0.5F;
        }
        if (var9 > 0.0F) {
            var7 += (0.54600006F - var7) * var9;
            var8 += (speedAttribute(simState) - var8) * var9;
        }
        if (hasEffect(simState, MobEffects.DOLPHINS_GRACE)) {
            var7 = 0.96F;
        }
        moveRelative(simState, var8);
        move(simState, level);
        Vec3 vector = simState.motion;
        if (simState.horizontalCollision && simState.climbing) {
            vector = new Vec3(vector.x, 0.2, vector.z);
        }
        vector = vector.multiply(var7, 0.8, var7);
        simState.motion = fluidFallingAdjustedMovement(simState, var5, var2, vector);
        jumpOutOfFluid(simState, level, var3);
    }

    private static float blockJumpFactor(SimState simState, Level level) {
        float jumpFactor = level.getBlockState(BlockPos.containing(simState.pos)).getBlock().getJumpFactor();
        return jumpFactor == 1.0F ? level.getBlockState(blockPosBelow(simState)).getBlock().getJumpFactor() : jumpFactor;
    }

    private static double fluidJumpThreshold(SimState simState) {
        return simState.source.getEyeHeight() < 0.4 ? 0.0 : 0.4;
    }

    private static float itemUseSpeedMultiplier(LocalPlayer player) {
        UseEffects useEffects = player.getUseItem().get(DataComponents.USE_EFFECTS);
        return useEffects == null ? 1.0F : useEffects.speedMultiplier();
    }

    private static boolean canStandOnFluid(SimState simState) {
        return false;
    }

    private static void applyStuckBlocks(SimState simState, Level level) {
        simState.inCobweb = false;
        AABB bounds = simState.boundingBox.deflate(1.0E-7);
        int var3 = Mth.floor(bounds.minX);
        int var4 = Mth.floor(bounds.maxX);
        int var5 = Mth.floor(bounds.minY);
        int var6 = Mth.floor(bounds.maxY);
        int var7 = Mth.floor(bounds.minZ);
        int var8 = Mth.floor(bounds.maxZ);
        MutableBlockPos pos = new MutableBlockPos();
        for (int index = var3; index <= var4; index++) {
            for (int index2 = var5; index2 <= var6; index2++) {
                for (int index3 = var7; index3 <= var8; index3++) {
                    pos.set(index, index2, index3);
                    BlockState blockState = level.getBlockState(pos);
                    if (blockState.is(Blocks.COBWEB)) {
                        simState.inCobweb = true;
                        simState.stuckSpeedMultiplier = new Vec3(0.25, 0.05, 0.25);
                        simState.fallDistance = 0.0F;
                    } else if (blockState.is(Blocks.POWDER_SNOW)) {
                        simState.stuckSpeedMultiplier = new Vec3(0.9, 1.5, 0.9);
                        simState.fallDistance = 0.0F;
                    } else if (blockState.is(Blocks.SWEET_BERRY_BUSH)) {
                        simState.stuckSpeedMultiplier = new Vec3(0.8, 0.75, 0.8);
                        simState.fallDistance = 0.0F;
                    }
                }
            }
        }
    }

    private static BlockPos blockPosBelow(SimState simState) {
        return BlockPos.containing(simState.pos.x, simState.boundingBox.minY - 0.5000001, simState.pos.z);
    }

    private static float frictionInfluencedSpeed(SimState simState, float var1) {
        if (simState.onGround) {
            float var2 = speedAttribute(simState);
            return var1 > 0.6F ? var2 * (0.21600002F / (var1 * var1 * var1)) : var2;
        } else {
            return simState.isSprinting ? 0.025999999F : 0.02F;
        }
    }

    public static final class SimState {

        public float fallDistance;

        public double lavaHeight;

        public boolean isSprinting;

        public boolean submergedInWater;

        public boolean inLava;

        public boolean onGround;

        public Vec3 motion;

        public boolean passenger;

        public float impulseX;

        public final LivingEntity source;

        public float impulseZ;

        public boolean flying;

        public boolean swimming;

        public Vec3 pos;

        public AABB boundingBox;

        public boolean verticalCollisionBelow;

        public double waterHeight;

        public int noJumpDelay;

        public boolean climbing;

        public Vec3 stuckSpeedMultiplier = Vec3.ZERO;

        public boolean inWater;

        public boolean jumpHeld;

        public boolean horizontalCollision;

        public boolean mobilityRestricted;

        public boolean inCobweb;

        public boolean verticalCollision;

        public float yaw;

        public boolean isFallingCriticalWindow() {
            return this.fallDistance > 0.0F && 
                !this.onGround && 
                !this.inWater && 
                !this.climbing && 
                !this.mobilityRestricted && 
                !this.passenger;
        }

        public SimState(LivingEntity entity) {
            this.source = Objects.requireNonNull(entity, "entity");
            this.pos = entity.position();
            this.motion = entity.getDeltaMovement();
            this.boundingBox = entity.getBoundingBox();
            this.onGround = entity.onGround();
            this.horizontalCollision = entity.horizontalCollision;
            this.verticalCollision = entity.verticalCollision;
            this.verticalCollisionBelow = entity.verticalCollisionBelow;
            this.fallDistance = (float) entity.fallDistance;
            this.isSprinting = entity.isSprinting();
            this.inWater = entity.isInWater();
            this.submergedInWater = entity.isUnderWater();
            this.swimming = entity.isSwimming();
            this.inLava = entity.isInLava();
            this.climbing = entity.onClimbable();
            this.mobilityRestricted = entity instanceof Player player && player.isMobilityRestricted();
            this.passenger = entity.isPassenger();
            this.flying = entity instanceof Player player2 && player2.getAbilities().flying;
            this.yaw = entity.getYRot();
            this.waterHeight = entity.getFluidHeight(FluidTags.WATER);
            this.lavaHeight = entity.getFluidHeight(FluidTags.LAVA);
            this.noJumpDelay = ((LivingEntityPhysicsAccessor) entity).getNoJumpDelay();
            if (entity instanceof LocalPlayer player3 && player3.input != null) {
                this.jumpHeld = player3.input.keyPresses.jump();
            }
            PlayerMovementSimulator.applyStuckBlocks(this, entity.level());
        }

        public SimState withLocalInput(LocalPlayer player) {
            if (player.input != null) {
                float var2 = 0.98F;
                if (player.isUsingItem() && !player.isPassenger()) {
                    var2 *= PlayerMovementSimulator.itemUseSpeedMultiplier(player);
                }
                if (player.isMovingSlowly()) {
                    var2 *= (float) player.getAttributeValue(Attributes.SNEAKING_SPEED);
                }
                float impulseX = player.input.getMoveVector().x * var2;
                float impulseZ = player.input.getMoveVector().y * var2;
                float var5 = (float) Math.sqrt(impulseX * impulseX + impulseZ * impulseZ);
                if (var5 > 0.0F) {
                    float var6 = Math.abs(impulseX / var5);
                    float var7 = Math.abs(impulseZ / var5);
                    float var8 = var7 > var6 ? var6 / var7 : var7 / var6;
                    float var9 = (float) Math.sqrt(1.0F + var8 * var8);
                    float var10 = Math.min(var5 * var9, 1.0F) / var5;
                    impulseX *= var10;
                    impulseZ *= var10;
                }
                this.impulseX = impulseX;
                this.impulseZ = impulseZ;
                this.jumpHeld = player.input.keyPresses.jump();
            }
            return this;
        }
    }
}
