package klodovka.klaifmvp.module.impl.pve;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.ScoreboardBalance;
import klodovka.klaifmvp.automation.ServerAmounts;
import klodovka.klaifmvp.automation.ServerCommands;
import klodovka.klaifmvp.automation.TickRateLimiter;
import klodovka.klaifmvp.automation.peer.PeerProtocol;
import klodovka.klaifmvp.automation.peer.PeerProtocol.MoneyRequest;
import klodovka.klaifmvp.automation.peer.PeerProtocol.Status;
import klodovka.klaifmvp.automation.peer.PeerReplayJournal;
import klodovka.klaifmvp.automation.peer.PeerToken;
import klodovka.klaifmvp.automation.peer.PeerTransport;
import klodovka.klaifmvp.automation.peer.PeerTransport.Peer;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.server.ServerAdapter;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.server.ServerProfile;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class SynchronizationModule extends AutomationModule {

    private Path configDirectory;

    private final ConcurrentLinkedQueue<MoneyRequest> received;

    private final TickRateLimiter requestCooldown;

    private static final long REQUEST_EXPIRY_TICKS = 300L;

    private static final long HEARTBEAT_TICKS = 40L;

    public static final String MODE_REQUEST_AND_SEND = "Request & Send";

    private boolean busyPaying;

    private static final long REQUEST_COOLDOWN_TICKS = 200L;

    public static final String MODE_REQUEST_ONLY = "Request Only";

    public static final String MODE_SEND_ONLY = "Send Only";

    private long lastTick;

    private PeerTransport transport;

    private final ArrayDeque<QueuedRequest> pending;

    public static final String MODE_OFF = "Off";

    private long nextHeartbeatTick;

    private PeerReplayJournal paymentLedger;

    private static final long PAYMENT_COOLDOWN_TICKS = 100L;

    private static volatile SynchronizationModule active;

    public final ModeSetting moneyMode = this.register(new ModeSetting(
        "Money Mode", 
        "Request & Send", 
        "Off", 
        "Request Only", 
        "Send Only", 
        "Request & Send"));

    private UUID instanceId;

    private final TickRateLimiter paymentCooldown;

    public boolean canSend() {
        return this.moneyMode.is("Send Only") || this.moneyMode.is("Request & Send");
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        if (active == this) {
            active = null;
        }
        this.stopTransport();
        this.clearRuntime();
    }

    private boolean sendMoneyRequest(String recipient, int amount) {
        Minecraft client = Minecraft.getInstance();
        if (this.isEnabled() && 
            this.canRequest() && 
            client.player != null && 
            client.level != null && 
            amount > 0 && 
            ServerAmounts.isSafePlayerName(recipient) && 
            recipient.equalsIgnoreCase(client.player.getGameProfile()
            .name()) && 
            isSupportedProfile(ServerAdapters.current()
            .profile()) && 
            this.ensureTransport(client)) {
            long gameTime = client.level.getGameTime();
            if (!this.requestCooldown.tryAcquire(gameTime, 200L)) {
                return false;
            } else {
                this.transport.request(new MoneyRequest(
                    this.instanceId, 
                    UUID.randomUUID(), 
                    ServerAdapters.current()
                    .profile()
                    .name(), 
                    recipient, 
                    amount));
                return true;
            }
        } else {
            return false;
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null) {
            long lastTick = client.level.getGameTime();
            this.lastTick = lastTick;
            if (isSupportedProfile(ServerAdapters.current().profile()) && !this.moneyMode.is("Off")) {
                if (this.ensureTransport(client)) {
                    this.drainReceived(lastTick);
                    if (!this.moneyMode.is("Off") && lastTick >= this.nextHeartbeatTick) {
                        this.publishStatus(player);
                        this.nextHeartbeatTick = lastTick + 40L;
                    }
                    this.processPayment(client, player, lastTick);
                }
            } else {
                if (this.transport != null) {
                    this.stopTransport();
                    this.clearRuntime();
                }
            }
        }
    }

    private Peer peer(UUID uUID, String var2) {
        if (this.transport == null) {
            return null;
        } else {
            for (Peer peer : this.transport.peers(var2)) {
                if (peer.status().sender().equals(uUID)) {
                    return peer;
                }
            }
            return null;
        }
    }

    private void processPayment(Minecraft client, LocalPlayer player, long var3) {
        this.busyPaying = false;
        if (this.canSend() && this.paymentCooldown.ready(var3)) {
            while (!this.pending.isEmpty() && var3 - this.pending.peekFirst().receivedTick() > 300L) {
                this.pending.removeFirst();
            }
            QueuedRequest queuedRequest = this.pending.peekFirst();
            if (queuedRequest != null) {
                MoneyRequest moneyRequest = queuedRequest.request();
                String var7 = ServerAdapters.current().profile().name();
                Peer peer = this.peer(moneyRequest.sender(), var7);
                if (peer == null) {
                    this.paymentCooldown.defer(var3, 5L);
                } else if (peer.status()
                    .canRequest() && 
                    peer.status()
                    .playerName()
                    .equals(moneyRequest.recipient()) && 
                    var7.equals(moneyRequest.profile()) && 
                    !moneyRequest.recipient()
                    .equalsIgnoreCase(player.getGameProfile()
                    .name())) {
                    OptionalLong optionalLong = ScoreboardBalance.read(player);
                    if (optionalLong.isEmpty() || optionalLong.getAsLong() < moneyRequest.amount()) {
                        this.pending.removeFirst();
                    } else if (!this.claim(AutomationResource.CHAT)) {
                        this.paymentCooldown.defer(var3, 5L);
                    } else {
                        try {
                            if (this.paymentLedger.claim(moneyRequest.requestId(), PeerProtocol.nowSeconds())) {
                                ServerCommands.pay(moneyRequest.recipient(), moneyRequest.amount()).ifPresent(var4 -> {
                                    ServerAdapter serverAdapter = ServerAdapters.current();
                                    this.busyPaying = true;
                                    serverAdapter.sendCommand(player, var4);
                                    this.paymentCooldown.tryAcquire(var3, 100L);
                                });
                                this.pending.removeFirst();
                                return;
                            }
                            this.pending.removeFirst();
                        } finally {
                            AutomationCoordinator.INSTANCE.release(this);
                        }
                    }
                } else {
                    this.pending.removeFirst();
                }
            }
        }
    }

    private static boolean isSupportedProfile(ServerProfile serverProfile) {
        return serverProfile == ServerProfile.FUNTIME || serverProfile == ServerProfile.REALLYWORLD;
    }

    public static boolean isActive() {
        SynchronizationModule synchronizationModule = active;
        return synchronizationModule != null && 
            synchronizationModule.isEnabled() && 
            !synchronizationModule.moneyMode.is("Off") && 
            isSupportedProfile(ServerAdapters.current()
            .profile());
    }

    public static boolean requestMoney(String recipient, int amount, String var2) {
        SynchronizationModule synchronizationModule = active;
        return synchronizationModule != null && synchronizationModule.sendMoneyRequest(recipient, amount);
    }

    private void drainReceived(long receivedTick) {
        MoneyRequest moneyRequest;
        while ((moneyRequest = this.received.poll()) != null) {
            MoneyRequest receivedRequest = moneyRequest;
            if (this.pending.stream().noneMatch(queuedRequest -> queuedRequest.request().requestId().equals(receivedRequest.requestId()))) {
                this.pending.addLast(new QueuedRequest(moneyRequest, receivedTick));
            }
        }
    }

    public boolean canRequest() {
        return this.moneyMode.is("Request Only") || this.moneyMode.is("Request & Send");
    }

    public SynchronizationModule() {
        super("Synchronization", "Coordinates authenticated money requests between local game instances", -1, AutomationPriority.FEATURE);
        this.received = new ConcurrentLinkedQueue<>();
        this.pending = new ArrayDeque<>();
        this.paymentCooldown = new TickRateLimiter();
        this.requestCooldown = new TickRateLimiter();
    }

    public boolean isBusyPaying() {
        return this.busyPaying;
    }

    private void publishStatus(LocalPlayer player) {
        this.transport.publish(new Status(
            this.instanceId, 
            ServerAdapters.current()
            .profile()
            .name(), 
            player.getGameProfile()
            .name(), 
            this.canRequest(), 
            this.canSend()));
    }

    public static boolean requestMoney(int amount) {
        Minecraft client = Minecraft.getInstance();
        String recipient = client.player == null ? "" : client.player.getGameProfile().name();
        return requestMoney(recipient, amount, "");
    }

    private void stopTransport() {
        PeerTransport peerTransport = this.transport;
        this.transport = null;
        if (peerTransport != null) {
            peerTransport.close();
        }
        this.instanceId = null;
        this.paymentLedger = null;
        this.received.clear();
        this.pending.clear();
    }

    @Override
    protected void onPveDisable() {
        if (active == this) {
            active = null;
        }
        this.stopTransport();
        this.clearRuntime();
    }

    @Override
    protected void onPveEnable() {
        this.clearRuntime();
        active = this;
        this.ensureTransport(Minecraft.getInstance());
    }

    public int peersOnline() {
        PeerTransport peerTransport = this.transport;
        return peerTransport != null && 
            peerTransport.isRunning() ? peerTransport.peers(ServerAdapters.current()
            .profile()
            .name())
            .size() : 0;
    }

    private void clearRuntime() {
        this.paymentCooldown.reset();
        this.requestCooldown.reset();
        this.nextHeartbeatTick = 0L;
        this.busyPaying = false;
        this.received.clear();
        this.pending.clear();
        this.lastTick = 0L;
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.stopTransport();
        this.clearRuntime();
    }

    // $VF: Removed empty exception range
    private boolean ensureTransport(Minecraft client) {
        if (this.transport != null && this.transport.isRunning()) {
            return true;
        } else if (client != null && !this.moneyMode.is("Off") && isSupportedProfile(ServerAdapters.current().profile())) {
            byte[] bytes = null;
            PeerTransport transport = null;
            boolean var5;
            try {
                this.configDirectory = ConfigFiles.configDir();
                bytes = PeerToken.loadOrCreate(this.configDirectory);
                this.instanceId = UUID.randomUUID();
                this.paymentLedger = new PeerReplayJournal(this.configDirectory);
                transport = new PeerTransport(this.instanceId, bytes, this.received::add);
                transport.start();
                this.transport = transport;
                return true;
            } catch (RuntimeException | IOException failure) {
                if (transport != null) {
                    transport.close();
                }
                this.stopTransport();
                var5 = false;
            } finally {
                if (bytes != null) {
                    Arrays.fill(bytes, (byte) 0);
                }
            }
            return var5;
        } else {
            return false;
        }
    }

    record QueuedRequest(MoneyRequest request, long receivedTick) {
    }
}
