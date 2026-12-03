package klodovka.klaifmvp.dance;

import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.network.presence.DancePresenceClient;
import klodovka.klaifmvp.network.presence.DancePresenceClient.RemoteDance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class DanceAudio {

    static final long START_TIMEOUT_NANOS = 1000000000L;

    static final float START_GRACE = 0.12F;

    static final long TICK_NANOS = 50000000L;

    private static Track playing;

    private DanceAudio() {
    }

    static int startDelayTicks(DanceStyle danceStyle, float var1) {
        if (danceStyle.musicSynced() && Float.isFinite(var1) && !(var1 < 0.0F)) {
            float var2 = var1 % danceStyle.period;
            return var2 <= 0.12F ? 0 : Math.max(1, Math.round((danceStyle.period - var2) / 0.05F));
        } else {
            return 0;
        }
    }

    public static void clear() {
        if (playing != null) {
            playing.end();
        }
        playing = null;
    }

    public static void tick() {
        Minecraft client = Minecraft.getInstance();
        if (GlobalsModule.isDancesEnabled() && 
            !(GlobalsModule.danceMusicVolume() <= 0.0F) && 
            client.level != null && 
            client.player != null) {
            AbstractClientPlayer player = null;
            DanceStyle danceStyle = null;
            float var3 = 0.0F;
            double var4 = 256.0;
            for (AbstractClientPlayer player2 : client.level.players()) {
                if (player2.isAlive() && !player2.isRemoved() && !player2.isSpectator()) {
                    DanceStyle danceStyle2;
                    float var9;
                    if (player2 == client.player) {
                        danceStyle2 = DanceController.current();
                        var9 = DanceController.seconds();
                    } else {
                        RemoteDance remoteDance = DancePresenceClient.INSTANCE.dance(player2.getUUID());
                        danceStyle2 = remoteDance == null ? null : remoteDance.dance();
                        var9 = remoteDance == null ? 0.0F : remoteDance.seconds();
                    }
                    if (danceStyle2 != null && !(danceStyle2.music <= 0.0F)) {
                        double var13 = client.player.distanceToSqr(player2);
                        if (playing != null && playing.player == player2) {
                            var13 = Math.max(0.0, var13 - 0.25);
                        }
                        if (var13 <= var4) {
                            player = player2;
                            danceStyle = danceStyle2;
                            var3 = var9;
                            var4 = var13;
                            if (player2 == client.player) {
                                break;
                            }
                        }
                    }
                }
            }
            if (player == null) {
                clear();
            } else {
                long var12 = System.nanoTime();
                if (playing != null && playing.player == player && playing.dance == danceStyle) {
                    if (playing.alive(client, var12)) {
                        return;
                    }
                    if (!danceStyle.musicLoops) {
                        return;
                    }
                }
                clear();
                playing = new Track(player, danceStyle, startDelayTicks(danceStyle, var3), var12);
                if (playing.delayTicks > 0) {
                    client.getSoundManager().playDelayed(playing, playing.delayTicks);
                } else {
                    client.getSoundManager().play(playing);
                }
            }
        } else {
            clear();
        }
    }

    static final class Track extends AbstractTickableSoundInstance {

        private final long due;

        private final int delayTicks;

        private final DanceStyle dance;

        private final Player player;

        private void follow() {
            this.x = this.player.getX();
            this.y = this.player.getY() + 1.0;
            this.z = this.player.getZ();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        void end() {
            this.stop();
        }

        @Override
        public void tick() {
            Minecraft client = Minecraft.getInstance();
            if (!this.player.isRemoved() && 
                this.player.level() == client.level && 
                client.player != null && 
                GlobalsModule.isDancesEnabled() && 
                !(GlobalsModule.danceMusicVolume() <= 0.0F) && 
                !(client.player.distanceToSqr(this.player) > 256.0)) {
                this.follow();
                this.volume = this.volume + (this.target() - this.volume) * 0.35F;
            } else {
                this.end();
            }
        }

        Track(Player player, DanceStyle dance, int delayTicks, long var4) {
            super(SoundEvent.createVariableRangeEvent(Identifier.parse("daamky:dance." + dance.id)), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.player = player;
            this.dance = dance;
            this.delayTicks = delayTicks;
            this.due = var4 + delayTicks * 50000000L;
            this.looping = dance.musicLoops;
            this.delay = 0;
            this.attenuation = Attenuation.LINEAR;
            this.pitch = 1.0F;
            this.follow();
            this.volume = this.target();
        }

        private float target() {
            return GlobalsModule.danceMusicVolume() * (SpeakingNameTag.isSpeaking(this.player.getUUID()) ? 0.3F : 1.0F);
        }

        boolean alive(Minecraft client, long var2) {
            return !this.isStopped() && (var2 < this.due + 1000000000L || client.getSoundManager().isActive(this));
        }

        @Override
        public boolean canPlaySound() {
            return !this.isStopped();
        }
    }
}
