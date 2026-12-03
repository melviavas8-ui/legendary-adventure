package klodovka.klaifmvp.combat;

import it.unimi.dsi.fastutil.objects.Object2DoubleArrayMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.mixin.LivingEntityPhysicsAccessor;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MovementPredictor implements MinecraftAccess {

    private final Object2DoubleMap<TagKey<Fluid>> fluidHeights;

    public boolean fallFlying;

    public AABB boundingBox;

    public boolean jumping;

    public float pitch;

    public final Player player;

    public final SimulatedPlayerInput input;

    public boolean verticalCollision;

    private boolean edgeClipped;

    public float fallDistance;

    public EntityDimensions dimensions;

    public boolean inWater;

    public boolean eyesInWater;

    public boolean sprinting;

    public boolean swimming;

    public float movementSpeedOverride = Float.NaN;

    public boolean onGround;

    public Vec3 position;

    private final HashSet<TagKey<Fluid>> eyeFluidTags;

    public Vec3 velocity;

    private int simulatedTicks = 0;

    public boolean horizontalCollision;

    public float yaw;

    public int jumpCooldown;

    public boolean hasActiveEffect(Holder<MobEffect> holder) {
        MobEffectInstance effect = this.player.getEffect(holder);
        return effect != null && effect.getDuration() >= this.simulatedTicks;
    }

    private static Input inputFromAngle(Input input, double relativeAngle, float deadZone) {
        boolean forward = input.forward();
        boolean backward = input.backward();
        boolean left = input.left();
        boolean right = input.right();
        if (relativeAngle >= -90.0F + deadZone && relativeAngle <= 90.0F - deadZone) {
            forward = true;
        } else if (relativeAngle < -90.0F - deadZone || relativeAngle > 90.0F + deadZone) {
            backward = true;
        }
        if (relativeAngle >= deadZone && relativeAngle <= 180.0F - deadZone) {
            right = true;
        } else if (relativeAngle >= -180.0F + deadZone && relativeAngle <= -deadZone) {
            left = true;
        }
        return new Input(forward, backward, left, right, input.jump(), input.shift(), input.sprint());
    }

    protected boolean isSneaking() {
        return this.input.keyPresses.shift() || this.input.forceSneaking;
    }

    private Vec3 movementFromInput(Vec3 vector, float var2, float var3) {
        double var4 = vector.lengthSqr();
        if (var4 < 1.0E-7) {
            return Vec3.ZERO;
        } else {
            Vec3 vector2 = (var4 > 1.0 ? vector.normalize() : vector).scale(var2);
            float var7 = Mth.sin(var3 * (float) (Math.PI / 180.0));
            float var8 = Mth.cos(var3 * (float) (Math.PI / 180.0));
            return new Vec3(vector2.x * var8 - vector2.z * var7, vector2.y, vector2.z * var8 + vector2.x * var7);
        }
    }

    private static HashSet<TagKey<Fluid>> captureEyeFluids(Player player) {
        HashSet<TagKey<Fluid>> tagKeies = new HashSet();
        if (player.isEyeInFluid(FluidTags.WATER)) {
            tagKeies.add(FluidTags.WATER);
        }
        if (player.isEyeInFluid(FluidTags.LAVA)) {
            tagKeies.add(FluidTags.LAVA);
        }
        return tagKeies;
    }

    public Vec3 initialPosition() {
        return this.player.position();
    }

    private static double movementAngle(Vec3 vector, float var1) {
        float var2 = (float) Math.atan2(-vector.x, vector.z);
        return Math.toDegrees(Mth.wrapDegrees(var2 - Math.toRadians(Mth.wrapDegrees(var1))));
    }

    private Vec3 lookVector() {
        return this.directionFromAngles(this.pitch, this.yaw);
    }

    private void updateSwimming() {
        if (this.swimming) {
            this.swimming = this.isSprinting() && this.isInWater() && !this.player.isPassenger();
        } else {
            this.swimming = this.isSprinting() && 
                this.isUnderWater() && 
                !this.player.isPassenger() && 
                this.player.level()
                .getFluidState(this.blockPos(this.position))
                .is(FluidTags.WATER);
        }
    }

    private float blockJumpFactor() {
        float var1 = 0.0F;
        Block block = this.blockState(this.blockPos(this.position)).getBlock();
        if (block != null) {
            var1 = block.getJumpFactor();
        }
        float var3 = 0.0F;
        Block block2 = this.blockState(this.supportingBlockPos()).getBlock();
        if (block2 != null) {
            var3 = block2.getJumpFactor();
        }
        return var1 == 1.0F ? var3 : var1;
    }

    private void move(Vec3 vector) {
        Vec3 vector2 = this.backOffFromEdge(vector);
        Vec3 vector3 = this.collide(vector2);
        if (vector3.lengthSqr() > 1.0E-7) {
            this.position = this.position.add(vector3);
            this.boundingBox = this.dimensions.makeBoundingBox(this.position);
        }
        boolean var4 = !Mth.equal(vector.x, vector3.x);
        boolean var5 = !Mth.equal(vector.z, vector3.z);
        this.horizontalCollision = var4 || var5;
        this.verticalCollision = vector.y != vector3.y;
        this.onGround = this.verticalCollision && vector.y < 0.0;
        if (!this.isInWater()) {
            this.updateWaterState();
        }
        if (this.onGround) {
            this.resetFallDistance();
        } else if (vector.y < 0.0) {
            this.fallDistance = this.fallDistance - (float) vector.y;
        }
        Vec3 vector4 = this.velocity;
        if (this.horizontalCollision || this.verticalCollision) {
            this.velocity = new Vec3(var4 ? 0.0 : vector4.x, this.verticalCollision ? 0.0 : vector4.y, var5 ? 0.0 : vector4.z);
        }
    }

    public boolean isInLava() {
        return this.fluidHeights.getDouble(FluidTags.LAVA) > 0.0;
    }

    private boolean updateFluidHeightAndPush(TagKey<Fluid> tagKey, double var2) {
        if (this.touchesUnloadedChunk()) {
            return false;
        } else {
            AABB bounds = this.boundingBox.deflate(0.001);
            int var5 = Mth.floor(bounds.minX);
            int var6 = Mth.ceil(bounds.maxX);
            int var7 = Mth.floor(bounds.minY);
            int var8 = Mth.ceil(bounds.maxY);
            int var9 = Mth.floor(bounds.minZ);
            int var10 = Mth.ceil(bounds.maxZ);
            double var11 = 0.0;
            boolean var14 = false;
            Vec3 vector = Vec3.ZERO;
            int var16 = 0;
            MutableBlockPos pos = new MutableBlockPos();
            for (int index = var5; index < var6; index++) {
                for (int index2 = var7; index2 < var8; index2++) {
                    for (int index3 = var9; index3 < var10; index3++) {
                        pos.set(index, index2, index3);
                        FluidState fluidState = this.player.level().getFluidState(pos);
                        if (fluidState.is(tagKey)) {
                            double var22 = index2 + fluidState.getHeight(this.player.level(), pos);
                            if (var22 >= bounds.minY) {
                                var14 = true;
                                var11 = Math.max(var22 - bounds.minY, var11);
                                Vec3 flow = fluidState.getFlow(this.player.level(), pos);
                                if (var11 < 0.4) {
                                    flow = flow.scale(var11);
                                }
                                vector = vector.add(flow);
                                var16++;
                            }
                        }
                    }
                }
            }
            if (vector.length() > 0.0) {
                if (var16 > 0) {
                    vector = vector.scale(1.0 / var16);
                }
                Vec3 vector2 = vector.scale(var2);
                if (Math.abs(this.velocity.x) < 0.003 && Math.abs(this.velocity.z) < 0.003 && vector2.length() < 0.0045) {
                    vector2 = vector2.normalize().scale(0.0045);
                }
                this.velocity = this.velocity.add(vector2);
            }
            this.fluidHeights.put(tagKey, var11);
            return var14;
        }
    }

    public static MovementPredictor predict(Player player, int var1) {
        MovementPredictor movementPredictor = fromPlayer(player, SimulatedPlayerInput.guessInput(player));
        for (int index = 0; index < var1; index++) {
            movementPredictor.tick();
        }
        return movementPredictor;
    }

    public static boolean stopsSprintingWithin(int var0) {
        if (mc.player != null && mc.player.input != null && var0 > 0) {
            MovementPredictor movementPredictor = fromClientPlayer(SimulatedPlayerInput.fromClientPlayer(mc.player.input.keyPresses));
            if (!movementPredictor.sprinting) {
                return true;
            } else {
                for (int index = 0; index < var0; index++) {
                    movementPredictor.tick();
                    if (!movementPredictor.sprinting) {
                        return true;
                    }
                }
                return false;
            }
        } else {
            return false;
        }
    }

    private float jumpPower() {
        return 0.42F * this.blockJumpFactor() + this.jumpBoostPower();
    }

    private boolean isAboveGround() {
        return this.onGround || 
            this.fallDistance < 0.5 && 
            !this.player.level()
            .noCollision(this.player, this.boundingBox.move(0.0, this.fallDistance - 0.5, 0.0));
    }

    private double fluidJumpThreshold() {
        return this.player.getEyeHeight() < 0.4 ? 0.0 : 0.4;
    }

    private void updateEyeFluidTags() {
        this.eyesInWater = this.eyeFluidTags.contains(FluidTags.WATER);
        this.eyeFluidTags.clear();
        double var1 = this.eyeY() - 0.11111111F;
        if (!(this.player.getVehicle() instanceof Boat boat && 
            !boat.isUnderWater() && 
            boat.getBoundingBox().maxY >= var1 && 
            boat.getBoundingBox().minY <= var1)) {
            BlockPos pos = BlockPos.containing(this.position.x, var1, this.position.z);
            FluidState fluidState = this.player.level().getFluidState(pos);
            double var6 = pos.getY() + fluidState.getHeight(this.player.level(), pos);
            if (var6 > var1) {
                this.eyeFluidTags.addAll(fluidState.typeHolder().tags().toList());
            }
        }
    }

    private MobEffectInstance activeEffect(Holder<MobEffect> holder) {
        MobEffectInstance effect = this.player.getEffect(holder);
        return effect != null && effect.getDuration() >= this.simulatedTicks ? effect : null;
    }

    public static MovementPredictor fromClientPlayer(SimulatedPlayerInput simulatedPlayerInput) {
        LocalPlayer player = mc.player;
        return new MovementPredictor(
            player, 
            simulatedPlayerInput, 
            player.position(), 
            player.getDeltaMovement(), 
            player.getBoundingBox(), 
            player.getYRot(), 
            player.getXRot(), 
            player.isSprinting(), 
            (float) player.fallDistance, 
            ((LivingEntityPhysicsAccessor) player).getNoJumpDelay(), 
            ((LivingEntityPhysicsAccessor) player).daamky$isJumping(), 
            player.isFallFlying(), 
            player.onGround(), 
            player.horizontalCollision, 
            player.verticalCollision, 
            player.isInWater(), 
            player.isSwimming(), 
            player.isUnderWater(), 
            captureFluidHeights(player), 
            captureEyeFluids(player));
    }

    public boolean onClimbable() {
        BlockPos pos = this.blockPos(this.position);
        BlockState blockState = this.blockState(pos);
        return blockState.is(BlockTags.CLIMBABLE) ? true : blockState.getBlock() instanceof TrapDoorBlock && 
            this.isTrapdoorLadder(pos, blockState);
    }

    public void setDimensions(EntityDimensions entityDimensions) {
        this.dimensions = entityDimensions;
        this.boundingBox = entityDimensions.makeBoundingBox(this.position);
    }

    public static MovementPredictor fromPlayer(Player player, SimulatedPlayerInput simulatedPlayerInput) {
        return new MovementPredictor(
            player, 
            simulatedPlayerInput, 
            player.position(), 
            player.position()
            .subtract(new Vec3(player.xo, player.yo, player.zo)), 
            player.getBoundingBox(), 
            player.getYRot(), 
            player.getXRot(), 
            player.isSprinting(), 
            (float) player.fallDistance, 
            ((LivingEntityPhysicsAccessor) player).getNoJumpDelay(), 
            ((LivingEntityPhysicsAccessor) player).daamky$isJumping(), 
            player.isFallFlying(), 
            player.onGround(), 
            player.horizontalCollision, 
            player.verticalCollision, 
            player.isInWater(), 
            player.isSwimming(), 
            player.isUnderWater(), 
            captureFluidHeights(player), 
            captureEyeFluids(player));
    }

    public BlockPos blockPos(Vec3 vector) {
        return new BlockPos(Mth.floor(vector.x), Mth.floor(vector.y), Mth.floor(vector.z));
    }

    private float jumpBoostPower() {
        if (this.hasActiveEffect(MobEffects.JUMP_BOOST)) {
            MobEffectInstance mobEffectInstance = this.activeEffect(MobEffects.JUMP_BOOST);
            return 0.1F * (mobEffectInstance.getAmplifier() + 1);
        } else {
            return 0.0F;
        }
    }

    public void tick() {
        this.simulatedTicks++;
        this.edgeClipped = false;
        if (!(this.position.y <= -70.0)) {
            this.input.update();
            this.updateWaterState();
            this.updateEyeFluidTags();
            this.updateSprinting();
            this.updateSwimming();
            if (this.jumpCooldown > 0) {
                this.jumpCooldown--;
            }
            this.jumping = this.input.keyPresses.jump();
            double var1 = this.velocity.x;
            double var3 = this.velocity.y;
            double var5 = this.velocity.z;
            if (Math.abs(this.velocity.x) < 0.003) {
                var1 = 0.0;
            }
            if (Math.abs(this.velocity.y) < 0.003) {
                var3 = 0.0;
            }
            if (Math.abs(this.velocity.z) < 0.003) {
                var5 = 0.0;
            }
            if (this.onGround) {
                this.fallFlying = false;
            }
            this.velocity = new Vec3(var1, var3, var5);
            if (this.jumping) {
                double var7 = this.isInLava() ? this.fluidHeight(FluidTags.LAVA) : this.fluidHeight(FluidTags.WATER);
                boolean var9 = this.isInWater() && var7 > 0.0;
                double var10 = this.fluidJumpThreshold();
                if (!var9 || this.onGround && !(var7 > var10)) {
                    if (!this.isInLava() || this.onGround && !(var7 > var10)) {
                        if ((this.onGround || var9 && var7 <= var10) && this.jumpCooldown == 0) {
                            this.jumpFromGround();
                            this.jumpCooldown = 10;
                        }
                    } else {
                        this.jumpInFluid(FluidTags.LAVA);
                    }
                } else {
                    this.jumpInFluid(FluidTags.WATER);
                }
            }
            float var12 = this.input.leftImpulse * 0.98F;
            float var8 = this.input.forwardImpulse * 0.98F;
            float var13 = 0.0F;
            if (this.hasActiveEffect(MobEffects.SLOW_FALLING) || this.hasActiveEffect(MobEffects.LEVITATION)) {
                this.resetFallDistance();
            }
            this.travel(new Vec3(var12, var13, var8));
        }
    }

    public double attributeValue(Holder<Attribute> holder) {
        return this.player.getAttributes().getValue(holder);
    }

    private boolean touchesUnloadedChunk() {
        AABB bounds = this.boundingBox.inflate(1.0);
        int var2 = Mth.floor(bounds.minX);
        int var3 = Mth.ceil(bounds.maxX);
        int var4 = Mth.floor(bounds.minZ);
        int var5 = Mth.ceil(bounds.maxZ);
        return !this.player.level().hasChunksAt(var2, var4, var3, var5);
    }

    private Vec3 backOffFromEdge(Vec3 vector) {
        if (vector.y <= 0.0 && this.isAboveGround()) {
            double var2 = vector.x;
            double var4 = vector.z;
            double var6;
            for (var6 = 0.05; var2 != 0.0 && 
                this.player.level()
                .noCollision(this.player, this.boundingBox.move(var2, -0.5, 0.0)); var2 += var2 > 0.0 ? -var6 : var6) {
                if (var2 < var6 && var2 >= -var6) {
                    var2 = 0.0;
                    break;
                }
            }
            while (var4 != 0.0 && this.player.level().noCollision(this.player, this.boundingBox.move(0.0, -0.5, var4))) {
                if (var4 < var6 && var4 >= -var6) {
                    var4 = 0.0;
                    break;
                }
                var4 += var4 > 0.0 ? -var6 : var6;
            }
            while (var2 != 0.0 && var4 != 0.0 && this.player.level().noCollision(this.player, this.boundingBox.move(var2, -0.5, var4))) {
                var2 = var2 < var6 && var2 >= -var6 ? 0.0 : (var2 > 0.0 ? var2 - var6 : var2 + var6);
                if (var4 < var6 && var4 >= -var6) {
                    var4 = 0.0;
                    break;
                }
                var4 += var4 > 0.0 ? -var6 : var6;
            }
            if (vector.x != var2 || vector.z != var4) {
                this.edgeClipped = true;
            }
            if (this.isSneaking()) {
                vector = new Vec3(var2, vector.y, var4);
            }
        }
        return vector;
    }

    public MovementPredictor copy() {
        MovementPredictor movementPredictor = new MovementPredictor(
            this.player, 
            this.input, 
            this.position, 
            this.velocity, 
            this.boundingBox, 
            this.yaw, 
            this.pitch, 
            this.sprinting, 
            this.fallDistance, 
            this.jumpCooldown, 
            this.jumping, 
            this.fallFlying, 
            this.onGround, 
            this.horizontalCollision, 
            this.verticalCollision, 
            this.inWater, 
            this.swimming, 
            this.eyesInWater, 
            new Object2DoubleArrayMap(this.fluidHeights), 
            new HashSet<>(this.eyeFluidTags));
        movementPredictor.movementSpeedOverride = this.movementSpeedOverride;
        movementPredictor.dimensions = this.dimensions;
        movementPredictor.simulatedTicks = this.simulatedTicks;
        return movementPredictor;
    }

    private BlockPos supportingBlockPos() {
        return BlockPos.containing(this.position.x, this.boundingBox.minY - 0.5000001, this.position.z);
    }

    private static Object2DoubleMap<TagKey<Fluid>> captureFluidHeights(Player player) {
        Object2DoubleArrayMap map = new Object2DoubleArrayMap();
        double fluidHeight = player.getFluidHeight(FluidTags.WATER);
        if (fluidHeight > 0.0) {
            map.put(FluidTags.WATER, fluidHeight);
        }
        double fluidHeight2 = player.getFluidHeight(FluidTags.LAVA);
        if (fluidHeight2 > 0.0) {
            map.put(FluidTags.LAVA, fluidHeight2);
        }
        return map;
    }

    private boolean shouldStopSprinting() {
        return this.input.forwardImpulse <= 0.0F || 
            this.input.keyPresses.shift() || 
            this.horizontalCollision || 
            this.isInWater() && 
            !this.isUnderWater();
    }

    private boolean isSprinting() {
        return this.sprinting;
    }

    private boolean isInWater() {
        return this.inWater;
    }

    private void resetFallDistance() {
        this.fallDistance = 0.0F;
    }

    public BlockState blockState(BlockPos pos) {
        return this.player.level().getBlockState(pos);
    }

    private float airAcceleration() {
        float var1 = 0.02F;
        return this.input.keyPresses.sprint() ? var1 + 0.006F : var1;
    }

    private Vec3 handleClimbableMovement(Vec3 vector) {
        if (!this.onClimbable()) {
            return vector;
        } else {
            this.resetFallDistance();
            double var2 = Mth.clamp(vector.x, -0.15F, 0.15F);
            double var4 = Mth.clamp(vector.z, -0.15F, 0.15F);
            double var6 = Math.max(vector.y, -0.15F);
            if (var6 < 0.0 && 
                !this.blockState(this.blockPos(this.position))
                .is(Blocks.SCAFFOLDING) && 
                this.player.isSuppressingSlidingDownLadder()) {
                var6 = 0.0;
            }
            return new Vec3(var2, var6, var4);
        }
    }

    private void updateSprinting() {
        if (this.sprinting && this.shouldStopSprinting()) {
            this.sprinting = false;
        }
        if (!this.sprinting && this.canStartSprinting()) {
            this.sprinting = true;
        }
    }

    private void accelerate(float var1, Vec3 vector) {
        Vec3 vector2 = this.movementFromInput(vector, var1, this.yaw);
        this.velocity = this.velocity.add(vector2);
    }

    private float movementSpeed() {
        return Float.isNaN(this.movementSpeedOverride) ? 0.1F : this.movementSpeedOverride;
    }

    public double fluidHeight(TagKey<Fluid> tagKey) {
        return this.fluidHeights.getDouble(tagKey);
    }

    private void travel(Vec3 vector) {
        if (this.swimming && !this.player.isPassenger()) {
            double var2 = this.lookVector().y;
            double var4 = var2 < -0.2 ? 0.085 : 0.06;
            BlockPos pos = new BlockPos(Mth.floor(this.position.x), Mth.floor(this.position.y + 1.0 - 0.1), Mth.floor(this.position.z));
            if (var2 <= 0.0 || this.input.keyPresses.jump() || !this.player.level().getBlockState(pos).getFluidState().isEmpty()) {
                this.velocity = this.velocity.add(0.0, (var2 - this.velocity.y) * var4, 0.0);
            }
        }
        double var19 = this.velocity.y;
        double var20 = 0.08;
        boolean var21 = this.velocity.y <= 0.0;
        if (this.velocity.y <= 0.0 && this.hasActiveEffect(MobEffects.SLOW_FALLING)) {
            var20 = 0.01;
            this.resetFallDistance();
        }
        if (this.isInWater() && this.player.isAffectedByFluids()) {
            double var24 = this.position.y;
            float var27 = this.isSprinting() ? 0.9F : 0.8F;
            float var29 = 0.02F;
            float var30 = (float) this.attributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
            if (!this.onGround) {
                var30 *= 0.5F;
            }
            if (var30 > 0.0F) {
                var27 += (0.54600006F - var27) * var30 / 3.0F;
                var29 += (this.movementSpeed() - var29) * var30 / 3.0F;
            }
            if (this.hasActiveEffect(MobEffects.DOLPHINS_GRACE)) {
                var27 = 0.96F;
            }
            this.accelerate(var29, vector);
            this.move(this.velocity);
            Vec3 vector2 = this.velocity;
            if (this.horizontalCollision && this.onClimbable()) {
                vector2 = new Vec3(vector2.x, 0.2, vector2.z);
            }
            this.velocity = vector2.multiply(var27, 0.8, var27);
            Vec3 velocity = this.player.getFluidFallingAdjustedMovement(var20, var21, this.velocity);
            this.velocity = velocity;
            if (this.horizontalCollision && this.isFreeOffset(velocity.x, velocity.y + 0.6 - this.position.y + var24, velocity.z)) {
                this.velocity = new Vec3(velocity.x, 0.3, velocity.z);
            }
        } else if (this.isInLava() && this.player.isAffectedByFluids()) {
            double var23 = this.position.y;
            this.accelerate(0.02F, vector);
            this.move(this.velocity);
            if (this.fluidHeight(FluidTags.LAVA) <= this.fluidJumpThreshold()) {
                this.velocity = this.velocity.multiply(0.5, 0.8, 0.5);
                this.velocity = this.player.getFluidFallingAdjustedMovement(var20, var21, this.velocity);
            } else {
                this.velocity = this.velocity.scale(0.5);
            }
            if (!this.player.isNoGravity()) {
                this.velocity = this.velocity.add(0.0, -var20 / 4.0, 0.0);
            }
            if (this.horizontalCollision && 
                this.isFreeOffset(this.velocity.x, this.velocity.y + 0.6 - this.position.y + var23, this.velocity.z)) {
                this.velocity = new Vec3(this.velocity.x, 0.3, this.velocity.z);
            }
        } else if (this.fallFlying) {
            Vec3 vector3 = this.lookVector();
            float var9 = this.pitch * (float) (Math.PI / 180.0);
            double var10 = Math.sqrt(vector3.x * vector3.x + vector3.z * vector3.z);
            double var12 = this.velocity.horizontalDistance();
            double var14 = vector3.length();
            float var16 = Mth.cos(var9);
            float var33 = (float) (var16 * (var16 * Math.min(1.0, var14 / 0.4)));
            Vec3 vector4 = this.velocity.add(0.0, var20 * (-1.0 + var33 * 0.75), 0.0);
            if (vector4.y < 0.0 && var10 > 0.0) {
                double var17 = vector4.y * -0.1 * var33;
                vector4 = vector4.add(vector3.x * var17 / var10, var17, vector3.z * var17 / var10);
            }
            if (var9 < 0.0F && var10 > 0.0) {
                double var34 = var12 * -Mth.sin(var9) * 0.04;
                vector4 = vector4.add(-vector3.x * var34 / var10, var34 * 3.2, -vector3.z * var34 / var10);
            }
            if (var10 > 0.0) {
                vector4 = vector4.add((vector3.x / var10 * var12 - vector4.x) * 0.1, 0.0, (vector3.z / var10 * var12 - vector4.z) * 0.1);
            }
            this.velocity = vector4.multiply(0.99, 0.98, 0.99);
            this.move(this.velocity);
        } else {
            BlockPos pos2 = this.supportingBlockPos();
            float friction = this.player.level().getBlockState(pos2).getBlock().getFriction();
            float var26 = this.onGround ? friction * 0.91F : 0.91F;
            Vec3 vector5 = this.travelOnGround(vector, friction);
            double var11 = vector5.y;
            if (this.hasActiveEffect(MobEffects.LEVITATION)) {
                MobEffectInstance mobEffectInstance = this.activeEffect(MobEffects.LEVITATION);
                if (mobEffectInstance != null) {
                    var11 += (0.05 * (mobEffectInstance.getAmplifier() + 1) - vector5.y) * 0.2;
                }
            } else if (this.player.level().isClientSide() && !this.player.level().isLoaded(pos2)) {
                var11 = this.position.y > this.player.level().getMaxY() ? -0.1 : 0.0;
            } else if (!this.player.isNoGravity()) {
                var11 -= var20;
            }
            if (this.player.shouldDiscardFriction()) {
                this.velocity = new Vec3(vector5.x, var11, vector5.z);
            } else {
                this.velocity = new Vec3(vector5.x * var26, var11 * 0.98F, vector5.z * var26);
            }
        }
        if (this.player.getAbilities().flying && !this.player.isPassenger()) {
            this.velocity = new Vec3(this.velocity.x, var19 * 0.6, this.velocity.z);
            this.resetFallDistance();
        }
    }

    public MovementPredictor copyBaseState() {
        MovementPredictor movementPredictor = new MovementPredictor(
            this.player, 
            this.input, 
            this.position, 
            this.velocity, 
            this.boundingBox, 
            this.yaw, 
            this.pitch, 
            this.sprinting, 
            this.fallDistance, 
            this.jumpCooldown, 
            this.jumping, 
            this.fallFlying, 
            this.onGround, 
            this.horizontalCollision, 
            this.verticalCollision, 
            this.inWater, 
            this.swimming, 
            this.eyesInWater, 
            new Object2DoubleArrayMap(this.fluidHeights), 
            new HashSet<>(this.eyeFluidTags));
        movementPredictor.dimensions = this.dimensions;
        return movementPredictor;
    }

    private Vec3 travelOnGround(Vec3 vector, float var2) {
        this.accelerate(this.frictionSpeed(var2), vector);
        this.velocity = this.handleClimbableMovement(this.velocity);
        this.move(this.velocity);
        Vec3 vector2 = this.velocity;
        BlockPos pos = this.blockPos(this.position);
        BlockState blockState = this.blockState(pos);
        if ((this.horizontalCollision || 
            this.jumping) && 
            (this.onClimbable() || 
            blockState != null && 
            blockState.is(Blocks.POWDER_SNOW) && 
            PowderSnowBlock.canEntityWalkOnPowderSnow(this.player))) {
            vector2 = new Vec3(vector2.x, 0.2, vector2.z);
        }
        return vector2;
    }

    private void jumpInFluid(TagKey<Fluid> tagKey) {
        this.velocity = this.velocity.add(0.0, 0.04F, 0.0);
    }

    private void updateWaterState() {
        if (this.player.getVehicle() instanceof Boat) {
            Boat vehicle = (Boat) this.player.getVehicle();
            if (!vehicle.isUnderWater()) {
                this.inWater = false;
                return;
            }
        }
        if (this.updateFluidHeightAndPush(FluidTags.WATER, 0.014)) {
            this.resetFallDistance();
            this.inWater = true;
        } else {
            this.inWater = false;
        }
    }

    private float frictionSpeed(float var1) {
        return this.onGround ? this.movementSpeed() * (0.21600002F / (var1 * var1 * var1)) : this.airAcceleration();
    }

    public MovementPredictor(
        Player player, 
        SimulatedPlayerInput simulatedPlayerInput, 
        Vec3 position, 
        Vec3 velocity, 
        AABB boundingBox, 
        float yaw, 
        float pitch, 
        boolean sprinting, 
        float fallDistance, 
        int jumpCooldown, 
        boolean jumping, 
        boolean fallFlying, 
        boolean onGround, 
        boolean horizontalCollision, 
        boolean verticalCollision, 
        boolean inWater, 
        boolean swimming, 
        boolean eyesInWater, 
        Object2DoubleMap<TagKey<Fluid>> fluidHeights, 
        HashSet<TagKey<Fluid>> eyeFluidTags) {
        this.edgeClipped = false;
        this.player = player;
        this.input = simulatedPlayerInput;
        this.position = position;
        this.velocity = velocity;
        this.boundingBox = boundingBox;
        this.yaw = yaw;
        this.pitch = pitch;
        this.sprinting = sprinting;
        this.fallDistance = fallDistance;
        this.jumpCooldown = jumpCooldown;
        this.jumping = jumping;
        this.fallFlying = fallFlying;
        this.onGround = onGround;
        this.horizontalCollision = horizontalCollision;
        this.verticalCollision = verticalCollision;
        this.inWater = inWater;
        this.swimming = swimming;
        this.eyesInWater = eyesInWater;
        this.fluidHeights = fluidHeights;
        this.eyeFluidTags = eyeFluidTags;
        this.dimensions = player.getDimensions(player.getPose());
    }

    private Vec3 directionFromAngles(float pitch, float yaw) {
        float pitchRadians = (float) (pitch * Math.PI / 180.0);
        float negativeYawRadians = (float) (-yaw * Math.PI / 180.0);
        float cosYaw = Mth.cos(negativeYawRadians);
        float sinYaw = Mth.sin(negativeYawRadians);
        float cosPitch = Mth.cos(pitchRadians);
        float sinPitch = Mth.sin(pitchRadians);
        return new Vec3(sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
    }

    public static MovementPredictor predictLocalPlayer(int var0) {
        MovementPredictor movementPredictor = fromClientPlayer(SimulatedPlayerInput.fromClientPlayer(mc.player.input.keyPresses));
        for (int index = 0; index < var0; index++) {
            movementPredictor.tick();
        }
        return movementPredictor;
    }

    private Vec3 collide(Vec3 vector) {
        AABB bounds = this.dimensions.makeBoundingBox(this.position);
        List<VoxelShape> voxelShapes = Collections.emptyList();
        Vec3 vector2;
        if (vector.lengthSqr() == 0.0) {
            vector2 = vector;
        } else {
            vector2 = Entity.collideBoundingBox(this.player, vector, bounds, this.player.level(), voxelShapes);
        }
        boolean var5 = vector.x != vector2.x;
        boolean var6 = vector.y != vector2.y;
        boolean var7 = vector.z != vector2.z;
        boolean var8 = this.onGround || var6 && vector.y < 0.0;
        if (this.player.maxUpStep() > 0.0F && var8 && (var5 || var7)) {
            Vec3 vector3 = Entity.collideBoundingBox(
                this.player, 
                new Vec3(vector.x, this.player.maxUpStep(), vector.z), 
                bounds, 
                this.player.level(), 
                voxelShapes);
            Vec3 vector4 = Entity.collideBoundingBox(
                this.player, 
                new Vec3(0.0, this.player.maxUpStep(), 0.0), 
                bounds.expandTowards(vector.x, 0.0, vector.z), 
                this.player.level(), 
                voxelShapes);
            Vec3 vector5 = Entity.collideBoundingBox(
                this.player, 
                new Vec3(vector.x, 0.0, vector.z), 
                bounds.move(vector4), 
                this.player.level(), 
                voxelShapes)
                .add(vector4);
            if (vector4.y < this.player.maxUpStep() && vector5.horizontalDistanceSqr() > vector3.horizontalDistanceSqr()) {
                vector3 = vector5;
            }
            if (vector3.horizontalDistanceSqr() > vector2.horizontalDistanceSqr()) {
                return vector3.add(Entity.collideBoundingBox(
                    this.player, 
                    new Vec3(0.0, -vector3.y + vector.y, 0.0), 
                    bounds.move(vector3), 
                    this.player.level(), 
                    voxelShapes));
            }
        }
        return vector2;
    }

    public boolean isUnderWater() {
        return this.eyesInWater && this.isInWater();
    }

    public void jumpFromGround() {
        this.velocity = this.velocity.add(0.0, this.jumpPower() - this.velocity.y, 0.0);
        if (this.isSprinting()) {
            float var1 = (float) Math.toRadians(this.yaw);
            this.velocity = this.velocity.add(-Mth.sin(var1) * 0.2, 0.0, Mth.cos(var1) * 0.2);
        }
    }

    private boolean isFreeSpace(AABB bounds) {
        return this.player.level().noCollision(this.player, bounds) && !this.player.level().containsAnyLiquid(bounds);
    }

    public static boolean remainsSprintingWithoutMovement(int var0) {
        if (mc.player != null && mc.player.input != null) {
            MovementPredictor movementPredictor = fromClientPlayer(SimulatedPlayerInput.fromClientPlayer(mc.player.input.keyPresses));
            Input input = movementPredictor.input.keyPresses;
            movementPredictor.input.keyPresses = new Input(false, false, false, false, input.jump(), input.shift(), false);
            for (int index = 0; index < var0; index++) {
                movementPredictor.tick();
            }
            return movementPredictor.sprinting;
        } else {
            return false;
        }
    }

    private boolean isFreeOffset(double var1, double var3, double var5) {
        return this.isFreeSpace(this.boundingBox.move(var1, var3, var5));
    }

    private boolean isTrapdoorLadder(BlockPos pos, BlockState blockState) {
        if (!blockState.getValue(TrapDoorBlock.OPEN)) {
            return false;
        } else {
            BlockState blockState2 = this.player.level().getBlockState(pos.below());
            return blockState2.is(Blocks.LADDER) && 
                blockState2.getValue(LadderBlock.FACING)
                .equals(blockState.getValue(TrapDoorBlock.FACING));
        }
    }

    private double eyeY() {
        return this.position.y + this.player.getEyeHeight();
    }

    private boolean canStartSprinting() {
        return this.input.keyPresses.sprint() && 
            this.input.forwardImpulse > 0.8F && 
            !this.input.keyPresses.shift() && 
            !this.horizontalCollision && 
            !this.player.isUsingItem() && 
            !this.player.isPassenger() && 
            (!this.isInWater() || 
            this.isUnderWater());
    }

    public static class SimulatedPlayerInput extends ClientInput {

        public static final double DOUBLE_VALUE = 0.121;

        public float forwardImpulse;

        public boolean forceSneaking = false;

        public Input keyPresses;

        public float leftImpulse;

        public void update() {
            if (this.keyPresses.forward() != this.keyPresses.backward()) {
                this.forwardImpulse = this.keyPresses.forward() ? 1.0F : -1.0F;
            } else {
                this.forwardImpulse = 0.0F;
            }
            if (this.keyPresses.left() == this.keyPresses.right()) {
                this.leftImpulse = 0.0F;
            } else {
                this.leftImpulse = this.keyPresses.left() ? 1.0F : -1.0F;
            }
            if (this.keyPresses.shift()) {
                this.leftImpulse *= 0.3F;
                this.forwardImpulse *= 0.3F;
            }
        }

        public SimulatedPlayerInput(Input input) {
            this.keyPresses = input;
        }

        public static SimulatedPlayerInput fromClientPlayer(Input input) {
            return new SimulatedPlayerInput(input);
        }

        @Override
        public String toString() {
            return "SimulatedPlayerInput(forwards={" + this.keyPresses.forward() + "}, backwards={" + this.keyPresses.backward() + "}, left={" + this.keyPresses.left() + "}, right={" + this.keyPresses.right() + "}, jumping={" + this.keyPresses.jump() + "}, sprinting=" + this.keyPresses.sprint() + ", slowDown=" + this.keyPresses.shift() + ")";
        }

        public static SimulatedPlayerInput guessInput(Player player) {
            Vec3 vector = player.position().subtract(new Vec3(player.xo, player.yo, player.zo));
            double var2 = vector.horizontalDistanceSqr();
            Input input = new Input(false, false, false, false, !player.onGround(), player.isShiftKeyDown(), var2 >= 0.014641);
            if (var2 > 0.0025000000000000005) {
                double var5 = MovementPredictor.movementAngle(vector, player.getYRot());
                double var7 = Mth.wrapDegrees(var5);
                input = MovementPredictor.inputFromAngle(input, var7, 20.0F);
            }
            return new SimulatedPlayerInput(input);
        }
    }
}
