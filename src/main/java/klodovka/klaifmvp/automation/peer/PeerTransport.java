package klodovka.klaifmvp.automation.peer;

import java.io.Closeable;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import klodovka.klaifmvp.automation.peer.PeerProtocol.MoneyRequest;
import klodovka.klaifmvp.automation.peer.PeerProtocol.Payload;
import klodovka.klaifmvp.automation.peer.PeerProtocol.Status;

public final class PeerTransport implements Closeable {

    private final byte[] token;

    private InetAddress loopback;

    private final UUID instanceId;

    private static final long PEER_EXPIRY_SECONDS = 7L;

    private final AtomicBoolean running;

    private final SecureRandom random = new SecureRandom();

    private final Map<ReplayKey, Long> replayCache;

    private DatagramSocket socket;

    private final Map<UUID, Peer> peers;

    private static final int PORT_COUNT = 12;

    private final Consumer<MoneyRequest> requestListener;

    private Thread receiver;

    private static final int FIRST_PORT = 43170;

    private void handle(byte[] bytes) {
        long lastSeenSeconds = PeerProtocol.nowSeconds();
        PeerProtocol.decode(bytes, this.token, lastSeenSeconds).ifPresent(envelope -> {
            Payload payload = envelope.payload();
            if (!this.instanceId.equals(payload.sender())) {
                ReplayKey replayKey = new ReplayKey(payload.sender(), envelope.nonce());
                if (this.replayCache.putIfAbsent(replayKey, lastSeenSeconds) == null) {
                    this.prune(lastSeenSeconds);
                    if (payload instanceof Status status) {
                        this.peers.put(status.sender(), new Peer(status, lastSeenSeconds));
                    } else if (payload instanceof MoneyRequest moneyRequest) {
                        this.requestListener.accept(moneyRequest);
                    }
                }
            }
        });
    }

    @Override
    public synchronized void close() {
        this.running.set(false);
        if (this.socket != null) {
            this.socket.close();
        }
        this.socket = null;
        this.receiver = null;
        this.peers.clear();
        this.replayCache.clear();
        Arrays.fill(this.token, (byte) 0);
    }

    public List<Peer> peers(String var1) {
        long var2 = PeerProtocol.nowSeconds();
        this.prune(var2);
        ArrayList<Peer> peers = new ArrayList();
        for (Peer peer : this.peers.values()) {
            if (peer.status().profile().equals(var1)) {
                peers.add(peer);
            }
        }
        return List.copyOf(peers);
    }

    public PeerTransport(UUID uUID, byte[] bytes, Consumer<MoneyRequest> consumer) {
        this.running = new AtomicBoolean();
        this.peers = new ConcurrentHashMap<>();
        this.replayCache = new ConcurrentHashMap<>();
        if (bytes != null && bytes.length == 32) {
            this.instanceId = Objects.requireNonNull(uUID, "instanceId");
            this.token = Arrays.copyOf(bytes, bytes.length);
            this.requestListener = Objects.requireNonNull(consumer, "requestListener");
        } else {
            throw new IllegalArgumentException("Invalid local synchronization token");
        }
    }

    public void request(MoneyRequest moneyRequest) {
        if (moneyRequest != null && this.instanceId.equals(moneyRequest.sender())) {
            this.send(moneyRequest);
        }
    }

    private void prune(long var1) {
        this.peers.entrySet().removeIf(entry -> var1 - entry.getValue().lastSeenSeconds() > 7L);
        this.replayCache.entrySet().removeIf(entry2 -> var1 - entry2.getValue() > 40L);
    }

    private void receiveLoop() {
        byte[] bytes = new byte[768];
        while (this.running.get()) {
            DatagramPacket datagramPacket = new DatagramPacket(bytes, bytes.length);
            try {
                this.socket.receive(datagramPacket);
                if (datagramPacket.getAddress().isLoopbackAddress()) {
                    byte[] bytes2 = Arrays.copyOfRange(datagramPacket.getData(), datagramPacket.getOffset(), datagramPacket.getOffset() + datagramPacket.getLength());
                    this.handle(bytes2);
                }
            } catch (SocketException failure) {
                if (this.running.get()) {
                    this.running.set(false);
                }
            } catch (RuntimeException | IOException failure2) {
            }
        }
    }

    private void send(Payload payload) {
        DatagramSocket datagramSocket = this.socket;
        if (this.running.get() && datagramSocket != null && !datagramSocket.isClosed()) {
            try {
                byte[] bytes = PeerProtocol.encode(payload, PeerProtocol.nowSeconds(), this.random.nextLong(), this.token);
                for (int index = 43170; index < 43182; index++) {
                    DatagramPacket datagramPacket = new DatagramPacket(bytes, bytes.length, this.loopback, index);
                    datagramSocket.send(datagramPacket);
                }
            } catch (IOException | RuntimeException | GeneralSecurityException failure) {
            }
        }
    }

    public void publish(Status status) {
        if (status != null && this.instanceId.equals(status.sender())) {
            this.send(status);
        }
    }

    // $VF: Removed empty exception range
    private static DatagramSocket bind(InetAddress inetAddress) throws IOException {
        IOException failure = null;
        for (int index = 43170; index < 43182; index++) {
            DatagramSocket datagramSocket = new DatagramSocket(null);
            try {
                datagramSocket.setReuseAddress(false);
                datagramSocket.bind(new InetSocketAddress(inetAddress, index));
                return datagramSocket;
            } catch (IOException failure2) {
                failure = failure2;
                datagramSocket.close();
            }
        }
        throw new IOException("No local synchronization port is available", failure);
    }

    public boolean isRunning() {
        return this.running.get();
    }

    public synchronized void start() throws IOException {
        if (!this.running.get()) {
            this.loopback = InetAddress.getByName("127.0.0.1");
            this.socket = bind(this.loopback);
            this.running.set(true);
            this.receiver = new Thread(this::receiveLoop, "daamky-local-economy-sync");
            this.receiver.setDaemon(true);
            this.receiver.start();
        }
    }

    public record Peer(Status status, long lastSeenSeconds) {
    }

    record ReplayKey(UUID sender, long nonce) {
    }
}
