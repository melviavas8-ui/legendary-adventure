package klodovka.klaifmvp.account.auth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record MinecraftProfile(UUID uuid, String name) {

    private static final Pattern UUID_DASHLESS = Pattern.compile("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})");

    private static final String UUID_DASHED = "$1-$2-$3-$4-$5";

    // $VF: Removed empty exception range
    public static MinecraftProfile fromJson(JsonObject json) {
        try {
            String stringOrThrow = AuthJson.getStringOrThrow(json, "id");
            String stringOrThrow2 = AuthJson.getStringOrThrow(json, "name");
            Matcher matcher = UUID_DASHLESS.matcher(stringOrThrow);
            if (!matcher.matches()) {
                throw new IllegalStateException("Invalid UUID: " + stringOrThrow);
            } else {
                stringOrThrow = matcher.replaceAll("$1-$2-$3-$4-$5");
                UUID uUID = UUID.fromString(stringOrThrow);
                return new MinecraftProfile(uUID, stringOrThrow2);
            }
        } catch (Throwable failure) {
            throw new JsonParseException("Unable to parse MCProfile: ", failure);
        }
    }
}
