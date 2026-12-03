package klodovka.klaifmvp.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.function.Consumer;

public final class MenuConfig {

    private static JsonObject root;

    private static final Path PATH = ConfigFiles.resolve("menu.json");

    private static JsonObject data() {
        if (root != null) {
            return root;
        } else {
            JsonObject json = ConfigFiles.read(PATH);
            root = json != null ? json : new JsonObject();
            return root;
        }
    }

    private MenuConfig() {
    }

    public static void reset() {
        root = new JsonObject();
        ConfigFiles.write(PATH, root);
    }

    public static String getString(String var0, String var1) {
        JsonElement element = data().get(var0);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : var1;
    }

    public static double getDouble(String var0, double var1) {
        JsonElement element = data().get(var0);
        return element != null && element.isJsonPrimitive() ? element.getAsDouble() : var1;
    }

    public static void resetPreserving(String... values) {
        JsonObject root2 = new JsonObject();
        JsonObject json = data();
        if (values != null) {
            for (String var6 : values) {
                if (var6 != null && json.has(var6)) {
                    root2.add(var6, json.get(var6));
                }
            }
        }
        root = root2;
        ConfigFiles.write(PATH, root);
    }

    public static JsonArray getArray(String var0) {
        JsonElement element = data().get(var0);
        return element != null && element.isJsonArray() ? element.getAsJsonArray() : null;
    }

    public static boolean getBoolean(String var0, boolean var1) {
        JsonElement element = data().get(var0);
        return element != null && element.isJsonPrimitive() ? element.getAsBoolean() : var1;
    }

    public static void save(Consumer<JsonObject> consumer) {
        JsonObject json = data();
        consumer.accept(json);
        ConfigFiles.write(PATH, json);
    }

    public static float getFloat(String var0, float var1) {
        JsonElement element = data().get(var0);
        return element != null && element.isJsonPrimitive() ? element.getAsFloat() : var1;
    }

    public static int getInt(String var0, int var1) {
        JsonElement element = data().get(var0);
        return element != null && element.isJsonPrimitive() ? element.getAsInt() : var1;
    }
}
