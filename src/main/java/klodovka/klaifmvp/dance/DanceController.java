package klodovka.klaifmvp.dance;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import klodovka.klaifmvp.dance.DanceStyle.Joint;
import klodovka.klaifmvp.dance.DanceStyle.Pose;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.network.presence.DancePresenceClient;
import klodovka.klaifmvp.network.presence.DancePresenceClient.RemoteDance;
import klodovka.klaifmvp.render.EntityRenderGeometry;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Avatar;

public final class DanceController {

    private static final Blend local = new Blend();

    private static long started;

    private static long pausedTotal;

    static final float BLEND_SECONDS = 0.18F;

    private static long pausedAt;

    private static DanceStyle current;

    private static final Map<UUID, Blend> remotes = new HashMap<>();

    public static void apply(HumanoidModel<?> humanoidModel, Frame frame) {
        if (frame != null && frame.pose() != null) {
            try {
                DancePose.apply(humanoidModel, frame.pose(), frame.weight());
            } catch (LinkageError | RuntimeException failure) {
                DancePose.reset(humanoidModel);
            }
        }
    }

    private static float floor(Pose pose) {
        return Float.isFinite(pose.hipDrop()) ? pose.hipDrop() : 12.0F - Math.max(DancePose.reach(pose.leftLeg()), DancePose.reach(pose.rightLeg()));
    }

    public static void play(DanceStyle current2) {
        DanceAudio.clear();
        current = current2;
        started = now();
        publish();
    }

    public static float seconds() {
        return current == null ? 0.0F : (float) (now() - started) / 1.0E9F;
    }

    private static float lerp(float var0, float var1, float var2) {
        return var0 + (var1 - var0) * var2;
    }

    // $VF: Removed empty exception range
    public static Frame frameFor(Avatar avatar) {
        if (UnhookState.isActive()) {
            return null;
        } else {
            try {
                Minecraft client = Minecraft.getInstance();
                long changed = now();
                if (avatar == client.player) {
                    boolean var7 = GlobalsModule.isDancesEnabled() && current != null;
                    return local.frame(changed, var7 ? current : null, var7 ? seconds() : 0.0F);
                } else {
                    RemoteDance remoteDance = GlobalsModule.isDancesEnabled() && 
                        avatar.isAlive() && 
                        !avatar.isSpectator() ? DancePresenceClient.INSTANCE.dance(avatar.getUUID()) : null;
                    Blend blend = remotes.get(avatar.getUUID());
                    if (blend == null) {
                        if (remoteDance == null) {
                            return null;
                        }
                        remotes.put(avatar.getUUID(), blend = new Blend());
                    }
                    return blend.frame(changed, remoteDance == null ? null : remoteDance.dance(), remoteDance == null ? 0.0F : remoteDance.seconds());
                }
            } catch (LinkageError | RuntimeException failure) {
                if (avatar == Minecraft.getInstance().player) {
                    current = null;
                    local.clear();
                } else if (avatar != null) {
                    remotes.remove(avatar.getUUID());
                }
                return null;
            }
        }
    }

    private DanceController() {
    }

    static Pose mix(Pose pose, Pose pose2, float var2) {
        return new Pose(
            mix(pose.leftArm(), pose2.leftArm(), var2), 
            mix(pose.rightArm(), pose2.rightArm(), var2), 
            mix(pose.leftLeg(), pose2.leftLeg(), var2), 
            mix(pose.rightLeg(), pose2.rightLeg(), var2), 
            mix(pose.body(), pose2.body(), var2), 
            mix(pose.head(), pose2.head(), var2), 
            lerp(pose.rootX(), pose2.rootX(), var2), 
            lerp(pose.bounce(), pose2.bounce(), var2), 
            lerp(pose.rootZ(), pose2.rootZ(), var2), 
            lerp(floor(pose), floor(pose2), var2));
    }

