package klodovka.klaifmvp.util;

import java.awt.Color;
import java.util.Locale;
import java.util.Objects;

public final class Colors {

    public static final int GREEN = -16711936;

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    public static final int WHITE = -1;

    public static final int TRANSPARENT = 0;

    public static final int RED = -65536;

    public static final int BLACK = -16777216;

    public static final int BLUE = -16776961;

    public static boolean isColorChar(char var0) {
        return var0 == '#' || Character.digit(var0, 16) >= 0;
    }

    public static int red(int var0) {
        return var0 >> 16 & 0xFF;
    }

    public static int pack(int var0, int var1, int var2, int var3) {
        return clamp255(var3) << 24 | clamp255(var0) << 16 | clamp255(var1) << 8 | clamp255(var2);
    }

    private static Integer named(String var0) {
        return switch(var0) {
            case "RED" ->
                -65536;
            case "GREEN", "LIME" ->
                -16711936;
            case "BLUE" ->
                -16776961;
            case "WHITE" ->
                -1;
            case "BLACK" ->
                -16777216;
            case "YELLOW" ->
                rgb(255, 255, 0);
            case "CYAN", "AQUA" ->
                rgb(0, 255, 255);
            case "MAGENTA", "FUCHSIA", "PINK" ->
                rgb(255, 0, 255);
            case "PURPLE" ->
                rgb(128, 0, 128);
            case "ORANGE" ->
                rgb(255, 153, 101);
            case "GRAY", "GREY" ->
                rgb(128, 128, 128);
            case "TRANSPARENT" ->
                0;
            default ->
                null;
        };
    }

    public static int rgb(int var0, int var1, int var2) {
        return pack(var0, var1, var2, 255);
    }

    public static float[] hsv(int var0) {
        float var1 = red(var0) / 255.0F;
        float var2 = green(var0) / 255.0F;
        float var3 = blue(var0) / 255.0F;
        float var4 = Math.max(var1, Math.max(var2, var3));
        float var5 = Math.min(var1, Math.min(var2, var3));
        float var6 = var4 - var5;
        float var7;
        if (var6 == 0.0F) {
            var7 = 0.0F;
        } else if (var4 == var1) {
            var7 = (var2 - var3) / var6 % 6.0F;
        } else if (var4 == var2) {
            var7 = (var3 - var1) / var6 + 2.0F;
        } else {
            var7 = (var1 - var2) / var6 + 4.0F;
        }
        float var9 = var7 / 6.0F;
        if (var9 < 0.0F) {
            var9++;
        }
        float var8 = var4 == 0.0F ? 0.0F : var6 / var4;
        return new float[] { var9, var8, var4 };
    }

    public static int fromHsv(float var0, float var1, float var2, int var3) {
        float var4 = var0 - (float) Math.floor(var0);
        float var5 = clamp01(var1);
        float var6 = clamp01(var2);
        if (var5 == 0.0F) {
            int var13 = toChannel(var6);
            return pack(var13, var13, var13, var3);
        } else {
            float var7 = var4 * 6.0F;
            int var8 = (int) Math.floor(var7);
            float var9 = var7 - var8;
            float var10 = var6 * (1.0F - var5);
            float var11 = var6 * (1.0F - var5 * var9);
            float var12 = var6 * (1.0F - var5 * (1.0F - var9));
            return switch(var8 % 6) {
                case 0 ->
                    pack(toChannel(var6), toChannel(var12), toChannel(var10), var3);
                case 1 ->
                    pack(toChannel(var11), toChannel(var6), toChannel(var10), var3);
                case 2 ->
                    pack(toChannel(var10), toChannel(var6), toChannel(var12), var3);
                case 3 ->
                    pack(toChannel(var10), toChannel(var11), toChannel(var6), var3);
                case 4 ->
                    pack(toChannel(var12), toChannel(var10), toChannel(var6), var3);
                default ->
                    pack(toChannel(var6), toChannel(var10), toChannel(var11), var3);
            };
        }
    }

    public static int blue(int var0) {
        return var0 & 0xFF;
    }

    public static int alpha(int var0) {
        return var0 >>> 24 & 0xFF;
    }

    public static int hue(float var0) {
        return fromHsv(var0, 1.0F, 1.0F, 255);
    }

    public static String toHex(int var0) {
        char[] characters = new char[9];
        characters[0] = '#';
        writeHexByte(characters, 1, red(var0));
        writeHexByte(characters, 3, green(var0));
        writeHexByte(characters, 5, blue(var0));
        writeHexByte(characters, 7, alpha(var0));
        return new String(characters);
    }

    private static long parseHexDigits(String var0, int var1, int var2) {
        long var3 = 0L;
        for (int index = var1; index < var2; index++) {
            var3 = var3 << 4 | hexDigit(var0.charAt(index));
        }
        return var3;
    }

