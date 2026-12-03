package klodovka.klaifmvp.screen.clickgui;

import com.mojang.blaze3d.Blaze3D;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import klodovka.klaifmvp.autobuy.AuctionItemRule;
import klodovka.klaifmvp.autobuy.AuctionText;
import klodovka.klaifmvp.autobuy.AutoBuyConfig;
import klodovka.klaifmvp.autobuy.AutoBuyController;
import klodovka.klaifmvp.autobuy.PurchaseHistoryEntry;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.config.cloud.CloudConfigClient;
import klodovka.klaifmvp.i18n.Language;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.AutoBuyModule;
import klodovka.klaifmvp.module.impl.misc.ClickGUIModule;
import klodovka.klaifmvp.module.impl.visual.CosmeticsModule;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiCanvas.Scope;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.Setting;
import klodovka.klaifmvp.setting.StringSetting;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

public final class DaamkyGui implements GuiEventListener, ClickGuiSurface {

    private static final ClickGuiCategory[] CATEGORIES = ClickGuiCategory.values();

    private float dragW;

    private boolean autoBuySettings;

    private float scrollThumb;

    private HsvColor themeColor;

    private int themeDrag;

    private String autoBuyCategory;

    private Object inputOwner;

    private String autoBuyEntriesQuery;

    private String autoBuyQuery;

    private static final int AUTO_BUY = DaamkyGui.CATEGORIES.length;

    private float dragX;

    private int autoBuyEntriesSignature;

    private Consumer<String> inputSetter;

    private boolean autoBuyMore;

    private final ClickGuiCanvas ui = new ClickGuiCanvas();

    private Object captureOwner;

    private List<String> configs;

    private String notice;

    private String autoBuyDisplayQuery;

    private float inspectorProgress;

    private static final int COSMETICS = AUTO_BUY + 1;

    private final CosmeticsPage cosmetics;

    private float noticeProgress;

    private float delta;

    private int page;

    private String deletePending;

    private IntConsumer capture;

    private float visibility;

    private boolean autoBuyDelayDrag;

    private static final int CONFIGS = DaamkyGui.COSMETICS + 1;

    private long lastFrame;

    private NumberSetting dragging;

    private float pageTime;

    private Module selected;

    private float section;

    private float scrollTrackY;

    private String configName;

    private float scrollGrab;

    private static final int PROFILE = CONFIGS + 1;

    private AutoBuyConfig autoBuyEntriesConfig;

    private final List<Setting<?>> settingGroupScratch;

    private static final String[] AUTO_BUY_TABS = new String[] { "Все", "Броня", "Талисманы", "Сферы", "Зелья" };

    private int scrollDrag;

    private String query;

    private final ColorPicker picker;

    private final float[] scroll;

    private boolean autoBuyPercentDrag;

    private float scrollTrackHeight;

    private final float[] targetScroll;

    private final float[] maximum;

    private AuctionItemRule autoBuyPriceItem;

    private String autoBuyPrice;

    private long noticeUntil;

    private final List<AuctionItemRule> autoBuyEntriesCache;

    private boolean selectAll;

    private String cloudCode;

    private boolean nativeFocus;

    private Supplier<String> input;

    private long configScan;

    private boolean autoBuyDurabilityDrag;

    private float autoBuyAge;

    private String autoBuyEntriesCategory;

    private static final String[] AUTO_BUY_MORE = new String[] { "Расходники", "Оружие & Инструменты", "Разное" };

    private final ModuleSearch featureIndex = new ModuleSearch(var0 -> var0.getCategory()
        .ordinal(), var0 -> ModuleManager.isShownInMenu(var0) && 
        !(var0 instanceof CosmeticsModule));

    private float autoBuyContent;

    private Runnable autoBuyPending;

    private void updateAutoBuyDurability() {
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        int minDurabilityNoMending = 1 + Math.round(Math.clamp((this.ui.mx - 832.0F) / 189.0F, 0.0F, 1.0F) * 99.0F);
        if (autoBuyConfig.minDurabilityNoMending != minDurabilityNoMending) {
            autoBuyConfig.minDurabilityNoMending = minDurabilityNoMending;
            AutoBuyConfig.save();
        }
    }

    private void autoBuyExtraToggle(
        int var1, 
        float var2, 
        float var3, 
        float var4, 
        String var5, 
        String var6, 
        boolean var7, 
        Runnable runnable) {
        try (Scope scope = this.ui.reveal(this.autoBuyRow(var1), 10.0F)) {
            this.autoBuySettingRow(var2, var3, var4, var5, var6);
            this.ui.toggle("autoBuy:" + var5, var7, var2 + var4 - 48.0F, var3 + 21.0F, 32.0F, 18.0F, runnable);
        }
    }

    private void autoBuyCatalog(AutoBuyConfig autoBuyEntriesConfig) {
        if (this.autoBuyCategory.equals("История покупок")) {
            this.autoBuyHistory(autoBuyEntriesConfig);
        } else {
            List<AuctionItemRule> entriesByCategory = autoBuyEntriesConfig.getEntriesByCategory(this.autoBuyCategory);
            int autoBuyEntriesSignature = entriesByCategory.size();
            for (AuctionItemRule auctionItemRule : entriesByCategory) {
                autoBuyEntriesSignature = 31 * autoBuyEntriesSignature + System.identityHashCode(auctionItemRule);
            }
            if (autoBuyEntriesConfig != this.autoBuyEntriesConfig || 
                !this.autoBuyCategory.equals(this.autoBuyEntriesCategory) || 
                !this.autoBuyDisplayQuery.equals(this.autoBuyEntriesQuery) || 
                autoBuyEntriesSignature != this.autoBuyEntriesSignature) {
                this.autoBuyEntriesCache.clear();
                String var15 = this.autoBuyDisplayQuery.toLowerCase(Locale.ROOT);
                for (AuctionItemRule auctionItemRule2 : entriesByCategory) {
                    if (var15.isBlank() || 
                        (auctionItemRule2.getName() + " " + auctionItemRule2.label()).toLowerCase(Locale.ROOT)
                        .contains(var15)) {
                        this.autoBuyEntriesCache.add(auctionItemRule2);
                    }
                }
                this.autoBuyEntriesConfig = autoBuyEntriesConfig;
                this.autoBuyEntriesCategory = this.autoBuyCategory;
                this.autoBuyEntriesQuery = this.autoBuyDisplayQuery;
                this.autoBuyEntriesSignature = autoBuyEntriesSignature;
            }
            var auctionItemRules = this.autoBuyEntriesCache;
            float var18 = 224.25F;
            float var19 = 196.0F;
            float x = 104.0F;
            float var8 = 124.0F;
            float var9 = 516.0F;
            this.maximum[1] = Math.max(0.0F, (auctionItemRules.size() + 3) / 4 * 208 - 12 - var9);
            this.targetScroll[1] = Math.clamp(this.targetScroll[1], 0.0F, this.maximum[1]);
            if (this.maximum[1] > 0.0F) {
                this.ui.clip(x, var8 - 2.0F, 933.0F, var9 + 2.0F);
            }
            for (int index = 0; index < auctionItemRules.size(); index++) {
                float var11 = x + index % 4 * 236.25F;
                float var12 = var8 + index / 4 * 208 - this.scroll[1];
                if (!(var12 + var19 < var8) && !(var12 > var8 + var9)) {
                    float var13 = this.autoBuyRow(index);
                    float alpha = this.ui.alpha;
                    this.ui.alpha *= var13;
                    this.autoBuyCard((AuctionItemRule) auctionItemRules.get(index), var11, var12 + 10.0F * (1.0F - var13), var18, var19);
                    this.ui.alpha = alpha;
                }
            }
            if (this.maximum[1] > 0.0F) {
                this.ui.unclip();
                this.scrollbar(1046.0F, var8, var9, 1);
            }
            if (auctionItemRules.isEmpty()) {
                this.ui.text("Ничего не найдено", 486.0F, 260.0F, 15.0F, 400, 1946157055);
            }
        }
    }

    public void openAutoBuyPage() {
        this.switchPage(AUTO_BUY);
    }

    @Override
    public void key(KeyEvent keyEvent) {
        int var2 = keyEvent.key();
        int var3 = keyEvent.modifiers();
        if (this.picker.isOpen()) {
            this.picker.key(var2, var3);
            this.syncTextInput();
        } else if (this.capture != null) {
            if (var2 != 41) {
                this.capture.accept(var2 != 76 && var2 != 42 ? BindSetting.key(var2) : -1);
            }
            this.capture = null;
            this.captureOwner = null;
        } else if (var2 == 41) {
            if (this.input != null) {
                this.commitAutoBuyPrice();
                this.input = null;
                this.inputOwner = null;
            } else {
                this.requestClose();
            }
            this.syncTextInput();
        } else if (var2 == 9 && (var3 & 192) != 0 && this.page == COSMETICS) {
            this.edit(this.cosmetics, this.cosmetics::query, this.cosmetics::setQuery);
            this.syncTextInput();
        } else if (var2 == 9 && (var3 & 192) != 0 && this.page < CATEGORIES.length) {
            this.edit(this, () -> this.query, query -> {
                this.query = query;
                this.targetScroll[0] = 0.0F;
            });
            this.syncTextInput();
        } else if (this.input != null) {
            if (keyEvent.isSelectAll()) {
                this.selectAll = true;
            } else if (var2 == 40) {
                this.commitAutoBuyPrice();
                this.input = null;
                this.inputOwner = null;
                this.syncTextInput();
            } else if (!keyEvent.isCopy() && !keyEvent.isCut()) {
                if (keyEvent.isPaste()) {
                    String clipboard = mc().keyboardHandler.getClipboard();
                    if (clipboard != null) {
                        clipboard.codePoints().filter(var0 -> !Character.isISOControl(var0)).forEach(this::character);
                    }
                } else {
                    if (var2 == 42 || var2 == 76 && this.selectAll) {
                        String var4 = this.input.get();
                        this.inputSetter.accept(!this.selectAll && 
                            !var4.isEmpty() ? var4.substring(0, var4.offsetByCodePoints(var4.length(), -1)) : "");
                        this.selectAll = false;
                    }
                }
            } else {
                if (this.selectAll) {
                    mc().keyboardHandler.setClipboard(this.input.get());
                    if (keyEvent.isCut()) {
                        this.inputSetter.accept("");
                    }
                }
            }
        }
    }

    // $VF: Removed empty exception range
    private String configSubtitle(String var1) {
        try {
            return Files.getLastModifiedTime(ConfigFiles.resolve("configs")
                .resolve(var1 + ".json"))
                .toInstant()
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd.MM.yy"));
        } catch (Exception failure) {
            return "Локальный конфиг";
        }
    }

    public DaamkyGui() {
        this.cosmetics = new CosmeticsPage();
        this.picker = new ColorPicker();
        this.autoBuyCategory = "Талисманы";
        this.autoBuyQuery = "";
        this.autoBuyDisplayQuery = "";
        this.autoBuyPrice = "";
        this.query = "";
        this.configName = "";
        this.notice = "";
        this.deletePending = "";
        this.section = 1.0F;
        this.inspectorProgress = 1.0F;
        this.autoBuyContent = 1.0F;
        this.scroll = new float[2];
        this.targetScroll = new float[2];
        this.maximum = new float[2];
        this.scrollDrag = -1;
        this.settingGroupScratch = new ArrayList<>();
        this.autoBuyEntriesCache = new ArrayList<>();
        this.autoBuyEntriesCategory = "";
        this.autoBuyEntriesQuery = "";
        this.configs = List.of();
        this.cloudCode = "";
    }

    private void updateAutoBuyPercent() {
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        int parsePercent = 1 + Math.round(Math.clamp((this.ui.mx - 832.0F) / 189.0F, 0.0F, 1.0F) * 99.0F);
        if (autoBuyConfig.parsePercent != parsePercent) {
            autoBuyConfig.parsePercent = parsePercent;
            AutoBuyConfig.save();
        }
    }

    private void autoBuySettingRow(float var1, float var2, float var3, String var4, String var5) {
        this.ui.box(var1, var2, var3, 60.0F, 10.0F, 268435455, 352321535);
        this.ui.text(var4, var1 + 16.0F, var2 + 20.0F, 14.0F, 500, -1);
        this.ui.label(var5, var1 + 16.0F, var2 + 40.0F, 12.0F, 400, 1946157055, var3 - 240.0F);
    }

