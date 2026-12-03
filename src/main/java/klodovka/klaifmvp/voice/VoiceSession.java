package klodovka.klaifmvp.voice;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import klodovka.klaifmvp.irc.VoiceMessageCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class VoiceSession implements AutoCloseable {
    private volatile long nextPlaybackAttempt;
    private final ArrayBlockingQueue<Frame> outgoing = new ArrayBlockingQueue<>(4);
    private volatile boolean connected;
    private volatile State state;
    private final Devices devices;
    private volatile String playbackError;
    private final AtomicLong receivedFrames;
    private static final Logger LOGGER = LoggerFactory.getLogger("DaamkyVoice");
    private volatile String networkError;
    static final AudioFormat FORMAT = new AudioFormat(16000.0F, 16, 1, true, false);
    private volatile float microphoneBoost;
    private volatile Socket socket;
    private final AtomicLong captureGeneration;
    private volatile TargetDataLine microphone;
    private final String key;
    private volatile float microphonePeak;
    private volatile String microphoneError;
    private final int port;
    private volatile long transmittedUntil;
    private final ConcurrentHashMap<UUID, Playback> playing = new ConcurrentHashMap<>();
    private volatile boolean closed;
    static final int PCM_BYTES = 1280;
    private final String host;
    private static final Devices SYSTEM_DEVICES = new Devices() {
        @Override
        public SourceDataLine speaker() throws Exception {
            return SpeakerDevice.open();
        }

        @Override
        public TargetDataLine microphone(String var1) throws Exception {
            return MicrophoneDevice.open(var1);
        }
    };
    static final int SAMPLES = 640;
    private final AtomicLong sentFrames;
    private final AtomicLong playedFrames;

    private void capture() {
        while (!this.closed) {
            if (!this.wantsMicrophone()) {
                pause(20L);
            } else {
                String var1 = this.state.microphone;
                long capture = this.captureGeneration.incrementAndGet();
                TargetDataLine microphone = null;

                try {
                    microphone = this.devices.microphone(var1);
                    this.microphone = microphone;
                    microphone.open(FORMAT, 3840);
                    if (this.wantsMicrophone() && capture == this.captureGeneration.get()) {
                        this.microphoneError = "";
                        this.microphonePeak = 0.0F;
                        LOGGER.info("Microphone opened: {} ({})", var1, microphone.getFormat());
                        microphone.start();
                        byte[] bytes = new byte[1280];
                        AutomaticMicrophoneGain automaticMicrophoneGain = new AutomaticMicrophoneGain();
                        int var7 = 0;

                        while (
                            this.wantsMicrophone()
                                && capture == this.captureGeneration.get()
                                && var1.equals(this.state.microphone)
                        ) {
                            int var8 = microphone.read(bytes, var7, bytes.length - var7);
                            if (var8 <= 0) {
                                break;
                            }

                            var7 += var8;
                            if (var7 == bytes.length) {
                                var7 = 0;
                                if (!this.wantsMicrophone() || capture != this.captureGeneration.get()) {
                                    break;
                                }

                                automaticMicrophoneGain.apply(bytes, this.microphoneBoost);
                                byte[] bytes2 = new byte[640];
                                float var10 = 0.0F;

                                for (int index = 0; index < 640; index++) {
                                    short var12 = (short)(bytes[index * 2] & 255 | bytes[index * 2 + 1] << 8);
                                    var10 = Math.max(var10, Math.abs((int)var12) / 32768.0F);
                                    bytes2[index] = VoiceMessageCodec.encodeSample(var12);
                                }

                                this.microphonePeak = Math.max(this.microphonePeak, var10);
                                Frame frame = new Frame(bytes2, System.nanoTime(), capture);
                                if (!this.outgoing.offer(frame)) {
                                    this.outgoing.poll();
                                    this.outgoing.offer(frame);
                                }
                            }
                        }
                    }
                } catch (LinkageError | Exception failure) {
                    if (!this.closed && this.state.talk && capture == this.captureGeneration.get()) {
                        this.microphoneError = "Не удалось открыть микрофон. Проверь устройство и доступ в Windows.";
                        LOGGER.warn("Microphone capture failed", failure);
                    }

                    while (
                        !this.closed
                            && this.state.talk
                            && capture == this.captureGeneration.get()
                            && var1.equals(this.state.microphone)
                    ) {
                        pause(50L);
                    }
                } finally {
                    this.captureGeneration.incrementAndGet();
                    this.outgoing.clear();
                    this.transmittedUntil = 0L;
                    if (microphone != null) {
                        microphone.close();
                    }

                    this.microphone = null;
                }
            }
        }
    }

    void update(State state) {
        State state2 = this.state;
        this.state = state;
        if (state2.talk && (!state.talk || !state2.microphone.equals(state.microphone))) {
            this.captureGeneration.incrementAndGet();
            this.outgoing.clear();
            this.transmittedUntil = 0L;
            TargetDataLine targetDataLine = this.microphone;
            if (targetDataLine != null) {
                Thread.ofVirtual().name("daamky-voice-release-microphone").start(targetDataLine::close);
            }
        }
    }

    private static JsonObject statePacket(State state) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "state");
        json.addProperty("realm", state.realm);
        JsonArray array = new JsonArray();
        array.add(state.x);
        array.add(state.y);
        array.add(state.z);
        json.add("pos", array);
        JsonArray array2 = new JsonArray();
        if (state.fresh()) {
            state.gains.keySet().forEach(uUID -> array2.add(uUID.toString()));
        }

        json.add("watch", array2);
        return json;
    }

    private float gain(UUID uUID) {
        State state = this.state;
        return !this.closed && state.fresh() ? state.gains.getOrDefault(uUID, 0.0F) : 0.0F;
    }

    void start() {
        Thread.ofVirtual().name("daamky-voice-network").start(this::network);
        Thread.ofVirtual().name("daamky-voice-microphone").start(this::capture);
    }

    private static void closeSocket(Socket socket) {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException failure) {
            }
        }
    }

    boolean speaking(UUID uUID) {
        if (this.closed || !this.state.fresh()) {
            return false;
        } else if (this.state.player.equals(uUID)) {
            return this.state.talk && System.nanoTime() < this.transmittedUntil;
        } else {
            Playback playback = this.playing.get(uUID);
            return playback != null && this.gain(uUID) > 0.0F && System.nanoTime() < playback.audibleUntil;
        }
    }

    String error() {
        return !this.microphoneError.isEmpty()
            ? this.microphoneError
            : (!this.playbackError.isEmpty() ? this.playbackError : this.networkError);
    }

    private static void pause(long var0) {
        try {
            Thread.sleep(var0);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
        }
    }

    private void network() {
        while (true) {
            label146: {
                if (!this.closed) {
                    try (Socket socket = new Socket()) {
                        this.socket = socket;
                        socket.connect(new InetSocketAddress(this.host, this.port), 3000);
                        socket.setTcpNoDelay(true);
                        socket.setSoTimeout(5000);
                        BufferedInputStream bufferedInputStream = new BufferedInputStream(socket.getInputStream());
                        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(socket.getOutputStream());
                        JsonObject json = statePacket(this.state);
                        json.addProperty("type", "hello");
                        json.addProperty("key", this.key);
                        json.addProperty("uuid", this.state.player.toString());
                        send(bufferedOutputStream, json);
                        if (!"ready".equals(read(bufferedInputStream).get("type").getAsString())) {
                            throw new IOException("Voice handshake");
                        }

                        if (!this.closed) {
                            this.outgoing.clear();
                            this.connected = true;
                            this.networkError = "";
                            LOGGER.info("Voice relay connected");
                            Thread.ofVirtual().name("daamky-voice-receive").start(() -> this.receive(socket, bufferedInputStream));
                            long var5 = 0L;

                            while (!this.closed && !socket.isClosed()) {
                                State state = this.state;
                                if (System.nanoTime() - var5 >= 250000000L) {
                                    send(bufferedOutputStream, statePacket(state));
                                    var5 = System.nanoTime();
                                }

                                Frame frame = this.outgoing.poll(20L, TimeUnit.MILLISECONDS);
                                if (frame != null
                                    && this.wantsMicrophone()
                                    && frame.capture == this.captureGeneration.get()
                                    && System.nanoTime() - frame.created < 200000000L) {
                                    JsonObject json2 = new JsonObject();
                                    json2.addProperty("type", "audio");
                                    json2.addProperty("audio", Base64.getEncoder().encodeToString(frame.data));
                                    send(bufferedOutputStream, json2);
                                    if (this.sentFrames.incrementAndGet() == 1L) {
                                        LOGGER.info("First microphone frame sent");
                                    }

                                    this.transmittedUntil = System.nanoTime() + 100000000L;
                                }
                            }
                            break label146;
                        }
                    } catch (Exception failure) {
                        if (!this.closed) {
                            this.networkError = "Голосовой сервер недоступен. Повторное подключение…";
                        }
                        break label146;
                    } finally {
                        this.connected = false;
                        this.outgoing.clear();
                        this.transmittedUntil = 0L;
                        this.playing.values().forEach(Playback::close);
                        this.playing.clear();
                    }
                }

                return;
            }

            pause(2000L);
        }
    }

    private static JsonObject read(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        for (int index = 0; index < 4096; index++) {
            int var3 = inputStream.read();
            if (var3 < 0) {
                throw new EOFException();
            }

            if (var3 == 10) {
                return JsonParser.parseString(buffer.toString(StandardCharsets.UTF_8)).getAsJsonObject();
            }

            buffer.write(var3);
        }

        throw new IOException("Voice packet too large");
    }

    private void receive(Socket socket, InputStream inputStream) {
        try {
            while (!this.closed && !socket.isClosed()) {
                JsonObject json = read(inputStream);
                if (!"pong".equals(json.get("type").getAsString())) {
                    if (!"audio".equals(json.get("type").getAsString())) {
                        throw new IOException("Voice packet");
                    }

                    UUID uUID = UUID.fromString(json.get("uuid").getAsString());
                    String asString = json.get("audio").getAsString();
                    if (asString.length() != 856) {
                        throw new IOException("Voice frame length");
                    }

                    byte[] bytes = Base64.getDecoder().decode(asString);
                    if (bytes.length != 640) {
                        throw new IOException("Voice frame size");
                    }

                    if (this.receivedFrames.incrementAndGet() == 1L) {
                        LOGGER.info("First remote voice frame received");
                    }

                    if (this.connected && !(this.gain(uUID) <= 0.0F) && !uUID.equals(this.state.player)) {
                        Playback playback = this.playing.get(uUID);
                        if (playback == null && this.playing.size() < 8 && System.nanoTime() >= this.nextPlaybackAttempt) {
                            playback = new Playback(uUID);
                            this.playing.put(uUID, playback);
                            Thread.ofVirtual().name("daamky-voice-speaker").start(playback::run);
                        }

                        if (playback != null) {
                            playback.offer(bytes);
                        }
                    }
                }
            }
        } catch (Exception failure) {
            if (!this.closed) {
                LOGGER.debug("Voice receive ended: {}", failure.toString());
            }
        } finally {
            closeSocket(socket);
        }
    }

    VoiceSession(State state, String host, int port, String key, Devices devices) {
        this.microphoneError = "";
        this.networkError = "";
        this.playbackError = "";
        this.microphoneBoost = 1.0F;
        this.sentFrames = new AtomicLong();
        this.receivedFrames = new AtomicLong();
        this.playedFrames = new AtomicLong();
        this.captureGeneration = new AtomicLong();
        this.state = state;
        this.host = host;
        this.port = port;
        this.key = key;
        this.devices = devices;
    }

    void microphoneBoost(float var1) {
        this.microphoneBoost = Math.clamp(var1, 0.25F, 4.0F);
    }

    @Override
    public void close() {
        this.closed = true;
        this.connected = false;
        this.captureGeneration.incrementAndGet();
        this.outgoing.clear();
        closeSocket(this.socket);
        this.playing.values().forEach(Playback::close);
        this.playing.clear();
        TargetDataLine targetDataLine = this.microphone;
        if (targetDataLine != null) {
            Thread.ofVirtual().name("daamky-voice-stop-microphone").start(targetDataLine::close);
        }
    }

    boolean connected() {
        return this.connected;
    }

    private boolean wantsMicrophone() {
        return !this.closed && this.connected && this.state.fresh() && this.state.talk;
    }

    String diagnostics() {
        State state = this.state;
        return (this.connected ? "подключён" : "нет соединения")
            + "; рядом: "
            + state.gains.size()
            + "; микрофон: "
            + (this.microphone != null && this.microphone.isOpen() ? "открыт" : "ожидает кнопку")
            + "; сигнал: "
            + Math.round(this.microphonePeak * 100.0F)
            + "%; отправлено: "
            + this.sentFrames.get()
            + "; получено: "
            + this.receivedFrames.get()
            + "; воспроизведено: "
            + this.playedFrames.get()
            + (this.error().isEmpty() ? "" : "; " + this.error());
    }

    VoiceSession(State state) {
        this(state, "177.3.221.70", 8767, "daamky_presence_26_2_v1", SYSTEM_DEVICES);
    }

    private static void send(OutputStream outputStream, JsonObject json) throws IOException {
        outputStream.write(json.toString().getBytes(StandardCharsets.UTF_8));
        outputStream.write(10);
        outputStream.flush();
    }

    interface Devices {
        TargetDataLine microphone(String var1) throws Exception;

        SourceDataLine speaker() throws Exception;
    }

    record Frame(byte[] data, long created, long capture) {
    }

    final class Playback {
        final ArrayBlockingQueue<Frame> frames;
        volatile SourceDataLine line;
        final UUID player;
        volatile long audibleUntil;
        volatile boolean stopped;

        Playback(final UUID player) {
            Objects.requireNonNull(VoiceSession.this);
            super();
            this.frames = new ArrayBlockingQueue<>(4);
            this.player = player;
        }

        void run() {
            try {
                this.line = VoiceSession.this.devices.speaker();
                this.line.open(VoiceSession.FORMAT, 3840);
                if (!VoiceSession.this.closed && !this.stopped) {
                    if (!VoiceSession.this.playbackError.isEmpty()) {
                        VoiceSession.this.playbackError = "";
                    }

                    this.line.start();

                    while (!VoiceSession.this.closed && !this.stopped) {
                        Frame frame = this.frames.poll(500L, TimeUnit.MILLISECONDS);
                        if (frame == null) {
                            return;
                        }

                        float var2 = VoiceSession.this.gain(this.player);
                        if (!(var2 <= 0.0F) && System.nanoTime() - frame.created <= 200000000L) {
                            byte[] bytes = VoiceMessageCodec.pcm(frame.data);

                            for (byte index = 0; index < bytes.length; index += 2) {
                                int var5 = (short)(bytes[index] & 255 | bytes[index + 1] << 8);
                                var5 = Math.clamp((long)Math.round(var5 * var2), -32768, 32767);
                                bytes[index] = (byte)var5;
                                bytes[index + 1] = (byte)(var5 >> 8);
                            }

                            int var11 = 0;

                            while (
                                var11 < bytes.length
                                    && !VoiceSession.this.closed
                                    && !this.stopped
                                    && VoiceSession.this.gain(this.player) > 0.0F
                            ) {
                                int var13 = this.line.write(bytes, var11, bytes.length - var11);
                                if (var13 <= 0) {
                                    break;
                                }

                                var11 += var13;
                            }

                            this.audibleUntil = System.nanoTime() + 80000000L;
                            if (VoiceSession.this.playedFrames.incrementAndGet() == 1L) {
                                VoiceSession.LOGGER.info("First remote voice frame played");
                            }
                        } else {
                            this.line.flush();
                        }
                    }

                    return;
                }
            } catch (LinkageError | Exception failure) {
                if (!VoiceSession.this.closed && !this.stopped) {
                    if (VoiceSession.this.playbackError.isEmpty()) {
                        VoiceSession.LOGGER.warn("Voice playback failed", failure);
                    }

                    VoiceSession.this.playbackError = "Не удалось включить звук. Проверь устройство вывода в настройках Minecraft.";
                    VoiceSession.this.nextPlaybackAttempt = System.nanoTime() + 2000000000L;
                }

                return;
            } finally {
                this.stopped = true;
                this.audibleUntil = 0L;
                this.frames.clear();
                if (this.line != null) {
                    this.line.close();
                }

                VoiceSession.this.playing.remove(this.player, this);
            }
        }

        void close() {
            this.stopped = true;
            this.audibleUntil = 0L;
            this.frames.clear();
            SourceDataLine sourceDataLine = this.line;
            if (sourceDataLine != null) {
                Thread.ofVirtual().name("daamky-voice-stop-speaker").start(sourceDataLine::close);
            }
        }

        void offer(byte[] bytes) {
            if (!this.stopped) {
                if (!this.frames.offer(new Frame(bytes, System.nanoTime(), 0L))) {
                    this.frames.poll();
                    this.frames.offer(new Frame(bytes, System.nanoTime(), 0L));
                }
            }
        }
    }

    record State(
        UUID player,
        String realm,
        double x,
        double y,
        double z,
        Map<UUID, Float> gains,
        boolean talk,
        String microphone,
        long updated
    ) {
        boolean fresh() {
            return System.nanoTime() - this.updated < 500000000L;
        }
    }
}
