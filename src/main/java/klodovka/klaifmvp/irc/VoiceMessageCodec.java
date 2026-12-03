package klodovka.klaifmvp.irc;

import java.util.Base64;

public final class VoiceMessageCodec {

    static final int MIN_SAMPLES = 4000;

    public static final int RATE = 16000;

    static final String CODEC = "ulaw16000";

    static final int MAX_SAMPLES = 240000;

    private VoiceMessageCodec() {
    }

    public static byte encodeSample(int var0) {
        int var1 = var0 >> 8 & 128;
        if (var1 != 0) {
            var0 = -var0;
        }
        int var4 = Math.min(var0, 32635) + 132;
        int var2 = 7;
        for (short var3 = 16384; var2 > 0 && (var4 & var3) == 0; var3 >>= 1) {
            var2--;
        }
        return (byte) (~(var1 | var2 << 4 | var4 >> var2 + 3 & 15));
    }

    static byte[] decode(String var0) {
        if (var0 != null && var0.length() <= 320000) {
            byte[] bytes = Base64.getDecoder().decode(var0);
            if (bytes.length >= 4000 && bytes.length <= 240000) {
                return bytes;
            } else {
                throw new IllegalArgumentException("Invalid voice duration");
            }
        } else {
            throw new IllegalArgumentException("Voice too large");
        }
    }

    public static byte[] pcm(byte[] bytes) {
        byte[] bytes2 = new byte[bytes.length * 2];
        for (int index = 0; index < bytes.length; index++) {
            int var3 = ~bytes[index] & 0xFF;
            int var4 = ((var3 & 15) << 3) + 132 << (var3 >> 4 & 7);
            var4 = (var3 & 128) != 0 ? 132 - var4 : var4 - 132;
            bytes2[index * 2] = (byte) var4;
            bytes2[index * 2 + 1] = (byte) (var4 >> 8);
        }
        return bytes2;
    }
}
