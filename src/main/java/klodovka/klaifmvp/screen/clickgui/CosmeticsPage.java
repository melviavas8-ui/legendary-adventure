package klodovka.klaifmvp.screen.clickgui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import klodovka.klaifmvp.cosmetic.CosmeticSelection;
import klodovka.klaifmvp.cosmetic.HatStyle;
import klodovka.klaifmvp.cosmetic.ImportedCosmetics;
import klodovka.klaifmvp.cosmetic.ImportedCosmetics.Item;
import klodovka.klaifmvp.cosmetic.WingStyle;
import klodovka.klaifmvp.i18n.Language;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

final class CosmeticsPage {

    private float maxScroll;

    private int entriesCacheSignature;

    private static final Map<String, String> BUILTIN_RU = Map.ofEntries(
        Map.entry("PIG", "Свинья"), 
        Map.entry("PANDA", "Панда"), 
        Map.entry("SHEEP", "Овца"), 
        Map.entry("FROG", "Лягушка"), 
        Map.entry("CROWN", "Корона"), 
        Map.entry("OBSIDIAN", "Обсидиан"), 
        Map.entry("INFERNO", "Инферно"), 
        Map.entry("GLACIER", "Ледник"), 
        Map.entry("ASTRAL", "Астрал"), 
        Map.entry("SERAPH", "Серафим"), 
        Map.entry("BUTTERFLY", "Бабочка"), 
        Map.entry("MECHA", "Механика"), 
        Map.entry("REVENANT", "Ревенант"));

    private static final String[] CATEGORIES = new String[] { "Шляпы", "Крылья", "Маски", "Питомцы", "Уши", "Плащи" };

    private static final String[] KEYS = new String[] { "hats", "wings", "masks", "pets", "ears", null };

    private int entriesCacheCategory;

    private static final String[] ICONS = new String[] { "cosmetic-hat-mask.svg", "cosmetic-wings.svg", "cosmetic-glasses.svg", "cosmetic-hat-mask.svg", "cosmetic-hat-mask.svg", "cosmetic-cape.svg" };

    private String query = "";

    private float targetScroll;

    private String entriesCacheQuery;

    private int category;

    private final List<String> entriesCache = new ArrayList<>();

    private static String displayName(String var0) {
        if (var0.equals("daamky:CAPE")) {
            return "Плащ Daamky";
        } else {
            return Language.isRussian() ? BUILTIN_RU.getOrDefault(var0, originalName(var0)) : originalName(var0);
        }
    }

    void setQuery(String query) {
        this.query = query;
        this.targetScroll = 0.0F;
    }

    CosmeticsPage() {
        this.entriesCacheCategory = -1;
        this.entriesCacheQuery = "";
    }