    private void modeCard(
        float var1, 
        float var2, 
        float var3, 
        String var4, 
        String var5, 
        String var6, 
        ClickGUIModule clickGUIModule, 
        String mode) {
        boolean var9 = clickGUIModule != null && clickGUIModule.guiStyle.is(mode);
        float var10 = this.ui.anim(mode, "style", var9 ? 1.0F : 0.0F);
        float var11 = this.ui.hover(mode, var1, var2, var3, 192.0F);
        this.ui.box(
            var1, 
            var2, 
            var3, 
            192.0F, 
            14.0F, 
            Colors.lerp(637534208, this.ui.accent(0.18F), var10), 
            Colors.lerp(352321535, this.ui.accent(0.7F), Math.max(var10, var11 * 0.6F)));
        float var12 = var3 == 274.0F ? 11.5F : 11.0F;
        this.ui.image(var6, var1 + var12, var2 + var12, var3 - 2.0F * var12, 118.0F);
        this.ui.text(var4, var1 + 17.0F, var2 + 150.0F, 14.0F, 600, var9 ? this.ui.accent : -1);
        this.ui.text(var5, var1 + 17.0F, var2 + 170.0F, 12.0F, 400, 1946157055);
        this.ui.box(var1 + var3 - 35.0F, var2 + 150.0F, 18.0F, 18.0F, 9.0F, var9 ? this.ui.accent : 0, var9 ? 0 : 1728053247);
        if (var9) {
            this.ui.circle(var1 + var3 - 26.0F, var2 + 159.0F, 6.0F, -13425096);
        }
        this.ui.action(var1, var2, var3, 192.0F, () -> {
            if (clickGUIModule != null) {
                clickGUIModule.guiStyle.setValue(mode);
            }
        });
    }

    private void configs() {
        if (System.nanoTime() - this.configScan > 1000000000L) {
            this.configs = ModuleManager.INSTANCE.configNames();
            this.configScan = System.nanoTime();
        }
        this.ui.box(88.0F, 12.0F, 965.0F, 644.0F, 18.0F, 150994943, 0);
        this.ui.text("Конфиги", 108.0F, 41.0F, 20.0F, 600, -1);
        this.ui.text(this.configs.size() + " конфигов · локальное хранение", 202.0F, 44.0F, 13.0F, 400, 1946157055);
        this.ui.box(104.0F, 66.0F, 460.5F, 86.0F, 16.0F, 184549375, 352321535);
        this.ui.text("Новый конфиг", 119.0F, 86.0F, 12.0F, 400, -1711276033);
        this.ui.box(119.0F, 103.0F, 280.5F, 35.0F, 11.0F, 855638016, "configName".equals(this.inputOwner) ? this.ui.accent(0.5F) : 0);
        this.ui.label(
            this.configName.isEmpty() ? "Название конфига" : this.configName, 
            132.0F, 
            120.5F, 
            13.0F, 
            400, 
            this.configName.isEmpty() ? 1644167167 : -1, 
            253.0F);
        this.ui.action(
            119.0F, 
            103.0F, 
            280.5F, 
            35.0F, 
            () -> this.edit("configName", () -> this.configName, configName -> this.configName = configName));
        this.ui.button("Сохранить", 409.5F, 102.0F, 97.0F, 36.0F, true, () -> {
            boolean var1x = ModuleManager.INSTANCE.saveConfigAs(this.configName.trim());
            this.notifyUser(var1x ? "Конфиг сохранён" : "Имя: 1–32 символа, латиница, цифры, _ или -");
            this.configScan = 0L;
        });
        this.ui.button("...", 514.5F, 102.0F, 35.0F, 36.0F, false, () -> {
            try {
                Path path = ConfigFiles.resolve("configs");
                Files.createDirectories(path);
                Blaze3D.openUri(path.toUri());
            } catch (Exception failure) {
                this.notifyUser("Не удалось открыть папку конфигов");
            }
        });
        this.ui.box(576.5F, 66.0F, 460.5F, 86.0F, 16.0F, 184549375, 352321535);
        this.ui.text("Из облака", 591.5F, 86.0F, 12.0F, 400, -1711276033);
        this.ui.box(591.5F, 103.0F, 273.0F, 35.0F, 11.0F, 855638016, "cloudCode".equals(this.inputOwner) ? this.ui.accent(0.5F) : 0);
        this.ui.label(
            this.cloudCode.isEmpty() ? "Вставьте код daamky_…" : this.cloudCode, 
            604.5F, 
            120.5F, 
            13.0F, 
            400, 
            this.cloudCode.isEmpty() ? 1644167167 : -1, 
            248.0F);
        this.ui.action(
            591.5F, 
            103.0F, 
            273.0F, 
            35.0F, 
            () -> this.edit("cloudCode", () -> this.cloudCode, cloudCode -> this.cloudCode = cloudCode));
        this.ui.button("Загрузить по коду", 874.5F, 102.0F, 147.5F, 36.0F, true, () -> {
            if (!CloudConfigClient.busy()) {
                CloudConfigClient.setup(this.cloudCode, notice -> {
                    this.notifyUser(notice);
                    this.configScan = 0L;
                });
            }
        });
        this.maximum[1] = Math.max(0, (this.configs.size() + 1) / 2 * 119 - 480);
        this.targetScroll[1] = Math.clamp(this.targetScroll[1], 0.0F, this.maximum[1]);
        this.ui.clip(104.0F, 164.0F, 933.0F, 480.0F);
        for (int index = 0; index < this.configs.size(); index++) {
            String deletePending = this.configs.get(index);
            float var3 = 104.0F + index % 2 * 472.5F;
            float var4 = 164 + index / 2 * 119 - this.scroll[1];
            if (!(var4 + 107.0F < 164.0F) && !(var4 > 644.0F)) {
                float var5 = ClickGuiAnimation.revealProgress(this.pageTime, Math.min(index, 7), 0.025F, 0.32F);
                var4 += (1.0F - var5) * 10.0F;
                float alpha = this.ui.alpha;
                this.ui.alpha *= var5;
                this.ui.surface(deletePending, var3, var4, 460.5F, 107.0F, 16.0F, 184549375, 352321535);
                this.ui.label(deletePending, var3 + 17.0F, var4 + 25.0F, 15.0F, 600, -1, 300.0F);
                this.ui.text(this.configSubtitle(deletePending), var3 + 17.0F, var4 + 45.0F, 12.0F, 400, 1946157055);
                this.ui.box(var3 + 370.0F, var4 + 22.0F, 77.0F, 22.0F, 7.0F, 268435455, 0);
                this.ui.center(
                    CloudConfigClient.sharedCode(deletePending)
                    .isEmpty() ? "не в облаке" : "в облаке", 
                    var3 + 370.0F, 
                    var4 + 33.0F, 
                    77.0F, 
                    11.0F, 
                    400, 
                    1946157055);
                this.ui.button(
                    "delete:" + deletePending, 
                    deletePending.equals(this.deletePending) ? "Да?" : "×", 
                    var3 + 233.0F, 
                    var4 + 64.0F, 
                    30.0F, 
                    30.0F, 
                    false, 
                    () -> {
                    if (deletePending.equals(this.deletePending)) {
                        this.notifyUser(ModuleManager.INSTANCE.deleteConfig(deletePending) ? "Конфиг удалён" : "Не удалось удалить конфиг");
                        this.deletePending = "";
                        this.configScan = 0L;
                    } else {
                        this.deletePending = deletePending;
                        this.notifyUser("Нажми ещё раз, чтобы удалить «" + deletePending + "»");
                    }
                });
                this.ui.button(
                    "share:" + deletePending, 
                    CloudConfigClient.busy() ? "..." : "В облако", 
                    var3 + 271.0F, 
                    var4 + 64.0F, 
                    82.0F, 
                    30.0F, 
                    false, 
                    () -> {
                    if (!CloudConfigClient.busy()) {
                        CloudConfigClient.share(deletePending, this::notifyUser);
                    }
                });
                this.ui.button(
                    "Загрузить", 
                    var3 + 361.0F, 
                    var4 + 64.0F, 
                    88.0F, 
                    30.0F, 
                    true, 
                    () -> this.notifyUser(ModuleManager.INSTANCE.loadConfig(deletePending) ? "Конфиг загружен" : "Не удалось загрузить конфиг"));
                this.ui.alpha = alpha;
            }
        }
        this.ui.unclip();
        this.scrollbar(1046.0F, 164.0F, 480.0F, 1);
        if (this.configs.isEmpty()) {
            this.ui.text("Сохранённых конфигов пока нет", 125.0F, 194.0F, 14.0F, 400, 1946157055);
        }
    }

    private void chooseAutoBuyCategory(String autoBuyCategory) {
        if (!autoBuyCategory.equals(this.autoBuyCategory)) {
            this.requestAutoBuyContent(() -> {
                this.autoBuyCategory = autoBuyCategory;
                this.autoBuyQuery = this.autoBuyDisplayQuery = "";
                this.targetScroll[1] = this.scroll[1] = 0.0F;
            });
        }
    }

    private float settingsGroup(List<Setting<?>> settings, float var2, float var3, float var4) {
        float var5 = 0.0F;
        for (Setting setting : settings) {
            var5 += (this.rowHeight(setting) + 1.0F) * this.ui.anim(setting, "visible", setting.isVisible() ? 1.0F : 0.0F);
        }
        if (var5 <= 0.01F) {
            return 0.0F;
        } else {
            this.ui.box(var2, var3, var4, var5, 14.0F, 150994943, 268435455);
            float var12 = var3;
            for (Setting setting2 : settings) {
                float var9 = this.ui.anim(setting2, "visible", setting2.isVisible() ? 1.0F : 0.0F);
                float var10 = (this.rowHeight(setting2) + 1.0F) * var9;
                if (!(var10 <= 0.01F)) {
                    this.ui.clip(var2 + 1.0F, var12 + 1.0F, var4 - 2.0F, Math.max(0.0F, var10 - 1.0F));
                    float alpha = this.ui.alpha;
                    this.ui.alpha *= var9;
                    this.setting(setting2, var2, var12, var4);
                    this.ui.alpha = alpha;
                    this.ui.unclip();
                    var12 += var10;
                    if (var12 < var3 + var5 - 0.1F) {
                        this.ui.box(var2 + 1.0F, var12, var4 - 2.0F, 1.0F, 0.0F, 268435455, 0);
                    }
                }
            }
            return var5 + 12.0F;
        }
    }

    private String settingHint(Setting<?> setting) {
        String name = setting.getName();
        return switch(name) {
            case "Only Criticals" ->
                "Бить только при падении";
            case "Smart Criticals" ->
                "Криты при прыжке, обычные удары на земле";
            case "Легитная отводка" ->
                "Плавно возвращать взгляд после потери цели";
            case "Рандомизация ударов" ->
                "Случайно менять момент готовности удара";
            case "Through Walls", "Бить через стены" ->
                "Разрешать удары сквозь препятствия";
            case "Break Shield" ->
                "Использовать топор против щита";
            case "Unblock Shield" ->
                "Опускать свой щит перед ударом";
            default ->
                "";
        };
    }

    private void scrollbar(float var1, float var2, float var3, int scrollDrag) {
        if (!(this.maximum[scrollDrag] <= 0.0F)) {
            float var5 = Math.max(32.0F, var3 * var3 / (var3 + this.maximum[scrollDrag]));
            float var6 = var2 + (var3 - var5) * this.scroll[scrollDrag] / this.maximum[scrollDrag];
            float var7 = this.ui.hover("scroll:" + scrollDrag, var1 - 5.0F, var2, 13.0F, var3);
            this.ui.box(
                var1, 
                var6, 
                3.0F + var7, 
                var5, 
                2.0F, 
                Colors.lerp(788529151, this.ui.accent, Math.max(var7, this.scrollDrag == scrollDrag ? 1.0F : 0.0F)), 
                0);
            float scrollTrackY = this.ui.py(var2);
            float var9 = this.ui.py(var6);
            float scrollTrackHeight = var3 * this.ui.scale;
            float scrollThumb = var5 * this.ui.scale;
            this.ui.action(var1 - 5.0F, var2, 13.0F, var3, () -> {
                this.scrollDrag = scrollDrag;
                this.scrollTrackY = scrollTrackY;
                this.scrollTrackHeight = scrollTrackHeight;
                this.scrollThumb = scrollThumb;
                float var6x = this.ui.py(this.ui.my);
                this.scrollGrab = var6x >= var9 && var6x < var9 + scrollThumb ? var6x - var9 : scrollThumb / 2.0F;
                this.updateScrollDrag();
            });
        }
    }

    private void updateTheme() {
        if (this.themeColor != null) {
            if (this.themeDrag == 1) {
                this.themeColor.saturation = HsvColor.clamp((this.ui.mx - 726.0F) / 270.0F);
                this.themeColor.brightness = 1.0F - HsvColor.clamp((this.ui.my - 316.0F) / 118.0F);
            } else {
                this.themeColor.hue = HsvColor.clamp((this.ui.my - 316.0F) / 118.0F);
            }
        }
    }

    static LocalDate subscriptionDate(String var0) {
        if (var0 == null) {
            return null;
        } else {
            for (String var2 : List.of("yyyy-MM-dd", "yyyy.MM.dd", "dd.MM.yyyy")) {
                try {
                    return LocalDate.parse(var0, DateTimeFormatter.ofPattern(var2).withResolverStyle(ResolverStyle.SMART));
                } catch (RuntimeException failure) {
                }
            }
            return null;
        }
    }

