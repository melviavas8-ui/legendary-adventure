package klodovka.klaifmvp.autobuy;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.animation.AuctionScreenAnimation;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.AutoBuyModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.BorderRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.screen.clickgui.ClickGuiAnimation;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

public final class AutoBuyScreen extends Screen {

    private float originX;

    private float sectionOffsetY;

    private float moreX;

    private final List<Action> actions;

    private static final Identifier LOGO = Identifier.parse("daamky:textures/hud/logo.svg");

    private static final String SETTINGS = "Настройки AutoBuy";

    private float opacity;

    private float durabilitySliderWidth;

    private float delaySliderWidth;

    private String query;

    private float maxScroll;

    private float mouseX;

    private static final Identifier CHECK_ICON = Identifier.parse("daamky:textures/gui/autobuy_check.svg");

    private final ClickGuiAnimation motion;

    private float scrollTarget;

    private float delaySliderX;

    private static final float GRID_W = 933.0F;

    private boolean searchFocused;

    private String priceBuffer;

    private static final float GRID_BOTTOM = 528.0F;

    private final ItemStack[] categoryItems;

    private String displayedQuery;

    private boolean moreOpen;

    private static final Identifier CROSS_ICON = Identifier.parse("daamky:textures/gui/autobuy_cross.svg");

    private static final Identifier SEARCH_ICON = Identifier.parse("daamky:textures/gui/autobuy_search.svg");

    private String lastCatalogCategory;

    private String category;

    private static final int FAINT = -7829368;

    private float originY;

    private float percentSliderWidth;

    private boolean draggingDurability;

    private boolean draggingDelay;

    private boolean draggingPercent;

    private final AutoBuyConfig config;

    private static final float CARD_H = 196.0F;

    private static final String[] CATEGORIES = new String[] { "Все", "Сферы", "Талисманы", "Броня", "Оружие & Инструменты", "Расходники", "Зелья", "Разное" };

    private float durabilitySliderX;

    private float mouseY;

    private static final int BORDER = 486539263;

    private static final float WINDOW_H = 572.0F;

    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm:ss");

    private static final int TEXT = -1710619;

    private int keyboardFocus;

    private long previousFrame;

    private static final float WINDOW_W = 989.0F;

    private static final float GRID_X = 28.0F;

    private static final float CARD_W = 224.25F;

    private static final String HISTORY = "История покупок";

    private boolean selectAll;

    private AuctionItemRule editingItem;

    private final List<ItemDraw> itemDraws;

    private static final float CARD_GAP = 12.0F;

    private static final int MUTED = -5592406;

    private float percentSliderX;

    private final AuctionScreenAnimation animation;

    private static final int WHITE = -1;

    private float elapsed;

    private static final float GRID_Y = 124.0F;

    private static final int PANEL = -652403941;

    private String requestedCategory;

    private float scroll;

    private float unit;

    private void settingServerCycle(int var1) {
        float var2 = 76 + var1 * 68 - this.scroll;
        if (!(var2 + 60.0F <= 76.0F) && !(var2 >= 544.0F)) {
            float opacity = this.opacity;
            float sectionOffsetY = this.sectionOffsetY;
            float var5 = this.animation.row(var1);
            this.opacity *= var5;
            this.sectionOffsetY += 10.0F * (1.0F - var5);
            float var6 = this.hover("server-setting", 28.0F, var2, 933.0F, 60.0F);
            this.rect(28.0F, var2, 933.0F, 60.0F, 14.0F, mix(268435455, 352321535, var6), 486539263);
            this.text("Сервер", 44.0F, var2 + 20.0F, 14.0F, 500, -1710619, TextAlignment.LEFT);
            this.text("Цены и названия лотов под выбранный сервер", 44.0F, var2 + 40.0F, 12.0F, 400, -5592406, TextAlignment.LEFT);
            this.rect(680.0F, var2 + 14.0F, 264.0F, 32.0F, 11.0F, 855638016, 0);
            boolean var7 = "SpookyTime".equalsIgnoreCase(this.config.server);
            boolean var8 = "FunTime".equalsIgnoreCase(this.config.server);
            boolean var9 = this.config.server == null || "HolyWorld".equalsIgnoreCase(this.config.server);
            this.rect(684.0F, var2 + 18.0F, 46.0F, 24.0F, 8.0F, var7 ? accent() : 0, 0);
            this.text("ST", 707.0F, var2 + 30.0F, 13.0F, 500, var7 ? -14082253 : -5592406, TextAlignment.CENTER);
            this.rect(734.0F, var2 + 18.0F, 92.0F, 24.0F, 8.0F, var8 ? accent() : 0, 0);
            this.text("FT  FunTime", 780.0F, var2 + 30.0F, 13.0F, 500, var8 ? -14082253 : -5592406, TextAlignment.CENTER);
            this.rect(830.0F, var2 + 18.0F, 110.0F, 24.0F, 8.0F, var9 ? accent() : 0, 0);
            this.text("HW  HolyWorld", 885.0F, var2 + 30.0F, 13.0F, 500, var9 ? -14082253 : -5592406, TextAlignment.CENTER);
            this.settingAction(680.0F, var2 + 14.0F, 52.0F, 32.0F, () -> this.setServer("SpookyTime"));
            this.settingAction(732.0F, var2 + 14.0F, 96.0F, 32.0F, () -> this.setServer("FunTime"));
            this.settingAction(828.0F, var2 + 14.0F, 116.0F, 32.0F, () -> this.setServer("HolyWorld"));
            this.opacity = opacity;
            this.sectionOffsetY = sectionOffsetY;
        }
    }

    private void notifyTextFocus() {
        if (this.minecraft != null) {
            this.minecraft.onTextInputFocusChange(this, this.searchFocused || this.editingItem != null);
        }
    }

    private static float measure(String var0, float var1, int var2) {
        String var3 = sanitizeText(var0);
        return font(var3, var2).measureWidth(var3, var1, 0.0F);
    }

    public AutoBuyScreen() {
        super(Component.literal("Daamky AutoBuy"));
        this.categoryItems = new ItemStack[CATEGORIES.length];
        this.config = AutoBuyConfig.getInstance();
        this.actions = new ArrayList<>();
        this.itemDraws = new ArrayList<>();
        this.motion = new ClickGuiAnimation();
        this.animation = new AuctionScreenAnimation();
        this.category = "Талисманы";
        this.query = "";
        this.priceBuffer = "";
        this.lastCatalogCategory = "Талисманы";
        this.requestedCategory = this.category;
        this.displayedQuery = "";
        this.moreX = 573.0F;
        this.unit = 1.0F;
        this.keyboardFocus = -1;
        this.opacity = 1.0F;
    }

    private void logo(float var1, float var2, float var3, float var4, int var5) {
        GuiRenderer.texture(this.px(var1), this.py(var2), var3 * this.unit, var4 * this.unit, LOGO).color(this.fade(var5)).draw();
    }

    private static int accent() {
        return AccentColors.getAccent();
    }

    private static String fit(String var0, float var1, int var2, float var3) {
        String var4 = sanitizeText(var0);
        if (measure(var4, var1, var2) <= var3) {
            return var4;
        } else {
            String var5 = var4;
            while (!var5.isEmpty() && measure(var5 + "...", var1, var2) > var3) {
                var5 = var5.substring(0, var5.offsetByCodePoints(var5.length(), -1));
            }
            return var5 + "...";
        }
    }

    private void updatePercent(float var1) {
        float var2 = Math.clamp((var1 - this.percentSliderX) / this.percentSliderWidth, 0.0F, 1.0F);
        int parsePercent = 1 + Math.round(var2 * 99.0F);
        if (this.config.parsePercent != parsePercent) {
            this.config.parsePercent = parsePercent;
            AutoBuyConfig.save();
        }
    }

