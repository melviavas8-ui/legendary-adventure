package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.PlayerMotionEvent;
import klodovka.klaifmvp.mixin.LivingEntityPhysicsAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.rotation.SentMovementState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

public final class NoFallModule extends Module implements MinecraftAccess {

    private boolean receivedCorrection;

    private boolean receivedVelocity;

    private double previousFallDistance;

    private static final double COLLIDING_ENTITY_Y_OFFSET = Double.longBitsToDouble(4598175219545276416L);

    private boolean forceJump;

    private int suppressedTickEndBudget;

    private LocalPlayer player;

    private static final double MIN_LANDING_DROP = Double.longBitsToDouble(4587366580439587226L);

    private ClientLevel world;

    private static final double ENTITY_SCAN_MARGIN = Double.longBitsToDouble(4617878467915022336L);

    private static final String MODULE_NAME = "NoFall";

    private boolean sentMovementThisTick;

    private int ticksAfterCorrection;

    private int recoveryTicks = -1;

    private void resetRecovery() {
        this.recoveryTicks = -1;
        this.ticksAfterCorrection = 0;
        this.receivedCorrection = false;
        this.receivedVelocity = false;
    }

    private boolean refreshPlayerAndWorld() {
        if (this.player != mc.player || this.world != mc.level) {
            this.resetState();
            this.player = mc.player;
            this.world = mc.level;
        }
        if (this.player == null || this.world == null) {
            return false;
        } else if (this.player.isAlive() && this.player.connection.getConnection().isConnected()) {
            return true;
        } else {
            this.resetState();
            return false;
        }
    }

    private void beginRecovery() {
        this.resetRecovery();
        this.recoveryTicks = 0;
    }

    @Subscribe(priority = -200)
    public void onMovementPacket(PlayerMotionEvent event) {
        if (!event.isCancelled() && this.refreshPlayerAndWorld()) {
            if (this.isRecovering()) {
                event.cancel();
            } else if (this.shouldProtectLanding()) {
                event.cancel();
                boolean hasNearbyCollisionEntity = this.hasNearbyCollisionEntity();
                ServerboundMovePlayerPacket groundedMovementPacket = this.createGroundedMovementPacket(this.player.getY() + (hasNearbyCollisionEntity ? COLLIDING_ENTITY_Y_OFFSET : 0.0));
                if (!hasNearbyCollisionEntity) {
                    this.suppressedTickEndBudget = Math.min(4, this.suppressedTickEndBudget + 1);
                }
                this.beginRecovery();
                if (!hasNearbyCollisionEntity) {
                    this.player.connection.send(new StatusOnly(true, this.player.horizontalCollision));
                    this.player.connection.send(ServerboundClientTickEndPacket.INSTANCE);
                }
                this.player.connection.send(groundedMovementPacket);
            }
        }
    }

    @Subscribe(priority = 200)
    public void onTick(GameTickEvent event) {
        if (this.refreshPlayerAndWorld()) {
            this.forceJump = false;
            if (this.isRecovering()) {
                ((LivingEntityPhysicsAccessor) this.player).setNoJumpDelay(0);
                if (this.receivedCorrection && (this.receivedVelocity || ++this.ticksAfterCorrection > 2)) {
                    this.forceJump = this.player.onGround();
                    this.resetRecovery();
                    this.previousFallDistance = this.player.fallDistance;
                    return;
                }
                if (++this.recoveryTicks > 12) {
                    this.resetRecovery();
                }
            }
            this.previousFallDistance = this.player.fallDistance;
        }
    }

    private boolean hasNearbyCollisionEntity() {
        return !this.world.getEntities(this.player, this.player.getBoundingBox()
            .inflate(ENTITY_SCAN_MARGIN), entity -> entity instanceof AbstractBoat || 
            entity instanceof Shulker || 
            entity instanceof HappyGhast)
            .isEmpty();
    }

    @Subscribe
    public void onContextReset(WorldLeaveEvent event) {
        this.resetState();
    }