    private void autoBuySettings(AutoBuyConfig autoBuyConfig) {
        boolean var7 = autoBuyConfig.server == null || autoBuyConfig.server.equalsIgnoreCase("HolyWorld");
        boolean var8 = autoBuyConfig.server != null && 
            (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
            autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
        int var9 = 17 + (var7 ? 1 + (autoBuyConfig.checkDurabilityNoMending ? 1 : 0) : 0) + (var8 ? 1 : 0);
        this.maximum[1] = Math.max(0.0F, var9 * 68.0F - 8.0F - 564.0F);
        this.targetScroll[1] = Math.clamp(this.targetScroll[1], 0.0F, this.maximum[1]);
        this.scroll[1] = Math.clamp(this.scroll[1], 0.0F, this.maximum[1]);
        this.ui.clip(104.0F, 76.0F, 933.0F, 564.0F);
        float var10 = 76.0F - this.scroll[1];
        int var11 = 0;
        try (Scope scope = this.ui.reveal(this.autoBuyRow(var11++), 10.0F)) {
            this.autoBuySettingRow(104.0F, var10, 933.0F, "Сервер", "Цены и названия лотов под выбранный сервер");
            boolean var13 = "SpookyTime".equalsIgnoreCase(autoBuyConfig.server);
            boolean var14 = "FunTime".equalsIgnoreCase(autoBuyConfig.server);
            this.ui.box(760.0F, var10 + 14.0F, 261.0F, 32.0F, 9.0F, 855638016, 0);
            this.ui.box(764.0F, var10 + 18.0F, 44.0F, 24.0F, 7.0F, var13 ? this.ui.accent(0.9F) : 0, 0);
            this.ui.box(816.0F, var10 + 18.0F, 88.0F, 24.0F, 7.0F, var14 ? this.ui.accent(0.9F) : 0, 0);
            this.ui.box(912.0F, var10 + 18.0F, 105.0F, 24.0F, 7.0F, var7 ? this.ui.accent(0.9F) : 0, 0);
            this.ui.center("ST", 764.0F, var10 + 30.0F, 44.0F, 12.0F, 500, var13 ? -14345173 : 1946157055);
            this.ui.center("FT FunTime", 816.0F, var10 + 30.0F, 88.0F, 12.0F, 500, var14 ? -14345173 : 1946157055);
            this.ui.center("HW HolyWorld", 912.0F, var10 + 30.0F, 105.0F, 12.0F, 500, var7 ? -14345173 : 1946157055);
            this.ui.action(760.0F, var10 + 14.0F, 52.0F, 32.0F, () -> this.selectAutoBuyServer(autoBuyConfig, "SpookyTime"));
            this.ui.action(812.0F, var10 + 14.0F, 96.0F, 32.0F, () -> this.selectAutoBuyServer(autoBuyConfig, "FunTime"));
            this.ui.action(908.0F, var10 + 14.0F, 113.0F, 32.0F, () -> this.selectAutoBuyServer(autoBuyConfig, "HolyWorld"));
        }
        float var30 = var10 + 68.0F;
        AutoBuyModule feature = ModuleManager.INSTANCE.getFeature(AutoBuyModule.class);
        try (Scope scope2 = this.ui.reveal(this.autoBuyRow(var11++), 10.0F)) {
            this.autoBuySettingRow(104.0F, var30, 933.0F, "AutoBuy", "Автоматическая покупка выбранных предметов");
            this.ui.toggle(
                "autoBuyEnabled", 
                feature != null ? feature.isEnabled() : autoBuyConfig.isGlobalEnabled(), 
                989.0F, 
                var30 + 21.0F, 
                32.0F, 
                18.0F, 
                () -> {
                if (feature != null) {
                    feature.setEnabled(!feature.isEnabled());
                } else {
                    autoBuyConfig.setGlobalEnabled(!autoBuyConfig.isGlobalEnabled());
                }
            });
        }
        var10 = var30 + 68.0F;
        try (Scope scope3 = this.ui.reveal(this.autoBuyRow(var11++), 10.0F)) {
            this.autoBuySettingRow(104.0F, var10, 933.0F, "Парсер аукциона", "Обновлять и перелистывать лоты");
            this.ui.toggle(
                "autoBuyParser", 
                autoBuyConfig.isParserEnabled(), 
                989.0F, 
                var10 + 21.0F, 
                32.0F, 
                18.0F, 
                () -> this.setAutoBuyParser(!autoBuyConfig.isParserEnabled()));
        }
        float var32 = var10 + 68.0F;
        try (Scope scope4 = this.ui.reveal(this.autoBuyRow(var11++), 10.0F)) {
            this.autoBuySettingRow(104.0F, var32, 933.0F, "Звук при покупке", "Звуковой сигнал после покупки предмета");
            this.ui.toggle(
                "autoBuySound", 
                autoBuyConfig.isSoundOnBuy(), 
                989.0F, 
                var32 + 21.0F, 
                32.0F, 
                18.0F, 
                () -> autoBuyConfig.setSoundOnBuy(!autoBuyConfig.isSoundOnBuy()));
        }
        var10 = var32 + 68.0F;
        try (Scope scope5 = this.ui.reveal(this.autoBuyRow(var11++), 10.0F)) {
            this.autoBuySettingRow(104.0F, var10, 933.0F, "Уведомления в чат", "Показывать название и стоимость купленного предмета");
            this.ui.toggle(
                "autoBuyChat", 
                autoBuyConfig.isChatNotify(), 
                989.0F, 
                var10 + 21.0F, 
                32.0F, 
                18.0F, 
                () -> autoBuyConfig.setChatNotify(!autoBuyConfig.isChatNotify()));
        }
        float var34 = var10 + 68.0F;
        try (Scope scope6 = this.ui.reveal(this.autoBuyRow(var11++), 10.0F)) {
            this.autoBuySettingRow(104.0F, var34, 933.0F, "Закрывать аукцион", "Закрывать окно после покупки");
            this.ui.toggle(
                "autoBuyClose", 
                autoBuyConfig.isAutoClose(), 
                989.0F, 
                var34 + 21.0F, 
                32.0F, 
                18.0F, 
                () -> autoBuyConfig.setAutoClose(!autoBuyConfig.isAutoClose()));
        }
        var10 = var34 + 68.0F;
        try (Scope scope7 = this.ui.reveal(this.autoBuyRow(var11++), 10.0F)) {
            this.autoBuySettingRow(104.0F, var10, 933.0F, "Задержка покупки", autoBuyConfig.getClickDelayMs() + " мс");
            float var70 = Math.clamp((autoBuyConfig.getClickDelayMs() - 20) / 980.0F, 0.0F, 1.0F);
            this.ui.box(832.0F, var10 + 29.0F, 189.0F, 4.0F, 2.0F, 654311423, 0);
            this.ui.box(832.0F, var10 + 29.0F, 189.0F * var70, 4.0F, 2.0F, this.ui.accent, 0);
            this.ui.circle(832.0F + 189.0F * var70, var10 + 31.0F, 12.0F, -1);
            this.ui.action(824.0F, var10 + 12.0F, 205.0F, 40.0F, () -> {
                this.autoBuyDelayDrag = true;
                this.updateAutoBuyDelay();
            });
        }
        float var36 = var10 + 68.0F;
        if (var7) {
            this.autoBuyExtraToggle(
                var11++, 
                104.0F, 
                var36, 
                933.0F, 
                "Учитывать прочность (без починки)", 
                "Не покупать предметы с низкой прочностью", 
                autoBuyConfig.checkDurabilityNoMending, 
                () -> {
                autoBuyConfig.checkDurabilityNoMending = !autoBuyConfig.checkDurabilityNoMending;
                AutoBuyConfig.save();
            });
            var36 += 68.0F;
            if (autoBuyConfig.checkDurabilityNoMending) {
                this.autoBuyPercentRow(
                    var11++, 
                    104.0F, 
                    var36, 
                    933.0F, 
                    "Мин. прочность (без починки)", 
                    autoBuyConfig.minDurabilityNoMending + "% · с починкой — любая прочность", 
                    autoBuyConfig.minDurabilityNoMending, 
                    true);
                var36 += 68.0F;
            }
        }
        if (var8) {
            this.autoBuyExtraToggle(
                var11++, 
                104.0F, 
                var36, 
                933.0F, 
                "Менять анархию", 
                "Каждые 7 минут менять анархию и открывать /ah", 
                autoBuyConfig.anarchySwitch, 
                () -> {
                autoBuyConfig.anarchySwitch = !autoBuyConfig.anarchySwitch;
                AutoBuyConfig.save();
            });
            var36 += 68.0F;
        }
        this.autoBuyExtraToggle(
            var11++, 
            104.0F, 
            var36, 
            933.0F, 
            "Авто-парсинг каждые 5 мин", 
            "Периодически обновлять цены", 
            autoBuyConfig.autoParse5m, 
            () -> {
            autoBuyConfig.autoParse5m = !autoBuyConfig.autoParse5m;
            AutoBuyConfig.save();
        });
        var10 = var36 + 68.0F;
        int var69 = 100 - autoBuyConfig.parsePercent;
        this.autoBuyPercentRow(
            var11++, 
            104.0F, 
            var10, 
            933.0F, 
            "Процент парсера", 
            var69 > 0 ? autoBuyConfig.parsePercent + "% от мин. цены (дешевле на " + var69 + "%)" : "100% (по минимальной цене)", 
            autoBuyConfig.parsePercent, 
            false);
        var10 += 68.0F;
        this.autoBuyExtraToggle(
            var11++, 
            104.0F, 
            var10, 
            933.0F, 
            "Debug mode", 
            "Подробная информация о работе в чате", 
            autoBuyConfig.debugMode, 
            () -> {
            autoBuyConfig.debugMode = !autoBuyConfig.debugMode;
            AutoBuyConfig.save();
        });
        var10 += 68.0F;
        this.autoBuyExtraToggle(var11++, 104.0F, var10, 933.0F, "Турбо-режим", "Ускоренная отправка кликов", autoBuyConfig.turbo, () -> {
            autoBuyConfig.turbo = !autoBuyConfig.turbo;
            AutoBuyConfig.save();
        });
        var10 += 68.0F;
        this.autoBuyExtraToggle(
            var11++, 
            104.0F, 
            var10, 
            933.0F, 
            "Мгновенная реакция", 
            "Реагировать на появление лота сразу", 
            autoBuyConfig.instantReact, 
            () -> {
            autoBuyConfig.instantReact = !autoBuyConfig.instantReact;
            AutoBuyConfig.save();
        });
        var10 += 68.0F;
        this.autoBuyExtraToggle(
            var11++, 
            104.0F, 
            var10, 
            933.0F, 
            "Авто-обновление", 
            "Обновлять страницу аукциона", 
            autoBuyConfig.autoRefresh, 
            () -> {
            autoBuyConfig.autoRefresh = !autoBuyConfig.autoRefresh;
            AutoBuyConfig.save();
        });
        var10 += 68.0F;
        this.autoBuyExtraToggle(var11++, 104.0F, var10, 933.0F, "Humanizer", "Случайная задержка кликов", autoBuyConfig.humanizer, () -> {
            autoBuyConfig.humanizer = !autoBuyConfig.humanizer;
            AutoBuyConfig.save();
        });
        var10 += 68.0F;
        this.autoBuyExtraToggle(
            var11++, 
            104.0F, 
            var10, 
            933.0F, 
            "Сообщать о покупках", 
            "Показывать сообщение о покупке в чате", 
            autoBuyConfig.logBuys, 
            () -> {
            autoBuyConfig.logBuys = !autoBuyConfig.logBuys;
            AutoBuyConfig.save();
        });
        var10 += 68.0F;
        this.autoBuyExtraToggle(
            var11++, 
            104.0F, 
            var10, 
            933.0F, 
            "Проверка покупки", 
            "Проверять результат покупки", 
            autoBuyConfig.strictVerify, 
            () -> {
            autoBuyConfig.strictVerify = !autoBuyConfig.strictVerify;
            AutoBuyConfig.save();
        });
        var10 += 68.0F;
        this.autoBuyExtraToggle(
            var11, 
            104.0F, 
            var10, 
            933.0F, 
            "Логи отказов", 
            "Записывать отклонённые лоты", 
            autoBuyConfig.logRejects, 
            () -> {
            autoBuyConfig.logRejects = !autoBuyConfig.logRejects;
            AutoBuyConfig.save();
        });
        this.ui.unclip();
        if (this.maximum[1] > 0.0F) {
            this.scrollbar(1046.0F, 76.0F, 564.0F, 1);
        }
    }

    private float rowHeight(Setting<?> setting) {
        return setting instanceof NumberSetting ? 66.0F : (setting instanceof StringSetting ? 76.0F : (this.settingHint(setting)
            .isEmpty() ? 50.0F : 60.0F));
    }

    private void autoBuyMoreMenu() {
        float var1 = 649.0F;
        this.ui.box(var1, 114.0F, 238.0F, 117.0F, 12.0F, -14080217, 872415231);
        for (int index = 0; index < AUTO_BUY_MORE.length; index++) {
            String autoBuyCategory = AUTO_BUY_MORE[index];
            float var4 = 120 + index * 35;
            this.ui.box(
                var1 + 6.0F, 
                var4, 
                226.0F, 
                31.0F, 
                8.0F, 
                this.autoBuyCategory.equals(autoBuyCategory) ? this.ui.accent(0.18F) : 0, 
                0);
            this.ui.text(
                autoBuyCategory, 
                var1 + 19.0F, 
                var4 + 15.5F, 
                13.0F, 
                500, 
                this.autoBuyCategory.equals(autoBuyCategory) ? this.ui.accent : -1);
            this.ui.action(var1 + 6.0F, var4, 226.0F, 31.0F, () -> this.chooseAutoBuyCategory(autoBuyCategory));
        }
    }

    private void autoBuyCard(AuctionItemRule autoBuyPriceItem, float var2, float var3, float var4, float var5) {
        boolean enabled = autoBuyPriceItem.isEnabled();
        float var7 = this.ui.hover(autoBuyPriceItem, var2, var3, var4, var5);
        this.ui.box(var2, var3, var4, var5, 16.0F, Colors.lerp(184549375, 486539263, var7), enabled ? this.ui.accent(0.45F) : 352321535);
        this.ui.box(var2 + 9.0F, var3 + 9.0F, 18.0F, 18.0F, 5.0F, enabled ? this.ui.accent : 1728053247, 0);
        this.ui.center(enabled ? "✓" : "×", var2 + 9.0F, var3 + 18.0F, 18.0F, 12.0F, 600, -1);
        this.ui.action(var2 + 5.0F, var3 + 5.0F, 26.0F, 26.0F, () -> {
            autoBuyPriceItem.setEnabled(!autoBuyPriceItem.isEnabled());
            AutoBuyConfig.save();
        });
        this.ui.icon(IconFonts.OUTLINE_FONT, "1", var2 + var4 - 25.0F, var3 + 12.0F, 14.0F, 14.0F, 1946157055);
        this.ui.action(var2 + var4 - 31.0F, var3 + 5.0F, 26.0F, 26.0F, () -> {
            ClickGuiManager.close(mc());
            if (mc().player != null) {
                String var1x = AuctionText.displayText(autoBuyPriceItem.getName());
                mc().player.connection.sendCommand("ah search " + var1x);
            }
        });
        this.ui.box(var2 + 11.0F, var3 + 39.0F, var4 - 22.0F, 76.0F, 12.0F, 855638016, 0);
        this.ui.item(autoBuyPriceItem.getStack(), var2 + var4 / 2.0F - 22.0F, var3 + 55.0F, 44.0F);
        this.ui.center(
            ClickGuiCanvas.measure(autoBuyPriceItem.getName(), 14.0F, 500) > var4 - 24.0F ? autoBuyPriceItem.getName()
            .substring(0, Math.min(autoBuyPriceItem.getName()
            .length(), 23)) : autoBuyPriceItem.getName(), 
            var2 + 11.0F, 
            var3 + 137.0F, 
            var4 - 22.0F, 
            14.0F, 
            500, 
            -1);
        boolean var8 = this.autoBuyPriceItem == autoBuyPriceItem;
        this.ui.box(var2 + 11.0F, var3 + 153.0F, var4 - 22.0F, 30.0F, 9.0F, 855638016, var8 ? this.ui.accent(0.55F) : 0);
        if (var8) {
            this.ui.center(
                this.autoBuyPrice + (this.inputOwner == autoBuyPriceItem ? "|" : ""), 
                var2 + 11.0F, 
                var3 + 168.0F, 
                var4 - 22.0F, 
                13.0F, 
                600, 
                -1);
        } else {
            String var9 = AutoBuyConfig.formatPrice(autoBuyPriceItem.getPrice());
            float var10 = ClickGuiCanvas.measure(var9, 13.0F, 600);
            float var11 = ClickGuiCanvas.measure("до", 12.0F, 400);
            float var12 = var2 + (var4 - var10 - var11 - 6.0F) / 2.0F;
            this.ui.text("до", var12, var3 + 168.0F, 12.0F, 400, 1644167167);
            this.ui.text(var9, var12 + var11 + 6.0F, var3 + 168.0F, 13.0F, 600, enabled ? this.ui.accent : -1);
        }
        this.ui.action(var2 + 11.0F, var3 + 153.0F, var4 - 22.0F, 30.0F, () -> {
            this.commitAutoBuyPrice();
            this.autoBuyPriceItem = autoBuyPriceItem;
            this.autoBuyPrice = Long.toString(autoBuyPriceItem.getPrice());
            this.edit(autoBuyPriceItem, () -> this.autoBuyPrice, var1xx -> this.autoBuyPrice = var1xx.replaceAll("[^0-9]", ""));
        });
    }

    public void requestClose() {
        ClickGuiManager.close(mc());
    }

    private void profileLanguage() {
        this.ui.box(104.0F, 543.0F, 933.0F, 96.0F, 16.0F, 184549375, 352321535);
        this.ui.box(125.0F, 570.0F, 42.0F, 42.0F, 12.0F, this.ui.accent(0.16F), this.ui.accent(0.32F));
        this.ui.icon(IconFonts.OUTLINE_FONT, "3", 136.0F, 581.0F, 20.0F, 20.0F, this.ui.accent);
        this.ui.text("Язык интерфейса", 181.0F, 579.0F, 15.0F, 600, -1);
        this.ui.text("Единый интерфейс Daamky", 181.0F, 603.0F, 12.0F, 400, 1946157055);
        this.ui.box(842.0F, 565.0F, 174.0F, 52.0F, 13.0F, 855638016, 352321535);
        this.languageOption(Language.RUSSIAN, "RUS", 847.0F, 570.0F);
        this.languageOption(Language.ENGLISH, "ENG", 931.0F, 570.0F);
    }

    private void updateScrollDrag() {
        if (this.scrollDrag >= 0) {
            float var1 = this.scrollTrackHeight - this.scrollThumb;
            this.targetScroll[this.scrollDrag] = var1 <= 0.0F ? 0.0F : Math.clamp((this.ui.py(this.ui.my) - this.scrollTrackY - this.scrollGrab) / var1, 0.0F, 1.0F) * this.maximum[this.scrollDrag];
            this.scroll[this.scrollDrag] = this.targetScroll[this.scrollDrag];
        }
    }

    @Override
    public boolean isFocused() {
        return this.nativeFocus;
    }

    @Override
    public void setFocused(boolean var1) {
    }

    private void profile() {
        this.ui.box(88.0F, 12.0F, 965.0F, 644.0F, 18.0F, 150994943, 0);
        this.ui.text("Профиль", 108.0F, 41.0F, 20.0F, 600, -1);
        this.ui.box(104.0F, 66.0F, 933.0F, 170.0F, 16.0F, -14015184, 268435455);
        this.ui.gradient(104.0F, 66.0F, 653.0F, 170.0F, this.ui.accent(0.22F), this.ui.accent(0.0F), 16.0F);
        float seconds = MenuConfig.getBoolean("cs.profileMotion", true) ? (float) (System.nanoTime() % 3600000000000L) / 1.0E9F : -1.0F;
        GuiRenderer.profileDotMatrix(
            this.ui.px(104.0F), 
            this.ui.py(66.0F), 
            933.0F * this.ui.scale, 
            170.0F * this.ui.scale, 
            16.0F * this.ui.scale, 
            933.0F, 
            170.0F, 
            seconds, 
            this.ui.accent(this.ui.alpha));
        this.ui.avatar(129.0F, 105.0F, 92.0F, 24.0F);
        UserProfile userProfile = UserProfile.getInstance();
        String var3 = userProfile.username();
        this.ui.label(var3, 241.0F, 138.0F, 28.0F, 600, -1, 345.0F);
        float var4 = 251.0F + Math.min(345.0F, ClickGuiCanvas.measure(var3, 28.0F, 600));
        String var5 = userProfile.profile("role");
        float var6 = ClickGuiCanvas.measure(var5, 12.0F, 600) + 20.0F;
        this.ui.box(var4, 125.5F, var6, 25.0F, 8.0F, this.ui.accent(0.2F), this.ui.accent(0.45F));
        this.ui.center(var5, var4, 138.0F, var6, 12.0F, 600, this.ui.accent);
        this.ui.text("UID #" + userProfile.uid(), 241.0F, 173.0F, 13.0F, 400, 1946157055);
        this.ui.text("Подписка", 770.0F, 112.5F, 12.0F, 500, -2130706433);
        LocalDate localDate = subscriptionDate(userProfile.profile("subTime"));
        long var8 = localDate == null ? 0L : Math.max(0L, ChronoUnit.DAYS.between(LocalDate.now(), localDate));
        this.ui.text(
            localDate == null ? "Не указана" : "до " + localDate.format(DateTimeFormatter.ofPattern("yyyy.MM.dd")), 
            770.0F, 
            138.0F, 
            20.0F, 
            600, 
            -1);
        this.ui.box(770.0F, 164.0F, 224.0F, 4.0F, 2.0F, 452984831, 0);
        this.ui.box(770.0F, 164.0F, 224.0F * Math.min(1.0F, (float) var8 / 365.0F), 4.0F, 2.0F, this.ui.accent, 0);
        this.ui.text(
            localDate == null ? "Данные аккаунта недоступны" : "Осталось " + var8 + " дней", 
            770.0F, 
            187.0F, 
            12.0F, 
            400, 
            1946157055);
        this.ui.box(104.0F, 248.0F, 591.0F, 283.0F, 16.0F, 184549375, 352321535);
        this.ui.text("Вид ClickGUI", 125.0F, 275.0F, 15.0F, 500, -1);
        this.ui.text("Как открывается меню модулей", 125.0F, 297.0F, 13.0F, 400, 1946157055);
        ClickGUIModule feature = ModuleManager.INSTANCE.getFeature(ClickGUIModule.class);
        this.modeCard(125.0F, 318.0F, 549.0F, "Daamky", "Современный интерфейс модулей", "preview-csgui.png", feature, "Daamky");
        this.ui.box(707.0F, 248.0F, 330.0F, 283.0F, 16.0F, 184549375, 352321535);
        this.ui.text("Тема", 726.0F, 275.0F, 15.0F, 500, -1);
        this.ui.text("Акцентный цвет меню", 726.0F, 297.0F, 13.0F, 400, 1946157055);
        this.ui.text(this.ui.dark ? "Тёмный" : "Светлый", 933.0F, 286.0F, 12.0F, 400, -1275068417);
        this.ui.toggle(
            "dark", 
            this.ui.dark, 
            986.0F, 
            276.5F, 
            32.0F, 
            18.0F, 
            () -> MenuConfig.save(json -> json.addProperty("cs.dark", !this.ui.dark)));
        if (this.themeColor == null) {
            this.themeColor = new HsvColor(this.ui.accent);
        }
        if (this.themeDrag == 0 && this.themeColor.rgb() != this.ui.accent) {
            this.themeColor.set(this.ui.accent);
        }
        GuiRenderer.pickerSurface(
            this.ui.px(726.0F), 
            this.ui.py(316.0F), 
            270.0F * this.ui.scale, 
            118.0F * this.ui.scale, 
            this.themeColor.hue, 
            false, 
            10.0F * this.ui.scale, 
            this.ui.alpha);
        Matrix3x2fStack pose = RenderContext.currentGuiGraphicsExtractor().pose();
        pose.pushMatrix();
        try {
            pose.translate(this.ui.px(1018.0F), this.ui.py(316.0F));
            pose.rotate((float) (Math.PI / 2));
            GuiRenderer.pickerSurface(
                0.0F, 
                0.0F, 
                118.0F * this.ui.scale, 
                12.0F * this.ui.scale, 
                0.0F, 
                true, 
                6.0F * this.ui.scale, 
                this.ui.alpha);
        } finally {
            pose.popMatrix();
        }
        GuiRenderer.pickerMarker(
            this.ui.px(726.0F + this.themeColor.saturation * 270.0F), 
            this.ui.py(316.0F + (1.0F - this.themeColor.brightness) * 118.0F), 
            14.0F * this.ui.scale, 
            this.themeColor.rgb(), 
            this.ui.alpha);
        this.ui.box(1004.0F, 316.0F + this.themeColor.hue * 118.0F - 2.0F, 16.0F, 4.0F, 2.0F, -1, 0);
        this.ui.action(726.0F, 316.0F, 270.0F, 118.0F, () -> {
            this.themeDrag = 1;
            this.updateTheme();
        });
        this.ui.action(1006.0F, 316.0F, 12.0F, 118.0F, () -> {
            this.themeDrag = 2;
            this.updateTheme();
        });
        int[] values = new int[] { -2578689, -35403, -9788417, -10428745, -19619, -43434 };
        int var13 = this.themeColor.rgb() & 16777215;
        for (int index = 0; index < values.length; index++) {
            int var15 = values[index];
            float var16 = 738 + index * 28;
            float var17 = 462.0F;
            boolean var18 = (var15 & 16777215) == var13;
            if (var18) {
                this.ui.circle(var16, var17, 24.0F, -1);
            }
            this.ui.circle(var16, var17, 20.0F, var15);
            this.ui.action(var16 - 13.0F, var17 - 13.0F, 26.0F, 26.0F, () -> {
                this.themeColor.set(var15);
                AccentColors.setAccentColor(var15);
            });
        }
        this.ui.box(925.0F, 446.0F, 93.0F, 29.0F, 9.0F, 855638016, 268435455);
        this.ui.box(934.0F, 454.5F, 12.0F, 12.0F, 3.0F, this.ui.accent, 0);
        this.ui.text(String.format("#%06X", this.ui.accent & 16777215), 952.0F, 460.5F, 12.0F, 600, -637534209);
        this.ui.text("Анимация фона", 726.0F, 507.0F, 12.0F, 400, 1946157055);
        this.ui.toggle(
            "profileMotion", 
            MenuConfig.getBoolean("cs.profileMotion", true), 
            986.0F, 
            498.0F, 
            32.0F, 
            18.0F, 
            () -> MenuConfig.save(json2 -> json2.addProperty("cs.profileMotion", !MenuConfig.getBoolean("cs.profileMotion", true))));
        this.profileLanguage();
    }

    private void selectAutoBuyServer(AutoBuyConfig autoBuyConfig, String server) {
        if (!server.equalsIgnoreCase(autoBuyConfig.server)) {
            autoBuyConfig.server = server;
            AutoBuyConfig.save();
            this.targetScroll[1] = this.scroll[1] = 0.0F;
        }
    }

    private void autoBuy() {
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        this.ui.box(88.0F, 12.0F, 965.0F, 644.0F, 18.0F, 150994943, 0);
        this.ui.text("AutoBuy", 104.0F, 41.0F, 20.0F, 600, -1);
        String var2;
        if (this.autoBuySettings) {
            var2 = "Настройки";
        } else if (this.autoBuyCategory.equals("История покупок")) {
            var2 = "История покупок · " + (autoBuyConfig.history == null ? 0 : autoBuyConfig.history.size()) + " покупок";
        } else {
            List<AuctionItemRule> entriesByCategory = autoBuyConfig.getEntriesByCategory(this.autoBuyCategory);
            int var4 = 0;
            for (AuctionItemRule auctionItemRule : entriesByCategory) {
                if (auctionItemRule.isEnabled()) {
                    var4++;
                }
            }
            var2 = this.autoBuyCategory + " · " + var4 + " из " + entriesByCategory.size() + " включено";
        }
        this.ui.label(var2, 206.0F, 42.0F, 13.0F, 400, 1946157055, 500.0F);
        boolean var9 = this.autoBuySettings;
        this.ui.box(
            739.0F, 
            28.0F, 
            156.0F, 
            34.0F, 
            11.0F, 
            var9 ? this.ui.accent(0.18F) : 234881023, 
            var9 ? this.ui.accent(0.45F) : 352321535);
        this.ui.center("Настройки AutoBuy", 739.0F, 45.0F, 156.0F, 13.0F, 500, var9 ? this.ui.accent : -1);
        this.ui.action(739.0F, 28.0F, 156.0F, 34.0F, () -> this.requestAutoBuyContent(() -> {
            this.autoBuySettings = !this.autoBuySettings;
            this.autoBuyMore = false;
            this.targetScroll[1] = this.scroll[1] = 0.0F;
        }));
        this.ui.button(
            "parser", 
            autoBuyConfig.isParserEnabled() ? "Выключить Parser" : "Включить Parser", 
            903.0F, 
            28.0F, 
            134.0F, 
            34.0F, 
            true, 
            () -> this.setAutoBuyParser(!autoBuyConfig.isParserEnabled()));
        try (Scope scope = this.ui.reveal(autoBuyEase(this.autoBuyContent), 8.0F)) {
            if (this.autoBuySettings) {
                this.autoBuySettings(autoBuyConfig);
            } else {
                this.autoBuyTabs();
                this.autoBuyCatalog(autoBuyConfig);
                if (this.autoBuyMore) {
                    this.ui.finishItems();
                    this.autoBuyMoreMenu();
                }
            }
        }
    }

    private float options(Setting<?> setting, String var2, List<String> list, float var4, float var5, float var6) {
        this.ui.text(var2, var4, var5 + 8.5F, 13.0F, 500, -1711276033);
        boolean var7 = setting instanceof ModeSetting;
        float var8 = var4;
        float var9 = var5 + 27.0F;
        float var10 = list.isEmpty() ? var6 : (var6 - 8.0F - 4 * (list.size() - 1)) / Math.max(1, list.size());
        boolean var11 = var7;
        if (var7) {
            for (String var13 : list) {
                if (ClickGuiCanvas.measure(Translations.option(this.selected.getName(), setting.getName(), var13), 13.0F, 500) + 18.0F > var10) {
                    var11 = false;
                    break;
                }
            }
        }
        if (var11) {
            this.ui.box(var4, var9, var6, 38.0F, 12.0F, 855638016, 0);
            for (int index = 0; index < list.size(); index++) {
                String mode = (String) list.get(index);
                float var22 = var4 + 4.0F + index * (var10 + 4.0F);
                boolean var23 = ((ModeSetting) setting).is(mode);
                float var24 = this.ui.anim(setting, "segment:" + mode, var23 ? 1.0F : 0.0F);
                this.ui.box(var22, var9 + 4.0F, var10, 30.0F, 9.0F, Colors.multiplyAlpha(-1, 0.1F * var24), 0);
                this.ui.center(
                    Translations.option(this.selected.getName(), setting.getName(), mode), 
                    var22, 
                    var9 + 19.0F, 
                    var10, 
                    13.0F, 
                    500, 
                    Colors.lerp(-2130706433, -1, var24));
                this.ui.action(var22, var9 + 4.0F, var10, 30.0F, () -> ((ModeSetting) setting).setValue(mode));
            }
            return 65.0F;
        } else {
            for (String mode2 : list) {
                String var14 = Translations.option(this.selected.getName(), setting.getName(), mode2);
                float var15 = Math.min(var6, ClickGuiCanvas.measure(var14, 13.0F, 500) + 24.0F);
                if (var8 + var15 > var4 + var6) {
                    var8 = var4;
                    var9 += 40.0F;
                }
                boolean var16 = var7 ? ((ModeSetting) setting).is(mode2) : ((MultiSelectSetting) setting).isSelected(mode2);
                float var17 = this.ui.anim(setting, "option:" + mode2, var16 ? 1.0F : 0.0F);
                this.ui.box(
                    var8, 
                    var9, 
                    var15, 
                    32.0F, 
                    10.0F, 
                    Colors.lerp(234881023, this.ui.accent(0.18F), var17), 
                    Colors.lerp(352321535, this.ui.accent(0.4F), var17));
                this.ui.center(var14, var8, var9 + 16.0F, var15, 13.0F, 500, Colors.lerp(-1711276033, this.ui.accent, var17));
                this.ui.action(var8, var9, var15, 32.0F, () -> {
                    if (var7) {
                        ((ModeSetting) setting).setValue(mode2);
                    } else {
                        ((MultiSelectSetting) setting).toggle(mode2);
                    }
                });
                var8 += var15 + 8.0F;
            }
            return var9 - var5 + 32.0F;
        }
    }

    @Override
    public void character(int var1) {
        if (this.picker.isOpen()) {
            this.picker.character(var1);
        } else if (this.input != null && Character.isValidCodePoint(var1) && !Character.isISOControl(var1)) {
            String var2 = this.selectAll ? "" : this.input.get();
            if (var2.length() < 256) {
                this.inputSetter.accept(var2 + new String(Character.toChars(var1)));
            }
            this.selectAll = false;
        }
    }

    private void autoBuyTabs() {
        float var1 = 104.0F;
        float[] values = new float[] { 70.0F, 90.0F, 122.0F, 95.0F, 128.0F };
        ItemStack[] stacks = new ItemStack[] { new ItemStack(Items.NETHER_STAR), new ItemStack(Items.NETHERITE_CHESTPLATE), new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.PLAYER_HEAD), new ItemStack(Items.SPLASH_POTION) };
        for (int index = 0; index < AUTO_BUY_TABS.length; index++) {
            String autoBuyCategory = AUTO_BUY_TABS[index];
            float var6 = values[index];
            boolean var8 = this.autoBuyCategory.equals(autoBuyCategory);
            this.ui.box(var1, 76.0F, var6, 34.0F, 11.0F, var8 ? this.ui.accent(0.18F) : 184549375, var8 ? this.ui.accent(0.4F) : 352321535);
            this.ui.item(stacks[index], var1 + 8.0F, 84.0F, 18.0F);
            this.ui.text(
                autoBuyCategory.equals("Зелья") ? "Донат зелья" : autoBuyCategory, 
                var1 + 34.0F, 
                93.0F, 
                12.0F, 
                500, 
                var8 ? this.ui.accent : -1);
            this.ui.action(var1, 76.0F, var6, 34.0F, () -> this.chooseAutoBuyCategory(autoBuyCategory));
            var1 += var6 + 8.0F;
        }
        boolean var9 = Arrays.asList(AUTO_BUY_MORE).contains(this.autoBuyCategory);
        this.ui.box(
            var1, 
            76.0F, 
            81.0F, 
            34.0F, 
            11.0F, 
            !this.autoBuyMore && 
            !var9 ? 184549375 : this.ui.accent(0.18F), 
            !this.autoBuyMore && 
            !var9 ? 352321535 : this.ui.accent(0.4F));
        this.ui.center("Ещё", var1, 93.0F, 81.0F, 13.0F, 500, !this.autoBuyMore && !var9 ? -1 : this.ui.accent);
        this.ui.action(var1, 76.0F, 81.0F, 34.0F, () -> this.autoBuyMore = !this.autoBuyMore);
        this.ui.icon(IconFonts.OUTLINE_FONT, "1", 868.0F, 85.0F, 16.0F, 16.0F, 1946157055);
        this.ui.action(862.0F, 76.0F, 30.0F, 34.0F, () -> this.edit("autoBuySearch", () -> this.autoBuyQuery, autoBuyQuery -> {
            this.autoBuyQuery = autoBuyQuery;
            this.targetScroll[1] = 0.0F;
        }));
        if (!this.autoBuyQuery.isEmpty() || "autoBuySearch".equals(this.inputOwner)) {
            this.ui.box(822.0F, 76.0F, 75.0F, 34.0F, 10.0F, 855638016, this.ui.accent(0.35F));
            this.ui.label(this.autoBuyQuery.isEmpty() ? "Поиск" : this.autoBuyQuery, 831.0F, 93.0F, 12.0F, 400, -1, 58.0F);
            this.ui.action(822.0F, 76.0F, 75.0F, 34.0F, () -> this.edit("autoBuySearch", () -> this.autoBuyQuery, autoBuyQuery2 -> {
                this.autoBuyQuery = autoBuyQuery2;
                this.targetScroll[1] = 0.0F;
            }));
        }
        boolean var10 = this.autoBuyCategory.equals("История покупок");
        this.ui.box(
            899.0F, 
            76.0F, 
            138.0F, 
            34.0F, 
            11.0F, 
            var10 ? this.ui.accent(0.18F) : 184549375, 
            var10 ? this.ui.accent(0.4F) : 352321535);
        this.ui.center("История покупок", 899.0F, 93.0F, 138.0F, 12.0F, 500, var10 ? this.ui.accent : -1);
        this.ui.action(899.0F, 76.0F, 138.0F, 34.0F, () -> this.chooseAutoBuyCategory("История покупок"));
    }