    private void settingPercentSlider(int var1) {
        float var2 = 76 + var1 * 68 - this.scroll;
        if (!(var2 + 60.0F <= 76.0F) && !(var2 >= 544.0F)) {
            float opacity = this.opacity;
            float sectionOffsetY = this.sectionOffsetY;
            float var5 = this.animation.row(var1);
            this.opacity *= var5;
            this.sectionOffsetY += 10.0F * (1.0F - var5);
            float var6 = this.hover("percent", 28.0F, var2, 933.0F, 60.0F);
            this.rect(28.0F, var2, 933.0F, 60.0F, 10.0F, mix(268435455, 352321535, var6), 486539263);
            this.text("Процент парсера", 44.0F, var2 + 20.0F, 14.0F, 500, -1710619, TextAlignment.LEFT);
            int var7 = 100 - this.config.parsePercent;
            String var8 = var7 > 0 ? this.config.parsePercent + "% от мин. цены (дешевле на " + var7 + "%)" : "100% (по минимальной цене)";
            this.text(var8, 44.0F, var2 + 40.0F, 12.0F, 400, -5592406, TextAlignment.LEFT);
            this.percentSliderX = 752.0F;
            this.percentSliderWidth = 190.0F;
            float var9 = Math.clamp((this.config.parsePercent - 1) / 99.0F, 0.0F, 1.0F);
            var9 = this.motion.sample("percent", "value", var9, var9, 22.0F);
            float var10 = this.state("percent", "drag", this.draggingPercent, false);
            this.rect(this.percentSliderX, var2 + 28.0F, this.percentSliderWidth, 5.0F, 2.5F, 654311423, 0);
            this.rect(this.percentSliderX, var2 + 28.0F, this.percentSliderWidth * var9, 5.0F, 2.5F, accent(), 0);
            float var11 = 12.0F + 3.0F * var10;
            this.rect(
                this.percentSliderX + this.percentSliderWidth * var9 - var11 / 2.0F, 
                var2 + 30.5F - var11 / 2.0F, 
                var11, 
                var11, 
                var11 / 2.0F, 
                mix(-1, accent(), var10), 
                0);
            this.settingAction(this.percentSliderX - 8.0F, var2 + 10.0F, this.percentSliderWidth + 16.0F, 42.0F, () -> {
                this.draggingPercent = true;
                this.updatePercent(this.mouseX);
            });
            this.opacity = opacity;
            this.sectionOffsetY = sectionOffsetY;
        }
    }

    private void settingToggle(int var1, String var2, String var3, boolean var4, Runnable runnable) {
        float var6 = 76 + var1 * 68 - this.scroll;
        if (!(var6 + 60.0F <= 76.0F) && !(var6 >= 544.0F)) {
            float opacity = this.opacity;
            float sectionOffsetY = this.sectionOffsetY;
            float var9 = this.animation.row(var1);
            this.opacity *= var9;
            this.sectionOffsetY += 10.0F * (1.0F - var9);
            float var10 = this.hover(var2, 28.0F, var6, 933.0F, 60.0F);
            float var11 = this.state(var2, "toggle", var4, var4);
            this.rect(28.0F, var6, 933.0F, 60.0F, 14.0F, mix(268435455, 352321535, var10), 486539263);
            this.text(var2, 44.0F, var6 + 20.0F, 14.0F, 500, -1710619, TextAlignment.LEFT);
            this.text(var3, 44.0F, var6 + 40.0F, 12.0F, 400, -5592406, TextAlignment.LEFT);
            this.rect(907.0F, var6 + 20.0F, 36.0F, 20.0F, 10.0F, mix(1728053247, accent(), var11), 0);
            this.rect(909.0F + 16.0F * var11, var6 + 22.0F, 16.0F, 16.0F, 8.0F, mix(-1710619, -14082253, var11), 0);
            this.settingAction(28.0F, var6, 933.0F, 60.0F, runnable);
            this.opacity = opacity;
            this.sectionOffsetY = sectionOffsetY;
        }
    }

    private void rect(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
        GuiRenderer.rect(this.px(var1), this.py(var2), var3 * this.unit, var4 * this.unit)
            .radius(var5 * this.unit)
            .color(this.fade(var6))
            .border(this.unit, this.fade(var7))
            .draw();
    }

    private boolean hovered(float var1, float var2, float var3, float var4) {
        return !this.animation.closing() && 
            this.mouseX >= var1 && 
            this.mouseY >= var2 + this.sectionOffsetY && 
            this.mouseX < var1 + var3 && 
            this.mouseY < var2 + this.sectionOffsetY + var4;
    }

    private void drawCard(AuctionItemRule auctionItemRule, float var2, float var3) {
        boolean enabled = auctionItemRule.isEnabled();
        float var5 = this.hover(auctionItemRule, var2, var3, 224.25F, 196.0F);
        float var6 = this.state(auctionItemRule, "enabled", enabled, enabled);
        float var7 = this.motion.sample(
            auctionItemRule, 
            "toggle-hover", 
            this.hovered(var2 + 5.0F, var3 + 5.0F, 26.0F, 26.0F) ? 1.0F : 0.0F, 
            0.0F, 
            18.0F);
        this.rect(
            var2, 
            var3, 
            224.25F, 
            196.0F, 
            16.0F, 
            mix(184549375, 486539263, var5), 
            mix(486539263, alpha(accent(), 0.45F + 0.15F * var5), var6));
        this.rect(
            var2 + 9.0F - var7, 
            var3 + 9.0F - var7, 
            18.0F + 2.0F * var7, 
            18.0F + 2.0F * var7, 
            5.0F, 
            mix(1728053247, accent(), var6), 
            0);
        this.texture(CHECK_ICON, var2 + 12.5F, var3 + 12.5F, 11.0F, 11.0F, alpha(-1, var6));
        this.texture(CROSS_ICON, var2 + 12.5F, var3 + 12.5F, 11.0F, 11.0F, alpha(-1, 1.0F - var6));
        this.cardAction(var2 + 5.0F, var3 + 5.0F, 26.0F, 26.0F, () -> {
            auctionItemRule.setEnabled(!auctionItemRule.isEnabled());
            AutoBuyConfig.save();
        });
        float var8 = this.motion.sample(
            auctionItemRule, 
            "inspect-hover", 
            this.hovered(var2 + 224.25F - 31.0F, var3 + 5.0F, 26.0F, 26.0F) ? 1.0F : 0.0F, 
            0.0F, 
            18.0F);
        this.texture(SEARCH_ICON, var2 + 224.25F - 25.0F - var8, var3 + 12.0F - var8, 14.0F, 13.0F, mix(-3355444, -1, var8));
        this.cardAction(var2 + 224.25F - 31.0F, var3 + 5.0F, 26.0F, 26.0F, () -> {
            this.commitPrice();
            this.onClose();
            if (this.minecraft != null && this.minecraft.player != null && this.minecraft.player.connection != null) {
                String var2x = AuctionText.stripFormatting(auctionItemRule.getName()).trim();
                this.minecraft.player.connection.sendCommand("ah search " + var2x);
                if (this.minecraft.gui != null && this.minecraft.gui.hud != null && this.minecraft.gui.hud.getChat() != null) {
                    this.minecraft.gui.hud.getChat().addRecentChat("/ah search " + var2x);
                }
            }
        });
        this.rect(var2 + 11.0F, var3 + 39.0F, 202.25F, 76.0F, 12.0F, 855638016, 0);
        float var9 = 44.0F + 2.0F * var5;
        this.queueItem(auctionItemRule.getStack(), var2 + 112.125F - var9 / 2.0F, var3 + 77.0F - var9 / 2.0F, var9, true);
        float var10 = Math.min(14.0F, 2744.0F / Math.max(196.0F, measure(auctionItemRule.getName(), 14.0F, 500)));
        this.text(auctionItemRule.getName(), var2 + 112.125F, var3 + 137.0F, var10, 500, enabled ? -1 : -1710619, TextAlignment.CENTER);
        boolean var11 = this.editingItem == auctionItemRule;
        float var12 = this.state(auctionItemRule, "price-focus", var11, false);
        float var13 = this.motion.sample(
            auctionItemRule, 
            "price-hover", 
            this.hovered(var2 + 11.0F, var3 + 153.0F, 202.25F, 30.0F) ? 1.0F : 0.0F, 
            0.0F, 
            18.0F);
        this.rect(
            var2 + 11.0F, 
            var3 + 153.0F, 
            202.25F, 
            30.0F, 
            9.0F, 
            mix(855638016, 1140850688, Math.max(var12, var13)), 
            alpha(accent(), 0.65F * var12));
        this.clip(var2 + 14.0F, var3 + 154.0F, 196.25F, 28.0F);
        try {
            if (var11) {
                this.drawField(this.priceBuffer, "0", true, var2 + 112.125F, var3 + 168.0F, 194.25F, 13.0F, TextAlignment.CENTER);
            } else {
                String var14 = AutoBuyConfig.formatPrice(auctionItemRule.getPrice());
                float var15 = measure(var14, 13.0F, 600);
                float var16 = measure("до", 12.0F, 400);
                float var17 = var2 + (224.25F - var15 - var16 - 6.0F) / 2.0F;
                this.text("до", var17, var3 + 168.0F, 12.0F, 400, -7829368, TextAlignment.LEFT);
                this.text(var14, var17 + var16 + 6.0F, var3 + 168.0F, 13.0F, 600, mix(-1710619, accent(), var6), TextAlignment.LEFT);
            }
        } finally {
            GuiRenderer.popScissor();
        }
        this.cardAction(var2 + 11.0F, var3 + 153.0F, 202.25F, 30.0F, () -> this.beginPriceEdit(auctionItemRule));
    }

