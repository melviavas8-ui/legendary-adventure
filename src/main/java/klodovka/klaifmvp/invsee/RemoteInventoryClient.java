package klodovka.klaifmvp.invsee;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.invsee.InventoryRelayProtocol.Client;
import net.minecraft.client.Minecraft;

public final class RemoteInventoryClient implements AutoCloseable {

    private Client client;

    private RemoteInventoryScreen screen;

    private AtomicReference<byte[]> latest = new AtomicReference<>();

    private volatile long generation;

    public void tick() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.getConnection() == null) {
            this.close();
        }
    }

    public void request(String var1) {
        this.close();
        long var2 = ++this.generation;
        AtomicReference latest = new AtomicReference();
        this.latest = latest;
        Minecraft client = Minecraft.getInstance();
        ChatMessages.info("Запрашиваю /invsee " + var1 + " у отправителя…");
        this.client = new Client(var1, bytes -> {
            if (var2 == this.generation) {
                if (latest.getAndSet(bytes) == null) {
                    client.execute(() -> this.drain(var2, latest));
                }
            }
        }, var4x -> client.execute(() -> {
            if (var2 == this.generation) {
                ChatMessages.error(var4x);
                this.close();
            }
        }));
    }

    @Override
    public void close() {
        this.generation++;
        this.latest.set(null);
        if (this.client != null) {
            this.client.close();
            this.client = null;
        }
        RemoteInventoryScreen remoteInventoryScreen = this.screen;
        this.screen = null;
        Minecraft client = Minecraft.getInstance();
        if (remoteInventoryScreen != null && client.gui.screen() == remoteInventoryScreen) {
            client.gui.setScreen(null);
        }
    }

    private void drain(long var1, AtomicReference<byte[]> atomicReference) {
        byte[] andSet = (byte[]) atomicReference.getAndSet(null);
        if (var1 == this.generation && andSet != null) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.level != null) {
                try {
                    try (DataInputStream dataInputStream = new DataInputStream(new ByteArrayInputStream(andSet))) {
                        int unsignedByte = dataInputStream.readUnsignedByte();
                        if (unsignedByte != 1 && unsignedByte != 2) {
                            if (unsignedByte != 0) {
                                throw new IOException("Неизвестный тип сообщения");
                            }
                            InventoryFrame inventoryFrame = InventoryFrame.decode(dataInputStream);
                            if (this.screen != null && this.screen.matches(inventoryFrame)) {
                                this.screen.apply(inventoryFrame);
                                return;
                            }
                            this.screen = new RemoteInventoryScreen(this, inventoryFrame);
                            client.gui.setScreen(this.screen);
                            return;
                        }
                        String uTF = dataInputStream.readUTF();
                        if (unsignedByte == 1) {
                            ChatMessages.error(uTF);
                        } else {
                            ChatMessages.info(uTF);
                        }
                        this.close();
                    }
                } catch (Exception failure) {
                    ChatMessages.error("Не удалось открыть копию инвентаря: " + failure.getMessage());
                    this.close();
                }
            } else {
                this.close();
            }
        }
    }

    void screenClosed(RemoteInventoryScreen remoteInventoryScreen) {
        if (this.screen == remoteInventoryScreen) {
            this.close();
        }
    }
}