    public static boolean shouldBlockJump(LocalPlayer player) {
        NoFallModule enabled = ModuleManager.INSTANCE.getEnabled(NoFallModule.class);
        return enabled != null && enabled.player == player && enabled.world == mc.level && enabled.isRecovering();
    }

    private boolean isRecovering() {
        return this.recoveryTicks >= 0;
    }

    @Subscribe(priority = -200)
    public void onInputUpdate(KeyboardMovementEvent event) {
        if (this.refreshPlayerAndWorld() && this.forceJump) {
            event.setJump(true);
        }
    }

    private boolean shouldProtectLanding() {
        return this.player.onGround() && 
            !this.player.isPassenger() && 
            !this.player.isFallFlying() && 
            !this.player.isInWater() && 
            !this.player.isInLava() && 
            !this.player.getAbilities().flying && 
            !this.player.getAbilities().invulnerable && 
            this.previousFallDistance > this.player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) && 
            this.player.yo - this.player.getY() > MIN_LANDING_DROP;
    }

    @Subscribe
    public void onOutgoingPacket(PacketSendEvent event) {
        if (event.getPacket() instanceof ServerboundMovePlayerPacket) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST && 
                this.refreshPlayerAndWorld() && 
                event.getConnection() == this.player.connection.getConnection()) {
                this.sentMovementThisTick = true;
            }
        } else if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE && 
            event.getConnection()
            .isConnected() && 
            this.refreshPlayerAndWorld() && 
            event.getConnection() == this.player.connection.getConnection() && 
            event.getPacket() instanceof ServerboundClientTickEndPacket) {
            if (!this.sentMovementThisTick && this.suppressedTickEndBudget > 0) {
                this.suppressedTickEndBudget--;
                event.cancel();
            }
            this.sentMovementThisTick = false;
        }
    }

    private ServerboundMovePlayerPacket createGroundedMovementPacket(double var1) {
        float yRot = this.player.getYRot();
        float xRot = this.player.getXRot();
        SentMovementState sentMovementState = SentMovementState.forConnection(this.player.connection.getConnection());
        boolean var6 = !sentMovementState.rotationKnown() || yRot != sentMovementState.yaw() || xRot != sentMovementState.pitch();
        return (ServerboundMovePlayerPacket) (var6 ? new PosRot(
            this.player.getX(), 
            var1, 
            this.player.getZ(), 
            yRot, 
            xRot, 
            true, 
            this.player.horizontalCollision) : new Pos(
            this.player.getX(), 
            var1, 
            this.player.getZ(), 
            true, 
            this.player.horizontalCollision));
    }

    @Override
    public void onDisable() {
        this.resetState();
    }

    public NoFallModule() {
        super("NoFall", "Landing protection with correction recovery", ModuleCategory.MISC, -1);
        SentMovementState.initialize();
    }

    @Subscribe
    public void onIncomingPacket(PacketReceiveEvent event) {
        if (!mc.isSameThread()) {
            mc.execute(() -> this.onIncomingPacket(event));
        } else if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE) {
            if (mc.getConnection() != null && event.getConnection() == mc.getConnection().getConnection()) {
                if (this.refreshPlayerAndWorld()) {
                    if (event.getPacket() instanceof ClientboundPlayerPositionPacket && this.isRecovering()) {
                        this.receivedCorrection = true;
                        this.receivedVelocity = false;
                    } else if (event.getPacket() instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket && 
                        this.receivedCorrection && 
                        clientboundSetEntityMotionPacket.id() == this.player.getId()) {
                        this.receivedVelocity = true;
                    }
                }
            }
        }
    }

    @Subscribe
    public void onClientReset(DisconnectEvent event) {
        this.resetState();
    }

    private void resetState() {
        this.resetRecovery();
        this.previousFallDistance = 0.0;
        this.forceJump = false;
        this.suppressedTickEndBudget = 0;
        this.sentMovementThisTick = false;
        this.player = null;
        this.world = null;
    }

    @Override
    public void onEnable() {
        this.resetState();
    }
}
