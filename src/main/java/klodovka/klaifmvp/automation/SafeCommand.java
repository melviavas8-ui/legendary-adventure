package klodovka.klaifmvp.automation;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class SafeCommand {

    private static final Set<String> SAFE_ROOTS = Set.of("an", "anarchy", "home", "hub", "leave", "lobby", "quit", "server", "spawn");

    private static final int MAX_COMMAND_LENGTH = 64;

    private static final Pattern ARGUMENT = Pattern.compile("[A-Za-z0-9_.:-]{1,32}");

    private static boolean hasControlCharacter(String var0) {
        return var0.codePoints().anyMatch(Character::isISOControl);
    }

    private static boolean hasSafeArity(String var0, int var1) {
        return switch(var0) {
            case "an", "anarchy", "server" ->
                var1 == 1;
            case "home" ->
                var1 <= 1;
            default ->
                var1 == 0;
        };
    }

    public static Optional<String> normalize(String var0) {
        if (var0 == null) {
            return Optional.empty();
        } else {
            String var1 = var0.trim();
            if (var1.startsWith("/")) {
                var1 = var1.substring(1).trim();
            }
            if (!var1.isEmpty() && var1.length() <= 64 && !hasControlCharacter(var1)) {
                String[] values = var1.split("\\s+");
                String var3 = values[0].toLowerCase(Locale.ROOT);
                if (!SAFE_ROOTS.contains(var3)) {
                    return Optional.empty();
                } else {
                    for (int index = 1; index < values.length; index++) {
                        if (!ARGUMENT.matcher(values[index]).matches()) {
                            return Optional.empty();
                        }
                    }
                    if (!hasSafeArity(var3, values.length - 1)) {
                        return Optional.empty();
                    } else {
                        StringBuilder textBuilder = new StringBuilder(var3);
                        for (int index2 = 1; index2 < values.length; index2++) {
                            textBuilder.append(' ').append(values[index2]);
                        }
                        return Optional.of(textBuilder.toString());
                    }
                }
            } else {
                return Optional.empty();
            }
        }
    }

    private SafeCommand() {
    }
}
