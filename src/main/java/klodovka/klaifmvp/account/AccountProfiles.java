package klodovka.klaifmvp.account;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import klodovka.klaifmvp.config.MenuConfig;

public final class AccountProfiles {

    private final Consumer<JsonArray> writer;

    public final List<Profile> entries = new ArrayList<>();

    public boolean remove(Profile profile) {
        if (profile != null && this.entries.remove(profile)) {
            this.save();
            return true;
        } else {
            return false;
        }
    }

    public AccountProfiles() {
        this(MenuConfig.getArray("accounts"), array -> MenuConfig.save(json -> json.add("accounts", array)));
    }

    public Profile addMicrosoft(String name, UUID uUID) {
        if (!valid(name)) {
            throw new IllegalArgumentException("Invalid Minecraft profile name");
        } else {
            Profile profile = this.entries.stream()
                .filter(profile2 -> profile2.microsoftId()
                .equals(uUID.toString()) || 
                profile2.name()
                .equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
            Profile profile3 = new Profile(
                name, 
                LocalDate.now()
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), 
                profile == null ? this.entries.size() % 7 : profile.avatar(), 
                profile != null && 
                profile.pinned(), 
                uUID.toString());
            this.entries.removeIf(profile4 -> profile4.microsoftId().equals(uUID.toString()) || profile4.name().equalsIgnoreCase(name));
            this.entries.add(profile3);
            this.save();
            return profile3;
        }
    }

    AccountProfiles(JsonArray array, Consumer<JsonArray> writer) {
        this.writer = writer;
        if (array != null) {
            for (JsonElement element : array) {
                try {
                    JsonObject asJsonObject = element.getAsJsonObject();
                    String asString = asJsonObject.get("name").getAsString();
                    if (valid(asString) && !this.entries.stream().anyMatch(profile -> profile.name().equalsIgnoreCase(asString))) {
                        String microsoftId = asJsonObject.has("microsoftId") ? UUID.fromString(asJsonObject.get("microsoftId")
                            .getAsString())
                            .toString() : "";
                        this.entries.add(new Profile(
                            asString, 
                            asJsonObject.has("activity") ? asJsonObject.get("activity")
                            .getAsString() : "", 
                            asJsonObject.has("avatar") ? asJsonObject.get("avatar")
                            .getAsInt() : 0, 
                            asJsonObject.has("pinned") && 
                            asJsonObject.get("pinned")
                            .getAsBoolean(), 
                            microsoftId));
                    }
                } catch (RuntimeException failure) {
                }
            }
        }
    }

    public boolean add(String name) {
        if (valid(name) && !this.entries.stream().anyMatch(profile -> profile.name().equalsIgnoreCase(name))) {
            this.entries.add(new Profile(
                name, 
                LocalDate.now()
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), 
                this.entries.size() % 7, 
                false, 
                ""));
            this.save();
            return true;
        } else {
            return false;
        }
    }

    static boolean valid(String var0) {
        return var0 != null && var0.matches("[A-Za-z0-9_]{3,16}");
    }

    void save() {
        JsonArray array = new JsonArray();
        for (Profile profile : this.entries) {
            JsonObject json = new JsonObject();
            json.addProperty("name", profile.name());
            json.addProperty("activity", profile.activity());
            json.addProperty("avatar", profile.avatar());
            json.addProperty("pinned", profile.pinned());
            array.add(json);
            if (profile.microsoft()) {
                json.addProperty("microsoftId", profile.microsoftId());
            }
        }
        this.writer.accept(array);
    }

    public void rememberSelection(Profile profile) {
        MenuConfig.save(json -> {
            json.addProperty("selectedAccount", profile.name());
            json.addProperty("selectedAccountType", profile.microsoft() ? "microsoft" : "offline");
        });
    }

    void select(Profile profile) {
        if (profile.microsoft()) {
            throw new IllegalArgumentException("Microsoft accounts require authentication");
        } else {
            AccountSwitcher.switchTo(profile.name());
            this.rememberSelection(profile);
        }
    }

    void clear() {
        this.entries.clear();
        this.save();
    }

    public void pin(Profile profile) {
        int var2 = this.entries.indexOf(profile);
        if (var2 >= 0) {
            this.entries.set(var2, new Profile(
                profile.name(), 
                profile.activity(), 
                profile.avatar(), 
                !profile.pinned(), 
                profile.microsoftId()));
        }
        this.save();
    }

    public void clearNonPinned() {
        this.entries.removeIf(profile -> !profile.pinned());
        this.save();
    }

    public record Profile(String name, String activity, int avatar, boolean pinned, String microsoftId) {

        public boolean microsoft() {
            return !this.microsoftId.isEmpty();
        }
    }
}
