package klodovka.klaifmvp.dance;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import klodovka.klaifmvp.dance.DanceStyle.Joint;
import klodovka.klaifmvp.dance.DanceStyle.Pose;

public final class DanceClip {

    private final float[] lag;

    private static final String[] PARTS = new String[] { 
        "leftArm", "rightArm", "leftLeg", "rightLeg", "body", "head", "root", "leftFoot", 
        "rightFoot", "leftHand", "rightHand" };

    private final float[] times;

    private final float[][] slopes;

    private final float[] turns;

    private final boolean hips;

    private static final int CHANNELS = PARTS.length * 4;

    private final float[][] values;

    private final boolean footwork;

    private float channel(float var1, int index) {
        float var3 = var1 - (float) Math.floor(var1);
        int index2 = this.times.length - 1;
        for (int index3 = 0; index3 + 1 < this.times.length; index3++) {
            if (var3 < this.times[index3 + 1]) {
                index2 = index3;
                break;
            }
        }
        int index4 = (index2 + 1) % this.times.length;
        float var6 = index4 == 0 ? 1.0F - this.times[index2] : this.times[index4] - this.times[index2];
        float var7 = (var3 - this.times[index2]) / var6;
        float var8 = var7 * var7;
        float var9 = var8 * var7;
        float var10 = index4 == 0 ? this.values[0][index] + this.turns[index] : this.values[index4][index];
        return (2.0F * var9 - 3.0F * var8 + 1.0F) * this.values[index2][index] + (var9 - 2.0F * var8 + var7) * var6 * this.slopes[index2][index] + (-2.0F * var9 + 3.0F * var8) * var10 + (var9 - var8) * var6 * this.slopes[index4][index];
    }

    private static float wrap(float var0) {
        float var1 = (float) (Math.PI * 2);
        return var0 - var1 * (float) Math.floor((var0 + Math.PI) / var1);
    }

    private DanceClip(float[] times, float[][] values, float[] lag, boolean footwork, boolean hips) {
        this.turns = new float[CHANNELS];
        this.times = times;
        this.values = values;
        this.lag = lag;
        this.footwork = footwork;
        this.hips = hips;
        int index = times.length - 1;
        for (int index2 = 0; index2 < CHANNELS; index2++) {
            if (rotation(index2)) {
                for (int index3 = 1; index3 < times.length; index3++) {
                    values[index3][index2] = values[index3 - 1][index2] + arc(values[index3][index2] - values[index3 - 1][index2]);
                }
                this.turns[index2] = values[index][index2] + arc(values[0][index2] - values[index][index2]) - values[0][index2];
            }
        }
        this.slopes = new float[times.length][CHANNELS];
        for (int index4 = 0; index4 < times.length; index4++) {
            for (int index5 = 0; index5 < CHANNELS; index5++) {
                this.slopes[index4][index5] = this.slope(index4, index5);
            }
        }
    }

    static DanceClip parse(JsonObject json) {
        JsonArray asJsonArray = json.getAsJsonArray("frames");
        if (asJsonArray.size() < 2) {
            throw new IllegalArgumentException("Dance needs at least two poses");
        } else {
            float[] values = new float[asJsonArray.size()];
            float[][] matrix = new float[asJsonArray.size()][CHANNELS];
            boolean footwork = asJsonArray.get(0).getAsJsonObject().has("leftFoot");
            JsonArray asJsonArray2 = asJsonArray.get(0).getAsJsonObject().getAsJsonArray("root");
            boolean hips = footwork || asJsonArray2 != null && asJsonArray2.size() == 4;
            int index = 0;
            while (index < asJsonArray.size()) {
                JsonObject asJsonObject = asJsonArray.get(index).getAsJsonObject();
                if (asJsonObject.has("leftFoot") == footwork && asJsonObject.has("rightFoot") == footwork) {
                    if (!footwork || asJsonObject.has("root") && asJsonObject.getAsJsonArray("root").size() == 4) {
                        values[index] = asJsonObject.get("time").getAsFloat();
                        if (Float.isFinite(values[index]) && 
                            !(values[index] < 0.0F) && 
                            !(values[index] >= 1.0F) && 
                            (index == 0 ? values[index] == 0.0F : !(values[index] <= values[index - 1]))) {
                            for (int index2 = 0; index2 < PARTS.length; index2++) {
                                JsonArray asJsonArray3 = asJsonObject.getAsJsonArray(PARTS[index2]);
                                if (asJsonArray3 != null) {
                                    if ((index2 == 7 || index2 == 8) && asJsonArray3.size() != 3) {
                                        throw new IllegalArgumentException("Foot position needs three channels");
                                    }
                                    if (asJsonArray3.size() > 4) {
                                        throw new IllegalArgumentException("Invalid joint channels");
                                    }
                                    for (int index3 = 0; index3 < asJsonArray3.size(); index3++) {
                                        float asFloat = asJsonArray3.get(index3).getAsFloat();
                                        if (!Float.isFinite(asFloat) || Math.abs(asFloat) > (index2 >= 6 && index2 <= 8 ? 12 : 180)) {
                                            throw new IllegalArgumentException("Invalid joint value");
                                        }
                                        if ((index2 == 7 || index2 == 8) && index3 == 1 && asFloat < 0.0F) {
                                            throw new IllegalArgumentException("Foot lift cannot be below the floor");
                                        }
                                        matrix[index][index2 * 4 + index3] = index2 >= 6 && 
                                            index2 <= 8 ? asFloat : (float) Math.toRadians(asFloat);
                                    }
                                }
                            }
                            index++;
                            continue;
                        }
                        throw new IllegalArgumentException("Invalid dance frame time");
                    }
                    throw new IllegalArgumentException("Footwork requires an explicit hip drop in root[3]");
                }
                throw new IllegalArgumentException("Both feet must be authored in every frame");
            }
            float[] values2 = new float[CHANNELS];
            if (json.has("lag")) {
                JsonObject asJsonObject2 = json.getAsJsonObject("lag");
                for (int index4 = 0; index4 < PARTS.length; index4++) {
                    JsonArray asJsonArray4 = asJsonObject2.getAsJsonArray(PARTS[index4]);
                    if (asJsonArray4 != null) {
                        if (asJsonArray4.size() > 4) {
                            throw new IllegalArgumentException("Invalid lag channels");
                        }
                        for (int index5 = 0; index5 < asJsonArray4.size(); index5++) {
                            float asFloat2 = asJsonArray4.get(index5).getAsFloat();
                            if (!Float.isFinite(asFloat2) || Math.abs(asFloat2) > 0.1F) {
                                throw new IllegalArgumentException("Invalid joint lag");
                            }
                            values2[index4 * 4 + index5] = asFloat2;
                        }
                    }
                }
            }
            return new DanceClip(values, matrix, values2, footwork, hips);
        }
    }

