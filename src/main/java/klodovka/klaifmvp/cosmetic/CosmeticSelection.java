package klodovka.klaifmvp.cosmetic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.cosmetic.ImportedCosmetics.Item;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.ClickGUIModule;
import klodovka.klaifmvp.module.impl.visual.CosmeticsModule;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class CosmeticSelection {

    private static final String CAPE_KEY = "cosmetics.daamkyCape";

    public static boolean usesCsGui() {
        ClickGUIModule feature = ModuleManager.INSTANCE.getFeature(ClickGUIModule.class);
        return feature != null && feature.guiStyle.is("Daamky");
    }

    public static klodovka.klaifmvp.cosmetic.HatFrames.Frame localHat() {
        if (!localEnabled()) {
            return null;
        } else {
            CosmeticsModule cosmeticsModule = CosmeticsModule.getInstance();
            String name = usesCsGui() ? csSelection("hats") : cosmeticsModule.selection("hats");
            if (!name.isEmpty() && !name.startsWith("imported:")) {
                try {
                    return new klodovka.klaifmvp.cosmetic.HatFrames.Frame(HatStyle.valueOf(name), !usesCsGui() && 
                        cosmeticsModule != null ? cosmeticsModule.hatSize.getValue()
                        .floatValue() : 1.0F);
                } catch (IllegalArgumentException failure) {
                    return null;
                }
            } else {
                return null;
            }
        }
    }

    public static boolean visibleOnSelf(UUID uUID) {
        LocalPlayer player = Minecraft.getInstance().player;
        return localEnabled() && player != null && uUID.equals(player.getUUID());
    }

    public static String csSelection(String var0) {
        String var1 = "cosmetics.cs." + var0;
        String string = MenuConfig.getString(var1, null);
        if (string != null) {
            return string;
        } else {
            String var3 = "";
            if (var0.equals("cape")) {
                if (MenuConfig.getBoolean("cosmetics.daamkyCape", false)) {
                    var3 = "daamky:CAPE";
                }
            } else {
                Item item = ImportedCosmetics.selected(var0);
                if (item != null) {
                    var3 = "imported:" + item.key();
                }
            }
            String var5 = var3;
            MenuConfig.save(json -> json.addProperty(var1, var5));
            return var5;
        }
    }

    public static boolean cape() {
        if (!localEnabled()) {
            return false;
        } else {
            return usesCsGui() ? csSelection("cape")
                .equals("daamky:CAPE") : CosmeticsModule.getInstance()
                .selection("cape")
                .equals("daamky:CAPE");
        }
    }

    public static void csEnabled(boolean var0) {
        MenuConfig.save(json -> json.addProperty("cosmetics.cs.enabled", var0));
    }

    private CosmeticSelection() {
    }

    public static void selectCs(String var0, String var1) {
        String var2 = var1.equals(csSelection(var0)) ? "" : var1;
        MenuConfig.save(json -> json.addProperty("cosmetics.cs." + var0, var2));
    }

    public static boolean csEnabled() {
        return MenuConfig.getBoolean("cosmetics.cs.enabled", true);
    }

    public static Map<String, String> localImported() {
        if (!localEnabled()) {
            return Map.of();
        } else {
            HashMap<String, String> map = new HashMap();
            if (usesCsGui()) {
                map.putAll(ImportedCosmetics.selectedNames());
                map.remove("wings");
                map.remove("hats");
                for (String var4 : new String[] { "wings", "hats" }) {
                    String var5 = csSelection(var4);
                    if (var5.startsWith("imported:")) {
                        Item item = ImportedCosmetics.get(var5.substring(9));
                        if (item != null && item.category().equals(var4)) {
                            map.put(var4, item.name());
                        }
                    }
                }
            } else {
                CosmeticsModule cosmeticsModule = CosmeticsModule.getInstance();
                for (String var9 : ImportedCosmetics.categories()) {
                    String var10 = cosmeticsModule.selection(var9);
                    if (var10.startsWith("imported:")) {
                        Item item2 = ImportedCosmetics.get(var10.substring(9));
                        if (item2 != null && item2.category().equals(var9)) {
                            map.put(var9, item2.name());
                        }
                    }
                }
            }
            return Map.copyOf(map);
        }
    }

    // $VF: Removed empty exception range
    public static klodovka.klaifmvp.cosmetic.WingFrames.Frame localWings() {
        if (!localEnabled()) {
            return null;
        } else {
            CosmeticsModule cosmeticsModule = CosmeticsModule.getInstance();
            String name = usesCsGui() ? csSelection("wings") : cosmeticsModule.selection("wings");
            if (!name.isEmpty() && !name.startsWith("imported:")) {
                try {
                    return new klodovka.klaifmvp.cosmetic.WingFrames.Frame(WingStyle.valueOf(name), !usesCsGui() && 
                        cosmeticsModule != null ? cosmeticsModule.wingSize.getValue()
                        .floatValue() : 1.0F);
                } catch (IllegalArgumentException failure) {
                    return null;
                }
            } else {
                return null;
            }
        }
    }

    public static void cape(boolean var0) {
        if (usesCsGui()) {
            MenuConfig.save(json -> json.addProperty("cosmetics.cs.cape", var0 ? "daamky:CAPE" : ""));
        } else {
            CosmeticsModule cosmeticsModule = CosmeticsModule.getInstance();
            if (cosmeticsModule != null) {
                cosmeticsModule.select("cape", var0 ? "daamky:CAPE" : "");
            }
        }
    }

    public static boolean localEnabled() {
        if (UnhookState.isActive()) {
            return false;
        } else if (usesCsGui()) {
            return csEnabled();
        } else {
            CosmeticsModule cosmeticsModule = CosmeticsModule.getInstance();
            return cosmeticsModule != null && cosmeticsModule.isEnabled();
        }
    }
}