    private void languageOption(Language language, String var2, float var3, float var4) {
        boolean var5 = Language.current() == language;
        float var6 = this.ui.anim(language, "csLanguage", var5 ? 1.0F : 0.0F);
        float var7 = this.ui.hover("csLanguage:" + var2, var3, var4, 80.0F, 42.0F);
        this.ui.box(
            var3, 
            var4, 
            80.0F, 
            42.0F, 
            10.0F, 
            Colors.lerp(16777215, this.ui.accent(0.25F), Math.max(var6, var7 * 0.45F)), 
            var5 ? this.ui.accent(0.55F) : 0);
        this.ui.center(var2, var3, var4 + 21.0F, 80.0F, 14.0F, 600, Colors.lerp(1946157055, -1, Math.max(var6, var7)));
        this.ui.action(var3, var4, 80.0F, 42.0F, () -> {
            if (Language.current() != language) {
                Language.set(language);
                Language.save();
            }
        });
    }

    private void modules() {
        // Daamky's module browser: compact three-column cards inspired by the
        // reference layouts, while retaining the existing Module/Setting API.
        List<Module> modules = this.features();
        this.ui.box(190.0F, 12.0F, 863.0F, 644.0F, 18.0F, 150994943, 0);

        this.ui.text("Daamky modules", 214.0F, 39.0F, 20.0F, 600, -1);
        this.ui.text(modules.size() + " modules", 214.0F, 57.0F, 11.0F, 400, 1644167167);

        float searchFocus = this.ui.anim("search", "focus", this.inputOwner == this ? 1.0F : 0.0F);
        this.ui.box(430.0F, 22.0F, 410.0F, 34.0F, 10.0F, 855638016, this.ui.accent(0.55F * searchFocus));
        this.ui.icon(IconFonts.OUTLINE_FONT, "1", 443.0F, 31.5F, 15.0F, 15.0F, 1946157055);
        this.ui.label(this.query.isEmpty() ? "Search modules" : this.query + (this.inputOwner == this ? "|" : ""),
            466.0F, 39.0F, 13.0F, 400, this.query.isEmpty() ? 1728053247 : -1, 330.0F);
        this.ui.action(430.0F, 22.0F, 410.0F, 34.0F, () -> this.edit(this, () -> this.query, query -> {
            this.query = query;
            this.targetScroll[0] = 0.0F;
        }));
        this.ui.box(858.0F, 22.0F, 42.0F, 34.0F, 10.0F, 855638016, 0);
        this.ui.center("All", 858.0F, 39.0F, 42.0F, 12.0F, 500, -1);
        this.ui.action(858.0F, 22.0F, 42.0F, 34.0F, () -> {
            this.query = "";
            this.targetScroll[0] = 0.0F;
        });

        int columns = 3;
        float left = 210.0F;
        float gap = 10.0F;
        float cardWidth = 270.0F;
        float cardHeight = 48.0F;
        float rowGap = 9.0F;
        int rows = (modules.size() + columns - 1) / columns;
        float viewportHeight = 574.0F;
        this.maximum[0] = Math.max(0.0F, rows * (cardHeight + rowGap) - rowGap - viewportHeight);
        this.targetScroll[0] = Math.clamp(this.targetScroll[0], 0.0F, this.maximum[0]);
        this.ui.clip(204.0F, 70.0F, 836.0F, viewportHeight);
        for (int index = 0; index < modules.size(); index++) {
            Module module = modules.get(index);
            int column = index % columns;
            int row = index / columns;
            float x = left + column * (cardWidth + gap);
            float y = 76.0F + row * (cardHeight + rowGap) - this.scroll[0];
            if (y + cardHeight < 70.0F || y > 644.0F) continue;

            float reveal = ClickGuiAnimation.revealProgress(this.pageTime, Math.min(index, 12), 0.012F, 0.28F);
            float drawY = y + (1.0F - reveal) * 8.0F;
            float oldAlpha = this.ui.alpha;
            this.ui.alpha *= reveal;
            float selectedProgress = this.ui.anim(module, "selected", this.selected == module ? 1.0F : 0.0F);
            float hover = this.ui.hover(module, x, drawY, cardWidth, cardHeight);
            float enabled = this.ui.anim(module, "enabled", module.isEnabled() ? 1.0F : 0.0F);
            this.ui.box(x, drawY, cardWidth, cardHeight, 11.0F,
                Colors.lerp(0x17191E, this.ui.accent(0.15F), Math.max(selectedProgress, hover * 0.45F)),
                selectedProgress > 0.01F ? this.ui.accent(0.55F * selectedProgress) : 0);
            this.ui.circle(x + 15.0F, drawY + 24.0F, 4.0F, Colors.lerp(0xFF626A73, this.ui.accent, enabled));
            this.ui.label(module.getName(), x + 27.0F, drawY + 20.0F, 13.0F, 500,
                Colors.lerp(0xFF9AA0A8, -1, enabled), cardWidth - 86.0F);
            if (module.supportsBinds() && module.getBind().isBound()) {
                String bindText = Translations.bindCombination(module.getBind().getDisplayValue());
                this.ui.box(x + cardWidth - 79.0F, drawY + 14.0F, 43.0F, 20.0F, 6.0F, 0x30363D, 0);
                this.ui.center(bindText, x + cardWidth - 79.0F, drawY + 24.0F, 43.0F, 10.0F, 500, 1946157055);
            }
            this.ui.hit(x, drawY, cardWidth - 42.0F, cardHeight, button -> {
                if (button == 1 || button == 3) this.selectFeature(module);
                else if (button == 2 && module.supportsBinds()) this.bind(module, module::setBind);
            });
            if (module.isToggleable()) {
                this.ui.toggle(module, module.isEnabled(), x + cardWidth - 36.0F, drawY + 15.0F,
                    27.0F, 17.0F, module::toggle);
            }
            this.ui.alpha = oldAlpha;
        }
        this.ui.unclip();
        this.scrollbar(1046.0F, 76.0F, viewportHeight, 0);
        if (this.selected != null) {
            try (Scope scope = this.ui.reveal(this.inspectorProgress, 10.0F)) {
                this.inspector();
            }
        }
    }

