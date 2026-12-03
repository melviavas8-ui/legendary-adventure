package klodovka.klaifmvp.render.hands;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

final class BayonetAnimation {

    private float previousHeight;

    private boolean exiting;

    private float time;

    private String phase;

    private float previousAttack;

    private Pose pose;

    private Pose from;

    private static final HashMap<String, Clip> CLIPS = load();

    private boolean inspectRequested;

    private int serial;

    private boolean heavyRequested;

    static final Pose REST = CLIPS.isEmpty() ? neutralPose() : CLIPS.get("idle1_m9").sample(0.0F);

    private String current = "draw_m9";

    private float blendDuration;

    private int variant;

    private float blendTime;

    private static Pose neutralPose() {
        Bone bone = new Bone(new Vector3f(), new Quaternionf());
        return new Pose(bone, bone, bone, bone, bone);
    }

    boolean attacking() {
        return this.current.startsWith("light_") || this.current.startsWith("heavy_");
    }

    void heavy() {
        this.heavyRequested = true;
    }

    private void start(String current, float blendDuration) {
        this.from = this.pose;
        this.current = current;
        this.time = this.blendTime = 0.0F;
        this.blendDuration = blendDuration;
    }

    float holsterHeight(float var1) {
        return this.exiting ? var1 : 0.0F;
    }

    void inspect() {
        if (!this.inspecting()) {
            this.inspectRequested = true;
        }
    }

    Pose step(float var1, float previousAttack, float previousHeight, boolean var4, boolean var5) {
        if (!isAvailable()) {
            return REST;
        } else {
            float var8 = Math.clamp(var1, 0.0F, 0.25F);
            boolean var6 = previousAttack > 0.001F && (this.previousAttack <= 0.001F || previousAttack + 0.08F < this.previousAttack);
            if (var6) {
                this.serial++;
                this.variant = Math.floorMod(this.serial, 2);
                this.inspectRequested = this.heavyRequested = false;
                this.start("light_" + (var5 ? "hit" : "miss") + (this.variant + 1) + "_m9", 0.2F);
            } else if (this.heavyRequested && !this.current.equals("draw_m9") && previousHeight < 0.03F && !var4) {
                this.heavyRequested = false;
                this.inspectRequested = false;
                this.variant = 2;
                this.start("heavy_" + (var5 ? "hit" : "miss") + "1_m9", 0.2F);
            } else if (this.inspectRequested && this.current.equals("idle1_m9") && previousHeight < 0.03F && !var4) {
                this.inspectRequested = false;
                this.start("lookat01_m9", 0.2F);
            } else if (this.inspecting() && (var4 || previousHeight > 0.06F)) {
                this.inspectRequested = false;
                this.start("idle1_m9", 0.2F);
            }
            this.time += var8;
            this.blendTime += var8;
            Clip clip = CLIPS.get(this.current);
            if (this.time >= clip.duration) {
                if (this.current.equals("idle1_m9")) {
                    this.time = this.time % clip.duration;
                } else {
                    this.start("idle1_m9", 0.2F);
                    clip = CLIPS.get(this.current);
                }
            }
            this.pose = this.from.blend(clip.sample(this.time), Math.min(1.0F, this.blendTime / this.blendDuration));
            if (previousHeight > this.previousHeight + 0.005F && !this.current.equals("draw_m9")) {
                this.exiting = true;
            }
            if (previousHeight < this.previousHeight - 0.01F) {
                this.exiting = false;
            }
            this.phase = this.exiting ? "holster" : (this.attacking() ? "slash" : (this.inspecting() ? "inspect" : (this.current.equals("draw_m9") ? "equip" : "idle")));
            this.previousAttack = previousAttack;
            this.previousHeight = previousHeight;
            return this.pose;
        }
    }

    int variant() {
        return this.variant;
    }

    void reset() {
        this.current = "draw_m9";
        this.time = this.previousAttack = this.previousHeight = 0.0F;
        this.blendTime = 1.0F;
        this.serial = -1;
        this.variant = 0;
        this.inspectRequested = this.heavyRequested = this.exiting = false;
        this.pose = this.from = source(this.current, 0.0F);
        this.phase = "equip";
    }

    BayonetAnimation() {
        this.phase = "equip";
        this.blendTime = 1.0F;
        this.blendDuration = 0.2F;
        this.serial = -1;
        this.pose = source("draw_m9", 0.0F);
        this.from = this.pose;
    }

    private static Bone bone(DataInputStream dataInputStream) throws IOException {
        Vector3f vector = new Vector3f(value(dataInputStream), value(dataInputStream), value(dataInputStream));
        Quaternionf quaternionf = new Quaternionf(value(dataInputStream), value(dataInputStream), value(dataInputStream), value(dataInputStream));
        if (!(quaternionf.lengthSquared() < 0.9F) && !(quaternionf.lengthSquared() > 1.1F)) {
            return new Bone(vector, quaternionf.normalize());
        } else {
            throw new IOException("Invalid M9 rotation");
        }
    }

