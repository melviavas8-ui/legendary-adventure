package klodovka.klaifmvp.account.auth;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

public final class AuthJson {

    public static final Gson GSON = new Gson();

    private AuthJson() {
        throw new AssertionError("No instances.");
    }

    public static String getStringOrThrow(JsonObject json, String var1) {
        try {
            return json.get(var1).getAsString();
        } catch (Throwable failure) {
            throw new JsonParseException("Expected to have string '" + var1 + "': ", failure);
        }
    }

    public static int getIntOrThrow(JsonObject json, String var1) {
        try {
            return json.get(var1).getAsInt();
        } catch (Throwable failure) {
            throw new JsonParseException("Expected to have int '" + var1 + "': ", failure);
        }
    }

    public static boolean getBooleanOrThrow(JsonObject json, String var1) {
        try {
            return json.get(var1).getAsBoolean();
        } catch (Throwable failure) {
            throw new JsonParseException("Expected to have boolean '" + var1 + "': ", failure);
        }
    }

    public static long getLongOrThrow(JsonObject json, String var1) {
        try {
            return json.get(var1).getAsLong();
        } catch (Throwable failure) {
            throw new JsonParseException("Expected to have long '" + var1 + "': ", failure);
        }
    }

    public static JsonArray getArrayOrThrow(JsonObject json, String var1) {
        try {
            return json.get(var1).getAsJsonArray();
        } catch (Throwable failure) {
            throw new JsonParseException("Expected to have array '" + var1 + "': ", failure);
        }
    }

    public static JsonObject getObjectOrThrow(JsonObject json, String var1) {
        try {
            return json.get(var1).getAsJsonObject();
        } catch (Throwable failure) {
            throw new JsonParseException("Expected to have object '" + var1 + "': ", failure);
        }
    }
}
