package klodovka.klaifmvp.irc;

final class VoiceWaveform {

    static final int BARS = 36;

    private VoiceWaveform() {
    }

    static float[] envelope(String var0) {
        byte[] bytes = VoiceMessageCodec.pcm(VoiceMessageCodec.decode(var0));
        int var2 = bytes.length / 2;
        float[] values = new float[36];
        float var4 = 0.02F;
        for (int index = 0; index < 36; index++) {
            int var6 = index * var2 / 36;
            int var7 = (index + 1) * var2 / 36;
            double var8 = 0.0;
            for (int index2 = var6; index2 < var7; index2++) {
                short var11 = (short) (bytes[index2 * 2] & 255 | bytes[index2 * 2 + 1] << 8);
                var8 += (double) var11 * var11;
            }
            values[index] = (float) Math.sqrt(var8 / Math.max(1, var7 - var6)) / 32768.0F;
            var4 = Math.max(var4, values[index]);
        }
        for (int index3 = 0; index3 < 36; index3++) {
            values[index3] = (float) Math.sqrt(values[index3] / var4);
        }
        return values;
    }
}