    @Override
    public void release() {
        if (this.themeDrag != 0 && this.themeColor != null) {
            AccentColors.setAccentColor(this.themeColor.rgb());
        }
        this.input = null;
        this.inputSetter = null;
        this.inputOwner = null;
        this.capture = null;
        this.captureOwner = null;
        this.dragging = null;
        this.autoBuyDelayDrag = this.autoBuyPercentDrag = this.autoBuyDurabilityDrag = false;
        this.scrollDrag = -1;
        this.themeDrag = 0;
        this.picker.close();
        this.ui.clearInteractions();
        this.ui.clearItems();
        this.syncTextInput();
    }

    private void selectFeature(Module selected) {
        if (this.selected != selected) {
            this.release();
            this.selected = selected;
            this.targetScroll[1] = this.scroll[1] = 0.0F;
            this.inspectorProgress = 0.12F;
        }
    }

    private void requestAutoBuyContent(Runnable autoBuyPending) {
        if (this.autoBuyPending == null) {
            this.commitAutoBuyPrice();
            this.autoBuyDelayDrag = this.autoBuyPercentDrag = this.autoBuyDurabilityDrag = false;
            this.autoBuyMore = false;
            this.autoBuyPending = autoBuyPending;
        }
    }

    private void rail() {
        if (this.page >= CATEGORIES.length) {

        this.ui.box(12.0F, 12.0F, 64.0F, 644.0F, 18.0F, 184549375, 0);
        this.ui.logo(31.0F, 26.0F, 26.0F, 22.5789F);
        float var1 = this.page == PROFILE ? 605.0F : (this.page == CONFIGS ? 558.0F : 74.57895F + 50 * this.page);
        float var2 = this.ui.anim("rail", "position", var1);
        this.ui.box(22.0F, var2, 44.0F, 44.0F, 13.0F, this.ui.accent(0.22F), this.ui.accent(0.35F));
        for (int index = 0; index <= CONFIGS; index++) {
            int page = index;
            float var5 = index == CONFIGS ? 558.0F : 74.57895F + 50 * index;
            float var6 = this.ui.anim("rail:" + index, "selected", this.page == index ? 1.0F : 0.0F);
            float var7 = this.ui.hover("rail:" + index, 22.0F, var5, 44.0F, 44.0F);
            this.ui.box(22.0F, var5, 44.0F, 44.0F, 13.0F, Colors.multiplyAlpha(-1, 0.055F * var7), 0);
            String var8 = index < CATEGORIES.length ? CATEGORIES[index].icon : (index == AUTO_BUY ? "c" : (index == COSMETICS ? null : "w"));
            float var9 = 18.0F + 2.0F * var7;
            if (index == COSMETICS) {
                this.ui.imageTint(
                    "cosmetic-hat-mask.svg", 
                    44.0F - var9 / 2.0F, 
                    var5 + 22.0F - var9 / 2.0F, 
                    var9, 
                    var9, 
                    Colors.lerp(-2130706433, this.ui.accent, var6));
            } else {
                this.ui.icon(
                    IconFonts.FILLED_FONT, 
                    var8, 
                    44.0F - var9 / 2.0F, 
                    var5 + 22.0F - var9 / 2.0F, 
                    var9, 
                    var9, 
                    Colors.lerp(-2130706433, this.ui.accent, var6));
            }
            this.ui.action(22.0F, var5, 44.0F, 44.0F, () -> this.switchPage(page));
        }
        this.ui.avatar(25.0F, 608.0F, 38.0F, 12.0F);
        this.ui.action(22.0F, 605.0F, 44.0F, 44.0F, () -> this.switchPage(PROFILE));
    
            return;
        }

        // Text navigation keeps categories discoverable instead of icon-only.
        this.ui.box(12.0F, 12.0F, 166.0F, 644.0F, 17.0F, 184549375, 0);
        this.ui.logo(28.0F, 25.0F, 24.0F, 20.8F);
        this.ui.text("Daamky", 60.0F, 39.0F, 15.0F, 600, -1);
        this.ui.text("CLIENT", 27.0F, 77.0F, 10.0F, 600, 0xFF777D86);
        for (int index = 0; index < CATEGORIES.length; index++) {
            final int page = index;
            float y = 91.0F + index * 43.0F;
            float active = this.ui.anim("nav:" + index, "selected", this.page == index ? 1.0F : 0.0F);
            float hover = this.ui.hover("nav:" + index, 22.0F, y, 146.0F, 36.0F);
            this.ui.box(22.0F, y, 146.0F, 36.0F, 9.0F,
                Colors.lerp(0x00000000, this.ui.accent(0.20F), Math.max(active, hover * 0.35F)),
                active > 0.01F ? this.ui.accent(0.35F * active) : 0);
            this.ui.icon(IconFonts.FILLED_FONT, CATEGORIES[index].icon, 34.0F, y + 10.0F, 16.0F, 16.0F,
                Colors.lerp(0xFF9298A1, this.ui.accent, active));
            this.ui.label(CATEGORIES[index].title, 59.0F, y + 22.0F, 13.0F, active > 0.5F ? 600 : 400,
                Colors.lerp(0xFFB3B7BE, -1, active), 96.0F);
            this.ui.action(22.0F, y, 146.0F, 36.0F, () -> this.switchPage(page));
        }
        this.ui.text("WORKSPACE", 27.0F, 390.0F, 10.0F, 600, 0xFF777D86);
        int[] pages = { AUTO_BUY, COSMETICS, CONFIGS, PROFILE };
        String[] labels = { "Auto Buy", "Cosmetics", "Configs", "Profile" };
        String[] icons = { "c", null, "w", "i" };
        for (int index = 0; index < pages.length; index++) {
            final int page = pages[index];
            float y = 405.0F + index * 42.0F;
            float active = this.ui.anim("workspace:" + page, "selected", this.page == page ? 1.0F : 0.0F);
            this.ui.box(22.0F, y, 146.0F, 35.0F, 9.0F,
                Colors.lerp(0x00000000, this.ui.accent(0.20F), active), 0);
            if (icons[index] != null) this.ui.icon(IconFonts.FILLED_FONT, icons[index], 34.0F, y + 10.0F, 15.0F, 15.0F,
                Colors.lerp(0xFF9298A1, this.ui.accent, active));
            else this.ui.imageTint("cosmetic-hat-mask.svg", 34.0F, y + 10.0F, 15.0F, 15.0F,
                Colors.lerp(0xFF9298A1, this.ui.accent, active));
            this.ui.label(labels[index], 59.0F, y + 22.0F, 13.0F, 400, Colors.lerp(0xFFB3B7BE, -1, active), 96.0F);
            this.ui.action(22.0F, y, 146.0F, 35.0F, () -> this.switchPage(page));
        }
        this.ui.avatar(27.0F, 606.0F, 34.0F, 12.0F);
    
    }
    private void setAutoBuyParser(boolean parserEnabled) {
        AutoBuyConfig.cfg().setParserEnabled(parserEnabled);
        if (parserEnabled) {
            AutoBuyController.INSTANCE.parser.start();
        } else {
            AutoBuyController.INSTANCE.parser.stop();
        }
    }

