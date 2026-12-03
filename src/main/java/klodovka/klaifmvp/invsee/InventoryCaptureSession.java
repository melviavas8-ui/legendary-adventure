package klodovka.klaifmvp.invsee;

import java.io.IOException;
import klodovka.klaifmvp.invsee.InventoryRelayProtocol.Peer;
import klodovka.klaifmvp.invsee.InventoryRelayProtocol.Server;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class InventoryCaptureSession implements AutoCloseable {

    private long deadline;

    private boolean dirty;

    private byte[] lastFrame;

    private static InventoryCaptureSession active;

    private AbstractContainerMenu captured;

    private boolean closed;

    private final Server server = new Server(var1 -> Minecraft.getInstance().execute(() -> this.accept(var1)));

    private long lastSent;

    private Peer peer;

    private AbstractContainerMenu before;

    private long lastCaptured;

    public static void contentReceived(int var0) {
        InventoryCaptureSession inventoryCaptureSession = active;
        if (inventoryCaptureSession != null && inventoryCaptureSession.peer != null) {
            Minecraft client = Minecraft.getInstance();
            if (inventoryCaptureSession.captured == null || 
                client.player == null || 
                inventoryCaptureSession.captured == client.player.containerMenu) {
                if (client.player != null && 
                    client.player.containerMenu != inventoryCaptureSession.before && 
                    client.player.containerMenu.containerId == var0) {
                    inventoryCaptureSession.captured = client.player.containerMenu;
                    inventoryCaptureSession.dirty = true;
                }
            }
        }
    }

    private void accept(Peer peer) {
        if (!this.closed && peer.isOpen()) {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.getConnection() == null) {
                peer.send(InventoryFrame.status(1, "Отправитель не подключён к серверу."));
            } else if (this.peer != null && this.peer.isOpen()) {
                peer.send(InventoryFrame.status(1, "Отправитель уже обслуживает другой запрос."));
            } else {
                this.peer = peer;
                this.before = client.player.containerMenu;
                this.captured = null;
                this.lastFrame = null;
                this.dirty = false;
                this.deadline = System.nanoTime() + 10000000000L;
                this.lastSent = 0L;
                this.lastCaptured = 0L;
                peer.onClose(() -> client.execute(() -> {
                    if (this.peer == peer) {
                        this.peer = null;
                        this.captured = null;
                        this.before = null;
                        this.lastFrame = null;
                    }
                }));
                client.getConnection().sendCommand("invsee " + peer.nickname);
            }
        } else {
            peer.close();
        }
    }

    @Override
    public void close() {
        this.closed = true;
        if (active == this) {
            active = null;
        }
        this.server.close();
        this.peer = null;
        this.captured = null;
        this.before = null;
        this.lastFrame = null;
    }

    public void tick() {
        if (this.peer != null && this.peer.isOpen()) {
            Minecraft client = Minecraft.getInstance();
            long lastCaptured = System.nanoTime();
            if (client.player == null || client.level == null) {
                this.fail("Отправитель отключился от сервера.");
            } else if (this.captured == null) {
                if (lastCaptured > this.deadline) {
                    this.fail("Сервер не открыл /invsee. Проверьте право на команду у отправителя.");
                }
            } else if (client.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
                abstractContainerScreen.getMenu() == this.captured && 
                client.player.containerMenu == this.captured) {
                try {
                    if (this.dirty && lastCaptured - this.lastCaptured >= 50000000L || lastCaptured - this.lastCaptured >= 1000000000L) {
                        this.lastFrame = InventoryFrame.capture(abstractContainerScreen);
                        this.dirty = false;
                        this.lastCaptured = lastCaptured;
                    }
                    if (this.lastFrame != null && (this.lastSent == 0L || lastCaptured - this.lastSent >= 100000000L)) {
                        this.peer.send(this.lastFrame);
                        this.lastSent = lastCaptured;
                    }
                } catch (Exception failure) {
                    this.fail("Не удалось передать инвентарь: " + failure.getMessage());
                }
            } else {
                this.peer.send(InventoryFrame.status(2, "Отправитель закрыл инвентарь."));
                this.peer = null;
                this.captured = null;
            }
        }
    }

    public static void slotReceived(int var0) {
        InventoryCaptureSession inventoryCaptureSession = active;
        if (inventoryCaptureSession != null && 
            inventoryCaptureSession.captured != null && 
            inventoryCaptureSession.captured.containerId == var0) {
            inventoryCaptureSession.dirty = true;
        }
    }

    public InventoryCaptureSession() throws IOException {
        active = this;
    }

    private void fail(String var1) {
        if (this.peer != null) {
            this.peer.send(InventoryFrame.status(1, var1));
        }
        this.peer = null;
        this.captured = null;
        this.before = null;
        this.lastFrame = null;
    }
}
