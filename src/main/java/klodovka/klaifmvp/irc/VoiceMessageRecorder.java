package klodovka.klaifmvp.irc;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent.Type;
import javax.sound.sampled.TargetDataLine;
import klodovka.klaifmvp.voice.MicrophoneDevice;

final class VoiceMessageRecorder {

    private volatile long generation;

    private Clip speaker;

    private volatile String playing;

    private long playbackGeneration;

    private volatile boolean finishing;

    private volatile boolean recording;

    private volatile String draft = "";

    private volatile int samples;

    private static final AudioFormat FORMAT = new AudioFormat(16000.0F, 16, 1, true, false);

    private volatile float level;

    private volatile String error = "";

    private TargetDataLine microphone;

    private final MicrophoneFactory microphones;

    float level() {
        return this.recording ? this.level : 0.0F;
    }

    synchronized void stopPlayback() {
        this.playbackGeneration++;
        this.playing = "";
        if (this.speaker != null) {
            Clip clip = this.speaker;
            this.speaker = null;
            clip.stop();
            clip.close();
        }
    }

    private void capture(long var1) {
        TargetDataLine microphone = null;
        try {
            microphone = this.microphones.create();
            microphone.open(FORMAT);
            synchronized (this) {
                if (this.generation != var1 || !this.recording || this.finishing) {
                    return;
                }
                this.microphone = microphone;
                microphone.start();
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] bytes = new byte[640];
            while (this.recording && !this.finishing && this.generation == var1 && buffer.size() < 240000) {
                int var6;
                try {
                    var6 = microphone.read(bytes, 0, bytes.length);
                } catch (RuntimeException failure) {
                    if (!this.finishing && this.generation == var1) {
                        throw failure;
                    }
                    break;
                }
                if (var6 <= 0) {
                    break;
                }
                double var7 = 0.0;
                for (byte index = 0; index + 1 < var6 && buffer.size() < 240000; index += 2) {
                    short var10 = (short) (bytes[index] & 255 | bytes[index + 1] << 8);
                    buffer.write(VoiceMessageCodec.encodeSample(var10));
                    var7 += (double) var10 * var10;
                }
                if (this.generation == var1) {
                    this.samples = buffer.size();
                    this.level = Math.clamp((float) Math.sqrt(var7 / Math.max(1, var6 / 2)) / 12000.0F, 0.0F, 1.0F);
                }
            }
            synchronized (this) {
                if (this.generation == var1) {
                    if (buffer.size() >= 4000) {
                        this.draft = Base64.getEncoder().encodeToString(buffer.toByteArray());
                    } else {
                        this.error = "Запись слишком короткая";
                    }
                    return;
                }
            }
        } catch (Exception failure2) {
            synchronized (this) {
                if (this.generation == var1) {
                    this.error = "Не удалось открыть микрофон. Проверь доступ в Windows.";
                }
                return;
            }
        } finally {
            if (microphone != null) {
                microphone.close();
            }
            synchronized (this) {
                if (this.generation == var1) {
                    this.microphone = null;
                    this.recording = false;
                }
            }
        }
    }

    float seconds() {
        return this.samples / 16000.0F;
    }

    boolean playing(String var1) {
        return !var1.isEmpty() && var1.equals(this.playing);
    }

    VoiceMessageRecorder() {
        this(MicrophoneDevice::openSelected);
    }

    VoiceMessageRecorder(MicrophoneFactory microphones) {
        this.playing = "";
        this.microphones = microphones;
    }

    boolean recording() {
        return this.recording;
    }

    synchronized void finish() {
        this.finishing = true;
        if (this.microphone != null) {
            this.microphone.stop();
            this.microphone.close();
        }
    }

    synchronized void discard() {
        this.generation++;
        this.recording = false;
        if (this.microphone != null) {
            this.microphone.stop();
            this.microphone.close();
            this.microphone = null;
        }
        this.draft = "";
        this.error = "";
        this.samples = 0;
        this.stopPlayback();
    }

    synchronized void play(String playing) {
        if (this.playing(playing)) {
            this.stopPlayback();
        } else {
            this.stopPlayback();
            this.error = "";
            this.playing = playing;
            long var2 = ++this.playbackGeneration;
            Thread.ofPlatform().daemon().name("irc-voice-playback").start(() -> {
                Clip speaker = null;
                try {
                    byte[] bytes = VoiceMessageCodec.pcm(VoiceMessageCodec.decode(playing));
                    speaker = AudioSystem.getClip();
                    speaker.open(FORMAT, bytes, 0, bytes.length);
                    synchronized (this) {
                        if (var2 != this.playbackGeneration) {
                            speaker.close();
                            return;
                        }
                        this.speaker = speaker;
                        speaker.addLineListener(event -> {
                            if (event.getType() == Type.STOP) {
                                synchronized (this) {
                                    if (var2 == this.playbackGeneration) {
                                        this.stopPlayback();
                                    }
                                }
                            }
                        });
                        speaker.start();
                    }
                } catch (Exception failure) {
                    if (speaker != null) {
                        speaker.close();
                    }
                    synchronized (this) {
                        if (var2 == this.playbackGeneration) {
                            this.playing = "";
                            this.error = "Не удалось воспроизвести запись";
                        }
                    }
                }
            });
        }
    }

    String draft() {
        return this.draft;
    }

    String error() {
        return this.error;
    }

    synchronized float progress(String var1) {
        return this.playing(var1) && 
            this.speaker != null && 
            this.speaker.getFrameLength() != 0 ? Math.clamp((float) this.speaker.getLongFramePosition() / this.speaker.getFrameLength(), 0.0F, 1.0F) : 0.0F;
    }

    synchronized void record() {
        if (!this.recording) {
            this.stopPlayback();
            this.draft = "";
            this.error = "";
            this.samples = 0;
            this.level = 0.0F;
            this.finishing = false;
            this.recording = true;
            long var1 = ++this.generation;
            Thread.ofPlatform().daemon().name("irc-microphone").start(() -> this.capture(var1));
        }
    }

    @FunctionalInterface
    interface MicrophoneFactory {

        TargetDataLine create() throws Exception;
    }
}