    private void notifyUser(String notice) {
        this.notice = notice;
        this.noticeUntil = System.nanoTime() + 4000000000L;
    }

    private void edit(Object inputOwner, Supplier<String> input, Consumer<String> inputSetter) {
        this.capture = null;
        this.captureOwner = null;
        this.inputOwner = inputOwner;
        this.input = input;
        this.inputSetter = inputSetter;
        this.selectAll = true;
    }

    @Override
    public void key(int var1, int var2) {
        this.key(new KeyEvent(var1, var1, var2));
    }

    @Override
    public void syncTextInput() {
        boolean nativeFocus = ClickGuiManager.isOpen() && (this.input != null || this.picker.isOpen());
        if (nativeFocus != this.nativeFocus) {
            this.nativeFocus = nativeFocus;
            mc().onTextInputFocusChange(this, nativeFocus);
        }
    }

    private void autoBuyPercentRow(int var1, float var2, float var3, float var4, String var5, String var6, int var7, boolean var8) {
        try (Scope scope = this.ui.reveal(this.autoBuyRow(var1), 10.0F)) {
            this.autoBuySettingRow(var2, var3, var4, var5, var6);
            float var10 = Math.clamp((var7 - 1) / 99.0F, 0.0F, 1.0F);
            this.ui.box(832.0F, var3 + 29.0F, 189.0F, 4.0F, 2.0F, 654311423, 0);
            this.ui.box(832.0F, var3 + 29.0F, 189.0F * var10, 4.0F, 2.0F, this.ui.accent, 0);
            this.ui.circle(832.0F + 189.0F * var10, var3 + 31.0F, 12.0F, -1);
            this.ui.action(824.0F, var3 + 12.0F, 205.0F, 40.0F, () -> {
                if (var8) {
                    this.autoBuyDurabilityDrag = true;
                    this.updateAutoBuyDurability();
                } else {
                    this.autoBuyPercentDrag = true;
                    this.updateAutoBuyPercent();
                }
            });
        }
    }

