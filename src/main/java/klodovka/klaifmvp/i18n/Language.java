package klodovka.klaifmvp.i18n;

import klodovka.klaifmvp.config.MenuConfig;

public enum Language {

    ENGLISH("english", "English"), RUSSIAN("russian", "Russian");

    private final String canonicalName;

    // $VF: synthetic field
    private static final Language[] VALUES = values();

    private final String storageKey;

    private static Language current = ENGLISH;

    public static String[] canonicalNames() {
        String[] values = new String[VALUES.length];
        for (int index = 0; index < VALUES.length; index++) {
            values[index] = VALUES[index].canonicalName;
        }
        return values;
    }

    public static void set(Language language) {
        current = language == null ? ENGLISH : language;
    }

    public static Language current() {
        return current;
    }

    public static void resetToDefault() {
        set(ENGLISH);
        save();
    }

    public static void save() {
        MenuConfig.save(json -> json.addProperty("language", current.storageKey));
    }

    public static void toggle() {
        set(current == ENGLISH ? RUSSIAN : ENGLISH);
        save();
    }

    public String storageKey() {
        return this.storageKey;
    }

    public static boolean isRussian() {
        return current == RUSSIAN;
    }

    public static Language byIndex(int index) {
        return index >= 0 && index < VALUES.length ? VALUES[index] : ENGLISH;
    }

    public static String shortLabel() {
        return current == ENGLISH ? "ENG" : "RUS";
    }

    public String canonicalName() {
        return this.canonicalName;
    }

    private Language(String storageKey, String canonicalName) {
        this.storageKey = storageKey;
        this.canonicalName = canonicalName;
    }

    public static void loadSaved() {
        String string = MenuConfig.getString("language", "");
        if (!string.isBlank()) {
            set(byStorageKey(string));
        } else {
            set(ENGLISH);
        }
    }

    public static Language byStorageKey(String var0) {
        for (Language language : VALUES) {
            if (language.storageKey.equalsIgnoreCase(var0)) {
                return language;
            }
        }
        return ENGLISH;
    }
}
