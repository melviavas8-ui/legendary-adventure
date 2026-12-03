package klodovka.klaifmvp.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;

public final class BlockEspStore {

    private int revision;

    private final List<Entry> entries;

    private final Path path = ConfigFiles.resolve("temp/blockesp.json");

    public static final BlockEspStore INSTANCE = new BlockEspStore();

    public void clear() {
        if (!this.entries.isEmpty()) {
            this.entries.clear();
            this.changed();
        }
    }

    public boolean remove(String var1) {
        String var2 = normalize(var1);
        if (!this.entries.removeIf(entry -> entry.block().equals(var2))) {
            return false;
        } else {
            this.changed();
            return true;
        }
    }

    public List<Entry> entries() {
        return List.copyOf(this.entries);
    }

    public void add(String var1, int var2) {
        String block = normalize(var1);
        this.entries.removeIf(entry -> entry.block().equals(block));
        this.entries.add(new Entry(block, var2 & 16777215));
        this.changed();
    }

    private BlockEspStore() {
        this.entries = new ArrayList<>();
        JsonObject json = ConfigFiles.read(this.path);
        if (json != null && json.has("blockesp") && json.get("blockesp").isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray("blockesp")) {
                if (element.isJsonObject()) {
                    try {
                        JsonObject asJsonObject = element.getAsJsonObject();
                        String block = normalize(asJsonObject.get("block").getAsString());
                        int color = asJsonObject.get("color").getAsInt() & 16777215;
                        this.entries.removeIf(entry -> entry.block().equals(block));
                        this.entries.add(new Entry(block, color));
                    } catch (RuntimeException failure) {
                    }
                }
            }
        }
    }

    private static String normalize(String var0) {
        if (var0 != null && !var0.isBlank()) {
            return Identifier.parse(var0.trim().toLowerCase(Locale.ROOT)).toString();
        } else {
            throw new IllegalArgumentException("Empty block ID");
        }
    }

    public int revision() {
        return this.revision;
    }

    private void changed() {
        this.revision++;
        JsonArray array = new JsonArray();
        for (Entry entry : this.entries) {
            JsonObject json = new JsonObject();
            json.addProperty("block", entry.block());
            json.addProperty("color", entry.color());
            array.add(json);
        }
        JsonObject json2 = new JsonObject();
        json2.add("blockesp", array);
        ConfigFiles.write(this.path, json2);
    }

    public record Entry(String block, int color) {
    }
}