    private static void publish() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            DancePresenceClient.INSTANCE.heartbeat(player.getUUID(), player.getGameProfile().name());
        }
    }

    public static DanceStyle current() {
        return current;
    }

    private static Joint mix(Joint joint, Joint joint2, float var2) {
        return new Joint(
            DancePose.arc(joint.x(), joint2.x(), var2), 
            DancePose.arc(joint.y(), joint2.y(), var2), 
            DancePose.arc(joint.z(), joint2.z(), var2), 
            lerp(joint.bend(), joint2.bend(), var2), 
            lerp(joint.wrist(), joint2.wrist(), var2));
    }

    public static void reset() {
        stop();
        local.clear();
        remotes.clear();
    }

    static boolean allowsPose(
        boolean var0, 
        boolean var1, 
        double var2, 
        boolean var4, 
        boolean var5, 
        boolean var6, 
        boolean var7, 
        boolean var8, 
        boolean var9) {
        return !var0 || var1 && var2 <= 0.003 && !var4 && !var5 && !var6 && !var7 && !var8 && !var9;
    }

    public static void stop() {
        boolean var0 = current != null;
        current = null;
        started = 0L;
        if (var0) {
            publish();
        }
    }

    public static void tick() {
        if (current == DanceStyle.MOGU && seconds() >= current.music) {
            stop();
        }
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (!GlobalsModule.isDancesEnabled() || 
            player == null || 
            !player.isAlive() || 
            player.isSpectator() || 
            !allowsPose(
            true, 
            player.onGround(), 
            player.getDeltaMovement()
            .horizontalDistanceSqr(), 
            player.isPassenger(), 
            player.isFallFlying(), 
            player.isInWater(), 
            EntityRenderGeometry.crouching(player), 
            player.isUsingItem(), 
            player.getCurrentSwing() != null) || 
            client.options.keyUp.isDown() || 
            client.options.keyDown.isDown() || 
            client.options.keyLeft.isDown() || 
            client.options.keyRight.isDown() || 
            client.options.keyJump.isDown()) {
            stop();
        }
        long var2 = now();
        remotes.values().removeIf(blend -> blend.idle(var2));
    }

    static long now() {
        long pausedAt2 = System.nanoTime();
        if (Minecraft.getInstance().isPaused()) {
            if (pausedAt == 0L) {
                pausedAt = pausedAt2;
            }
            return pausedAt - pausedTotal;
        } else {
            if (pausedAt != 0L) {
                pausedTotal = pausedTotal + (pausedAt2 - pausedAt);
                pausedAt = 0L;
            }
            return pausedAt2 - pausedTotal;
        }
    }

    static final class Blend {

        private long changed;

        private DanceStyle previous;

        private DanceStyle dance;

        private float weight;

        private long sampled;

        private float previousSeconds;

        private float seconds;

        private float previousWeight;

        private static float smooth(float var0) {
            return var0 * var0 * (3.0F - 2.0F * var0);
        }

        boolean idle(long var1) {
            return this.dance == null && (this.previous == null || var1 - this.changed > 3.6000001430511475E8);
        }

        void clear() {
            this.dance = this.previous = null;
            this.weight = this.previousWeight = this.seconds = this.previousSeconds = 0.0F;
            this.changed = this.sampled = 0L;
        }

        Frame frame(long changed, DanceStyle dance, float seconds) {
            boolean var5 = dance != null && 
                dance == this.dance && 
                Math.abs(seconds - (this.seconds + (float) (changed - this.sampled) / 1.0E9F)) > 0.1F;
            if (dance != this.dance || var5) {
                if (this.dance == null && this.previous != null && this.weight > 0.0F) {
                    this.previousSeconds = this.previousSeconds + (float) (changed - this.changed) / 1.0E9F;
                } else {
                    this.previous = this.dance;
                    this.previousSeconds = this.seconds + (float) (changed - this.sampled) / 1.0E9F;
                }
                this.previousWeight = this.weight;
                this.dance = dance;
                this.changed = changed;
            }
            if (dance != null) {
                this.seconds = seconds;
                this.sampled = changed;
            }
            float var6 = (float) (changed - this.changed) / 1.0E9F;
            float var7 = var6 >= 0.18F ? 1.0F : smooth(Math.max(0.0F, var6 / 0.18F));
            if (dance == null) {
                if (this.previous != null && !(var7 >= 1.0F)) {
                    this.weight = this.previousWeight * (1.0F - var7);
                    return new Frame(this.previous.pose(this.previousSeconds + var6), this.weight, this.previous, this.previousSeconds + var6);
                } else {
                    this.weight = 0.0F;
                    return null;
                }
            } else {
                Pose pose = dance.pose(seconds);
                if (this.previous != null && var7 < 1.0F) {
                    this.weight = this.previousWeight + (1.0F - this.previousWeight) * var7;
                    return new Frame(DanceController.mix(this.previous.pose(this.previousSeconds + var6), pose, var7), this.weight, dance, seconds);
                } else {
                    this.weight = this.previous != null ? 1.0F : this.previousWeight + (1.0F - this.previousWeight) * var7;
                    return new Frame(pose, this.weight, dance, seconds);
                }
            }
        }
    }

    public record Frame(Pose pose, float weight, DanceStyle dance, float seconds) {
    }
}