    private void searchIcon(float var1, float var2, float var3, int var4) {
        this.texture(SEARCH_ICON, var1, var2, 14.0F, 13.0F, var4);
    }

    public static String sanitizeText(String var0) {
        return AuctionText.displayText(var0);
    }

    private void action(float x, float var2, float w, float var4, Runnable runnable) {
        if (!this.animation.closing() && this.opacity > 0.2F) {
            this.actions.add(new Action(x, var2 + this.sectionOffsetY, w, var4, runnable));
        }
    }

    private void headerButton(float x, float var2, float w, String var4, boolean var5, Runnable runnable) {
        float var7 = this.hover(var4, x, var2, w, 34.0F);
        this.rect(
            x, 
            var2, 
            w, 
            34.0F, 
            11.0F, 
            var5 ? alpha(accent(), 0.18F) : mix(234881023, 419430399, var7), 
            var5 ? alpha(accent(), 0.45F) : 486539263);
        this.text(var4, x + w / 2.0F, var2 + 17.0F, 13.0F, 500, var5 ? accent() : -1710619, TextAlignment.CENTER);
        this.action(x, var2, w, 34.0F, runnable);
    }

    @Override
    public void onClose() {
        if (!this.animation.closing()) {
            this.commitPrice();
            this.setSearchFocus(false);
            this.draggingDelay = false;
            this.draggingPercent = false;
            this.draggingDurability = false;
            AutoBuyConfig.save();
            this.animation.close();
        }
    }

    private AutoBuyModule feature() {
        return ModuleManager.INSTANCE.getFeature(AutoBuyModule.class);
    }

    private void drawTabs() {
        String[] values = new String[] { "Все", "Броня", "Талисманы", "Сферы", "Зелья" };
        float[] values2 = new float[] { 70.0F, 90.0F, 122.0F, 95.0F, 128.0F };
        float moreX = 28.0F;
        for (int index = 0; index < values.length; index++) {
            String lastCatalogCategory = values[index];
            float w = values2[index];
            float var7 = this.state(lastCatalogCategory, "selected", this.requestedCategory.equals(lastCatalogCategory), this.category.equals(lastCatalogCategory));
            float var8 = this.hover(lastCatalogCategory, moreX, 76.0F, w, 34.0F);
            this.rect(
                moreX, 
                76.0F, 
                w, 
                34.0F, 
                11.0F, 
                mix(mix(184549375, 419430399, var8), alpha(accent(), 0.18F), var7), 
                mix(486539263, alpha(accent(), 0.45F), var7));
            int index2 = List.of(CATEGORIES).indexOf(lastCatalogCategory);
            if (index2 >= 0) {
                this.queueItem(this.getCategoryStack(index2), moreX + 10.0F, 84.0F, 18.0F, false);
            }
            this.text(
                lastCatalogCategory.equals("Зелья") ? "Донат зелья" : lastCatalogCategory, 
                moreX + 37.0F, 
                93.0F, 
                13.0F, 
                500, 
                mix(-1710619, accent(), var7), 
                TextAlignment.LEFT);
            this.action(moreX, 76.0F, w, 34.0F, () -> this.switchCategory(lastCatalogCategory));
            moreX = moreX + w + 8.0F;
        }
        this.moreX = moreX;
        if (!this.searchFocused && this.query.isBlank()) {
            boolean var14 = "Расходники".equals(this.requestedCategory) || 
                "Оружие & Инструменты".equals(this.requestedCategory) || 
                "Разное".equals(this.requestedCategory);
            this.headerButton(this.moreX, 76.0F, 86.0F, "Ещё", var14 || this.moreOpen, () -> this.moreOpen = !this.moreOpen);
            this.searchIcon(795.0F, 86.0F, 14.0F, -5592406);
            this.action(792.0F, 76.0F, 18.0F, 34.0F, () -> this.setSearchFocus(true));
        } else {
            this.rect(715.0F, 76.0F, 95.0F, 34.0F, 11.0F, 234881023, 486539263);
            this.searchIcon(723.0F, 86.0F, 14.0F, -5592406);
            this.clip(741.0F, 78.0F, 63.0F, 30.0F);
            try {
                this.drawField(this.query, "Поиск", this.searchFocused, 741.0F, 93.0F, 60.0F, 13.0F, TextAlignment.LEFT);
            } finally {
                GuiRenderer.popScissor();
            }
            this.action(715.0F, 76.0F, 95.0F, 34.0F, () -> this.setSearchFocus(true));
        }
        this.headerButton(
            818.0F, 
            76.0F, 
            143.0F, 
            "История покупок", 
            "История покупок".equals(this.requestedCategory), 
            () -> this.switchCategory("История покупок".equals(this.category) ? this.lastCatalogCategory : "История покупок"));
    }

