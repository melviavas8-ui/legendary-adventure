package klodovka.klaifmvp.automation.mining;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;

public record MineTimer(String nextType, int initialSeconds, long startedAtMillis) {

    public String formattedTime(long var1) {
        int var3 = this.secondsLeft(var1);
        return String.format(Locale.ROOT, "%02d:%02d", var3 / 60, var3 % 60);
    }

    public int secondsLeft(long var1) {
        long var3 = Math.max(0L, var1 - this.startedAtMillis) / 1000L;
        return (int) Math.max(0L, this.initialSeconds - var3);
    }

    public MineTimer(String nextType, int initialSeconds, long startedAtMillis) {
        nextType = sanitizeDisplayText(nextType);
        nextType = nextType.isBlank() ? "Unknown" : nextType;
        initialSeconds = Math.max(0, initialSeconds);
        this.nextType = nextType;
        this.initialSeconds = initialSeconds;
        this.startedAtMillis = startedAtMillis;
    }

    private static boolean isUiGlyph(int var0) {
        return var0 >= 32 && var0 <= 126 || var0 >= 1024 && var0 <= 1119;
    }

    static String sanitizeDisplayText(String var0) {
        if (var0 == null) {
            return "";
        } else {
            String var1 = Normalizer.normalize(var0, Form.NFKC).replaceAll("(?i)§[0-9A-FK-ORX]", "");
            StringBuilder textBuilder = new StringBuilder(var1.length());
            boolean var3 = false;
            int var4 = 0;
            while (var4 < var1.length()) {
                int var5 = var1.codePointAt(var4);
                var4 += Character.charCount(var5);
                if (var5 == 8211 || var5 == 8212 || var5 == 8722) {
                    var5 = 45;
                } else if (var5 == 8216 || var5 == 8217) {
                    var5 = 39;
                } else if (var5 == 8220 || var5 == 8221) {
                    var5 = 34;
                }
                if (Character.isWhitespace(var5)) {
                    if (!var3 && !textBuilder.isEmpty()) {
                        textBuilder.append(' ');
                        var3 = true;
                    }
                } else if (isUiGlyph(var5)) {
                    textBuilder.appendCodePoint(var5);
                    var3 = false;
                }
            }
            return textBuilder.toString().trim();
        }
    }

    public boolean isExpired(long var1) {
        return this.secondsLeft(var1) == 0;
    }
}
