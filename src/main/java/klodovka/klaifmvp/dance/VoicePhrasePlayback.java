package klodovka.klaifmvp.dance;

import java.util.ArrayList;
import java.util.UUID;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.network.presence.DancePresenceClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class VoicePhrasePlayback {

    public static final float RANGE = 16.0F;

    private static final PhraseReceipts receipts = new PhraseReceipts();

    private static volatile Pending pending;

    private static final ArrayList<Voice> playing = new ArrayList<>();

    private static long nextPlay;

    public static void tick() {
        if (!GlobalsModule.isPhrasesEnabled()) {
            clear();
        } else {
            playing.removeIf(voice -> {
                if (System.nanoTime() >= voice.expiry) {
                    voice.end();
                }
                return voice.isStopped();
            });
        }
    }

    public static float cooldown() {
        return Math.max(0.0F, (float) (nextPlay - System.nanoTime()) / 1.0E9F);
    }

    private static void sound(Player player, VoicePhrase voicePhrase) {
        playing.removeIf(AbstractTickableSoundInstance::isStopped);
        if (!(GlobalsModule.phraseVolume() <= 0.0F)) {
            if (playing.size() >= 4) {
                playing.remove(0).end();
            }
            Voice voice = new Voice(player, voicePhrase);
            playing.add(voice);
            Minecraft.getInstance().getSoundManager().play(voice);
        }
    }

    public static void clear() {
        pending = null;
        nextPlay = 0L;
        receipts.clear();
        stopSounds();
    }

    public static void stopSounds() {
        for (Voice voice : playing) {
            voice.end();
        }
        playing.clear();
    }

    private VoicePhrasePlayback() {
    }

    public static Pending pending() {
        Pending pending2 = pending;
        return pending2 != null && System.nanoTime() - pending2.started < 2000000000L ? pending2 : null;
    }

    public static boolean isSpeaking(UUID uUID) {
        if (!GlobalsModule.isPhrasesEnabled()) {
            return false;
        } else {
            SoundManager soundManager = Minecraft.getInstance().getSoundManager();
            return playing.stream()
                .anyMatch(voice -> voice.player.getUUID()
                .equals(uUID) && 
                !voice.isStopped() && 
                System.nanoTime() < voice.expiry && 
                soundManager.isActive(voice));
        }
    }

    public static void receive(UUID uUID, VoicePhrase voicePhrase, String var2, float var3) {
        Minecraft client = Minecraft.getInstance();
        if (GlobalsModule.isPhrasesEnabled() && client.level != null && client.player != null && !uUID.equals(client.player.getUUID())) {
            if (receipts.accept(uUID, var2, var3)) {
                Player playerByUUID = client.level.getPlayerByUUID(uUID);
                if (playerByUUID != null && 
                    playerByUUID.isAlive() && 
                    !playerByUUID.isSpectator() && 
                    client.player.distanceToSqr(playerByUUID) <= 256.0) {
                    sound(playerByUUID, voicePhrase);
                }
            }
        }
    }

    public static void play(VoicePhrase voicePhrase) {
        Minecraft client = Minecraft.getInstance();
        if (GlobalsModule.isPhrasesEnabled() && client.player != null && client.player.isAlive() && !(cooldown() > 0.0F)) {
            long started = System.nanoTime();
            pending = new Pending(voicePhrase, UUID.randomUUID().toString(), started);
            nextPlay = started + 5000000000L;
            sound(client.player, voicePhrase);
            DancePresenceClient.INSTANCE.heartbeat(client.player.getUUID(), client.player.getGameProfile().name());
        }
    }

    public record Pending(VoicePhrase phrase, String event, long started) {
    }

    static final class Voice extends AbstractTickableSoundInstance {

        private final Player player;

        private final long expiry;

        @Override
        public void tick() {
            Minecraft client = Minecraft.getInstance();
            if (GlobalsModule.isPhrasesEnabled() && 
                !this.player.isRemoved() && 
                this.player.level() == client.level && 
                client.player != null && 
                !(client.player.distanceToSqr(this.player) > 256.0) && 
                System.nanoTime() <= this.expiry) {
                this.update();
            } else {
                this.stop();
            }
        }

        Voice(Player player, VoicePhrase voicePhrase) {
            super(voicePhrase.sound, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.expiry = System.nanoTime() + (long) ((voicePhrase.duration + 2.0F) * 1.0E9);
            this.player = player;
            this.looping = false;
            this.pitch = 1.0F;
            this.attenuation = Attenuation.LINEAR;
            this.update();
        }

        private void update() {
            this.x = this.player.getX();
            this.y = this.player.getEyeY();
            this.z = this.player.getZ();
            this.volume = GlobalsModule.phraseVolume();
        }

        void end() {
            this.stop();
        }
    }
}