    void render(ClickGuiCanvas clickGuiCanvas, Runnable runnable, boolean var3) {
        HatStyle[] hatStyles = HatStyle.values();
        WingStyle[] wingStyles = WingStyle.values();
        List<Item> items = KEYS[this.category] == null ? List.of() : ImportedCosmetics.items(KEYS[this.category]);
        int entriesCacheSignature = 31 * this.category + this.query.hashCode();
        if (this.category == 0) {
            entriesCacheSignature = 31 * entriesCacheSignature + hatStyles.length;
        }
        if (this.category == 1) {
            entriesCacheSignature = 31 * entriesCacheSignature + wingStyles.length;
        }
        for (Item item : items) {
            entriesCacheSignature = 31 * entriesCacheSignature + item.key().hashCode();
        }
        if (this.category == 5) {
            entriesCacheSignature = 31 * entriesCacheSignature + 1;
        }
        if (this.entriesCacheCategory != this.category || 
            this.entriesCacheSignature != entriesCacheSignature || 
            !this.entriesCacheQuery.equals(this.query)) {
            this.entriesCache.clear();
            if (this.category == 0) {
                for (HatStyle hatStyle : hatStyles) {
                    this.entriesCache.add(hatStyle.name());
                }
            }
            if (this.category == 1) {
                for (WingStyle wingStyle : wingStyles) {
                    this.entriesCache.add(wingStyle.name());
                }
            }
            for (Item item2 : items) {
                this.entriesCache.add("imported:" + item2.key());
            }
            if (this.category == 5) {
                this.entriesCache.add("daamky:CAPE");
            }
            if (!this.query.isBlank()) {
                this.entriesCache.removeIf(var1x -> {
                    String var2x = this.query.toLowerCase(Locale.ROOT);
                    return !displayName(var1x)
                        .toLowerCase(Locale.ROOT)
                        .contains(var2x) && 
                        !originalName(var1x)
                        .toLowerCase(Locale.ROOT)
                        .contains(var2x);
                });
            }
            this.entriesCacheCategory = this.category;
            this.entriesCacheSignature = entriesCacheSignature;
            this.entriesCacheQuery = this.query;
        }
        var list = this.entriesCache;
        clickGuiCanvas.box(88.0F, 12.0F, 200.0F, 644.0F, 18.0F, 150994943, 0);
        clickGuiCanvas.box(300.0F, 12.0F, 491.0F, 644.0F, 18.0F, 150994943, 0);
        clickGuiCanvas.box(803.0F, 12.0F, 250.0F, 644.0F, 18.0F, 150994943, 0);
        this.sidebar(clickGuiCanvas, hatStyles.length, wingStyles.length);
        this.catalog(clickGuiCanvas, list, runnable, var3);
        this.preview(clickGuiCanvas);
    }

    private void choose(String var1) {
        if (this.category == 5) {
            CosmeticSelection.selectCs("cape", var1);
        } else if (this.category != 0 && this.category != 1) {
            if (var1.startsWith("imported:")) {
                Item item = ImportedCosmetics.get(var1.substring(9));
                if (item != null) {
                    ImportedCosmetics.select(item);
                }
            }
        } else {
            CosmeticSelection.selectCs(KEYS[this.category], var1);
        }
    }

    private void preview(ClickGuiCanvas clickGuiCanvas) {
        clickGuiCanvas.logo(817.0F, 28.0F, 17.0F, 15.0F);
        clickGuiCanvas.text("Предпросмотр", 842.0F, 40.0F, 14.0F, 600, -1);
        clickGuiCanvas.box(817.0F, 68.0F, 222.0F, 392.0F, 12.0F, 570425344, 0);
        Minecraft client = Minecraft.getInstance();
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (ClickGuiManager.isOpen() && guiGraphicsExtractor != null && client.player != null) {
            GuiRenderer.nextLayer();
            InventoryScreen.extractEntityInInventoryFollowsMouse(
                guiGraphicsExtractor, 
                (int) clickGuiCanvas.px(817.0F), 
                (int) clickGuiCanvas.py(68.0F), 
                (int) clickGuiCanvas.px(1039.0F), 
                (int) clickGuiCanvas.py(460.0F), 
                Math.max(1, (int) (95.0F * clickGuiCanvas.scale)), 
                0.0F, 
                clickGuiCanvas.px(clickGuiCanvas.mx), 
                clickGuiCanvas.py(clickGuiCanvas.my), 
                client.player);
            GuiRenderer.nextLayer();
        } else {
            clickGuiCanvas.center("Предпросмотр в игре", 827.0F, 264.0F, 202.0F, 12.0F, 400, 1946157055);
        }
    }

    String query() {
        return this.query;
    }

    void scroll(ClickGuiCanvas clickGuiCanvas, double var2) {
        this.targetScroll = Math.clamp(this.targetScroll - (float) var2 * 42.0F, 0.0F, this.maxScroll);
    }

    private String selectedStyle() {
        if (this.category == 5) {
            return CosmeticSelection.csSelection("cape");
        } else if (this.category != 0 && this.category != 1) {
            Item item = ImportedCosmetics.selected(KEYS[this.category]);
            return item == null ? null : "imported:" + item.key();
        } else {
            return CosmeticSelection.csSelection(KEYS[this.category]);
        }
    }

