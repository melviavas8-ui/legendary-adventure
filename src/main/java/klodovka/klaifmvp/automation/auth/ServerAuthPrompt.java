package klodovka.klaifmvp.automation.auth;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public final class ServerAuthPrompt {

    private static final Pattern FORMATTING_CODE = Pattern.compile("(?i)§[0-9A-FK-ORX]");

    private static final Pattern ZERO_WIDTH = Pattern.compile("[\\u200B-\\u200D\\u2060\\uFEFF]");

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private static final Pattern REGISTER_COMMAND = Pattern.compile("(?<![\\p{L}\\p{N}_])/(?:register|reg)(?=\\s|$)", 66);

    private static final Pattern LOGIN_COMMAND = Pattern.compile("(?<![\\p{L}\\p{N}_])/(?:login|l)(?=\\s|$)", 66);

    private static final Pattern REGISTER_PROMPT = Pattern.compile("(?:\\b(?:please\\s+register|register\\s+(?:now|using|with|by))\\b|\\b(?:must\\s+|(?:need|required|have)\\s+to\\s+)register\\b|\\b(?:choose|create|set|repeat|confirm)\\s+(?:a\\s+|your\\s+)?password\\b|(?:зарегистриру(?:йтесь|йся)|необходимо\\s+зарегистрироваться)|(?:придумайте|создайте|повторите|подтвердите)\\s+(?:свой\\s+)?парол\\p{L}*|регистрац\\p{L}*\\s*[:\\-]?\\s*(?:введите\\s+)?парол\\p{L}*)", 66);

    private static final Pattern LOGIN_PROMPT = Pattern.compile("(?:\\bplease\\s+(?:login|log\\s+in)\\b|\\b(?:must\\s+|(?:need|required|have)\\s+to\\s+)(?:login|log\\s+in)\\b|\\b(?:enter|type|provide)\\s+(?:your\\s+)?password\\b|(?:авторизуйтесь|войдите)(?:\\s+в\\s+аккаунт)?|(?:введите|напишите|укажите)\\s+(?:свой\\s+)?парол\\p{L}*)", 66);

    private ServerAuthPrompt() {
    }

    public static Optional<Prompt> parse(String var0) {
        String var1 = normalize(var0);
        if (var1.isEmpty()) {
            return Optional.empty();
        } else if (REGISTER_COMMAND.matcher(var1).find() || REGISTER_PROMPT.matcher(var1).find()) {
            return Optional.of(Prompt.REGISTER);
        } else {
            return !LOGIN_COMMAND.matcher(var1).find() && !LOGIN_PROMPT.matcher(var1).find() ? Optional.empty() : Optional.of(Prompt.LOGIN);
        }
    }

    static String normalize(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = Normalizer.normalize(var0, Form.NFKC);
            var1 = FORMATTING_CODE.matcher(var1).replaceAll("");
            var1 = ZERO_WIDTH.matcher(var1).replaceAll("");
            var1 = WHITESPACE.matcher(var1).replaceAll(" ").trim();
            return var1.toLowerCase(Locale.ROOT);
        } else {
            return "";
        }
    }

    public static enum Prompt {

        LOGIN, REGISTER
    }
}
