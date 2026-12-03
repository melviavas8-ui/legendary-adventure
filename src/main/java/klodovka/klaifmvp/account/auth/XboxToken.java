package klodovka.klaifmvp.account.auth;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

public record XboxToken(String token, String hash) {

    // $VF: Removed empty exception range
    public static XboxToken fromJson(JsonObject json) {
        try {
            String stringOrThrow = AuthJson.getStringOrThrow(json, "Token");
            JsonObject objectOrThrow = AuthJson.getObjectOrThrow(json, "DisplayClaims");
            JsonArray arrayOrThrow = AuthJson.getArrayOrThrow(objectOrThrow, "xui");
            int var4 = arrayOrThrow.size();
            if (var4 != 1) {
                throw new IllegalArgumentException("Unexpected 'xui' size: " + var4);
            } else {
                JsonElement element = arrayOrThrow.get(0);
                if (!element.isJsonObject()) {
                    throw new IllegalArgumentException("Entry of 'xui' is not a JSON object: " + element);
                } else {
                    JsonObject asJsonObject = element.getAsJsonObject();
                    String stringOrThrow2 = AuthJson.getStringOrThrow(asJsonObject, "uhs");
                    return new XboxToken(stringOrThrow, stringOrThrow2);
                }
            }
        } catch (Throwable failure) {
            throw new JsonParseException("Unable to parse XHashedToken: ", failure);
        }
    }

    @Override
    public String toString() {
        return "XHashedToken[redacted]";
    }
}
