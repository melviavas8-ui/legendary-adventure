package klodovka.klaifmvp.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Locale;
import klodovka.klaifmvp.module.impl.pve.PveManagerModule;

final class ServerOptionMigration {

    private static String canonicalServer(String var0) {
        String var1 = var0.trim().toLowerCase(Locale.ROOT);
        return switch(var1) {
            case "auto" ->
                "Auto";
            case "generic" ->
                "Generic";
            case "funtime" ->
                "FunTime";
            case "holyworld" ->
                "HolyWorld";
            case "reallyworld" ->
                "ReallyWorld";
            default ->
                null;
        };
    }

    private static String preferredServer(String... values) {
        String var1 = null;
        for (String var5 : values) {
            if (var5 != null && !var5.isBlank()) {
                String var6 = canonicalServer(var5);
                if (var6 != null) {
                    if (!"Auto".equals(var6)) {
                        return var6;
                    }
                    var1 = var6;
                }
            }
        }
        return var1;
    }

    private static String stringValue(JsonObject json, String var1, String var2) {
        JsonElement element = setting(json, var1, var2);
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString() ? element.getAsString() : null;
    }

    private ServerOptionMigration() {
    }

    private static JsonElement setting(JsonObject json, String var1, String var2) {
        JsonElement element = json.get(var1);
        if (element != null && element.isJsonObject()) {
            JsonElement element2 = element.getAsJsonObject().get("settings");
            return element2 != null && element2.isJsonObject() ? element2.getAsJsonObject().get(var2) : null;
        } else {
            return null;
        }
    }

    private static Double numberValue(JsonObject json, String var1, String var2) {
        JsonElement element = setting(json, var1, var2);
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            double asDouble = element.getAsDouble();
            return Double.isFinite(asDouble) ? asDouble : null;
        } else {
            return null;
        }
    }

    static boolean migrate(JsonObject json, PveManagerModule pveManagerModule) {
        if (json != null && pveManagerModule != null && !json.has(pveManagerModule.getName())) {
            boolean var2 = false;
            Boolean var3 = booleanValue(json, "Nuker", "Rotate");
            if (var3 != null) {
                pveManagerModule.rotate.setValue(var3);
                var2 = true;
            }
            String var4 = preferredServer(stringValue(json, "BaseFinder", "Server Mode"), stringValue(json, "MineHelper", "Server Mode"));
            if (var4 != null) {
                pveManagerModule.serverProfile.setValue(var4);
                var2 = true;
            }
            String var5 = firstNonBlank(stringValue(json, "AutoMine", "Home Name"), stringValue(json, "AppleFarmer", "Home Name"));
            if (var5 != null) {
                pveManagerModule.homeName.setValue(var5);
                var2 = true;
            }
            Double var6 = numberValue(json, "BaseFinder", "Anarchy");
            if (var6 != null) {
                pveManagerModule.anarchy.setValue(var6);
                var2 = true;
            }
            Double var7 = maximum(numberValue(json, "AutoMine", "Minimum Health"), numberValue(json, "BaseFinder", "Minimum Health"));
            if (var7 != null) {
                pveManagerModule.minimumHealth.setValue(var7);
                var2 = true;
            }
            Double var8 = maximum(numberValue(json, "AutoMine", "Minimum Pickaxe Durability"), numberValue(json, "BaseFinder", "Minimum Pickaxe Durability"), numberValue(json, "MineHelper", "Pickaxe Guard"));
            if (var8 != null) {
                pveManagerModule.minimumToolDurability.setValue(var8);
                var2 = true;
            }
            Double values = numberValue(json, "AutoMine", "Avoid Players");
            Double var10 = numberValue(json, "BaseFinder", "Avoid Players");
            Double var11 = maximum(values, var10);
            if (var11 != null) {
                pveManagerModule.playerRadius.setValue(var11);
                var2 = true;
            }
            Boolean var12 = booleanValue(json, "AutoMine", "Pause Near Players");
            if (var12 != null || var10 != null) {
                pveManagerModule.pauseNearPlayers.setValue(Boolean.TRUE.equals(var12) || var10 != null && var10 > 0.0);
                var2 = true;
            }
            Boolean var13 = booleanValue(json, "AutoMine", "Debug Logging");
            if (var13 != null) {
                pveManagerModule.debugLogging.setValue(var13);
                var2 = true;
            }
            return var2;
        } else {
            return false;
        }
    }

    private static Double maximum(Double... values) {
        ArrayList<Double> list = new ArrayList();
        for (Double var5 : values) {
            if (var5 != null && Double.isFinite(var5)) {
                list.add(var5);
            }
        }
        return list.stream().max(Double::compareTo).orElse(null);
    }

    private static String firstNonBlank(String... values) {
        for (String var4 : values) {
            if (var4 != null && !var4.isBlank()) {
                return var4.trim();
            }
        }
        return null;
    }

    private static Boolean booleanValue(JsonObject json, String var1, String var2) {
        JsonElement element = setting(json, var1, var2);
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean() ? element.getAsBoolean() : null;
    }
}
