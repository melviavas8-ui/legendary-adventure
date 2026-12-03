package klodovka.klaifmvp.input;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Generated;
import klodovka.klaifmvp.setting.BindSetting;

public final class KeyNames {

    private static final Map<String, Integer> SPECIAL = Map.ofEntries(
        Map.entry("SPACE", 44), 
        Map.entry("TAB", 43), 
        Map.entry("ENTER", 40), 
        Map.entry("BACKSPACE", 42), 
        Map.entry("INSERT", 73), 
        Map.entry("DELETE", 76), 
        Map.entry("HOME", 74), 
        Map.entry("END", 77), 
        Map.entry("PAGEUP", 75), 
        Map.entry("PAGEDOWN", 78), 
        Map.entry("UP", 82), 
        Map.entry("DOWN", 81), 
        Map.entry("LEFT", 80), 
        Map.entry("RIGHT", 79), 
        Map.entry("LSHIFT", 225), 
        Map.entry("RSHIFT", 229), 
        Map.entry("LCTRL", 224), 
        Map.entry("RCTRL", 228), 
        Map.entry("LALT", 226), 
        Map.entry("RALT", 230), 
        Map.entry("CAPSLOCK", 57), 
        Map.entry("GRAVE", 53), 
        Map.entry("MINUS", 45), 
        Map.entry("EQUAL", 46), 
        Map.entry("COMMA", 54), 
        Map.entry("PERIOD", 55), 
        Map.entry("SLASH", 56), 
        Map.entry("SEMICOLON", 51), 
        Map.entry("APOSTROPHE", 52), 
        Map.entry("LBRACKET", 47), 
        Map.entry("RBRACKET", 48), 
        Map.entry("BACKSLASH", 49));

    private static final List<String> SUGGESTIONS = createSuggestions();

    public static int parse(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = var0.trim().toUpperCase(Locale.ROOT).replace("_", "");
            int mouse = parseMouse(var1);
            if (mouse != -1) {
                return mouse;
            } else {
                if (var1.length() == 1) {
                    char var3 = var1.charAt(0);
                    if (var3 >= 'A' && var3 <= 'Z' || var3 >= '0' && var3 <= '9') {
                        return BindSetting.key(InputConstants.getKey("key.keyboard." + Character.toLowerCase(var3)).getValue());
                    }
                }
                if (var1.length() >= 2 && var1.charAt(0) == 'F') {
                    try {
                        int var5 = Integer.parseInt(var1.substring(1));
                        if (var5 >= 1 && var5 <= 24) {
                            return BindSetting.key(InputConstants.getKey("key.keyboard.f" + var5).getValue());
                        }
                    } catch (NumberFormatException failure) {
                    }
                }
                Integer var6 = SPECIAL.get(var1);
                return var6 != null ? BindSetting.key(var6) : -1;
            }
        } else {
            return -1;
        }
    }

    private static List<String> createSuggestions() {
        ArrayList list = new ArrayList();
        for (char var1 = 'A'; var1 <= 'Z'; var1++) {
            list.add(String.valueOf(var1));
        }
        for (char var2 = '0'; var2 <= '9'; var2++) {
            list.add(String.valueOf(var2));
        }
        for (int index = 1; index <= 24; index++) {
            list.add("F" + index);
        }
        SPECIAL.keySet().stream().sorted(Comparator.naturalOrder()).forEach(list::add);
        list.addAll(List.of("LMB", "RMB", "MMB", "MOUSE4", "MOUSE5", "MOUSE6", "MOUSE7", "MOUSE8"));
        return List.copyOf(list);
    }

    public static List<String> suggestions() {
        return SUGGESTIONS;
    }

    private static int parseMouse(String var0) {
        return switch(var0) {
            case "LMB", "MOUSELEFT", "MOUSE1" ->
                BindSetting.mouse(1);
            case "RMB", "MOUSERIGHT", "MOUSE2" ->
                BindSetting.mouse(3);
            case "MMB", "MOUSEMIDDLE", "MOUSE3" ->
                BindSetting.mouse(2);
            case "MOUSE4", "M4" ->
                BindSetting.mouse(4);
            case "MOUSE5", "M5" ->
                BindSetting.mouse(5);
            case "MOUSE6" ->
                BindSetting.mouse(6);
            case "MOUSE7" ->
                BindSetting.mouse(7);
            case "MOUSE8" ->
                BindSetting.mouse(8);
            default ->
                -1;
        };
    }

    @Generated
    private KeyNames() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