    private void contentAction(float x, float var2, float w, float var4, Runnable runnable) {
        if (!this.contentChanging() && this.animation.content() > 0.55F) {
            this.action(x, var2, w, var4, runnable);
        }
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.animation.closing()) {
            return true;
        } else if (this.editingItem == null && !this.searchFocused) {
            return false;
        } else if (!event.isAllowedChatCharacter()) {
            return false;
        } else {
            boolean var2 = this.editingItem != null;
            if (!var2 || event.codepoint() >= 48 && event.codepoint() <= 57) {
                String var3 = this.selectAll ? "" : this.fieldValue();
                if (var3.codePointCount(0, var3.length()) < (var2 ? 18 : 64)) {
                    this.setFieldValue(var3 + event.codepointAsString());
                }
                this.selectAll = false;
                return true;
            } else {
                return true;
            }
        }
    }

    private void commitPrice() {
        if (this.editingItem != null) {
            if (!this.priceBuffer.isEmpty()) {
                try {
                    this.editingItem.setPrice(Long.parseLong(this.priceBuffer));
                    AutoBuyConfig.save();
                } catch (NumberFormatException failure) {
                }
            }
            this.editingItem = null;
            this.selectAll = false;
            this.notifyTextFocus();
        }
    }

    private void texture(Identifier identifier, float var2, float var3, float var4, float var5, int var6) {
        GuiRenderer.texture(this.px(var2), this.py(var3), var4 * this.unit, var5 * this.unit, identifier).color(this.fade(var6)).draw();
    }

    private void drawHeader() {
        this.logo(34.0F, 35.0F, 22.0F, 19.1053F, accent());
        this.text("AutoBuy", 64.0F, 45.0F, 20.0F, 600, -1, TextAlignment.LEFT);
        String var1;
        if ("Настройки AutoBuy".equals(this.category)) {
            var1 = "Настройки";
        } else if ("История покупок".equals(this.category)) {
            int var2 = this.config.history != null ? this.config.history.size() : 0;
            var1 = "История покупок · " + var2 + " покупок";
        } else {
            var entriesByCategory = this.config.getEntriesByCategory(this.category);
            long var3 = entriesByCategory.stream().filter(AuctionItemRule::isEnabled).count();
            var1 = this.category + " · " + var3 + " из " + entriesByCategory.size() + " включено";
        }
        this.text(var1, 156.0F, 46.0F, 13.0F, 400, -5592406, TextAlignment.LEFT);
        boolean var7 = "Настройки AutoBuy".equals(this.requestedCategory);
        this.headerButton(
            618.0F, 
            28.0F, 
            155.0F, 
            "Настройки AutoBuy", 
            var7, 
            () -> this.switchCategory("Настройки AutoBuy".equals(this.category) ? this.lastCatalogCategory : "Настройки AutoBuy"));
        boolean parserEnabled = this.config.isParserEnabled();
        float var4 = this.hover("parser-header", 783.0F, 28.0F, 134.0F, 34.0F);
        this.rect(783.0F, 28.0F, 134.0F, 34.0F, 11.0F, mix(accent(), -1, var4 * 0.18F), 0);
        this.text(parserEnabled ? "Выключить Parser" : "Включить Parser", 850.0F, 45.0F, 13.0F, 600, -14082253, TextAlignment.CENTER);
        this.action(783.0F, 28.0F, 134.0F, 34.0F, () -> this.setParser(!this.config.isParserEnabled()));
        float var5 = this.hover("close", 927.0F, 28.0F, 34.0F, 34.0F);
        this.rect(927.0F, 28.0F, 34.0F, 34.0F, 11.0F, mix(234881023, 553648127, var5), 486539263);
        BorderRenderer.cross(this.px(944.0F), this.py(45.0F), 10.0F * this.unit, 1.5F * this.unit, this.fade(-4342339));
        this.action(927.0F, 28.0F, 34.0F, 34.0F, this::onClose);
    }

    private void cardAction(float x, float var2, float w, float var4, Runnable runnable) {
        float var6 = Math.max(124.0F, var2);
        float var7 = Math.min(528.0F, var2 + var4);
        if (var7 > var6) {
            this.contentAction(x, var6, w, var7 - var6, runnable);
        }
    }

    private void setSearchFocus(boolean searchFocused) {
        this.searchFocused = searchFocused;
        if (searchFocused) {
            this.moreOpen = false;
        }
        this.selectAll = false;
        this.notifyTextFocus();
    }

    private void setFieldValue(String priceBuffer) {
        if (this.editingItem != null) {
            this.priceBuffer = priceBuffer;
        } else {
            this.query = priceBuffer;
            this.keyboardFocus = -1;
        }
    }

    private void updateDelay(float var1) {
        float var2 = Math.clamp((var1 - this.delaySliderX) / this.delaySliderWidth, 0.0F, 1.0F);
        int var3 = 40 + Math.round(var2 * 46.0F) * 10;
        if (this.config.getClickDelayMs() != var3) {
            this.config.setClickDelayMs(var3);
        }
    }

    private void drawHistory() {
        var purchaseHistoryEntries = this.config.history;
        int var2 = purchaseHistoryEntries != null ? purchaseHistoryEntries.size() : 0;
        if (var2 > 0) {
            float w = 86.0F;
            float x = 516.0F;
            float var5 = this.hover("clear-history", x, 28.0F, w, 34.0F);
            this.rect(x, 28.0F, w, 34.0F, 11.0F, mix(234881023, 620708932, var5), mix(486539263, 2013226598, var5));
            this.text("Очистить", x + w / 2.0F, 45.0F, 12.0F, 500, mix(-1710619, -1, var5), TextAlignment.CENTER);
            this.contentAction(x, 28.0F, w, 34.0F, () -> {
                this.config.clearHistory();
                AutoBuyConfig.save();
            });
        }
        float var24 = 56.0F;
        float var25 = 8.0F;
        float var26 = var2 * (var24 + var25) - var25;
        this.maxScroll = Math.max(0.0F, var26 - 404.0F);
        this.scrollTarget = Math.clamp(this.scrollTarget, 0.0F, this.maxScroll);
        this.scroll = Math.clamp(this.scroll, 0.0F, this.maxScroll);
        this.clip(28.0F, 116.0F, 933.0F, 412.0F);
        try {
            if (var2 == 0) {
                this.text("История покупок пуста", 494.0F, 300.0F, 16.0F, 400, -5592406, TextAlignment.CENTER);
            } else {
                for (int index = 0; index < var2; index++) {
                    float var7 = 124.0F + index * (var24 + var25) - this.scroll;
                    if (!(var7 + var24 <= 124.0F) && !(var7 >= 528.0F)) {
                        PurchaseHistoryEntry purchaseHistoryEntry = (PurchaseHistoryEntry) purchaseHistoryEntries.get(index);
                        float var9 = this.animation.row(index);
                        float opacity = this.opacity;
                        float sectionOffsetY = this.sectionOffsetY;
                        this.opacity *= var9;
                        this.sectionOffsetY += 10.0F * (1.0F - var9);
                        float var12 = this.hover(purchaseHistoryEntry, 28.0F, var7, 933.0F, var24);
                        this.rect(
                            28.0F, 
                            var7, 
                            933.0F, 
                            var24, 
                            10.0F, 
                            mix(268435455, 419430399, var12), 
                            purchaseHistoryEntry.success ? 486539263 : alpha(-48060, 0.35F));
                        this.rect(36.0F, var7 + 8.0F, 40.0F, 40.0F, 8.0F, 570425344, 0);
                        this.queueItem(purchaseHistoryEntry.getStack(), 40.0F, var7 + 12.0F, 32.0F, true);
                        String var13 = purchaseHistoryEntry.label != null && 
                            !purchaseHistoryEntry.label.isBlank() ? purchaseHistoryEntry.label : (purchaseHistoryEntry.itemId != null ? purchaseHistoryEntry.itemId : "Предмет");
                        String var14 = sanitizeText(var13);
                        if (!purchaseHistoryEntry.success) {
                            var14 = "[Ошибка] " + var14;
                        }
                        this.text(
                            fit(var14, 13.5F, 500, 560.0F), 
                            86.0F, 
                            var7 + 20.0F, 
                            13.5F, 
                            500, 
                            purchaseHistoryEntry.success ? -1 : -39322, 
                            TextAlignment.LEFT);
                        String var15 = formatHistoryTime(purchaseHistoryEntry.time);
                        String var16 = purchaseHistoryEntry.seller != null && 
                            !purchaseHistoryEntry.seller.isBlank() ? "Продавец: " + sanitizeText(purchaseHistoryEntry.seller) : "";
                        String var17 = purchaseHistoryEntry.count > 1 ? "  x" + purchaseHistoryEntry.count : "";
                        String var18 = var16 + var17;
                        if (!var18.isEmpty() && !var15.isEmpty()) {
                            var18 = var18 + "  |  " + var15;
                        } else if (!var15.isEmpty()) {
                            var18 = var15;
                        }
                        if (!purchaseHistoryEntry.success && 
                            purchaseHistoryEntry.failReason != null && 
                            !purchaseHistoryEntry.failReason.isBlank()) {
                            var18 = var18 + " (" + sanitizeText(purchaseHistoryEntry.failReason) + ")";
                        }
                        this.text(fit(var18, 11.5F, 400, 560.0F), 86.0F, var7 + 39.0F, 11.5F, 400, -5592406, TextAlignment.LEFT);
                        String var19 = AutoBuyConfig.formatPrice(purchaseHistoryEntry.totalPrice);
                        if (purchaseHistoryEntry.count > 1 && purchaseHistoryEntry.pricePerUnit > 0L) {
                            var19 = var19 + " (" + AutoBuyConfig.formatPrice(purchaseHistoryEntry.pricePerUnit) + "/шт)";
                        }
                        int var20 = purchaseHistoryEntry.success ? -11141291 : -7829368;
                        this.text(var19, 945.0F, var7 + var24 / 2.0F, 13.5F, 500, var20, TextAlignment.RIGHT);
                        this.cardAction(28.0F, var7, 933.0F, var24, () -> {
                            this.commitPrice();
                            this.onClose();
                            if (this.minecraft != null && this.minecraft.player != null && this.minecraft.player.connection != null) {
                                String var2x = purchaseHistoryEntry.label != null && 
                                    !purchaseHistoryEntry.label.isBlank() ? purchaseHistoryEntry.label : purchaseHistoryEntry.itemId;
                                if (var2x != null && !var2x.isBlank()) {
                                    String var3x = AuctionText.displayText(var2x).replaceAll("[\\[\\]«»\"']", "").trim();
                                    this.minecraft.player.connection.sendCommand("ah search " + var3x);
                                    if (this.minecraft.gui != null && 
                                        this.minecraft.gui.hud != null && 
                                        this.minecraft.gui.hud.getChat() != null) {
                                        this.minecraft.gui.hud.getChat().addRecentChat("/ah search " + var3x);
                                    }
                                }
                            }
                        });
                        this.opacity = opacity;
                        this.sectionOffsetY = sectionOffsetY;
                    }
                }
            }
        } finally {
            GuiRenderer.popScissor();
        }
        if (this.maxScroll > 0.0F) {
            float var27 = Math.max(24.0F, 163216.0F / (this.maxScroll + 528.0F - 124.0F));
            this.rect(965.0F, 124.0F, 2.0F, 404.0F, 1.0F, 268435455, 0);
            this.rect(965.0F, 124.0F + (404.0F - var27) * this.scroll / this.maxScroll, 2.0F, var27, 1.0F, 1627389951, 0);
        }
    }

    private void drawField(
        String var1, 
        String var2, 
        boolean var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        TextAlignment textAlignment) {
        String var9 = var1.isEmpty() ? var2 : var1;
        float var10 = measure(var9, var7, 400);
        float var11 = textAlignment == TextAlignment.CENTER ? var4 - var10 / 2.0F : var4;
        if (var3 && var10 > var6) {
            var11 -= var10 - var6;
        }
        if (var3 && this.selectAll && !var1.isEmpty()) {
            this.rect(var11, var5 - 8.0F, var10, 16.0F, 2.0F, alpha(accent(), 0.3F), 0);
        }
        this.text(var9, var11, var5, var7, 400, var1.isEmpty() ? -7829368 : -1710619, TextAlignment.LEFT);
        if (var3 && !this.selectAll) {
            float var12 = var1.isEmpty() ? var11 : var11 + var10 + 1.0F;
            float var13 = 0.25F + 0.75F * (0.5F + 0.5F * (float) Math.cos(this.elapsed * Math.PI * 2.0));
            this.rect(var12, var5 - 7.0F, 1.0F, 14.0F, 0.0F, alpha(accent(), var13), 0);
        }
    }

    private static SdfFont font(String var0, int var1) {
        String var2 = sanitizeText(var0);
        return var2.codePoints().anyMatch(var0x -> var0x >= 1024 && var0x <= 1279) ? Fonts.googleSans(var1) : Fonts.sfPro(var1);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseEvent) {
        if (this.animation.closing()) {
            return true;
        } else {
            if (mouseEvent.button() == 1) {
                if (this.draggingDelay) {
                    this.updateDelay(((float) mouseEvent.x() - this.originX) / this.unit);
                    this.draggingDelay = false;
                    return true;
                }
                if (this.draggingPercent) {
                    this.updatePercent(((float) mouseEvent.x() - this.originX) / this.unit);
                    this.draggingPercent = false;
                    return true;
                }
                if (this.draggingDurability) {
                    this.updateDurability(((float) mouseEvent.x() - this.originX) / this.unit);
                    this.draggingDurability = false;
                    return true;
                }
            }
            return super.mouseReleased(mouseEvent);
        }
    }

    private void drawCatalog() {
        var auctionItemRules = this.config.getEntriesByCategory(this.category)
            .stream()
            .filter(auctionItemRule -> auctionItemRule.getName()
            .toLowerCase(Locale.ROOT)
            .contains(this.displayedQuery.trim()
            .toLowerCase(Locale.ROOT)) || 
            auctionItemRule.label()
            .toLowerCase(Locale.ROOT)
            .contains(this.displayedQuery.trim()
            .toLowerCase(Locale.ROOT)))
            .toList();
        int var2 = (auctionItemRules.size() + 3) / 4;
        this.maxScroll = Math.max(0.0F, var2 * 208.0F - 12.0F - 404.0F);
        this.scrollTarget = Math.clamp(this.scrollTarget, 0.0F, this.maxScroll);
        this.scroll = Math.clamp(this.scroll, 0.0F, this.maxScroll);
        boolean var3 = this.maxScroll > 0.0F;
        if (var3) {
            this.clip(28.0F, 116.0F, 933.0F, 412.0F);
        }
        try {
            if (auctionItemRules.isEmpty()) {
                this.text("Ничего не найдено", 494.0F, 300.0F, 16.0F, 400, -5592406, TextAlignment.CENTER);
            }
            for (int index = 0; index < auctionItemRules.size(); index++) {
                float var5 = 28.0F + index % 4 * 236.25F;
                float var6 = 124.0F + index / 4 * 208.0F - this.scroll;
                if (!(var6 + 196.0F <= 124.0F) && !(var6 >= 528.0F)) {
                    float var7 = this.animation.row(index);
                    float opacity = this.opacity;
                    this.opacity *= var7;
                    this.drawCard((AuctionItemRule) auctionItemRules.get(index), var5, var6 + 10.0F * (1.0F - var7));
                    this.opacity = opacity;
                }
            }
        } finally {
            if (var3) {
                GuiRenderer.popScissor();
            }
        }
        if (this.maxScroll > 0.0F) {
            float var12 = Math.max(24.0F, 163216.0F / (this.maxScroll + 528.0F - 124.0F));
            this.rect(965.0F, 124.0F, 2.0F, 404.0F, 1.0F, 268435455, 0);
            this.rect(965.0F, 124.0F + (404.0F - var12) * this.scroll / this.maxScroll, 2.0F, var12, 1.0F, 1627389951, 0);
        }
    }

    private void settingAction(float x, float var2, float w, float var4, Runnable runnable) {
        float var6 = Math.max(76.0F, var2);
        float var7 = Math.min(544.0F, var2 + var4);
        if (var7 > var6) {
            this.contentAction(x, var6, w, var7 - var6, runnable);
        }
    }

    private void clip(float var1, float var2, float var3, float var4) {
        GuiRenderer.pushScissor(this.px(var1), this.py(var2), var3 * this.unit, var4 * this.unit);
    }

    @Override
    public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
        if (!this.animation.closing() && !this.contentChanging()) {
            float var9 = ((float) var1 - this.originX) / this.unit;
            float var10 = ((float) var3 - this.originY) / this.unit;
            float var11 = "Настройки AutoBuy".equals(this.category) ? 76.0F : 124.0F;
            float var12 = "Настройки AutoBuy".equals(this.category) ? 544.0F : 528.0F;
            if (var9 >= 28.0F && var9 < 961.0F && var10 >= var11 && var10 < var12 && this.maxScroll > 0.0F) {
                this.commitPrice();
                this.scrollTarget = Math.clamp(this.scrollTarget - (float) var7 * 40.0F, 0.0F, this.maxScroll);
                return true;
            } else {
                return false;
            }
        } else {
            return true;
        }
    }

    private void settingDelaySlider(int var1) {
        float var2 = 76 + var1 * 68 - this.scroll;
        if (!(var2 + 60.0F <= 76.0F) && !(var2 >= 544.0F)) {
            float opacity = this.opacity;
            float sectionOffsetY = this.sectionOffsetY;
            float var5 = this.animation.row(var1);
            this.opacity *= var5;
            this.sectionOffsetY += 10.0F * (1.0F - var5);
            float var6 = this.hover("delay", 28.0F, var2, 933.0F, 60.0F);
            this.rect(28.0F, var2, 933.0F, 60.0F, 10.0F, mix(268435455, 352321535, var6), 486539263);
            this.text("Задержка покупки", 44.0F, var2 + 20.0F, 14.0F, 500, -1710619, TextAlignment.LEFT);
            this.text(this.config.getClickDelayMs() + " мс", 44.0F, var2 + 40.0F, 12.0F, 400, accent(), TextAlignment.LEFT);
            this.delaySliderX = 752.0F;
            this.delaySliderWidth = 190.0F;
            float var7 = Math.clamp((this.config.getClickDelayMs() - 40) / 460.0F, 0.0F, 1.0F);
            var7 = this.motion.sample("delay", "value", var7, var7, 22.0F);
            float var8 = this.state("delay", "drag", this.draggingDelay, false);
            this.rect(this.delaySliderX, var2 + 28.0F, this.delaySliderWidth, 5.0F, 2.5F, 654311423, 0);
            this.rect(this.delaySliderX, var2 + 28.0F, this.delaySliderWidth * var7, 5.0F, 2.5F, accent(), 0);
            float var9 = 12.0F + 3.0F * var8;
            this.rect(
                this.delaySliderX + this.delaySliderWidth * var7 - var9 / 2.0F, 
                var2 + 30.5F - var9 / 2.0F, 
                var9, 
                var9, 
                var9 / 2.0F, 
                mix(-1, accent(), var8), 
                0);
            this.settingAction(this.delaySliderX - 8.0F, var2 + 10.0F, this.delaySliderWidth + 16.0F, 42.0F, () -> {
                this.draggingDelay = true;
                this.updateDelay(this.mouseX);
            });
            this.opacity = opacity;
            this.sectionOffsetY = sectionOffsetY;
        }
    }

    private ItemStack getCategoryStack(int index) {
        if (index >= 0 && index < CATEGORIES.length) {
            if (this.categoryItems[index] == null) {
                this.categoryItems[index] = switch(index) {
                    case 0 ->
                        new ItemStack(Items.NETHER_STAR);
                    case 1 ->
                        new ItemStack(Items.PLAYER_HEAD);
                    case 2 ->
                        new ItemStack(Items.TOTEM_OF_UNDYING);
                    case 3 ->
                        new ItemStack(Items.NETHERITE_CHESTPLATE);
                    case 4 ->
                        new ItemStack(Items.NETHERITE_SWORD);
                    case 5 ->
                        new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
                    case 6 ->
                        new ItemStack(Items.SPLASH_POTION);
                    default ->
                        new ItemStack(Items.CHEST);
                };
            }
            return this.categoryItems[index];
        } else {
            return ItemStack.EMPTY;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        long previousFrame = System.nanoTime();
        float var7 = this.previousFrame == 0L ? 0.016666668F : Math.min(0.1F, (float) (previousFrame - this.previousFrame) / 1.0E9F);
        this.previousFrame = previousFrame;
        this.elapsed += var7;
        this.motion.begin(var7);
        if (this.animation.advance(var7, this.contentChanging())) {
            this.category = this.requestedCategory;
            this.scroll = this.scrollTarget = 0.0F;
            this.displayedQuery = this.query;
            this.keyboardFocus = -1;
            this.editingItem = null;
        }
        if (this.animation.finished()) {
            this.minecraft.setScreenAndShow(null);
        } else {
            this.unit = 1.0F;
            this.opacity = this.animation.window();
            this.sectionOffsetY = 0.0F;
            float var8 = Math.max(1, this.minecraft.getWindow().getGuiScale());
            this.unit = Math.min(1.0F / var8, Math.min(this.width / 1021.0F, this.height / 604.0F));
            this.unit = this.unit * (0.96F + 0.04F * this.animation.window());
            this.originX = (this.width - 989.0F * this.unit) / 2.0F;
            float var9 = "Настройки AutoBuy".equals(this.category) ? 572.0F : 556.0F;
            this.originY = (this.height - var9 * this.unit) / 2.0F + 12.0F * (1.0F - this.animation.window()) * this.unit;
            this.mouseX = (var2 - this.originX) / this.unit;
            this.mouseY = (var3 - this.originY) / this.unit;
            this.scroll = this.scroll + (this.scrollTarget - this.scroll) * (1.0F - (float) Math.exp(-18.0F * var7));
            if (this.draggingDelay) {
                this.updateDelay(this.mouseX);
            }
            if (this.draggingPercent) {
                this.updatePercent(this.mouseX);
            }
            if (this.draggingDurability) {
                this.updateDurability(this.mouseX);
            }
            RenderContext.enter2D(this.minecraft.gui, guiGraphicsExtractor, this.minecraft.getDeltaTracker());
            try {
                GuiRenderer.beginFrame();
                this.actions.clear();
                this.itemDraws.clear();
                GuiRenderer.rect(this.px(0.0F), this.py(0.0F), 989.0F * this.unit, var9 * this.unit)
                    .radius(25.0F * this.unit)
                    .color(this.fade(-652403941))
                    .blur(55.0F * this.unit, this.opacity)
                    .blurTintScale(1.0F)
                    .draw();
                this.rect(12.0F, 12.0F, 965.0F, var9 - 24.0F, 18.0F, 150994943, 0);
                this.drawHeader();
                if (!"Настройки AutoBuy".equals(this.category)) {
                    this.drawTabs();
                }
                this.opacity = this.opacity * this.animation.content();
                this.sectionOffsetY = 8.0F * (1.0F - this.animation.content());
                if ("Настройки AutoBuy".equals(this.category)) {
                    this.drawSettings();
                } else if ("История покупок".equals(this.category)) {
                    this.drawHistory();
                } else {
                    this.drawCatalog();
                }
                this.opacity = this.animation.window();
                this.sectionOffsetY = 0.0F;
                if (this.keyboardFocus >= 0 && this.keyboardFocus < this.actions.size()) {
                    Action action = this.actions.get(this.keyboardFocus);
                    this.rect(action.x, action.y, action.w, action.h, 6.0F, 0, alpha(accent(), 0.7F));
                }
                this.drawItems(guiGraphicsExtractor);
                if (this.moreOpen && !"Настройки AutoBuy".equals(this.category)) {
                    this.drawMoreMenu();
                }
                GuiRenderer.flush();
            } finally {
                RenderContext.exit2D();
            }
        }
    }

    private String fieldValue() {
        return this.editingItem != null ? this.priceBuffer : this.query;
    }

    @Override
    public void removed() {
        this.commitPrice();
        this.setSearchFocus(false);
        this.draggingDelay = false;
        this.draggingPercent = false;
        this.draggingDurability = false;
        this.motion.clear();
        super.removed();
    }

    private void setServer(String server) {
        if (!server.equalsIgnoreCase(this.config.server)) {
            this.config.server = server;
            AutoBuyConfig.save();
            this.scrollTarget = this.scroll = 0.0F;
        }
    }

    private void settingDurabilitySlider(int var1) {
        float var2 = 76 + var1 * 68 - this.scroll;
        if (!(var2 + 60.0F <= 76.0F) && !(var2 >= 544.0F)) {
            float opacity = this.opacity;
            float sectionOffsetY = this.sectionOffsetY;
            float var5 = this.animation.row(var1);
            this.opacity *= var5;
            this.sectionOffsetY += 10.0F * (1.0F - var5);
            float var6 = this.hover("durability-slider", 28.0F, var2, 933.0F, 60.0F);
            this.rect(28.0F, var2, 933.0F, 60.0F, 10.0F, mix(268435455, 352321535, var6), 486539263);
            this.text("Мин. прочность (без починки)", 44.0F, var2 + 20.0F, 14.0F, 500, -1710619, TextAlignment.LEFT);
            this.text(
                this.config.minDurabilityNoMending + "% (с починкой берет при любой прочности)", 
                44.0F, 
                var2 + 40.0F, 
                12.0F, 
                400, 
                -5592406, 
                TextAlignment.LEFT);
            this.durabilitySliderX = 752.0F;
            this.durabilitySliderWidth = 190.0F;
            float var7 = Math.clamp((this.config.minDurabilityNoMending - 1) / 99.0F, 0.0F, 1.0F);
            var7 = this.motion.sample("durability", "value", var7, var7, 22.0F);
            float var8 = this.state("durability", "drag", this.draggingDurability, false);
            this.rect(this.durabilitySliderX, var2 + 28.0F, this.durabilitySliderWidth, 5.0F, 2.5F, 654311423, 0);
            this.rect(this.durabilitySliderX, var2 + 28.0F, this.durabilitySliderWidth * var7, 5.0F, 2.5F, accent(), 0);
            float var9 = 12.0F + 3.0F * var8;
            this.rect(
                this.durabilitySliderX + this.durabilitySliderWidth * var7 - var9 / 2.0F, 
                var2 + 30.5F - var9 / 2.0F, 
                var9, 
                var9, 
                var9 / 2.0F, 
                mix(-1, accent(), var8), 
                0);
            this.settingAction(this.durabilitySliderX - 8.0F, var2 + 10.0F, this.durabilitySliderWidth + 16.0F, 42.0F, () -> {
                this.draggingDurability = true;
                this.updateDurability(this.mouseX);
            });
            this.opacity = opacity;
            this.sectionOffsetY = sectionOffsetY;
        }
    }

    private float hover(Object var1, float var2, float var3, float var4, float var5) {
        return this.state(var1, "hover", this.hovered(var2, var3, var4, var5), false);
    }

    private void updateDurability(float var1) {
        float var2 = Math.clamp((var1 - this.durabilitySliderX) / this.durabilitySliderWidth, 0.0F, 1.0F);
        int minDurabilityNoMending = 1 + Math.round(var2 * 99.0F);
        if (this.config.minDurabilityNoMending != minDurabilityNoMending) {
            this.config.minDurabilityNoMending = minDurabilityNoMending;
            AutoBuyConfig.save();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static int mix(int var0, int var1, float var2) {
        float var3 = Math.clamp(var2, 0.0F, 1.0F);
        int var4 = 0;
        for (byte var5 = 0; var5 <= 24; var5 += 8) {
            var4 |= Math.round((var0 >>> var5 & 0xFF) * (1.0F - var3) + (var1 >>> var5 & 0xFF) * var3) << var5;
        }
        return var4;
    }

    @Override
    protected void init() {
        super.init();
    }

    private boolean contentChanging() {
        return !this.category.equals(this.requestedCategory) || !this.displayedQuery.equals(this.query);
    }

    private void drawSettings() {
        boolean var1 = this.config.server == null || this.config.server.equalsIgnoreCase("HolyWorld");
        boolean var2 = this.config.server != null && 
            (this.config.server.equalsIgnoreCase("FunTime") || 
            this.config.server.equalsIgnoreCase("SpookyTime"));
        int var3 = 15 + (var1 ? 1 + (this.config.checkDurabilityNoMending ? 1 : 0) : 0) + (var2 ? 1 : 0);
        float var4 = var3 * 68 - 8;
        this.maxScroll = Math.max(0.0F, var4 - 468.0F);
        this.scrollTarget = Math.clamp(this.scrollTarget, 0.0F, this.maxScroll);
        this.scroll = Math.clamp(this.scroll, 0.0F, this.maxScroll);
        this.clip(28.0F, 68.0F, 933.0F, 476.0F);
        try {
            AutoBuyModule autoBuyModule = this.feature();
            int var6 = 0;
            this.settingServerCycle(var6++);
            this.settingToggle(
                var6++, 
                "AutoBuy", 
                "Автоматическая покупка выбранных предметов", 
                autoBuyModule != null ? autoBuyModule.isEnabled() : this.config.isGlobalEnabled(), 
                () -> {
                if (autoBuyModule != null) {
                    autoBuyModule.setEnabled(!autoBuyModule.isEnabled());
                } else {
                    this.config.setGlobalEnabled(!this.config.isGlobalEnabled());
                }
            });
            this.settingToggle(
                var6++, 
                "Парсер аукциона", 
                "Обновлять и перелистывать лоты", 
                this.config.isParserEnabled(), 
                () -> this.setParser(!this.config.isParserEnabled()));
            this.settingToggle(
                var6++, 
                "Звук при покупке", 
                "Звуковой сигнал после покупки предмета", 
                this.config.isSoundOnBuy(), 
                () -> this.config.setSoundOnBuy(!this.config.isSoundOnBuy()));
            this.settingToggle(
                var6++, 
                "Уведомления в чат", 
                "Показывать название и стоимость купленного предмета", 
                this.config.isChatNotify(), 
                () -> this.config.setChatNotify(!this.config.isChatNotify()));
            this.settingToggle(
                var6++, 
                "Закрывать аукцион", 
                "Закрывать окно после покупки", 
                this.config.isAutoClose(), 
                () -> this.config.setAutoClose(!this.config.isAutoClose()));
            this.settingDelaySlider(var6++);
            if (var1) {
                this.settingToggle(
                    var6++, 
                    "Учитывать прочность (без починки)", 
                    "Не покупать предметы без починки, если прочность ниже установленной", 
                    this.config.checkDurabilityNoMending, 
                    () -> {
                    this.config.checkDurabilityNoMending = !this.config.checkDurabilityNoMending;
                    AutoBuyConfig.save();
                });
                if (this.config.checkDurabilityNoMending) {
                    this.settingDurabilitySlider(var6++);
                }
            }
            if (var2) {
                this.settingToggle(
                    var6++, 
                    "Менять анархию", 
                    "Каждые 7 минут менять анархию (/an210-/an225) и через 10 сек открывать /ah", 
                    this.config.anarchySwitch, 
                    () -> {
                    this.config.anarchySwitch = !this.config.anarchySwitch;
                    AutoBuyConfig.save();
                });
            }
            this.settingToggle(
                var6++, 
                "Авто-парсинг каждые 5 мин", 
                "Парсить цены каждые 5 мин во время AFK и возобновлять AutoBuy", 
                this.config.autoParse5m, 
                () -> {
                this.config.autoParse5m = !this.config.autoParse5m;
                AutoBuyConfig.save();
            });
            this.settingPercentSlider(var6++);
            this.settingToggle(
                var6++, 
                "Debug mode", 
                "Подробная информация в чате (найденные цены, логи парсера)", 
                this.config.debugMode, 
                () -> {
                this.config.debugMode = !this.config.debugMode;
                AutoBuyConfig.save();
            });
            this.settingToggle(var6++, "Турбо-режим", "Мгновенная отправка кликов без лишних задержек", this.config.turbo, () -> {
                this.config.turbo = !this.config.turbo;
                AutoBuyConfig.save();
            });
            this.settingToggle(
                var6++, 
                "Мгновенная реакция", 
                "Реакция на появление лота сразу при получении пакета", 
                this.config.instantReact, 
                () -> {
                this.config.instantReact = !this.config.instantReact;
                AutoBuyConfig.save();
            });
            this.settingToggle(var6++, "Авто-обновление", "Автоматическое обновление страницы аукциона", this.config.autoRefresh, () -> {
                this.config.autoRefresh = !this.config.autoRefresh;
                AutoBuyConfig.save();
            });
            this.settingToggle(var6++, "Humanizer", "Легкая рандомизация кликов для обхода проверок", this.config.humanizer, () -> {
                this.config.humanizer = !this.config.humanizer;
                AutoBuyConfig.save();
            });
            this.settingToggle(var6++, "Сообщать о покупках", "Показывать сообщение о покупке в чате", this.config.logBuys, () -> {
                this.config.logBuys = !this.config.logBuys;
                AutoBuyConfig.save();
            });
        } finally {
            GuiRenderer.popScissor();
        }
        if (this.maxScroll > 0.0F) {
            float var10 = Math.max(24.0F, 219024.0F / (this.maxScroll + 468.0F));
            this.rect(965.0F, 76.0F, 2.0F, 468.0F, 1.0F, 268435455, 0);
            this.rect(965.0F, 76.0F + (468.0F - var10) * this.scroll / this.maxScroll, 2.0F, var10, 1.0F, 1627389951, 0);
        }
    }

    private void queueItem(ItemStack stack, float var2, float var3, float var4, boolean clipped) {
        float size = var4 * (float) Math.sqrt(Math.clamp(this.opacity, 0.0F, 1.0F));
        if (!(size < 0.1F)) {
            float var7 = (var4 - size) / 2.0F;
            this.itemDraws.add(new ItemDraw(stack, var2 + var7, var3 + this.sectionOffsetY + var7, size, clipped, this.sectionOffsetY));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (this.animation.closing()) {
            return true;
        } else {
            int var2 = keyEvent.key();
            if ((keyEvent.modifiers() & 192) != 0 && var2 == 9 && !"Настройки AutoBuy".equals(this.category)) {
                this.setSearchFocus(true);
                return true;
            } else if (var2 == 41) {
                if (this.moreOpen) {
                    this.moreOpen = false;
                } else if (this.editingItem != null) {
                    this.editingItem = null;
                    this.selectAll = false;
                    this.notifyTextFocus();
                } else if (this.searchFocused) {
                    this.setSearchFocus(false);
                } else {
                    this.onClose();
                }
                return true;
            } else if (var2 == 43) {
                this.commitPrice();
                this.setSearchFocus(false);
                this.keyboardFocus = Math.floorMod(this.keyboardFocus + ((keyEvent.modifiers() & 3) != 0 ? -1 : 1), Math.max(1, this.actions.size()));
                return true;
            } else if (var2 != 40 && var2 != 88) {
                if (this.editingItem == null && !this.searchFocused) {
                    return super.keyPressed(keyEvent);
                } else if (keyEvent.isSelectAll()) {
                    this.selectAll = true;
                    return true;
                } else if (var2 != 42 && var2 != 76) {
                    if (!keyEvent.isCopy() && !keyEvent.isCut()) {
                        if (keyEvent.isPaste()) {
                            String clipboard = this.minecraft.keyboardHandler.getClipboard();
                            if (this.editingItem != null) {
                                clipboard = clipboard.replaceAll("[^0-9]", "");
                            }
                            clipboard.codePoints().forEach(var1x -> this.charTyped(new CharacterEvent(var1x)));
                            return true;
                        } else {
                            return super.keyPressed(keyEvent);
                        }
                    } else {
                        if (this.selectAll) {
                            this.minecraft.keyboardHandler.setClipboard(this.fieldValue());
                            if (keyEvent.isCut()) {
                                this.setFieldValue("");
                                this.selectAll = false;
                            }
                        }
                        return true;
                    }
                } else {
                    String var3 = this.fieldValue();
                    if (this.selectAll) {
                        this.setFieldValue("");
                    } else if (var2 == 42 && !var3.isEmpty()) {
                        this.setFieldValue(var3.substring(0, var3.offsetByCodePoints(var3.length(), -1)));
                    }
                    this.selectAll = false;
                    return true;
                }
            } else {
                if (this.editingItem != null) {
                    this.commitPrice();
                } else if (this.searchFocused) {
                    this.setSearchFocus(false);
                } else if (this.keyboardFocus >= 0 && this.keyboardFocus < this.actions.size()) {
                    this.actions.get(this.keyboardFocus).run.run();
                }
                return true;
            }
        }
    }

    private void drawItems(GuiGraphicsExtractor guiGraphicsExtractor) {
        GuiRenderer.nextLayer();
        for (ItemDraw itemDraw : this.itemDraws) {
            if (itemDraw.clipped) {
                guiGraphicsExtractor.enableScissor(Math.round(this.px(28.0F)), Math.round(this.py(116.0F + itemDraw.clipOffsetY)), Math.round(this.px(961.0F)), Math.round(this.py(528.0F + itemDraw.clipOffsetY)));
            }
            Matrix3x2fStack pose = guiGraphicsExtractor.pose();
            pose.pushMatrix();
            try {
                pose.translate(this.px(itemDraw.x), this.py(itemDraw.y));
                pose.scale(itemDraw.size * this.unit / 16.0F);
                guiGraphicsExtractor.item(itemDraw.stack, 0, 0);
            } finally {
                pose.popMatrix();
                if (itemDraw.clipped) {
                    guiGraphicsExtractor.disableScissor();
                }
            }
        }
        GuiRenderer.nextLayer();
    }

    private float py(float var1) {
        return this.originY + (var1 + this.sectionOffsetY) * this.unit;
    }

    private static int alpha(int var0, float var1) {
        return Colors.multiplyAlpha(var0, var1);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean var2) {
        if (this.animation.closing()) {
            return true;
        } else {
            this.mouseX = ((float) mouseEvent.x() - this.originX) / this.unit;
            this.mouseY = ((float) mouseEvent.y() - this.originY) / this.unit;
            if (mouseEvent.button() != 1) {
                return false;
            } else {
                if (this.moreOpen && 
                    (!(this.mouseX >= this.moreX) || 
                    !(this.mouseX < this.moreX + 238.0F) || 
                    !(this.mouseY >= 115.0F) || 
                    !(this.mouseY < 232.0F)) && 
                    (!(this.mouseX >= this.moreX) || 
                    !(this.mouseX < this.moreX + 86.0F) || 
                    !(this.mouseY >= 76.0F) || 
                    !(this.mouseY < 110.0F))) {
                    this.moreOpen = false;
                }
                this.keyboardFocus = -1;
                AuctionItemRule auctionItemRule = this.editingItem;
                if (auctionItemRule != null) {
                    this.commitPrice();
                }
                this.setSearchFocus(false);
                for (int index = this.actions.size() - 1; index >= 0; index--) {
                    Action action = this.actions.get(index);
                    if (action.contains(this.mouseX, this.mouseY)) {
                        action.run.run();
                        return true;
                    }
                }
                return true;
            }
        }
    }

    private void switchCategory(String lastCatalogCategory) {
        this.commitPrice();
        this.setSearchFocus(false);
        this.moreOpen = false;
        if (!"Настройки AutoBuy".equals(lastCatalogCategory) && !"История покупок".equals(lastCatalogCategory)) {
            this.lastCatalogCategory = lastCatalogCategory;
        }
        this.requestedCategory = lastCatalogCategory;
        this.draggingDelay = this.draggingPercent = this.draggingDurability = false;
        this.keyboardFocus = -1;
        this.scrollTarget = this.scroll = 0.0F;
    }

    private void setParser(boolean parserEnabled) {
        this.config.setParserEnabled(parserEnabled);
        if (parserEnabled) {
            AutoBuyController.INSTANCE.parser.start();
        } else {
            AutoBuyController.INSTANCE.parser.stop();
        }
    }

    private float px(float var1) {
        return this.originX + var1 * this.unit;
    }

    private void beginPriceEdit(AuctionItemRule editingItem) {
        if (this.editingItem != editingItem) {
            this.commitPrice();
            this.setSearchFocus(false);
            this.editingItem = editingItem;
            this.priceBuffer = Long.toString(editingItem.getPrice());
            this.selectAll = true;
            this.notifyTextFocus();
        }
    }

    private static String formatHistoryTime(long var0) {
        if (var0 <= 0L) {
            return "";
        } else {
            long var2 = System.currentTimeMillis() - var0;
            if (var2 < 0L) {
                return TIME_FORMAT.format(new Date(var0));
            } else if (var2 < 60000L) {
                long var7 = Math.max(1L, var2 / 1000L);
                return var7 + " сек назад";
            } else if (var2 < 3600000L) {
                long var6 = var2 / 60000L;
                return var6 + " мин назад";
            } else if (var2 < 86400000L) {
                long var4 = var2 / 3600000L;
                return var4 + " ч назад (" + TIME_FORMAT.format(new Date(var0)) + ")";
            } else {
                return TIME_FORMAT.format(new Date(var0));
            }
        }
    }

    private void text(String var1, float var2, float var3, float var4, int var5, int var6, TextAlignment textAlignment) {
        String var8 = sanitizeText(var1);
        SdfFont sdfFont = font(var8, var5);
        GuiRenderer.text(this.px(var2), sdfFont.centeredTextY(this.py(var3), var4 * this.unit), var4 * this.unit, var8)
            .font(sdfFont)
            .atlasOnly()
            .color(this.fade(var6))
            .align(textAlignment)
            .draw();
    }

    private float state(Object var1, String var2, boolean var3, boolean var4) {
        return this.motion.sample(var1, var2, var3 ? 1.0F : 0.0F, var4 ? 1.0F : 0.0F, 16.0F);
    }

    private int fade(int var1) {
        return alpha(var1, this.opacity);
    }

    private void drawMoreMenu() {
        String[] values = new String[] { "Расходники", "Оружие & Инструменты", "Разное" };
        this.rect(this.moreX, 115.0F, 238.0F, 117.0F, 12.0F, -14080217, 872415231);
        for (int index = 0; index < values.length; index++) {
            String lastCatalogCategory = values[index];
            float var4 = 121 + index * 35;
            float var5 = this.hover("more-" + lastCatalogCategory, this.moreX + 6.0F, var4, 226.0F, 31.0F);
            boolean var6 = lastCatalogCategory.equals(this.requestedCategory);
            this.rect(this.moreX + 6.0F, var4, 226.0F, 31.0F, 8.0F, var6 ? alpha(accent(), 0.18F) : mix(0, 553648127, var5), 0);
            this.text(lastCatalogCategory, this.moreX + 19.0F, var4 + 15.5F, 13.0F, 500, var6 ? accent() : -1710619, TextAlignment.LEFT);
            this.action(this.moreX + 6.0F, var4, 226.0F, 31.0F, () -> this.switchCategory(lastCatalogCategory));
        }
    }

    record Action(float x, float y, float w, float h, Runnable run) {

        boolean contains(float var1, float var2) {
            return var1 >= this.x && var2 >= this.y && var1 < this.x + this.w && var2 < this.y + this.h;
        }
    }

    record ItemDraw(ItemStack stack, float x, float y, float size, boolean clipped, float clipOffsetY) {
    }
}
