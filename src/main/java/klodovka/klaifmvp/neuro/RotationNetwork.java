package klodovka.klaifmvp.neuro;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public final class RotationNetwork {

    private final float[] inputBias;

    private final float[] hiddenGate;

    private final float[] outputScratch;

    private final int mixtures;

    private final int hiddenSize;

    private final float[] errorCurve;

    public static final int FEATURES = 17;

    private final float[][] hiddenWeights;

    private final int freezeCut;

    private final float[][] inputWeights;

    private final float[] hiddenBias;

    private static final float RHO_LIMIT = 0.95F;

    private final float[][] outputWeights;

    private final float[] outputBias;

    private final float[] inputGate;

    private final float pitchLimit;

    private final float yawLimit;

    private static float[] vector(JsonArray array) {
        float[] values = new float[array.size()];
        for (int index = 0; index < array.size(); index++) {
            values[index] = array.get(index).getAsFloat();
            if (!Float.isFinite(values[index])) {
                throw new IllegalArgumentException("Non-finite neuro weight");
            }
        }
        return values;
    }

    public RotationNetwork(JsonObject json) {
        if (json == null || !json.has("features") || json.get("features").getAsInt() != 17) {
            throw new IllegalArgumentException("Unsupported neuro feature layout");
        } else if (json.has("units") && "deg".equals(json.get("units").getAsString())) {
            this.hiddenSize = json.get("hidden").getAsInt();
            this.mixtures = json.get("mix").getAsInt();
            this.freezeCut = Math.max(1, json.has("freezeCut") ? json.get("freezeCut").getAsInt() : 12);
            JsonArray asJsonArray = json.getAsJsonArray("limits");
            this.yawLimit = asJsonArray.get(0).getAsFloat();
            this.pitchLimit = asJsonArray.get(1).getAsFloat();
            if (Float.isFinite(this.yawLimit) && 
                !(this.yawLimit <= 0.0F) && 
                !(this.yawLimit > 180.0F) && 
                Float.isFinite(this.pitchLimit) && 
                !(this.pitchLimit <= 0.0F) && 
                !(this.pitchLimit > 180.0F)) {
                this.errorCurve = json.has("error") ? vector(json.getAsJsonArray("error")) : new float[0];
                for (int index = 0; index < this.errorCurve.length; index++) {
                    if (this.errorCurve[index] < 0.0F || index > 0 && this.errorCurve[index] < this.errorCurve[index - 1]) {
                        throw new IllegalArgumentException("Invalid neuro error quantiles");
                    }
                }
                JsonObject asJsonObject = json.getAsJsonObject("gru");
                this.inputWeights = matrix(asJsonObject.getAsJsonArray("wi"));
                this.hiddenWeights = matrix(asJsonObject.getAsJsonArray("wh"));
                this.inputBias = vector(asJsonObject.getAsJsonArray("bi"));
                this.hiddenBias = vector(asJsonObject.getAsJsonArray("bh"));
                JsonObject asJsonObject2 = json.getAsJsonObject("out");
                this.outputWeights = matrix(asJsonObject2.getAsJsonArray("w"));
                this.outputBias = vector(asJsonObject2.getAsJsonArray("b"));
                this.validateShape();
                this.inputGate = new float[this.hiddenSize * 3];
                this.hiddenGate = new float[this.hiddenSize * 3];
                this.outputScratch = new float[this.outputWeights.length];
            } else {
                throw new IllegalArgumentException("Invalid neuro rotation limits");
            }
        } else {
            throw new IllegalArgumentException("Neuro model must use degree units");
        }
    }

    public int pickMixture(float[] values, float var2) {
        float var3 = values[1];
        for (int index = 1; index < this.mixtures; index++) {
            var3 = Math.max(var3, values[1 + 6 * index]);
        }
        float var7 = 0.0F;
        for (int index2 = 0; index2 < this.mixtures; index2++) {
            var7 += (float) Math.exp(values[1 + 6 * index2] - var3);
        }
        float var8 = var2 * var7;
        for (int index3 = 0; index3 < this.mixtures; index3++) {
            var8 -= (float) Math.exp(values[1 + 6 * index3] - var3);
            if (var8 <= 0.0F) {
                return index3;
            }
        }
        return this.mixtures - 1;
    }

    public static float freezeProbability(float var0) {
        return sigmoid(var0);
    }

    public float sampleError(float var1) {
        if (this.errorCurve.length == 0) {
            return 0.0F;
        } else {
            float var2 = Math.clamp(var1, 0.0F, 1.0F) * (this.errorCurve.length - 1);
            int index = (int) var2;
            return index >= this.errorCurve.length - 1 ? this.errorCurve[this.errorCurve.length - 1] : this.errorCurve[index] + (this.errorCurve[index + 1] - this.errorCurve[index]) * (var2 - index);
        }
    }

    public float[] forward(float[] values, float[] values2) {
        if (values.length == 17 && values2.length == this.hiddenSize) {
            for (int index = 0; index < this.hiddenSize * 3; index++) {
                float var4 = this.inputBias[index];
                for (int index2 = 0; index2 < values.length; index2++) {
                    var4 += this.inputWeights[index][index2] * values[index2];
                }
                this.inputGate[index] = var4;
                float var12 = this.hiddenBias[index];
                for (int index3 = 0; index3 < values2.length; index3++) {
                    var12 += this.hiddenWeights[index][index3] * values2[index3];
                }
                this.hiddenGate[index] = var12;
            }
            for (int index4 = 0; index4 < this.hiddenSize; index4++) {
                float var10 = sigmoid(this.inputGate[index4] + this.hiddenGate[index4]);
                float var13 = sigmoid(this.inputGate[this.hiddenSize + index4] + this.hiddenGate[this.hiddenSize + index4]);
                float var15 = (float) Math.tanh(this.inputGate[this.hiddenSize * 2 + index4] + var10 * this.hiddenGate[this.hiddenSize * 2 + index4]);
                float var7 = (1.0F - var13) * var15 + var13 * values2[index4];
                values2[index4] = Float.isFinite(var7) ? var7 : 0.0F;
            }
            for (int index5 = 0; index5 < this.outputScratch.length; index5++) {
                float var11 = this.outputBias[index5];
                for (int index6 = 0; index6 < values2.length; index6++) {
                    var11 += this.outputWeights[index5][index6] * values2[index6];
                }
                this.outputScratch[index5] = var11;
            }
            return this.outputScratch;
        } else {
            throw new IllegalArgumentException("Invalid neuro tensor shape");
        }
    }

    private static float[][] matrix(JsonArray array) {
        float[][] matrix = new float[array.size()][];
        for (int index = 0; index < array.size(); index++) {
            matrix[index] = vector(array.get(index).getAsJsonArray());
        }
        return matrix;
    }

    private void validateShape() {
        if (this.hiddenSize > 0 && 
            this.mixtures > 0 && 
            this.inputWeights.length == this.hiddenSize * 3 && 
            this.hiddenWeights.length == this.hiddenSize * 3 && 
            this.inputBias.length == this.hiddenSize * 3 && 
            this.hiddenBias.length == this.hiddenSize * 3 && 
            this.outputWeights.length == 1 + this.mixtures * 6 && 
            this.outputBias.length == this.outputWeights.length) {
            for (float[] values : this.inputWeights) {
                if (values.length != 17) {
                    throw new IllegalArgumentException("Broken input weights");
                }
            }
            for (float[] values2 : this.hiddenWeights) {
                if (values2.length != this.hiddenSize) {
                    throw new IllegalArgumentException("Broken hidden weights");
                }
            }
            for (float[] values3 : this.outputWeights) {
                if (values3.length != this.hiddenSize) {
                    throw new IllegalArgumentException("Broken output weights");
                }
            }
        } else {
            throw new IllegalArgumentException("Broken neuro model dimensions");
        }
    }

    public int freezeCut() {
        return this.freezeCut;
    }

    public float[] newState() {
        return new float[this.hiddenSize];
    }

    public static float correlation(float var0) {
        return (float) Math.tanh(var0) * 0.95F;
    }

    private static float sigmoid(float var0) {
        return 1.0F / (1.0F + (float) Math.exp(-var0));
    }

    public float sampleStep(float var1, float var2, boolean var3, float var4, float var5) {
        float var6 = (float) Math.exp(Math.clamp(var2, -4.0F, 1.5F));
        float var7 = Math.clamp(var1 + var5 * var6 * var4, -8.0F, 8.0F);
        float var8 = var3 ? this.yawLimit : this.pitchLimit;
        return Math.clamp((float) Math.sinh(var7), -var8, var8);
    }
}