    public static int multiplyAlpha(int var0, float var1) {
        return withAlpha(var0, Math.round(alpha(var0) * clamp01(var1)));
    }

    public static int multiplyRgb(int var0, float var1) {
        float var2 = var1 < 0.0F ? 0.0F : var1;
        return pack(Math.round(red(var0) * var2), Math.round(green(var0) * var2), Math.round(blue(var0) * var2), alpha(var0));
    }

    public static int rgba(float var0, float var1, float var2, float var3) {
        return pack(toChannel(var0), toChannel(var1), toChannel(var2), toChannel(var3));
    }

    public static int rgba(int var0, int var1, int var2, int var3) {
        return pack(var0, var1, var2, var3);
    }

    public static int withAlpha(int var0, int var1) {
        return clamp255(var1) << 24 | var0 & 16777215;
    }

    private static float clamp01(float var0) {
        return var0 < 0.0F ? 0.0F : Math.min(var0, 1.0F);
    }

    public static int lerp(int var0, int var1, float var2) {
        float var3 = clamp01(var2);
        return pack(Math.round(red(var0) + (red(var1) - red(var0)) * var3), Math.round(green(var0) + (green(var1) - green(var0)) * var3), Math.round(blue(var0) + (blue(var1) - blue(var0)) * var3), Math.round(alpha(var0) + (alpha(var1) - alpha(var0)) * var3));
    }

    public static int green(int var0) {
        return var0 >> 8 & 0xFF;
    }

    public static int withAlpha(int var0, float var1) {
        return withAlpha(var0, toChannel(var1));
    }

    private static int clamp255(int var0) {
        return var0 < 0 ? 0 : Math.min(var0, 255);
    }

    private static int toChannel(float var0) {
        return clamp255(Math.round(clamp01(var0) * 255.0F));
    }

    private static int hexDigit(char var0) {
        int var1 = Character.digit(var0, 16);
        if (var1 < 0) {
            throw new IllegalArgumentException("Invalid hex digit: " + var0);
        } else {
            return var1;
        }
    }

    public static int applyAlpha(int var0, float var1) {
        return withAlpha(var0, var1);
    }

    public static int fromHex(String var0) {
        if (var0 == null) {
            throw new IllegalArgumentException("Hex string cannot be null");
        } else {
            String var1 = normalize(var0);
            int var2 = var1.length();
            if (var2 != 6 && var2 != 8) {
                throw new IllegalArgumentException("Expected 6 or 8 hex digits, got " + var2);
            } else {
                long hexDigits = parseHexDigits(var1, 0, var2);
                return var2 == 6 ? pack((int) (hexDigits >> 16) & 0xFF, (int) (hexDigits >> 8) & 0xFF, (int) hexDigits & 0xFF, 255) : pack((int) (hexDigits >> 24) & 0xFF, (int) (hexDigits >> 16) & 0xFF, (int) (hexDigits >> 8) & 0xFF, (int) hexDigits & 0xFF);
            }
        }
    }

    public static int pack(Color color) {
        Objects.requireNonNull(color, "color");
        return pack(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
    }

    public static int fade(int var0, int var1, int var2, int var3) {
        int var4 = (int) ((System.currentTimeMillis() / Math.max(1, var0) + var1) % 360L);
        var4 = var4 >= 180 ? 360 - var4 : var4;
        return lerp(var2, var3, var4 / 180.0F);
    }

    private static String normalize(String var0) {
        String var1 = var0.trim();
        if (var1.startsWith("#")) {
            var1 = var1.substring(1);
        }
        return var1.toUpperCase(Locale.ROOT);
    }

    private Colors() {
    }

    private static void writeHexByte(char[] characters, int index, int var2) {
        characters[index] = HEX[var2 >>> 4 & 15];
        characters[index + 1] = HEX[var2 & 15];
    }

    // $VF: Removed empty exception range
    public static Integer parse(String var0) {
        if (var0 == null) {
            return null;
        } else {
            String var1 = normalize(var0);
            if (var1.isEmpty()) {
                return null;
            } else {
                Integer var2 = named(var1);
                if (var2 != null) {
                    return var2;
                } else {
                    try {
                        return switch(var1.length()) {
                            case 3 ->
                                pack(hexDigit(var1.charAt(0)) * 17, hexDigit(var1.charAt(1)) * 17, hexDigit(var1.charAt(2)) * 17, 255);
                            case 4 ->
                                pack(hexDigit(var1.charAt(0)) * 17, hexDigit(var1.charAt(1)) * 17, hexDigit(var1.charAt(2)) * 17, hexDigit(var1.charAt(3)) * 17);
                            default ->
                                null;
                            case 6, 8 ->
                                fromHex(var1);
                        };
                    } catch (IllegalArgumentException failure) {
                        return null;
                    }
                }
            }
        }
    }
}
