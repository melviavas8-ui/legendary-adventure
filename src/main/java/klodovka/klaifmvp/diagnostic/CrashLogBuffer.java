package klodovka.klaifmvp.diagnostic;

import java.util.ArrayDeque;

final class CrashLogBuffer {

    private static final int MAX_CHARACTERS = 131072;

    private static final ArrayDeque<String> ENTRIES = new ArrayDeque<>();

    private static final int MAX_ENTRY_CHARACTERS = 4096;

    private static int characters;

    static synchronized String snapshot() {
        return ENTRIES.isEmpty() ? "No application log events captured yet.\n" : String.join("", ENTRIES);
    }

    static synchronized void append(String var0, String var1) {
        String var2 = var0 + (var1.length() > 4096 ? var1.substring(0, 4096) + " [truncated]" : var1) + "\n";
        if (var2.length() > 4096) {
            var2 = var2.substring(0, 4095) + "\n";
        }
        ENTRIES.addLast(var2);
        characters = characters + var2.length();
        while (characters > 131072) {
            characters = characters - ENTRIES.removeFirst().length();
        }
    }

    private CrashLogBuffer() {
    }
}
