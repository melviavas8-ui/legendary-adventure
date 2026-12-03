package klodovka.klaifmvp.inventory;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;

public final class InventoryClickCoordinator {

    private final InventoryClickBatch batch;

    private final Map<Packet<?>, Session> authorized = Collections.synchronizedMap(new IdentityHashMap<>());

    private Session activeSession;

    private boolean clientClosePending;

    public static final InventoryClickCoordinator INSTANCE = new InventoryClickCoordinator();

    private static final ThreadLocal<Scope> SCOPE = new ThreadLocal<>();

    @Subscribe(priority = -10000)
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.player != null && client.level != null && client.player.connection != null) {
            this.flush(client);
        } else {
            this.reset();
        }
    }

    private InventoryClickCoordinator() {
        this.batch = new InventoryClickBatch();
    }

    private void mark(Session activeSession, int container) {
        if (this.activeSession == null || !this.activeSession.equals(activeSession)) {
            this.activeSession = activeSession;
        }
        this.batch.changed(this.activeSession, container);
    }

    public static boolean isAuthorizedClientSwap(Packet<?> packet) {
        return packet != null && INSTANCE.authorized.containsKey(packet);
    }

    private void flush(Minecraft client) {
        if (this.activeSession != null) {
            if (!this.matches(this.activeSession, client)) {
                this.reset();
            } else {
                boolean var2 = client.gui.screen() instanceof InventoryScreen || client.gui.screen() instanceof CreativeModeInventoryScreen;
                if (this.batch.take(
                    this.activeSession, 
                    client.player.inventoryMenu.containerId, 
                    client.player.containerMenu == client.player.inventoryMenu, 
                    client.player.inventoryMenu.getCarried()
                    .isEmpty(), 
                    InventoryActionManager.isBusy() || 
                    GuiMoveModule.isClickPipelineBusy(), 
                    var2)) {
                    this.clientClosePending = true;
                    try {
                        client.player.connection.send(new ServerboundContainerClosePacket(client.player.inventoryMenu.containerId));
                    } finally {
                        this.clientClosePending = false;
                    }
                }
            }
        }
    }

    public static void requestClose() {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            client.execute(InventoryClickCoordinator::requestClose);
        } else if (client.player != null && client.level != null && client.player.connection != null) {
            INSTANCE.mark(INSTANCE.session(client), client.player.inventoryMenu.containerId);
            INSTANCE.clientClosePending = true;
        }
    }

    // $VF: Removed empty exception range
    private static void scopedClick(
        MultiPlayerGameMode multiPlayerGameMode, 
        int var1, 
        int var2, 
        int var3, 
        ContainerInput containerInput, 
        Player player, 
        boolean var6) {
        Scope scope = SCOPE.get();
        SCOPE.set(new Scope(var6 || scope != null && scope.pickup()));
        try {
            multiPlayerGameMode.handleContainerInput(var1, var2, var3, containerInput, player);
        } finally {
            if (scope == null) {
                SCOPE.remove();
            } else {
                SCOPE.set(scope);
            }
        }
    }

    @Subscribe(priority = 10000)
    public void captureClick(PacketSendEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && 
            client.level != null && 
            client.player.connection != null && 
            client.player.connection.getConnection() == event.getConnection()) {
            Packet packet = event.getPacket();
            if (event.getPhase() == Phase.PRE && packet instanceof ServerboundContainerClickPacket serverboundContainerClickPacket) {
                Scope scope = SCOPE.get();
                if (scope != null && 
                    serverboundContainerClickPacket.containerId() == client.player.inventoryMenu.containerId && 
                    serverboundContainerClickPacket.slotNum() >= 5 && 
                    (serverboundContainerClickPacket.containerInput() == ContainerInput.SWAP || 
                    scope.pickup() && 
                    serverboundContainerClickPacket.containerInput() == ContainerInput.PICKUP)) {
                    if (this.authorized.size() > 512) {
                        this.authorized.clear();
                    }
                    this.authorized.put(packet, this.session(client));
                }
            }
        }
    }

    @Subscribe(priority = -10000)
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.POST) {
            Minecraft client = Minecraft.getInstance();
            if (!client.isSameThread()) {
                client.execute(() -> this.onPacketSend(event));
            } else if (client.player != null && 
                client.level != null && 
                client.player.connection != null && 
                client.player.connection.getConnection() == event.getConnection()) {
                Packet packet = event.getPacket();
                if (packet instanceof ServerboundContainerClickPacket serverboundContainerClickPacket) {
                    Session session = this.authorized.remove(packet);
                    if (session != null && this.matches(session, client)) {
                        this.mark(session, serverboundContainerClickPacket.containerId());
                    }
                } else {
                    if (packet instanceof ServerboundContainerClosePacket serverboundContainerClosePacket) {
                        this.batch.closed(this.activeSession, serverboundContainerClosePacket.getContainerId());
                        this.clientClosePending = false;
                    } else if (packet instanceof ServerboundClientTickEndPacket) {
                        this.flush(client);
                    }
                }
            }
        }
    }

    public static void click(
        MultiPlayerGameMode multiPlayerGameMode, 
        int var1, 
        int var2, 
        int var3, 
        ContainerInput containerInput, 
        Player player) {
        scopedClick(multiPlayerGameMode, var1, var2, var3, containerInput, player, false);
    }

    private boolean matches(Session session, Minecraft client) {
        return session.player() == client.player && session.level() == client.level && session.connection() == client.player.connection;
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.reset();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    public static boolean hasPendingClientClose() {
        return INSTANCE.clientClosePending;
    }

    private void reset() {
        this.batch.reset();
        this.authorized.clear();
        this.activeSession = null;
        this.clientClosePending = false;
    }

    private Session session(Minecraft client) {
        return new Session(client.player, client.level, client.player.connection);
    }

    public static void pickup(
        MultiPlayerGameMode multiPlayerGameMode, 
        int var1, 
        int var2, 
        int var3, 
        ContainerInput containerInput, 
        Player player) {
        scopedClick(multiPlayerGameMode, var1, var2, var3, containerInput, player, true);
    }

    record Scope(boolean pickup) {
    }

    record Session(Object player, Object level, Object connection) {
    }
}
