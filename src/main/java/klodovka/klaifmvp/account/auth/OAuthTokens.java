package klodovka.klaifmvp.account.auth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

public record OAuthTokens(String access, String refresh) {

    // $VF: Removed empty exception range
    public static OAuthTokens fromJson(JsonObject json) {
        try {
            String stringOrThrow = AuthJson.getStringOrThrow(json, "access_token");
            String stringOrThrow2 = AuthJson.getStringOrThrow(json, "refresh_token");
            return new OAuthTokens(stringOrThrow, stringOrThrow2);
        } catch (Throwable failure) {
            throw new JsonParseException("Unable to parse MSTokens: ", failure);
        }
    }

    @Override
    public String toString() {
        return "MSTokens[redacted]";
    }
}