    private void sidebar(ClickGuiCanvas clickGuiCanvas, int var2, int var3) {
        clickGuiCanvas.text("Косметика", 102.0F, 39.0F, 17.0F, 600, -1);
        for (int index = 0; index < CATEGORIES.length; index++) {
            int category = index;
            float var6 = 73 + index * 46;
            boolean var7 = this.category == index;
            clickGuiCanvas.box(
                100.0F, 
                var6, 
                176.0F, 
                32.0F, 
                9.0F, 
                var7 ? clickGuiCanvas.accent(0.15F) : 0, 
                var7 ? clickGuiCanvas.accent(0.42F) : 0);
            clickGuiCanvas.imageTint(ICONS[index], 109.0F, var6 + 8.0F, 16.0F, 16.0F, var7 ? clickGuiCanvas.accent : -1728053249);
            clickGuiCanvas.text(CATEGORIES[index], 132.0F, var6 + 16.0F, 12.0F, 500, var7 ? clickGuiCanvas.accent : -1073741825);
            int var8 = KEYS[index] == null ? 1 : ImportedCosmetics.items(KEYS[index])
                .size() + (index == 0 ? var2 : (index == 1 ? var3 : 0));
            if (var8 > 0) {
                clickGuiCanvas.text(Integer.toString(var8), 259.0F, var6 + 16.0F, 10.0F, 400, var7 ? clickGuiCanvas.accent : 1946157055);
            }
            clickGuiCanvas.action(100.0F, var6, 176.0F, 32.0F, () -> {
                this.category = category;
                this.query = "";
                this.targetScroll = 0.0F;
            });
        }
        boolean var9 = CosmeticSelection.csEnabled();
        clickGuiCanvas.box(100.0F, 602.0F, 176.0F, 40.0F, 11.0F, 201326591, 335544319);
        clickGuiCanvas.text("Включено", 110.0F, 622.0F, 11.0F, 500, -1);
        clickGuiCanvas.toggle(
            "cosmetics-master", 
            var9, 
            236.0F, 
            613.0F, 
            27.0F, 
            16.0F, 
            () -> CosmeticSelection.csEnabled(!CosmeticSelection.csEnabled()));
    }

