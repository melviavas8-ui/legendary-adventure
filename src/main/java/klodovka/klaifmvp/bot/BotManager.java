package klodovka.klaifmvp.bot;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.combat.MovementHistory;
import klodovka.klaifmvp.combat.SentSprintState;
import klodovka.klaifmvp.combat.ServerTickClock;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.lifecycle.ResourceTransition;
import klodovka.klaifmvp.mixin.LocalPlayerSprintAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.player.AutoFishModule;
import klodovka.klaifmvp.module.impl.pve.HelloweenFarmModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BotManager {

    private volatile BotSession controlled;

    private boolean passive;

    private final List<BotSession> sessions = new CopyOnWriteArrayList<>();

    private boolean autoControl;

    private final ThreadLocal<BotSession> context = new ThreadLocal<>();

    public static final boolean ENABLED = false;

    private Module controlledTask;

    private boolean abortVanillaTick;

    public static final BotManager INSTANCE = new BotManager();

    private int rendererWarmupTicks;

    private volatile Snapshot primary;

    private CameraType cameraType;

    private static final Logger LOGGER = LoggerFactory.getLogger("DaamkyBots");

    private boolean ticking;

    private boolean pendingDisconnect;

    public void toggleTask(Class<? extends Module> type) {
        if (this.controlled != null) {
            Module feature = ModuleManager.INSTANCE.getFeature(type);
            if (feature != null) {
                if (this.controlledTask == feature) {
                    feature.setEnabled(false);
                    this.controlledTask = null;
                } else {
                    this.disableControlledTask();
                    feature.setEnabled(true);
                    this.controlledTask = feature.isEnabled() ? feature : null;
                }
            }
        }
    }

    public void mainPacket(Packet<?> packet, PacketListener packetListener, Runnable runnable) {
        Minecraft client = Minecraft.getInstance();
        if (this.primary == null || 
            !(this.primary.player != null && 
            packetListener instanceof ClientPacketListener clientPacketListener) || 
            clientPacketListener != this.primary.player.connection) {
            runnable.run();
        } else if (this.controlled != null && packet instanceof ClientboundResourcePackPushPacket clientboundResourcePackPushPacket) {
            this.primary.player.connection.getConnection()
                .send(new ServerboundResourcePackPacket(clientboundResourcePackPushPacket.id(), Action.ACCEPTED));
            this.primary.player.connection.getConnection()
                .send(new ServerboundResourcePackPacket(clientboundResourcePackPushPacket.id(), Action.SUCCESSFULLY_LOADED));
        } else if (this.controlled == null || !isWorldMutationPacket(packet)) {
            if (!ResourceTransition.INSTANCE.isTransitioning()) {
                Snapshot snapshot = Snapshot.capture(client);
                this.primary.restore(client);
                boolean passive = this.passive;
                this.passive = true;
                try {
                    runnable.run();
                } catch (RuntimeException failure) {
                    LoggerFactory.getLogger(this.getClass()).warn("Skipped primary packet while bot is displayed", failure);
                } finally {
                    this.primary = Snapshot.capture(client);
                    this.passive = passive;
                    snapshot.restore(client);
                }
            }
        }
    }

    public BotSession current() {
        return this.context.get();
    }

    public boolean isolatedContext() {
        return false;
    }

    public void mirrorMouse(boolean var1) {
        for (BotSession botSession : this.sessions) {
            if (botSession.tapeMouse && botSession.ready() && botSession != this.controlled) {
                this.inSession(botSession, () -> {
                    HitResult hitResult = botSession.player.raycastHitResult(1.0F, botSession.player);
                    if (!var1) {
                        if (hitResult instanceof EntityHitResult entityHitResult) {
                            botSession.gameMode.attack(botSession.player, entityHitResult.getEntity());
                        } else if (hitResult instanceof BlockHitResult blockHitResult && hitResult.getType() == Type.BLOCK) {
                            botSession.gameMode.startDeklaifmvpBlock(blockHitResult.getBlockPos(), blockHitResult.getDirection());
                        }
                        botSession.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                    } else if (hitResult instanceof BlockHitResult blockHitResult2 && hitResult.getType() == Type.BLOCK) {
                        botSession.gameMode.useItemOn(botSession.player, InteractionHand.MAIN_HAND, blockHitResult2);
                    } else {
                        botSession.gameMode.useItem(botSession.player, InteractionHand.MAIN_HAND);
                    }
                });
            }
        }
    }

    public void failed(BotSession botSession, Exception failure) {
        LOGGER.error("Bot {} failed", botSession.nickname, failure);
        botSession.connection.disconnect(Component.literal(failure.toString()));
        this.disconnected(botSession, failure.getMessage() == null ? failure.toString() : failure.getMessage());
    }

    @Subscribe
    public void shutdown(ShutdownEvent event) {
        this.clear();
    }

    public boolean background() {
        return false;
    }

    @Subscribe
    public void render(Render2DEvent event) {
        if (this.viewing()) {
            Minecraft client = Minecraft.getInstance();
            if (client.gui.screen() == null && !ClickGuiManager.isOpen()) {
                String var3 = "Выйти с лица бота - ESC";
                GuiRenderer.text(client.getWindow()
                    .getGuiScaledWidth() / 2.0F, client.getWindow()
                    .getGuiScaledHeight() / 2.0F + 17.0F, 10.0F, var3)
                    .align(TextAlignment.CENTER)
                    .color(-1)
                    .draw();
            }
            float accent = AccentColors.getAccent();
            float x = client.getWindow().getGuiScaledWidth() - 143;
            float y = 24.0F;
            GuiRenderer.rect(x, y, 133.0F, 88.0F).color(-434300133).radius(9.0F).border(1.0F, 352321535).draw();
            GuiRenderer.rect(x + 4.0F, y + 5.0F, 125.0F, 28.0F).color(150994943).radius(6.0F).border(1.0F, 184549375).draw();
            String var6 = "Control " + this.controlled.nickname;
            GuiRenderer.text(x + 66.5F, y + 15.0F, 8.0F, var6).align(TextAlignment.CENTER).color(-460552).draw();
            GuiRenderer.rect(x + 4.0F, y + 38.0F, 125.0F, 21.0F).color(150994943).radius(5.0F).border(1.0F, 184549375).draw();
            GuiRenderer.rect(x + 4.0F, y + 63.0F, 125.0F, 21.0F).color(150994943).radius(5.0F).border(1.0F, 184549375).draw();
            module(
                x + 4.0F, 
                y + 38.0F, 
                125.0F, 
                "AutoFish", 
                this.controlledTask == ModuleManager.INSTANCE.getFeature(AutoFishModule.class), 
                accent);
            module(
                x + 4.0F, 
                y + 63.0F, 
                125.0F, 
                "Helloween Farm", 
                this.controlledTask == ModuleManager.INSTANCE.getFeature(HelloweenFarmModule.class), 
                accent);
        }
    }

    private static void module(float var0, float var1, float var2, String var3, boolean var4, float var5) {
        GuiRenderer.text(var0 + 7.0F, var1 + 7.0F, 7.0F, var3).color(var4 ? -460552 : -4210753).draw();
        int topLeftColor = var4 ? (int) var5 & 16777215 | 0xFF000000 : -10066077;
        GuiRenderer.rect(var0 + var2 - 20.0F, var1 + 7.0F, 12.0F, 8.0F).color(topLeftColor).radius(4.0F).draw();
        GuiRenderer.rect(var0 + var2 - (var4 ? 14 : 19), var1 + 8.0F, 5.0F, 6.0F).color(-460552).radius(3.0F).draw();
    }

    public void clear() {
        this.returnToMain();
        for (BotSession botSession : List.copyOf(this.sessions)) {
            this.remove(botSession.nickname);
        }
    }

    public void inSession(BotSession botSession, Runnable runnable) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            throw new IllegalStateException("Bot context requires client thread");
        } else if (this.context.get() == botSession) {
            runnable.run();
        } else {
            Snapshot snapshot = Snapshot.capture(client);
            BotSession botSession2 = this.context.get();
            this.context.set(botSession);
            client.level = botSession.level;
            client.player = botSession.player;
            client.gameMode = botSession.gameMode;
            client.hitResult = botSession.hitResult;
            try {
                runnable.run();
            } finally {
                botSession.capture(client);
                this.context.set(botSession2);
                if (this.controlled != botSession) {
                    snapshot.restore(client);
                }
            }
        }
    }

    public BotSession find(String var1) {
        return this.sessions.stream().filter(botSession -> botSession.nickname.equalsIgnoreCase(var1)).findFirst().orElse(null);
    }

    private static boolean isWorldMutationPacket(Packet<?> packet) {
        if (packet == null) {
            return false;
        } else {
            String simpleName = packet.getClass().getSimpleName();
            return simpleName.contains("Chunk") || 
                simpleName.contains("Block") || 
                simpleName.contains("Light") || 
                simpleName.contains("Section") || 
                simpleName.contains("LevelChunk") || 
                simpleName.contains("ForgetLevel");
        }
    }

    private static void display(Minecraft client, ClientLevel level, Entity entity) {
        MovementHistory.reset();
        ServerTickClock.INSTANCE.reset();
        if (client.player != null) {
            SentSprintState.setServerSprinting(((LocalPlayerSprintAccessor) client.player).daamky$getWasSprinting());
        }
        AuraModule feature = ModuleManager.INSTANCE.getFeature(AuraModule.class);
        if (feature != null) {
            feature.onControlledPlayerChanged();
        }
        client.setLevel(level);
        client.levelExtractor.setLevel(level);
        client.particleEngine.setLevel(level);
        client.gameRenderer.setLevel(level);
        client.setCameraEntity(entity);
    }

    public boolean consumeAbortVanillaTick() {
        boolean var1 = this.abortVanillaTick;
        this.abortVanillaTick = false;
        return var1;
    }

    public BotSession session(Connection connection) {
        return this.sessions.stream().filter(botSession -> botSession.connection == connection).findFirst().orElse(null);
    }

    public boolean viewing() {
        return false;
    }

    public void returnToMain() {
        if (this.controlled != null) {
            this.autoControl = false;
            Minecraft client = Minecraft.getInstance();
            this.disableControlledTask();
            RotationManager.clear();
            if (this.controlled.player != null) {
                this.controlled.capture(client);
                if (this.controlled.player != null) {
                    this.controlled.player.input = new ClientInput();
                }
            }
            this.controlled = null;
            if (this.primary != null && this.primary.level != null && this.primary.player != null && this.primary.gameMode != null) {
                this.primary.restore(client);
                this.primary = null;
                if (client.player != null) {
                    client.player.input = new KeyboardInput(client.options);
                }
                if (client.level != null && client.player != null) {
                    display(client, client.level, client.player);
                }
                if (this.cameraType != null) {
                    client.options.setCameraType(this.cameraType);
                }
                client.gui.setOverlay(null);
                client.gui.setScreen(null);
                KeyMapping.releaseAll();
            } else {
                client.level = null;
                client.player = null;
                client.gameMode = null;
                this.pendingDisconnect = true;
                this.abortVanillaTick = true;
                this.primary = null;
            }
        }
    }

    public void connect(String var1, String var2) {
    }

    public void remove(String var1) {
        BotSession botSession = this.find(var1);
        if (botSession == null) {
            ChatMessages.error("Бот не найден: " + var1);
        } else {
            if (this.controlled == botSession) {
                this.returnToMain();
            }
            botSession.closed = true;
            botSession.connection.disconnect(Component.literal("Bot removed"));
            this.sessions.remove(botSession);
        }
    }

    public boolean suppressEvents() {
        return this.background();
    }

    public boolean ownsPlayer(LocalPlayer player) {
        return this.passive && 
            this.primary != null && 
            player == this.primary.player || 
            this.current() != null && 
            this.current().player == player;
    }

    public List<BotSession> sessions() {
        return List.copyOf(this.sessions);
    }

    @Subscribe
    public void mouse(MouseButtonInputEvent event) {
        if (this.viewing() && 
            Minecraft.getInstance().gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            event.getAction() == 1 && 
            event.getButton() == 1) {
            Minecraft client = Minecraft.getInstance();
            double scaledXPos = client.mouseHandler.getScaledXPos(client.getWindow());
            double scaledYPos = client.mouseHandler.getScaledYPos(client.getWindow());
            double var7 = client.getWindow().getGuiScaledWidth() - 143;
            if (scaledXPos >= var7 + 4.0 && scaledXPos <= var7 + 129.0 && scaledYPos >= 62.0 && scaledYPos <= 83.0) {
                this.toggleTask(AutoFishModule.class);
                event.cancel();
            } else if (scaledXPos >= var7 + 4.0 && scaledXPos <= var7 + 129.0 && scaledYPos >= 87.0 && scaledYPos <= 108.0) {
                this.toggleTask(HelloweenFarmModule.class);
                event.cancel();
            }
        }
    }

    public void tick() {
    }

    public void disconnected(BotSession botSession, String status) {
        if (!botSession.closed) {
            if (this.controlled == botSession) {
                this.returnToMain();
            }
            botSession.closed = true;
            botSession.status = status;
            this.sessions.remove(botSession);
            ChatMessages.error("Бот " + botSession.nickname + " отключён: " + status);
            LOGGER.info("Bot {} disconnected: {}", botSession.nickname, status);
        }
    }

    private BotManager() {
        this.autoControl = true;
    }

    private static void finishBackgroundTick(Minecraft client) {
        if (client.player != null) {
            ClientPacketListener clientPacketListener = client.player.connection;
            Connection connection = clientPacketListener.getConnection();
            if (connection.isConnected() && connection.getPacketListener() == clientPacketListener) {
                clientPacketListener.send(ServerboundClientTickEndPacket.INSTANCE);
            }
        }
    }

    public Module controlledTask() {
        return this.controlledTask;
    }

    private void disableControlledTask() {
        if (this.controlledTask != null) {
            this.controlledTask.setEnabled(false);
            this.controlledTask = null;
        }
    }

    public boolean allowsPacketEvents(Connection connection) {
        return true;
    }

    public void chat(String var1, String var2) {
        BotSession botSession = this.find(var1);
        if (botSession != null && botSession.ready()) {
            this.inSession(botSession, () -> {
                if (var2.startsWith("/")) {
                    botSession.player.connection.sendCommand(var2.substring(1));
                } else {
                    botSession.player.connection.sendChat(var2);
                }
            });
        } else {
            ChatMessages.error("Бот не в игре: " + var1);
        }
    }

    public void control(String var1) {
    }

    public boolean suppressWorldRender() {
        return false;
    }

    public void mainPacket(PacketListener packetListener, Runnable runnable) {
        this.mainPacket(null, packetListener, runnable);
    }

    record Snapshot(ClientLevel level, LocalPlayer player, MultiPlayerGameMode gameMode, HitResult hitResult) {

        void restore(Minecraft client) {
            client.level = this.level;
            client.player = this.player;
            client.gameMode = this.gameMode;
            client.hitResult = this.hitResult;
        }

        static Snapshot capture(Minecraft client) {
            return new Snapshot(client.level, client.player, client.gameMode, client.hitResult);
        }
    }
}
