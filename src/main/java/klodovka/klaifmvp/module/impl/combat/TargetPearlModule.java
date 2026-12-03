package klodovka.klaifmvp.module.impl.combat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryActions;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.rotation.MovementCorrection;
import klodovka.klaifmvp.rotation.RotationController;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class TargetPearlModule extends Module implements MinecraftAccess {

    private int rotationWaitTicks;

    private long rotationHoldUntil;

    private static final int BYPASS_MAX_WAIT_TICKS = 8;

    private Vec2 server;

    private static final long TARGET_MEMORY_DURATION = 10000L;

    private InventoryThrowState inventoryThrowState;

    private static final double STOPPED_SPEED = 0.02;

    private final Map<Integer, Integer> pearlOwnerById;

    private long lastThrowTime;

    private long lastPearlScan;

    private static final double MAX_ACCEPTABLE_ERROR = 2.0;

    public Entity rememberedTarget = null;

    private long rememberedTargetTime;

    private static final float ROTATION_EPSILON = 4.0F;

    private int bypassTicks;

    private static final int PEARL_SCAN_INTERVAL = 35;

    private static final int THROW_COOLDOWN = 2000;

    private static final int MAX_SIM_TICKS = 160;

    private Vec3 cachedLanding;

    private final NumberSetting distance;

    public static TargetPearlModule INSTANCE;

    private ThrownEnderpearl targetPearl;

    private boolean isThrowing;

    private float pendingYaw;

    private final BooleanSetting onlyTarget = this.register(new BooleanSetting("Only follow target", false));

    private float pendingPitch;

    private boolean awaitingThrow;

    private static final int BYPASS_STILL_TICKS = 2;

    private ThrownEnderpearl findBestPearl() {
        List<ThrownEnderpearl> entitiesOfClass = mc.level.getEntitiesOfClass(ThrownEnderpearl.class, mc.player.getBoundingBox()
            .inflate(130.0), Entity::isAlive);
        ThrownEnderpearl thrownEnderpearl = null;
        double var3 = Double.MAX_VALUE;
        double var5 = this.distance.getValue();
        LivingEntity entity = this.onlyTarget.getValue() ? this.resolveAuraTarget() : null;
        if (this.onlyTarget.getValue() && entity == null) {
            return null;
        } else {
            for (ThrownEnderpearl thrownEnderpearl2 : entitiesOfClass) {
                Entity pearlShooter = this.getPearlShooter(thrownEnderpearl2);
                if (this.isAllowedShooter(pearlShooter) && (!this.onlyTarget.getValue() || this.isSameEntity(pearlShooter, entity))) {
                    Vec3 vector = this.predictLanding(thrownEnderpearl2);
                    if (vector != null) {
                        double var12 = mc.player.position().distanceTo(vector);
                        if (var12 >= var5 && var12 <= 120.0 && var12 < var3) {
                            thrownEnderpearl = thrownEnderpearl2;
                            var3 = var12;
                        }
                    }
                }
            }
            return thrownEnderpearl;
        }
    }

    private boolean isAllowedShooter(Entity entity) {
        return entity instanceof Player player && 
            !this.isSameEntity(player, mc.player) && 
            !FriendManager.INSTANCE.isFriend(player.getGameProfile()
            .name());
    }

    private void cancelPendingThrow() {
        this.finishThrowRotation();
    }

    private void finishThrowRotation() {
        boolean hadRotation = this.awaitingThrow || this.isThrowing || this.rotationHoldUntil > 0L;
        boolean ownsRotation = this.server != null && 
            Math.abs(Mth.wrapDegrees(RotationManager.getServerYaw() - this.server.x)) <= 4.0F && 
            Math.abs(RotationManager.getServerPitch() - this.server.y) <= 4.0F;
        this.awaitingThrow = false;
        this.isThrowing = false;
        this.inventoryThrowState = InventoryThrowState.NONE;
        this.bypassTicks = 0;
        this.server = null;
        this.rotationHoldUntil = 0L;
        this.rotationWaitTicks = 0;
        if (hadRotation && 
            ownsRotation && 
            RotationManager.isActive() && 
            !RotationManager.isClientOnly() && 
            !RotationManager.isDisengaging() && 
            !RotationController.getInstance()
            .isRotating()) {
            RotationManager.clearToFreeLook();
        }
    }

    public TargetPearlModule() {
        super("TargetPearl", "Throws a pearl exactly after the enemy's pearl (through everything)", ModuleCategory.COMBAT, -1);
        this.distance = this.register(new NumberSetting("Min distance", 10.0, 8.0, 20.0, 1.0, " blocks"));
        this.targetPearl = null;
        this.cachedLanding = null;
        this.lastPearlScan = 0L;
        this.lastThrowTime = 0L;
        this.rotationHoldUntil = 0L;
        this.isThrowing = false;
        this.server = null;
        this.awaitingThrow = false;
        this.rotationWaitTicks = 0;
        this.rememberedTargetTime = 0L;
        this.pearlOwnerById = new ConcurrentHashMap<>();
        this.inventoryThrowState = InventoryThrowState.NONE;
        INSTANCE = this;
    }

    private void cleanupPearlTracking() {
        if (mc.player != null && mc.level != null) {
            this.pearlOwnerById.entrySet().removeIf(entry -> mc.level.getEntity(entry.getKey()) == null);
        }
    }

    public static boolean isRotationActive() {
        TargetPearlModule enabled = ModuleManager.INSTANCE.getEnabled(TargetPearlModule.class);
        return enabled != null && enabled.isManagingRotation();
    }

    private boolean check() {
        return this.isEnabled() && this.isThrowing && this.server != null;
    }

    private float[] calculateYawPitch(Vec3 vector) {
        Vec3 eyePosition = mc.player.getEyePosition();
        double var3 = vector.x - eyePosition.x;
        double var5 = vector.z - eyePosition.z;
        float var7 = (float) Math.toDegrees(Math.atan2(var5, var3)) - 90.0F;
        double var8 = eyePosition.distanceTo(vector);
        double var10 = vector.y - eyePosition.y;
        boolean var12 = var10 > 5.0;
        float var13 = var12 ? 89.0F : 85.0F;
        float var14 = var8 > 60.0 ? -50.0F : -30.0F;
        if (var12) {
            var14 = -80.0F;
        }
        float var15 = var8 > 60.0 ? 0.5F : 0.42F;
        if (var12) {
            var15 = 0.3F;
        }
        float var16 = 0.0F;
        int var17 = Integer.MAX_VALUE;
        double var18 = Double.MAX_VALUE;
        double var20 = var12 ? 4.0 : 2.0;
        for (float var22 = var13; var22 >= var14; var22 -= var15) {
            SimulationResult simulationResult = this.simulateWithTicks(var7, var22, vector);
            if (simulationResult != null && 
                simulationResult.error <= var20 && 
                (simulationResult.ticks < var17 || 
                simulationResult.ticks == var17 && 
                simulationResult.error < var18)) {
                var17 = simulationResult.ticks;
                var16 = var22;
                var18 = simulationResult.error;
            }
        }
        return var17 != Integer.MAX_VALUE ? new float[] { var7, Mth.clamp(var16, -90.0F, 90.0F) } : null;
    }

    private void processPendingThrow() {
        if (this.canFollowPearl(this.targetPearl) && this.canThrow() && this.cachedLanding != null) {
            if (!this.applyThrowRotation(this.pendingYaw, this.pendingPitch)) {
                this.rotationWaitTicks++;
                if (this.rotationWaitTicks < 10) {
                    return;
                }
            }
            this.rotationWaitTicks = 0;
            this.awaitingThrow = false;
            if (!mc.player.getCooldowns().isOnCooldown(Items.ENDER_PEARL.getDefaultInstance())) {
                if (this.findPearlHotbarSlot() != -1) {
                    InventoryActions.findItemAndThrow(Items.ENDER_PEARL);
                    this.lastThrowTime = System.currentTimeMillis();
                } else if (this.findPearlInventorySlot() != -1 && !InventoryActionManager.isBusy()) {
                    this.inventoryThrowState = InventoryThrowState.WAITING;
                    this.bypassTicks = 0;
                    mc.player.setSprinting(false);
                    return;
                }
            }
            this.rotationHoldUntil = System.currentTimeMillis() + 50L;
        } else {
            this.targetPearl = null;
            this.cachedLanding = null;
            this.cancelPendingThrow();
        }
    }

    private void processInventoryThrow() {
        mc.player.setSprinting(false);
        this.reaimForThrow();
        if (this.inventoryThrowState != InventoryThrowState.WAITING) {
            if (!InventoryActionManager.isBusy()) {
                this.inventoryThrowState = InventoryThrowState.NONE;
                this.rotationHoldUntil = System.currentTimeMillis() + 50L;
            }
        } else if (this.canFollowPearl(this.targetPearl) && this.canThrow() && this.cachedLanding != null) {
            this.bypassTicks++;
            Vec3 deltaMovement = mc.player.getDeltaMovement();
            boolean var2 = mc.player.onGround() && deltaMovement.x * deltaMovement.x + deltaMovement.z * deltaMovement.z < 4.0E-4;
            boolean var3 = this.applyThrowRotation(this.pendingYaw, this.pendingPitch);
            if (this.bypassTicks >= 2 && (this.bypassTicks >= 8 || var2 && var3)) {
                int pearlInventorySlot = this.findPearlInventorySlot();
                if (pearlInventorySlot != -1 && !InventoryActionManager.isBusy()) {
                    LocalPlayer player = mc.player;
                    InventoryActionManager.useFromSlot(pearlInventorySlot, () -> mc.player == player && 
                        player.getMainHandItem()
                        .is(Items.ENDER_PEARL) && 
                        !player.getCooldowns()
                        .isOnCooldown(player.getMainHandItem()));
                    if (!InventoryActionManager.isBusy()) {
                        this.finishThrowRotation();
                    } else {
                        this.lastThrowTime = System.currentTimeMillis();
                        this.inventoryThrowState = InventoryThrowState.SWAPPING;
                    }
                } else {
                    this.finishThrowRotation();
                }
            }
        } else {
            this.finishThrowRotation();
        }
    }

    @Subscribe
    public void onPlayerInput(KeyboardMovementEvent event) {
        if (mc.player != null && mc.level != null && !mc.player.isFallFlying()) {
            if (this.isEnabled() && this.inventoryThrowState != InventoryThrowState.NONE) {
                event.clearMovement(false, false);
            } else {
                if (this.check()) {
                    MovementCorrection.fixMovement(event, RotationManager.getFreeYaw());
                }
            }
        }
    }

    private SimulationResult simulateWithTicks(float var1, float var2, Vec3 vector) {
        Vec3 throwPos = this.getThrowPos(var1, var2);
        Vec3 throwMotion = this.getThrowMotion(var1, var2);
        for (int index = 0; index < 160; index++) {
            throwPos = throwPos.add(throwMotion);
            throwMotion = throwMotion.scale(0.99).add(0.0, -0.03, 0.0);
            if (throwPos.y <= 0.0) {
                return new SimulationResult(this.snapToBlockCenter(throwPos).distanceTo(vector), index + 1);
            }
            BlockPos pos = BlockPos.containing(throwPos);
            if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                return new SimulationResult(this.snapToBlockCenter(throwPos).distanceTo(vector), index + 1);
            }
        }
        return null;
    }

    private boolean canThrow() {
        return !mc.player.getCooldowns().isOnCooldown(Items.ENDER_PEARL.getDefaultInstance());
    }

    private void tryThrow() {
        if (System.currentTimeMillis() - this.lastThrowTime < THROW_COOLDOWN || !this.canThrow()) {
            return;
        }
        this.updateTargetPearl();
        if (this.cachedLanding == null || !this.canFollowPearl(this.targetPearl)) {
            return;
        }
        float[] rotation = this.calculateYawPitch(this.cachedLanding);
        if (rotation == null) {
            rotation = this.findAnyWorkingRotation(this.cachedLanding);
            if (rotation == null) {
                return;
            }
        }
        Vec3 simulatedLanding = this.simulateTrajectory(rotation[0], rotation[1]);
        if (simulatedLanding != null) {
            double landingError = this.cachedLanding.distanceTo(simulatedLanding);
            Vec3 eyePosition = mc.player.getEyePosition();
            double throwDistance = eyePosition.distanceTo(this.cachedLanding);
            boolean highLanding = this.cachedLanding.y - eyePosition.y > 5.0;
            double acceptableError = throwDistance > 60.0 ? 3.0 : 2.25;
            if (highLanding) {
                acceptableError = 4.5;
            }
            if (this.hasObstacleBetween(eyePosition, this.cachedLanding)) {
                acceptableError = highLanding ? 6.0 : 3.75;
            }
            if (landingError > acceptableError) {
                rotation = this.findAnyWorkingRotation(this.cachedLanding);
                if (rotation == null) {
                    return;
                }
            }
        }
        this.pendingYaw = rotation[0];
        this.pendingPitch = rotation[1];
        this.isThrowing = true;
        this.server = new Vec2(this.pendingYaw, this.pendingPitch);
        this.awaitingThrow = true;
        this.applyThrowRotation(this.pendingYaw, this.pendingPitch);
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.getPhase() != klodovka.klaifmvp.event.player.PlayerTickEvent.Phase.PRE) {
            return;
        }
        if (mc.player == null || mc.level == null || mc.player.isFallFlying()) {
            this.finishThrowRotation();
            return;
        }
        if (this.rotationHoldUntil > 0L && System.currentTimeMillis() >= this.rotationHoldUntil) {
            this.finishThrowRotation();
        }
        if (this.inventoryThrowState != InventoryThrowState.NONE) {
            this.processInventoryThrow();
        } else if (this.awaitingThrow) {
            this.processPendingThrow();
        } else {
            this.tryThrow();
        }
    }

    private void updateTargetPearl() {
        this.cleanupPearlTracking();
        long lastPearlScan = System.currentTimeMillis();
        if (lastPearlScan - this.lastPearlScan < 35L) {
            if (this.targetPearl != null && 
                this.targetPearl.isAlive() && 
                this.cachedLanding != null && 
                this.canFollowPearl(this.targetPearl)) {
                return;
            }
            if (lastPearlScan - this.lastPearlScan < 17L) {
                return;
            }
        }
        this.lastPearlScan = lastPearlScan;
        this.cachedLanding = null;
        this.targetPearl = this.findBestPearl();
        if (this.targetPearl != null && this.targetPearl.isAlive()) {
            this.cachedLanding = this.predictLanding(this.targetPearl);
            if (this.cachedLanding != null && !this.isValidLanding(this.cachedLanding)) {
                this.cachedLanding = null;
            }
        }
    }

    private Entity getPearlShooter(ThrownEnderpearl thrownEnderpearl) {
        Entity owner = thrownEnderpearl.getOwner();
        if (owner != null) {
            return owner;
        } else {
            Integer var3 = this.pearlOwnerById.get(thrownEnderpearl.getId());
            return var3 != null && mc.level != null ? mc.level.getEntity(var3) : null;
        }
    }

    private Vec3 getThrowPos(float var1, float var2) {
        float var3 = (float) Math.toRadians(var1);
        return new Vec3(mc.player.getX() - Mth.cos(var3) * 0.16, mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()) - 0.1, mc.player.getZ() - Mth.sin(var3) * 0.16);
    }

    private int findPearlHotbarSlot() {
        for (int index = 0; index < 9; index++) {
            if (mc.player.getInventory().getItem(index).is(Items.ENDER_PEARL)) {
                return index;
            }
        }
        return -1;
    }

    private Vec3 simulateTrajectory(float var1, float var2) {
        Vec3 throwPos = this.getThrowPos(var1, var2);
        Vec3 throwMotion = this.getThrowMotion(var1, var2);
        for (int index = 0; index < 160; index++) {
            throwPos = throwPos.add(throwMotion);
            throwMotion = throwMotion.scale(0.99).add(0.0, -0.03, 0.0);
            if (throwPos.y <= 0.0) {
                return this.snapToBlockCenter(throwPos);
            }
            BlockPos pos = BlockPos.containing(throwPos);
            if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                return this.snapToBlockCenter(throwPos);
            }
        }
        return null;
    }

    private float[] findAnyWorkingRotation(Vec3 vector) {
        Vec3 eyePosition = mc.player.getEyePosition();
        double var3 = vector.x - eyePosition.x;
        double var5 = vector.z - eyePosition.z;
        float var7 = (float) Math.toDegrees(Math.atan2(var5, var3)) - 90.0F;
        double var8 = eyePosition.distanceTo(vector);
        double var10 = vector.y - eyePosition.y;
        boolean var12 = var10 > 5.0;
        float var13 = var12 ? 89.0F : 85.0F;
        float var14 = var8 > 60.0 ? -70.0F : -50.0F;
        if (var12) {
            var14 = -85.0F;
        }
        float var15 = var8 > 60.0 ? 1.2F : 1.5F;
        if (var12) {
            var15 = 1.0F;
        }
        float var16 = var8 > 60.0 ? 30.0F : 20.0F;
        if (var12) {
            var16 = 40.0F;
        }
        float var17 = var8 > 60.0 ? 3.0F : 2.5F;
        if (var12) {
            var17 = 2.0F;
        }
        double var18 = var8 > 60.0 ? 3.0 : 2.25;
        if (var12) {
            var18 = 4.5;
        }
        for (float var20 = var13; var20 >= var14; var20 -= var15) {
            Vec3 vector2 = this.simulateTrajectory(var7, var20);
            if (vector2 != null && vector.distanceTo(vector2) <= var18) {
                return new float[] { var7, Mth.clamp(var20, -90.0F, 90.0F) };
            }
        }
        for (float var26 = -var16; var26 <= var16; var26 += var17) {
            if (var26 != 0.0F) {
                float var29 = var7 + var26;
                for (float var22 = var13; var22 >= var14; var22 -= var15) {
                    Vec3 vector3 = this.simulateTrajectory(var29, var22);
                    if (vector3 != null && vector.distanceTo(vector3) <= var18) {
                        return new float[] { var29, Mth.clamp(var22, -90.0F, 90.0F) };
                    }
                }
            }
        }
        if (var12) {
            for (float var27 = 89.0F; var27 >= 75.0F; var27--) {
                for (float var30 = -var16; var30 <= var16; var30 += var17) {
                    float var32 = var7 + var30;
                    Vec3 vector4 = this.simulateTrajectory(var32, var27);
                    if (vector4 != null && vector.distanceTo(vector4) <= var18 * 1.5) {
                        return new float[] { var32, Mth.clamp(var27, -90.0F, 90.0F) };
                    }
                }
            }
        }
        for (float var28 = var13; var28 >= 70.0F; var28 -= 2.0F) {
            for (float var31 = -var16; var31 <= var16; var31 += var17 * 2.0F) {
                float var33 = var7 + var31;
                Vec3 vector5 = this.simulateTrajectory(var33, var28);
                double var24 = var12 ? 6.0 : 3.75;
                if (vector5 != null && vector.distanceTo(vector5) <= var24) {
                    return new float[] { var33, Mth.clamp(var28, -90.0F, 90.0F) };
                }
            }
        }
        return null;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.finishThrowRotation();
        this.targetPearl = null;
        this.cachedLanding = null;
        this.rememberedTarget = null;
        this.rememberedTargetTime = 0L;
        this.pearlOwnerById.clear();
    }

    @Override
    public void onDisable() {
        this.finishThrowRotation();
        this.targetPearl = null;
        this.cachedLanding = null;
        this.rememberedTarget = null;
        this.rememberedTargetTime = 0L;
        this.rotationWaitTicks = 0;
        this.pearlOwnerById.clear();
        super.onDisable();
    }

    private Vec3 predictLanding(ThrownEnderpearl thrownEnderpearl) {
        Vec3 vector = thrownEnderpearl.position();
        Vec3 deltaMovement = thrownEnderpearl.getDeltaMovement();
        for (int index = 0; index < 160; index++) {
            Vec3 vector2 = vector.add(deltaMovement);
            deltaMovement = deltaMovement.scale(0.99).add(0.0, -0.03, 0.0);
            if (vector2.y <= 0.0) {
                return this.snapToBlockCenter(vector2);
            }
            BlockPos pos = BlockPos.containing(vector2);
            if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                return this.snapToBlockCenter(vector2);
            }
            vector = vector2;
        }
        return null;
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (!this.isEnabled() || event.getPhase() != klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE || mc.level == null) {
            return;
        }
        if (event.getPacket() instanceof ClientboundAddEntityPacket packet && packet.getType() == EntityTypes.ENDER_PEARL) {
            int ownerId = packet.getData();
            if (ownerId != 0) {
                this.pearlOwnerById.put(packet.getId(), ownerId);
            } else {
                this.pearlOwnerById.remove(packet.getId());
            }
        }
    }

    private Vec3 getThrowMotion(float var1, float var2) {
        float var3 = (float) Math.toRadians(var1);
        float var4 = (float) Math.toRadians(var2);
        double var5 = -Mth.sin(var3) * Mth.cos(var4) * 1.5;
        double var7 = -Mth.sin(var4) * 1.5;
        double var9 = Mth.cos(var3) * Mth.cos(var4) * 1.5;
        var7 += mc.player.getDeltaMovement().y;
        return new Vec3(var5, var7, var9);
    }

    private Vec3 snapToBlockCenter(Vec3 vector) {
        return new Vec3(Mth.floor(vector.x) + 0.5, Mth.floor(vector.y), Mth.floor(vector.z) + 0.5);
    }

    private boolean isSameEntity(Entity entity, Entity entity2) {
        return entity != null && 
            entity2 != null ? entity == entity2 || 
            entity.getId() == entity2.getId() || 
            entity.getUUID()
            .equals(entity2.getUUID()) : false;
    }

    private boolean canFollowPearl(ThrownEnderpearl thrownEnderpearl) {
        return thrownEnderpearl != null && this.isAllowedShooter(this.getPearlShooter(thrownEnderpearl));
    }

    private void reaimForThrow() {
        if (this.cachedLanding != null) {
            float[] values = this.calculateYawPitch(this.cachedLanding);
            if (values == null) {
                values = this.findAnyWorkingRotation(this.cachedLanding);
            }
            if (values != null) {
                this.pendingYaw = values[0];
                this.pendingPitch = values[1];
                this.server = new Vec2(this.pendingYaw, this.pendingPitch);
            }
        }
        this.applyThrowRotation(this.pendingYaw, this.pendingPitch);
    }

    public boolean isManagingRotation() {
        return !this.isEnabled() ? false : this.awaitingThrow || 
            this.inventoryThrowState != InventoryThrowState.NONE || 
            this.isThrowing || 
            this.rotationHoldUntil > 0L && 
            System.currentTimeMillis() < this.rotationHoldUntil;
    }

    private boolean applyThrowRotation(float var1, float var2) {
        float var3 = Mth.clamp(var2, -90.0F, 90.0F);
        RotationManager.setRotation(var1, var3);
        float var4 = Math.abs(Mth.wrapDegrees(mc.player.getYRot() - var1));
        float var5 = Math.abs(mc.player.getXRot() - var3);
        return Math.hypot(var4, var5) <= 4.0;
    }

    private LivingEntity resolveAuraTarget() {
        long rememberedTargetTime;
        LivingEntity entity;
        label38: {
            rememberedTargetTime = System.currentTimeMillis();
            AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
            if (enabled != null) {
                LivingEntity target = enabled.getTarget();
                if (target instanceof LivingEntity) {
                    entity = target;
                    break label38;
                }
            }
            entity = null;
        }
        LivingEntity rememberedTarget = entity;
        if (rememberedTarget != null && rememberedTarget.isAlive() && !rememberedTarget.isRemoved()) {
            this.rememberedTarget = rememberedTarget;
            this.rememberedTargetTime = rememberedTargetTime;
            return rememberedTarget;
        } else {
            if (this.rememberedTarget != null) {
                if (!this.rememberedTarget.isAlive() || this.rememberedTarget.isRemoved()) {
                    this.rememberedTarget = null;
                    this.rememberedTargetTime = 0L;
                    return null;
                }
                if (rememberedTargetTime - this.rememberedTargetTime < 10000L) {
                    return (LivingEntity) this.rememberedTarget;
                }
                this.rememberedTarget = null;
                this.rememberedTargetTime = 0L;
            }
            return null;
        }
    }

    private boolean hasObstacleBetween(Vec3 vector, Vec3 vector2) {
        Vec3 vector3 = vector2.subtract(vector);
        double var4 = vector3.length();
        Vec3 vector4 = vector3.normalize();
        int var7 = (int) (var4 / 0.5) + 1;
        for (int index = 1; index < var7; index++) {
            Vec3 vector5 = vector.add(vector4.scale(index * 0.5));
            BlockPos pos = BlockPos.containing(vector5);
            if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private int findPearlInventorySlot() {
        return InventoryClicks.findInventorySlot(mc.player, stack -> stack.is(Items.ENDER_PEARL));
    }

    private boolean isValidLanding(Vec3 vector) {
        BlockPos pos = BlockPos.containing(vector);
        for (int index = 1; index <= 4; index++) {
            if (!mc.level.getBlockState(pos.below(index)).getCollisionShape(mc.level, pos.below(index)).isEmpty()) {
                return true;
            }
        }
        return vector.y <= 1.0;
    }

    static enum InventoryThrowState {

        NONE, WAITING, SWAPPING
    }

    static final class SimulationResult {

        final int ticks;

        final double error;

        SimulationResult(double error, int ticks) {
            this.error = error;
            this.ticks = ticks;
        }
    }
}
