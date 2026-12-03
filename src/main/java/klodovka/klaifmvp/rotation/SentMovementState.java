package klodovka.klaifmvp.rotation;

import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.phys.Vec3;

public final class SentMovementState {

    private float pitch;

    private boolean rotationSeen;

    private int selectedSlot = -1;

    private boolean rotationKnown;

    private long positionSequence;

    private boolean positionSeen;

    private static final SentMovementState INSTANCE = new SentMovementState();

    private static boolean initialized;

    private Connection connection;

    private Vec3 position;

    private float yaw;

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clear();
    }

    public int selectedSlot() {
        return this.selectedSlot;
    }

    private void clear() {
        this.connection = null;
        this.rotationKnown = false;
        this.rotationSeen = this.positionSeen = false;
        this.yaw = this.pitch = 0.0F;
        this.selectedSlot = -1;
        this.position = null;
        this.positionSequence = 0L;
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.clear();
    }

    public static SentMovementState forConnection(Connection connection) {
        if (INSTANCE.connection != connection) {
            INSTANCE.clear();
            INSTANCE.connection = connection;
        }
        return INSTANCE;
    }

    public float pitch() {
        return this.pitch;
    }

    public Vec3 position() {
        return this.position;
    }

    public boolean lastPositionMatches(Vec3 vector) {
        return this.position != null && this.position.distanceToSqr(vector) <= 1.0E-6;
    }

    public float yaw() {
        return this.yaw;
    }

    public long positionSequence() {
        return this.positionSequence;
    }

    public void initializeUnseen(Vec3 position, float yaw, float pitch) {
        if (!this.positionSeen && Double.isFinite(position.x) && Double.isFinite(position.y) && Double.isFinite(position.z)) {
            this.positionSeen = true;
            this.position = position;
        }
        if (!this.rotationSeen && Float.isFinite(yaw) && Float.isFinite(pitch)) {
            this.rotationSeen = true;
            this.rotationKnown = true;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    public boolean rotationKnown() {
        return this.rotationKnown;
    }

    public static void recordSent(Connection connection, Packet<?> packet) {
        if (initialized && (packet instanceof ServerboundMovePlayerPacket || packet instanceof ServerboundSetCarriedItemPacket)) {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.getConnection() != null && connection == client.getConnection().getConnection()) {
                if (!client.isSameThread()) {
                    client.execute(() -> recordSent(connection, packet));
                } else {
                    SentMovementState sentMovementState = forConnection(connection);
                    if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
                        if (serverboundMovePlayerPacket.hasRotation()) {
                            sentMovementState.rotationSeen = true;
                            sentMovementState.yaw = serverboundMovePlayerPacket.getYRot(0.0F);
                            sentMovementState.pitch = serverboundMovePlayerPacket.getXRot(0.0F);
                            sentMovementState.rotationKnown = Float.isFinite(sentMovementState.yaw) && 
                                Float.isFinite(sentMovementState.pitch);
                        }
                        if (serverboundMovePlayerPacket.hasPosition()) {
                            sentMovementState.positionSeen = true;
                            sentMovementState.position = new Vec3(serverboundMovePlayerPacket.getX(0.0), serverboundMovePlayerPacket.getY(0.0), serverboundMovePlayerPacket.getZ(0.0));
                            if (!Double.isFinite(sentMovementState.position.x) || 
                                !Double.isFinite(sentMovementState.position.y) || 
                                !Double.isFinite(sentMovementState.position.z)) {
                                sentMovementState.position = null;
                            }
                            sentMovementState.positionSequence++;
                        }
                    } else if (packet instanceof ServerboundSetCarriedItemPacket serverboundSetCarriedItemPacket) {
                        sentMovementState.selectedSlot = serverboundSetCarriedItemPacket.getSlot();
                    }
                }
            }
        }
    }

    public static synchronized void initialize() {
        if (!initialized) {
            initialized = true;
            EventBus.subscribe(INSTANCE);
        }
    }
}
