package klodovka.klaifmvp.voice;

final class AutomaticMicrophoneGain {

    private float automatic = 1.0F;

    private float previous = 1.0F;

    private static final float TARGET_RMS = 0.14F;

    void apply(byte[] bytes, float var2) {
        int var3 = bytes.length / 2;
        if (var3 != 0) {
            double var4 = 0.0;
            for (byte index = 0; index < bytes.length - 1; index += 2) {
                short var7 = (short) (bytes[index] & 255 | bytes[index + 1] << 8);
                var4 += (double) var7 * var7;
            }
            float var16 = (float) (Math.sqrt(var4 / var3) / 32768.0);
            float var17 = var16 > 5.0E-4F ? Math.clamp(0.14F / var16, 0.25F, 24.0F) : this.automatic;
            this.automatic = this.automatic + (var17 - this.automatic) * (var17 < this.automatic ? 0.8F : 0.5F);
            float var8 = var16 < 5.0E-4F ? Math.clamp(var16 / 5.0E-4F, 0.05F, 1.0F) : 1.0F;
            float previous = this.automatic * Math.clamp(var2, 0.25F, 4.0F) * var8;
            for (int index2 = 0; index2 < var3; index2++) {
                int index3 = index2 * 2;
                float var12 = this.previous + (previous - this.previous) * (index2 + 1.0F) / var3;
                float var13 = (short) (bytes[index3] & 255 | bytes[index3 + 1] << 8) * var12;
                float var14 = Math.abs(var13);
                if (var14 > 28000.0F) {
                    float var15 = var14 - 28000.0F;
                    var13 = Math.copySign(28000.0F + var15 / (1.0F + var15 / 2000.0F), var13);
                }
                int var18 = Math.clamp((long) Math.round(var13), -30000, 30000);
                bytes[index3] = (byte) var18;
                bytes[index3 + 1] = (byte) (var18 >> 8);
            }
            this.previous = previous;
        }
    }
}