    private static boolean rotation(int var0) {
        return var0 < 24 && var0 % 4 < 3;
    }

    static DanceClip load(String var0) {
        String var1 = "/assets/daamky/emotes/" + var0 + ".json";
        try {
            DanceClip danceClip;
            try (InputStream resourceAsStream = DanceClip.class.getResourceAsStream(var1)) {
                if (resourceAsStream == null) {
                    throw new IllegalStateException("Missing dance: " + var1);
                }
                danceClip = parse(JsonParser.parseReader(new InputStreamReader(resourceAsStream, StandardCharsets.UTF_8))
                    .getAsJsonObject());
            }
            return danceClip;
        } catch (Exception failure) {
            throw new IllegalStateException("Cannot load dance " + var0, failure);
        }
    }

    public Pose sample(float var1) {
        if (!Float.isFinite(var1)) {
            var1 = 0.0F;
        }
        float var2 = var1 - (float) Math.floor(var1);
        float[] values = new float[CHANNELS];
        for (int index = 0; index < values.length; index++) {
            values[index] = this.channel(var2 - this.lag[index], index);
            if (rotation(index)) {
                values[index] = wrap(values[index]);
            }
        }
        Joint joint2 = this.footwork ? foot(values, 28, 9) : joint(values, 8);
        Joint joint3 = this.footwork ? foot(values, 32, 13) : joint(values, 12);
        return new Pose(
            arm(values, 0, 36), 
            arm(values, 4, 40), 
            joint2, 
            joint3, 
            joint(values, 16), 
            joint(values, 20), 
            values[24], 
            values[25], 
            values[26], 
            this.hips ? values[27] : Float.NaN);
    }

    private static float arc(float var0) {
        float var1 = (float) (Math.PI * 2);
        float var2 = var0 % var1;
        if (var2 > Math.PI) {
            var2 -= var1;
        }
        if (var2 < -Math.PI) {
            var2 += var1;
        }
        return var2;
    }

    private static Joint arm(float[] values, int index, int index2) {
        return new Joint(values[index], values[index + 1], values[index + 2], values[index + 3], values[index2]);
    }

    private float slope(int index, int index2) {
        int index3 = (index + this.times.length - 1) % this.times.length;
        int index4 = (index + 1) % this.times.length;
        float var5 = index == 0 ? 1.0F - this.times[index3] : this.times[index] - this.times[index3];
        float var6 = index4 == 0 ? 1.0F - this.times[index] : this.times[index4] - this.times[index];
        if (var5 > 0.0F && var6 > 0.0F && Float.isFinite(var5) && Float.isFinite(var6)) {
            float var7 = index == 0 ? this.values[index3][index2] - this.turns[index2] : this.values[index3][index2];
            float var8 = index4 == 0 ? this.values[0][index2] + this.turns[index2] : this.values[index4][index2];
            float var9 = (this.values[index][index2] - var7) / var5;
            float var10 = (var8 - this.values[index][index2]) / var6;
            if (var9 * var10 <= 0.0F) {
                return 0.0F;
            } else {
                float var11 = 2.0F * var6 + var5;
                float var12 = var6 + 2.0F * var5;
                float var13 = (var11 + var12) / (var11 / var9 + var12 / var10);
                if (!Float.isFinite(var13)) {
                    throw new IllegalArgumentException("Invalid dance slope");
                } else {
                    return var13;
                }
            }
        } else {
            throw new IllegalArgumentException("Invalid cyclic dance interval");
        }
    }

    private static Joint foot(float[] values, int index, int index2) {
        return DanceFootSolver.solve(
            values[index], 
            values[index + 1], 
            values[index + 2], 
            values[24], 
            values[27] + values[25], 
            values[26], 
            values[index2]);
    }

    private static Joint joint(float[] values, int index) {
        return new Joint(values[index], values[index + 1], values[index + 2], values[index + 3]);
    }
}