    @Override
    public void render() {
        long lastFrame = System.nanoTime();
        this.delta = this.lastFrame == 0L ? 0.016666668F : Math.min(0.1F, (float) (lastFrame - this.lastFrame) / 1.0E9F);
        this.lastFrame = lastFrame;
        this.visibility = ClickGuiAnimation.approach(this.visibility, ClickGuiManager.isOpen() ? 1.0F : 0.0F, this.delta, 16.0F);
        if (this.visibility == 0.0F) {
            this.ui.clearItems();
        } else {
            float var3 = 1065.0F;
            float var4 = 668.0F;
            this.ui.begin(var3, var4, this.visibility, this.delta);
            this.section = ClickGuiAnimation.approach(this.section, 1.0F, this.delta, 18.0F);
            this.pageTime = this.pageTime + this.delta;
            this.inspectorProgress = ClickGuiAnimation.approach(this.inspectorProgress, 1.0F, this.delta, 16.0F);
            if (this.page == AUTO_BUY) {
                this.advanceAutoBuyContent();
            }
            this.ui.activeEditor = this.inputOwner;
            if (this.dragging != null) {
                if (!this.dragging.isVisible()) {
                    this.dragging = null;
                } else {
                    this.updateSlider();
                }
            }
            if (this.autoBuyDelayDrag) {
                this.updateAutoBuyDelay();
            }
            if (this.autoBuyPercentDrag) {
                this.updateAutoBuyPercent();
            }
            if (this.autoBuyDurabilityDrag) {
                this.updateAutoBuyDurability();
            }
            if (this.themeDrag != 0) {
                this.updateTheme();
                this.ui.accent = this.themeColor.rgb();
            }
            if (this.scrollDrag >= 0) {
                this.updateScrollDrag();
            }
            for (int index = 0; index < 2; index++) {
                this.scroll[index] = ClickGuiAnimation.approach(this.scroll[index], this.targetScroll[index], this.delta, 18.0F);
            }
            this.ui.panel(var3, var4);
            this.rail();
            try (Scope scope = this.ui.reveal(this.section, 14.0F)) {
                if (this.page == CONFIGS) {
                    this.configs();
                } else if (this.page == PROFILE) {
                    this.profile();
                } else if (this.page == AUTO_BUY) {
                    this.autoBuy();
                } else if (this.page == COSMETICS) {
                    this.cosmetics.render(this.ui, () -> this.edit(this.cosmetics, this.cosmetics::query, this.cosmetics::setQuery), this.inputOwner == this.cosmetics);
                } else {
                    this.modules();
                }
            }
            this.ui.finishItems();
            if (this.picker.isOpen()) {
                this.picker.render(
                    this.ui.scale, 
                    this.ui.accent, 
                    this.delta, 
                    this.ui.mx + this.ui.originX / this.ui.scale, 
                    this.ui.my + this.ui.originY / this.ui.scale);
            }
            this.noticeProgress = ClickGuiAnimation.approach(this.noticeProgress, System.nanoTime() < this.noticeUntil ? 1.0F : 0.0F, this.delta, 18.0F);
            if (this.noticeProgress > 0.0F) {
                try (Scope scope2 = this.ui.reveal(this.noticeProgress, 12.0F)) {
                    float var6 = Math.min(var3 - 60.0F, ClickGuiCanvas.measure(this.notice, 13.0F, 500) + 28.0F);
                    this.ui.box((var3 - var6) / 2.0F, var4 - 48.0F, var6, 30.0F, 10.0F, -266067928, 822083583);
                    this.ui.center(this.notice, (var3 - var6) / 2.0F, var4 - 33.0F, var6, 13.0F, 500, -1);
                }
            }
            this.syncTextInput();
        }
    }