    static Pose source(String var0, float var1) {
        Clip clip = CLIPS.get(var0);
        return clip == null ? REST : clip.sample(var1);
    }

    static boolean isAvailable() {
        return !CLIPS.isEmpty();
    }

    String phase() {
        return this.phase;
    }

    private static HashMap<String, Clip> load() {
        try {
            HashMap<String, Clip> map;
            try (InputStream resourceAsStream = BayonetAnimation.class.getResourceAsStream("/assets/daamky/models/cosmetics/m9.cs2-motion")) {
                if (resourceAsStream == null) {
                    throw new IOException("Missing CS2 M9 motion");
                }
                DataInputStream dataInputStream = new DataInputStream(resourceAsStream);
                if (dataInputStream.readInt() != 1295597875) {
                    throw new IOException("Unknown M9 motion format");
                }
                int var2 = dataInputStream.readInt();
                if (var2 < 6 || var2 > 20) {
                    throw new IOException("Invalid M9 clips");
                }
                HashMap<String, Clip> map2 = new HashMap();
                for (int index = 0; index < var2; index++) {
                    String uTF = dataInputStream.readUTF();
                    float duration = dataInputStream.readFloat();
                    int var7 = dataInputStream.readInt();
                    if (!Float.isFinite(duration) || duration <= 0.0F || duration > 20.0F || var7 < 2 || var7 > 1000) {
                        throw new IOException("Invalid M9 clip bounds");
                    }
                    float[] values = new float[var7];
                    Pose[] poses = new Pose[var7];
                    for (int index2 = 0; index2 < var7; index2++) {
                        values[index2] = value(dataInputStream);
                        if (index2 > 0 && values[index2] <= values[index2 - 1]) {
                            throw new IOException("Unordered M9 frames");
                        }
                        poses[index2] = new Pose(
                            bone(dataInputStream), 
                            bone(dataInputStream), 
                            bone(dataInputStream), 
                            bone(dataInputStream), 
                            bone(dataInputStream));
                    }
                    if (values[0] != 0.0F || Math.abs(values[var7 - 1] - duration) > 1.0E-4F) {
                        throw new IOException("Incomplete M9 clip");
                    }
                    if (map2.put(uTF, new Clip(duration, values, poses)) != null) {
                        throw new IOException("Duplicate M9 clip");
                    }
                }
                for (String var18 : new String[] { 
                    "idle1_m9", "draw_m9", "lookat01_m9", "light_hit1_m9", "light_hit2_m9", "light_miss1_m9", "light_miss2_m9", "heavy_hit1_m9", 
                    "heavy_miss1_m9" }) {
                    if (!map2.containsKey(var18)) {
                        throw new IOException("Missing M9 clip: " + var18);
                    }
                }
                if (dataInputStream.read() != -1) {
                    throw new IOException("Trailing M9 motion data");
                }
                map = map2;
            }
            return map;
        } catch (IOException failure) {
            LoggerFactory.getLogger(BayonetAnimation.class).error("M9 animation unavailable; keeping vanilla sword rendering", failure);
            return new HashMap<>();
        }
    }

    private static float value(DataInputStream dataInputStream) throws IOException {
        float var1 = dataInputStream.readFloat();
        if (!Float.isFinite(var1)) {
            throw new IOException("Invalid M9 value");
        } else {
            return var1;
        }
    }

    boolean inspecting() {
        return this.current.equals("lookat01_m9");
    }

    record Bone(Vector3f position, Quaternionf rotation) {

        Bone blend(Bone bone, float var2) {
            return new Bone(new Vector3f(this.position).lerp(bone.position, var2), new Quaternionf(this.rotation).slerp(bone.rotation, var2));
        }
    }

    record Clip(float duration, float[] times, Pose[] poses) {

        Pose sample(float var1) {
            if (var1 <= 0.0F) {
                return this.poses[0];
            } else if (var1 >= this.duration) {
                return this.poses[this.poses.length - 1];
            } else {
                int index = Math.min(this.poses.length - 2, (int) (var1 / this.duration * (this.poses.length - 1)));
                while (index > 0 && var1 < this.times[index]) {
                    index--;
                }
                while (index < this.poses.length - 2 && var1 > this.times[index + 1]) {
                    index++;
                }
                return this.poses[index].blend(this.poses[index + 1], (var1 - this.times[index]) / (this.times[index + 1] - this.times[index]));
            }
        }
    }

    record Pose(Bone knife, Bone hand, Bone other, Bone elbow, Bone otherElbow) {

        Pose blend(Pose pose, float var2) {
            return new Pose(
                this.knife.blend(pose.knife, var2), 
                this.hand.blend(pose.hand, var2), 
                this.other.blend(pose.other, var2), 
                this.elbow.blend(pose.elbow, var2), 
                this.otherElbow.blend(pose.otherElbow, var2));
        }
    }
}