    private void catalog(ClickGuiCanvas clickGuiCanvas, List<String> list, Runnable runnable, boolean var4) {
        clickGuiCanvas.imageTint(ICONS[this.category], 314.0F, 29.0F, 18.0F, 18.0F, clickGuiCanvas.accent);
        clickGuiCanvas.text(CATEGORIES[this.category], 339.0F, 38.0F, 17.0F, 600, -1);
        String var5 = list.size() + " предметов · выбран " + (list.contains(this.selectedStyle()) ? "1" : "0");
        clickGuiCanvas.text(var5, 314.0F, 62.0F, 11.0F, 400, 1946157055);
        clickGuiCanvas.box(584.0F, 28.0F, 193.0F, 34.0F, 10.0F, 301989888, var4 ? clickGuiCanvas.accent(0.5F) : 234881023);
        clickGuiCanvas.icon(IconFonts.OUTLINE_FONT, "1", 594.0F, 37.0F, 14.0F, 14.0F, 1946157055);
        clickGuiCanvas.label(
            this.query.isEmpty() ? "Поиск в категории" : this.query + (var4 ? "|" : ""), 
            615.0F, 
            45.0F, 
            11.0F, 
            400, 
            this.query.isEmpty() ? 1946157055 : -1, 
            150.0F);
        clickGuiCanvas.action(584.0F, 28.0F, 193.0F, 34.0F, runnable);
        if (list.isEmpty()) {
            this.maxScroll = this.targetScroll = 0.0F;
            clickGuiCanvas.center("Тут пока-что пусто :(", 314.0F, 352.0F, 463.0F, 15.0F, 500, 1946157055);
        } else {
            int var6 = (list.size() + 2) / 3;
            this.maxScroll = Math.max(0, var6 * 145 - 8 - 565);
            this.targetScroll = Math.clamp(this.targetScroll, 0.0F, this.maxScroll);
            float var7 = clickGuiCanvas.anim(this, "catalogScroll", this.targetScroll);
            clickGuiCanvas.clip(309.0F, 76.0F, 473.0F, 568.0F);
            for (int index = 0; index < list.size(); index++) {
                String var9 = (String) list.get(index);
                float var10 = 314 + index % 3 * 155;
                float var11 = 78 + index / 3 * 145 - var7;
                if (!(var11 + 137.0F < 76.0F) && !(var11 > 644.0F)) {
                    boolean var12 = var9.equals(this.selectedStyle());
                    float var13 = clickGuiCanvas.anim("cosmetic:" + this.category + ":" + var9, "chosen", var12 ? 1.0F : 0.0F);
                    float var14 = clickGuiCanvas.hover("cosmetic-card:" + this.category + ":" + var9, var10, var11, 147.0F, 137.0F);
                    clickGuiCanvas.box(
                        var10, 
                        var11, 
                        147.0F, 
                        137.0F, 
                        12.0F, 
                        Colors.lerp(201326591, clickGuiCanvas.accent(0.12F), var13), 
                        318767103);
                    clickGuiCanvas.selectionOutline(var10, var11, 147.0F, 137.0F, 12.0F, var13);
                    clickGuiCanvas.imageTint(
                        ICONS[this.category], 
                        var10 + 9.0F, 
                        var11 + 12.0F, 
                        13.0F, 
                        13.0F, 
                        var12 ? clickGuiCanvas.accent : -1728053249);
                    clickGuiCanvas.label(
                        displayName(var9), 
                        var10 + 27.0F, 
                        var11 + 19.0F, 
                        11.0F, 
                        500, 
                        var12 ? clickGuiCanvas.accent : -1, 
                        99.0F);
                    clickGuiCanvas.box(
                        var10 + 127.0F, 
                        var11 + 12.0F, 
                        12.0F, 
                        12.0F, 
                        4.0F, 
                        var12 ? clickGuiCanvas.accent : 0, 
                        var12 ? 0 : 1660944383);
                    if (var12) {
                        clickGuiCanvas.center("✓", var10 + 127.0F, var11 + 18.0F, 12.0F, 10.0F, 600, -14607322);
                    }
                    clickGuiCanvas.box(var10 + 9.0F, var11 + 34.0F, 129.0F, 94.0F, 9.0F, Colors.lerp(587202560, 268435456, var14), 0);
                    String var15 = var9.equals("daamky:CAPE") ? "cosmetic-daamky-cape.png" : (var9.startsWith("imported:") ? "cosmetic-imported-" + var9.substring(9)
                        .replace('/', '-') + ".png" : "cosmetic-" + (this.category == 0 ? "hat-" : "wing-") + var9.toLowerCase(Locale.ROOT) + ".png");
                    clickGuiCanvas.image(var15, var10 + 30.0F, var11 + 41.0F, 87.0F, 82.0F);
                    clickGuiCanvas.action(var10, var11, 147.0F, 137.0F, () -> this.choose(var9));
                }
            }
            clickGuiCanvas.unclip();
        }
    }

    private static String originalName(String var0) {
        if (var0.equals("daamky:CAPE")) {
            return "Плащ Daamky";
        } else if (var0.startsWith("imported:")) {
            Item item = ImportedCosmetics.get(var0.substring(9));
            return item == null ? var0 : item.displayName();
        } else {
            String var1 = var0.toLowerCase(Locale.ROOT).replace('_', ' ');
            return Character.toUpperCase(var1.charAt(0)) + var1.substring(1);
        }
    }
}
