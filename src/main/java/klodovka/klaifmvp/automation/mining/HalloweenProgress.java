package klodovka.klaifmvp.automation.mining;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;

public final class HalloweenProgress {

    private JsonObject root = new JsonObject();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path path;

    public Set<String> collected(String var1) {
        JsonObject json = this.root.has("players") ? this.root.getAsJsonObject("players") : null;
        if (json == null) {
            return Set.of();
        } else {
            HashSet<String> set = new HashSet();
            for (Entry entry : json.entrySet()) {
                if (((String) entry.getKey()).equalsIgnoreCase(var1)) {
                    for (JsonElement element : ((JsonElement) entry.getValue()).getAsJsonObject().getAsJsonArray("collected")) {
                        set.add(element.getAsString());
                    }
                }
            }
            return Set.copyOf(set);
        }
    }

    public int count(String var1) {
        var set = this.collected(var1);
        return (int) HalloweenTargets.POSITIONS.stream().filter(pos -> set.contains(HalloweenTargets.key(pos))).count();
    }

    public void record(String var1, BlockPos pos) throws IOException {
        if (!HalloweenTargets.contains(pos)) {
            throw new IllegalArgumentException("Not a Halloween head position");
        } else if (!this.contains(var1, pos)) {
            JsonObject root = this.root.deepCopy();
            JsonObject json = root.has("players") ? root.getAsJsonObject("players") : new JsonObject();
            String var5 = json.keySet()
                .stream()
                .filter(var1x -> var1x.equalsIgnoreCase(var1))
                .findFirst()
                .orElse(var1.toLowerCase(Locale.ROOT));
            TreeSet<String> treeSet = new TreeSet<>(this.collected(var1));
            treeSet.add(HalloweenTargets.key(pos));
            JsonObject json2 = new JsonObject();
            json2.addProperty("nickname", var1);
            JsonArray array = new JsonArray();
            treeSet.forEach(array::add);
            json2.add("collected", array);
            json.add(var5, json2);
            root.add("players", json);
            Files.createDirectories(this.path.toAbsolutePath().getParent());
            Path tempFile = Files.createTempFile(this.path.toAbsolutePath().getParent(), "helloween-", ".tmp");
            try {
                Files.writeString(tempFile, GSON.toJson(root), StandardCharsets.UTF_8);
                try {
                    Files.move(tempFile, this.path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException failure) {
                    Files.move(tempFile, this.path, StandardCopyOption.REPLACE_EXISTING);
                }
                this.root = root;
            } finally {
                Files.deleteIfExists(tempFile);
            }
        }
    }

    public boolean contains(String var1, BlockPos pos) {
        return this.collected(var1).contains(HalloweenTargets.key(pos));
    }

    public void load() throws IOException {
        if (!Files.exists(this.path)) {
            this.root = new JsonObject();
        } else {
            try {
                JsonElement string = JsonParser.parseString(Files.readString(this.path, StandardCharsets.UTF_8));
                if (!string.isJsonObject()) {
                    throw new IllegalArgumentException("Expected JSON object");
                } else {
                    JsonObject root = string.getAsJsonObject();
                    if (root.has("players")) {
                        JsonObject asJsonObject = root.getAsJsonObject("players");
                        for (Entry entry : asJsonObject.entrySet()) {
                            JsonObject asJsonObject2 = ((JsonElement) entry.getValue()).getAsJsonObject();
                            for (JsonElement element : asJsonObject2.getAsJsonArray("collected")) {
                                element.getAsString();
                            }
                        }
                    }
                    this.root = root;
                }
            } catch (RuntimeException failure) {
                throw new IOException("Invalid helloween.json; existing progress was preserved", failure);
            }
        }
    }

    public HalloweenProgress(Path path) {
        this.path = path;
    }
}