    private float setting(Setting<?> setting, float var2, float var3, float var4) {
        if (setting instanceof ButtonSetting buttonSetting && buttonSetting.isFullWidth()) {
            this.ui.button(
                buttonSetting, 
                Translations.ui(buttonSetting.getButtonLabel()), 
                var2 + 12.0F, 
                var3 + 8.0F, 
                var4 - 24.0F, 
                34.0F, 
                false, 
                buttonSetting::press);
            return this.rowHeight(setting);
        } else {
            String var17 = Translations.setting(this.selected.getName(), setting.getName());
            if (setting instanceof ModeSetting modeSetting) {
                return this.options(setting, var17, modeSetting.getModes(), var2, var3, var4);
            } else if (setting instanceof MultiSelectSetting multiSelectSetting) {
                return this.options(setting, var17, multiSelectSetting.getVisibleOptions(), var2, var3, var4);
            } else if (setting instanceof NumberSetting dragging) {
                this.ui.label(var17, var2 + 16.0F, var3 + 23.0F, 14.0F, 500, -1, var4 - 150.0F);
                String var21 = Translations.numberValue(dragging);
                float var22 = ClickGuiCanvas.measure(var21, 12.0F, 600) + 16.0F;
                this.ui.box(var2 + var4 - var22 - 16.0F, var3 + 12.0F, var22, 21.0F, 7.0F, 855638016, 0);
                this.ui.center(var21, var2 + var4 - var22 - 16.0F, var3 + 22.5F, var22, 12.0F, 600, this.ui.accent);
                float var23 = this.dragging == dragging ? (float) dragging.getProgress() : this.ui.anim(dragging, "value", (float) dragging.getProgress());
                this.ui.box(var2 + 16.0F, var3 + 44.0F, var4 - 32.0F, 6.0F, 3.0F, 452984831, 0);
                this.ui.box(var2 + 16.0F, var3 + 44.0F, (var4 - 32.0F) * var23, 6.0F, 3.0F, this.ui.accent, 0);
                float var24 = this.ui.anim(dragging, "knob", this.dragging == dragging ? 16.0F : 14.0F);
                this.ui.circle(var2 + 16.0F + (var4 - 32.0F) * var23, var3 + 47.0F, var24, this.ui.accent);
                this.ui.circle(var2 + 16.0F + (var4 - 32.0F) * var23, var3 + 47.0F, 8.0F, -1);
                this.ui.hit(var2 + 10.0F, var3 + 34.0F, var4 - 20.0F, 30.0F, var4x -> {
                    if (var4x == 1) {
                        this.dragging = dragging;
                        this.dragX = var2 + 16.0F;
                        this.dragW = var4 - 32.0F;
                        this.updateSlider();
                    } else if (var4x == 3) {
                        dragging.reset();
                    }
                });
                return 66.0F;
            } else {
                float var6 = this.rowHeight(setting);
                String var7 = this.settingHint(setting);
                float var8 = this.ui.hover(setting, var2, var3, var4, var6);
                this.ui.box(var2 + 4.0F, var3 + 3.0F, var4 - 8.0F, var6 - 6.0F, 8.0F, Colors.multiplyAlpha(-1, 0.025F * var8), 0);
                float var9 = var4 - 16.0F;
                if (setting instanceof ButtonSetting) {
                    var9 = var4 - 146.0F;
                } else if (setting instanceof BindSetting || setting instanceof MouseBindSetting) {
                    var9 = var4 - 126.0F;
                } else if (setting instanceof ColorSetting) {
                    var9 = var4 - 133.0F;
                } else if (setting instanceof BooleanSetting) {
                    var9 = var4 - 54.0F;
                }
                float var10 = Math.max(0.0F, var9 - 16.0F - 12.0F);
                this.ui.label(var17, var2 + 16.0F, var3 + (var7.isEmpty() ? 25 : 22), 14.0F, 500, -1, var10);
                if (!var7.isEmpty()) {
                    this.ui.label(var7, var2 + 16.0F, var3 + 40.0F, 12.0F, 400, 1644167167, var10);
                }
                if (setting instanceof BooleanSetting booleanSetting) {
                    this.ui.toggle(
                        booleanSetting, 
                        booleanSetting.getValue(), 
                        var2 + var4 - 48.0F, 
                        var3 + (var6 - 18.0F) / 2.0F, 
                        32.0F, 
                        18.0F, 
                        () -> booleanSetting.setValue(!booleanSetting.getValue()));
                } else if (setting instanceof ColorSetting colorSetting) {
                    this.ui.box(var2 + var4 - 133.0F, var3 + 13.0F, 117.0F, 24.0F, 7.0F, 855638016, 0);
                    this.ui.box(var2 + var4 - 125.0F, var3 + 18.0F, 14.0F, 14.0F, 3.0F, colorSetting.getValue(), 0);
                    this.ui.text(
                        String.format("#%06X", colorSetting.getValue() & 16777215), 
                        var2 + var4 - 104.0F, 
                        var3 + 25.0F, 
                        12.0F, 
                        500, 
                        -1);
                    this.ui.action(
                        var2, 
                        var3, 
                        var4, 
                        var6, 
                        () -> this.picker.open(
                        colorSetting, 
                        var2 + this.ui.originX / this.ui.scale, 
                        var3 + this.ui.originY / this.ui.scale, 
                        mc()
                        .getWindow()
                        .getGuiScaledWidth() / this.ui.scale, 
                        mc()
                        .getWindow()
                        .getGuiScaledHeight() / this.ui.scale));
                } else if (setting instanceof StringSetting stringSetting) {
                    this.ui.box(
                        var2 + 16.0F, 
                        var3 + 39.0F, 
                        var4 - 32.0F, 
                        26.0F, 
                        8.0F, 
                        855638016, 
                        this.inputOwner == stringSetting ? this.ui.accent(0.5F) : 0);
                    this.ui.label(
                        stringSetting.isSecret() ? "•".repeat(stringSetting.getValue()
                        .length()) : stringSetting.getValue() + (this.inputOwner == stringSetting ? "|" : ""), 
                        var2 + 24.0F, 
                        var3 + 52.0F, 
                        13.0F, 
                        400, 
                        -1, 
                        var4 - 50.0F);
                    this.ui.action(
                        var2 + 16.0F, 
                        var3 + 39.0F, 
                        var4 - 32.0F, 
                        26.0F, 
                        () -> this.edit(stringSetting, stringSetting::getValue, stringSetting::setValue));
                } else if (setting instanceof BindSetting bindSetting) {
                    this.ui.button(
                        bindSetting, 
                        this.captureOwner == bindSetting ? "..." : (bindSetting.isBound() ? Translations.bindCombination(bindSetting.getDisplayValue()) : "Нет"), 
                        var2 + var4 - 126.0F, 
                        var3 + 10.0F, 
                        110.0F, 
                        30.0F, 
                        false, 
                        () -> this.bind(bindSetting, bindSetting::setSingle));
                } else if (setting instanceof MouseBindSetting mouseBindSetting) {
                    this.ui.button(
                        mouseBindSetting, 
                        this.captureOwner == mouseBindSetting ? "..." : (mouseBindSetting.isBound() ? Translations.bind(mouseBindSetting.getDisplayValue()) : "Нет"), 
                        var2 + var4 - 126.0F, 
                        var3 + 10.0F, 
                        110.0F, 
                        30.0F, 
                        false, 
                        () -> this.bind(mouseBindSetting, mouseBindSetting::setValue));
                } else if (setting instanceof ButtonSetting buttonSetting2) {
                    this.ui.button(
                        buttonSetting2, 
                        Translations.ui(buttonSetting2.getButtonLabel()), 
                        var2 + var4 - 146.0F, 
                        var3 + 10.0F, 
                        130.0F, 
                        30.0F, 
                        false, 
                        buttonSetting2::press);
                }
                return var6;
            }
        }
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    @Override
    public void scroll(double var1) {
        if (!this.picker.isOpen() && this.dragging == null && this.themeDrag == 0 && this.scrollDrag < 0) {
            this.ui.pointer();
            byte index;
            if (this.page < CATEGORIES.length && this.ui.over(88.0F, 98.0F, 356.0F, 558.0F)) {
                index = 0;
            } else {
                if (this.page == COSMETICS && this.ui.over(300.0F, 12.0F, 491.0F, 644.0F)) {
                    this.cosmetics.scroll(this.ui, var1);
                    return;
                }
                if ((this.page >= CATEGORIES.length || 
                    !this.ui.over(456.0F, 109.0F, 597.0F, 482.0F)) && 
                    (this.page != CONFIGS || 
                    !this.ui.over(104.0F, 164.0F, 949.0F, 480.0F)) && 
                    (this.page != AUTO_BUY || 
                    !this.ui.over(104.0F, this.autoBuySettings ? 76.0F : (this.autoBuyCategory.equals("История покупок") ? 164.0F : 124.0F), 933.0F, this.autoBuySettings ? 564.0F : (this.autoBuyCategory.equals("История покупок") ? 476.0F : 516.0F)))) {
                    return;
                }
                index = 1;
            }
            this.targetScroll[index] = Math.clamp(this.targetScroll[index] - (float) var1 * 40.0F, 0.0F, this.maximum[index]);
        }
    }

    private List<Module> features() {
        this.featureIndex.refresh(ModuleManager.INSTANCE.getFeatures(), this.query.isBlank() ? "" : this.query.toLowerCase(Locale.ROOT), Language.current());
        return this.featureIndex.group(CATEGORIES[this.page].category.ordinal());
    }

    private void advanceAutoBuyContent() {
        if (this.autoBuyPending == null && !this.autoBuyDisplayQuery.equals(this.autoBuyQuery)) {
            this.autoBuyPending = () -> {
                this.autoBuyDisplayQuery = this.autoBuyQuery;
                this.targetScroll[1] = this.scroll[1] = 0.0F;
            };
        }
        if (this.autoBuyPending != null) {
            this.autoBuyContent = Math.max(0.0F, this.autoBuyContent - this.delta / 0.1F);
            if (this.autoBuyContent == 0.0F) {
                this.autoBuyPending.run();
                this.autoBuyPending = null;
                this.autoBuyAge = 0.0F;
            }
        } else {
            this.autoBuyContent = Math.min(1.0F, this.autoBuyContent + this.delta / 0.22F);
            this.autoBuyAge = this.autoBuyAge + this.delta;
        }
    }

    private void updateSlider() {
        this.dragging.setValue(this.dragging.getMin() + Math.clamp((this.ui.mx - this.dragX) / this.dragW, 0.0F, 1.0F) * (this.dragging.getMax() - this.dragging.getMin()));
    }

    private void autoBuyHistory(AutoBuyConfig autoBuyConfig) {
        int var2 = autoBuyConfig.history == null ? 0 : autoBuyConfig.history.size();
        if (var2 > 0) {
            this.ui.button("Очистить", 937.0F, 123.0F, 100.0F, 30.0F, false, autoBuyConfig::clearHistory);
        }
        this.maximum[1] = Math.max(0, var2 * 64 - 8 - 476);
        this.targetScroll[1] = Math.clamp(this.targetScroll[1], 0.0F, this.maximum[1]);
        if (this.maximum[1] > 0.0F) {
            this.ui.clip(104.0F, 164.0F, 933.0F, 476.0F);
        }
        if (var2 == 0) {
            this.ui.text("История покупок пуста", 104.0F, 190.0F, 14.0F, 400, 1946157055);
        }
        for (int index = 0; index < var2; index++) {
            PurchaseHistoryEntry purchaseHistoryEntry = autoBuyConfig.history.get(index);
            float var5 = 164 + index * 64 - this.scroll[1];
            if (!(var5 + 56.0F < 164.0F) && !(var5 > 640.0F)) {
                float var6 = this.autoBuyRow(index);
                float alpha = this.ui.alpha;
                this.ui.alpha *= var6;
                var5 += 10.0F * (1.0F - var6);
                this.ui.box(104.0F, var5, 933.0F, 56.0F, 10.0F, 268435455, purchaseHistoryEntry.success ? 352321535 : 1627346261);
                this.ui.box(112.0F, var5 + 8.0F, 40.0F, 40.0F, 8.0F, 570425344, 0);
                this.ui.item(purchaseHistoryEntry.getStack(), 116.0F, var5 + 12.0F, 32.0F);
                String var8 = purchaseHistoryEntry.label != null && 
                    !purchaseHistoryEntry.label.isBlank() ? purchaseHistoryEntry.label : purchaseHistoryEntry.itemId;
                this.ui.label(
                    (purchaseHistoryEntry.success ? "" : "[Ошибка] ") + (var8 == null ? "Предмет" : AuctionText.displayText(var8)), 
                    162.0F, 
                    var5 + 20.0F, 
                    13.0F, 
                    500, 
                    purchaseHistoryEntry.success ? -1 : -39322, 
                    650.0F);
                String var9 = AuctionText.displayText(purchaseHistoryEntry.seller);
                String var10 = "Продавец: " + var9 + "  |  " + Instant.ofEpochMilli(purchaseHistoryEntry.time)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm:ss"));
                this.ui.label(var10, 162.0F, var5 + 40.0F, 11.0F, 400, 1946157055, 650.0F);
                String var11 = AutoBuyConfig.formatPrice(purchaseHistoryEntry.totalPrice);
                this.ui.text(
                    var11, 
                    1021.0F - ClickGuiCanvas.measure(var11, 13.0F, 500), 
                    var5 + 28.0F, 
                    13.0F, 
                    500, 
                    purchaseHistoryEntry.success ? -11141291 : 1946157055);
                this.ui.alpha = alpha;
            }
        }
        if (this.maximum[1] > 0.0F) {
            this.ui.unclip();
            this.scrollbar(1046.0F, 164.0F, 476.0F, 1);
        }
    }

    private void switchPage(int page) {
        if (page != this.page) {
            this.commitAutoBuyPrice();
            this.release();
            this.page = page;
            this.section = 0.15F;
            this.pageTime = 0.0F;
            this.inspectorProgress = 0.15F;
            Arrays.fill(this.scroll, 0.0F);
            Arrays.fill(this.targetScroll, 0.0F);
            this.query = "";
            this.deletePending = "";
            this.autoBuyMore = false;
            this.autoBuyPending = null;
            this.autoBuyContent = page == AUTO_BUY ? 0.0F : 1.0F;
            this.autoBuyAge = 0.0F;
            if (this.page < CATEGORIES.length) {
                var modules = this.features();
                this.selected = modules.isEmpty() ? null : (Module) modules.getFirst();
            }
        }
    }

    private void inspector() {
        this.ui.box(456.0F, 12.0F, 597.0F, 644.0F, 18.0F, 150994943, 0);
        this.ui.box(478.0F, 34.0F, 44.0F, 44.0F, 13.0F, this.ui.accent(0.18F), 0);
        this.ui.icon(IconFonts.FILLED_FONT, CATEGORIES[this.page].icon, 490.0F, 46.0F, 20.0F, 20.0F, this.ui.accent);
        this.ui.label(this.selected.getName(), 536.0F, 45.0F, 22.0F, 600, -1, 310.0F);
        this.ui.label(Translations.featureDescription(this.selected.getDescription()), 536.0F, 69.0F, 13.0F, 400, 1946157055, 310.0F);
        this.ui.box(1002.0F, 38.0F, 29.0F, 29.0F, 8.0F, 0x30363D, 0);
        this.ui.center("×", 1002.0F, 52.5F, 29.0F, 18.0F, 500, -1);
        this.ui.action(1002.0F, 38.0F, 29.0F, 29.0F, () -> this.selected = null);
        if (this.selected.supportsBinds()) {
            String var1 = this.captureOwner == this.selected ? "..." : (this.selected.getBind()
                .isBound() ? this.selected.getBind()
                .getDisplayValue() : "Нет");
            this.ui.box(868.0F, 39.5F, 105.0F, 33.0F, 11.0F, 855638016, 0);
            this.ui.text("Бинд", 880.0F, 56.0F, 12.0F, 400, 1946157055);
            this.ui.box(917.0F, 45.5F, 50.0F, 21.0F, 7.0F, 452984831, 0);
            this.ui.center(var1, 917.0F, 56.0F, 50.0F, 12.0F, 600, -1);
            this.ui.hit(868.0F, 39.5F, 105.0F, 33.0F, var1x -> {
                if (var1x == 1) {
                    this.bind(this.selected, this.selected::setBind);
                } else if (var1x == 3) {
                    this.selected.clearBind();
                }
            });
        }
        if (this.selected.isToggleable()) {
            this.ui.toggle(this.selected, this.selected.isEnabled(), 987.0F, 44.0F, 44.0F, 24.0F, this.selected::toggle);
        }
        this.ui.box(478.0F, 94.0F, 553.0F, 1.0F, 0.0F, 318767103, 0);
        this.ui.clip(478.0F, 109.0F, 553.0F, 482.0F);
        float var5 = 109.0F - this.scroll[1];
        var settings = this.settingGroupScratch;
        settings.clear();
        for (Setting setting : this.selected.getSettings()) {
            if (!(setting instanceof ModeSetting) && !(setting instanceof MultiSelectSetting)) {
                settings.add(setting);
            } else {
                if (!settings.isEmpty()) {
                    var5 += this.settingsGroup(settings, 478.0F, var5, 553.0F);
                    settings.clear();
                }
                if (setting.isVisible()) {
                    var5 += this.setting(setting, 478.0F, var5, 553.0F) + 12.0F;
                }
            }
        }
        if (!settings.isEmpty()) {
            var5 += this.settingsGroup(settings, 478.0F, var5, 553.0F);
        }
        if (this.selected.supportsBinds()) {
            var5 += this.setting(this.selected.getBindMode(), 478.0F, var5, 553.0F) + 12.0F;
        }
        this.ui.unclip();
        this.maximum[1] = Math.max(0.0F, var5 + this.scroll[1] - 109.0F - 482.0F);
        this.targetScroll[1] = Math.clamp(this.targetScroll[1], 0.0F, this.maximum[1]);
        this.scrollbar(1046.0F, 109.0F, 482.0F, 1);
        this.ui.button("Сбросить настройки", 869.0F, 602.0F, 162.0F, 34.0F, false, () -> {
            this.selected.getSettings().forEach(Setting::reset);
            this.selected.getBindMode().reset();
        });
    }

    @Override
    public boolean visible() {
        return this.visibility > 0.0F;
    }

    private void updateAutoBuyDelay() {
        int var1 = 20 + Math.round(Math.clamp((this.ui.mx - 832.0F) / 189.0F, 0.0F, 1.0F) * 980.0F);
        AutoBuyConfig.cfg().setClickDelayMs(var1);
    }

    @Override
    public void opening() {
        this.pageTime = 0.0F;
        this.section = this.inspectorProgress = 0.0F;
        this.autoBuyPending = null;
        this.autoBuyContent = 0.0F;
        this.autoBuyAge = 0.0F;
        this.autoBuyDisplayQuery = this.autoBuyQuery;
        this.lastFrame = System.nanoTime();
        this.themeColor = new HsvColor(AccentColors.getAccent());
        if (this.selected == null || !ModuleManager.isShownInMenu(this.selected)) {
            this.selected = ModuleManager.INSTANCE.getFeature("TriggerBot");
        }
    }

    @Override
    public boolean capturingBind() {
        return this.capture != null;
    }

    private void commitAutoBuyPrice() {
        if (this.autoBuyPriceItem != null) {
            try {
                long var1 = this.autoBuyPrice.isBlank() ? 0L : Long.parseLong(this.autoBuyPrice);
                if (var1 != this.autoBuyPriceItem.getPrice()) {
                    this.autoBuyPriceItem.setPrice(var1);
                    AutoBuyConfig.save();
                }
            } catch (NumberFormatException failure) {
            }
            this.autoBuyPriceItem = null;
            this.autoBuyPrice = "";
        }
    }

    private static float autoBuyEase(float var0) {
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    private void bind(Object captureOwner, IntConsumer capture) {
        this.input = null;
        this.inputOwner = null;
        this.captureOwner = captureOwner;
        this.capture = capture;
    }

    @Override
    public boolean searchFocused() {
        return this.input != null || this.picker.isOpen();
    }

    @Override
    public void mouse(int var1, int var2) {
        this.ui.pointer();
        if (var2 == 0 && var1 == 1) {
            this.ui.releasePointer();
        }
        if (this.picker.isOpen()) {
            this.picker.mouse(var1, var2, this.ui.mx + this.ui.originX / this.ui.scale, this.ui.my + this.ui.originY / this.ui.scale);
            this.syncTextInput();
        } else if (var2 == 0) {
            if (var1 == 1) {
                if (this.dragging != null && this.dragging.isVisible()) {
                    this.updateSlider();
                }
                this.dragging = null;
                this.autoBuyDelayDrag = this.autoBuyPercentDrag = this.autoBuyDurabilityDrag = false;
                if (this.scrollDrag >= 0) {
                    this.updateScrollDrag();
                }
                this.scrollDrag = -1;
                if (this.themeDrag != 0) {
                    this.updateTheme();
                    AccentColors.setAccentColor(this.themeColor.rgb());
                    this.themeDrag = 0;
                }
            }
        } else if (var2 == 1 && ClickGuiManager.isOpen()) {
            if (this.capture != null) {
                this.capture.accept(BindSetting.mouse(var1));
                this.capture = null;
                this.captureOwner = null;
            } else {
                this.commitAutoBuyPrice();
                this.input = null;
                this.inputSetter = null;
                this.inputOwner = null;
                this.ui.click(var1);
                this.syncTextInput();
            }
        }
    }

    private float autoBuyRow(int var1) {
        return autoBuyEase(Math.clamp((this.autoBuyAge - Math.min(var1, 6) * 0.025F) / 0.22F, 0.0F, 1.0F));
    }
}
