package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import klodovka.klaifmvp.animation.OpenAnimation;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.hud.NotificationLayout.Bounds;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule.NameSegment;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.GlowIconRenderer;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.font.SdfTextRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

public final class NotificationsHud {

    private static final float TOP_OFFSET = 28.0F;

    private Bounds panelAnchor;

    private static final float RIGHT_PADDING = 20.0F;

    private float panelX;

    private static final float TEXT_SIZE = 15.0F;

    private static final float BLUR = 75.0F;

    private static final float RADIUS = 15.0F;

    private static final long LIFETIME_MS = 2500L;

    private static final Identifier ICON_FONT = IconFonts.FILLED_FONT;

    private boolean settingsOpen;

    private static final int TEXT_COLOR = -1;

    private static final float ICON_TOP = 9.0F;

    private static final int DIVIDER_COLOR = Colors.rgba(255, 255, 255, 5);

    private Object durabilityPlayer;

    private static final Kind[] SETTINGS = new Kind[] { Kind.USE_TRACKER, Kind.POTION, Kind.SWAP, Kind.SHIELD, Kind.STAFF, Kind.LOW_DURABILITY };

    private static final float ICON_WIDTH = 15.0F;

    private static final float HEIGHT = 37.0F;

    private final List<ItemStack> durabilityItems;

    private static final float DIVIDER_LEFT = 43.0F;

    private float panelWidth;

    private long panelOpenedAt;

    private static final List<Toast> TOASTS = new CopyOnWriteArrayList<>();

    private static final float ICON_LEFT = 13.0F;

    private static final float ICON_HEIGHT = 19.0F;

    private Object durabilityLevel;

    private static final float STACK_GAP = 4.0F;

    private final List<Bounds> toastBounds;

    private float panelY;

    private static final long ANIMATION_MS = 220L;

    private final DurabilityWarnings durabilityWarnings = new DurabilityWarnings();

    private static final int MAX_NOTIFICATIONS = 6;

    private static final float ROW_HEIGHT = 34.0F;

    private static final List<Toast> PERSISTENT = new CopyOnWriteArrayList<>();

    private static final float TEXT_LEFT = 55.0F;

    private float panelHeight;

    private float panelUnit;

    public static void shieldBroken() {
        push(new Toast(
            Translations.localized("Shield broken!", "Щит сломан!"), 
            null, 
            System.currentTimeMillis(), 
            new ItemStack(Items.SHIELD), 
            null, 
            Kind.SHIELD));
    }

    public static void useTracker(Component text, String var1) {
        if (text != null && !text.getString().isBlank()) {
            List<NameSegment> nameSegments = NameTagsModule.readableNotificationText(text, var1);
            StringBuilder textBuilder = new StringBuilder();
            for (NameSegment nameSegment : nameSegments) {
                textBuilder.append(nameSegment.text());
            }
            if (!textBuilder.isEmpty()) {
                push(new Toast(
                    textBuilder.toString(), 
                    null, 
                    System.currentTimeMillis(), 
                    ItemStack.EMPTY, 
                    null, 
                    Kind.USE_TRACKER, 
                    nameSegments));
            }
        }
    }

    private static float presence(long var0) {
        if (var0 < 220L) {
            return InterpolationMath.clamp01((float) var0 / 220.0F);
        } else {
            return var0 < 2500L ? 1.0F : 1.0F - InterpolationMath.clamp01((float) (var0 - 2500L) / 220.0F);
        }
    }

    public boolean click(Minecraft client, float var2, float var3, int var4) {
        if (!(client.gui.screen() instanceof ChatScreen)) {
            return false;
        } else if (this.settingsOpen && new Bounds(this.panelX, this.panelY, this.panelWidth, this.panelHeight).contains(var2, var3)) {
            if (var4 == 1) {
                int index = NotificationLayout.rowAt(
                    new Bounds(this.panelX, this.panelY, this.panelWidth, this.panelHeight), 
                    this.panelUnit, 
                    var2, 
                    var3, 
                    SETTINGS.length);
                if (index >= 0) {
                    SETTINGS[index].toggle();
                }
            }
            return true;
        } else {
            if (var4 == 3) {
                for (Bounds panelAnchor : this.toastBounds) {
                    if (panelAnchor.contains(var2, var3)) {
                        this.settingsOpen = !this.settingsOpen;
                        if (this.settingsOpen) {
                            this.panelAnchor = panelAnchor;
                            this.panelOpenedAt = System.nanoTime();
                        }
                        return true;
                    }
                }
            }
            if (this.settingsOpen) {
                this.closeSettings();
            }
            return false;
        }
    }

    public static void persistent(String text) {
        if (text != null && !text.isBlank()) {
            for (Toast toast : PERSISTENT) {
                if (toast.text().equals(text)) {
                    return;
                }
            }
            PERSISTENT.add(new Toast(text, null, Long.MAX_VALUE));
        }
    }

    public static void useTracker(Component text) {
        useTracker(text, null);
    }

    private static String categoryGlyph(ModuleCategory moduleCategory) {
        if (moduleCategory == null) {
            return "g";
        } else {
            return switch(moduleCategory) {
                case COMBAT ->
                    "4";
                case MOVEMENT ->
                    "h";
                case VISUAL ->
                    "A";
                case PLAYER ->
                    "i";
                case MISC ->
                    "e";
                case PVE ->
                    "0";
            };
        }
    }

    public void resetDurabilityWarnings() {
        this.durabilityWarnings.reset();
        this.durabilityPlayer = null;
        this.durabilityLevel = null;
        TOASTS.removeIf(toast -> toast.kind() == Kind.LOW_DURABILITY);
    }

    public static void item(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            item(stack, stack.getHoverName().getString());
        }
    }

    public void renderSettings(Minecraft client, float var2, HudSettingsPanel hudSettingsPanel) {
        if (!(client.gui.screen() instanceof ChatScreen)) {
            this.closeSettings();
        } else if (this.settingsOpen && this.panelAnchor != null) {
            float inlineOpacity = OpenAnimation.progress(this.panelOpenedAt, System.nanoTime());
            float panelUnit = var2 * NotificationLayout.openingScale(inlineOpacity);
            this.panelUnit = panelUnit;
            SdfFont sdfFont = Fonts.googleSans(500);
            float var7 = 0.0F;
            for (Kind kind : SETTINGS) {
                var7 = Math.max(var7, sdfFont.measureWidth(kind.label(), 15.0F * panelUnit, 0.0F));
            }
            this.panelWidth = Math.max(300.0F * panelUnit, var7 + 80.0F * panelUnit);
            float inlineBase = 8.0F + 34.0F * SETTINGS.length;
            this.panelHeight = (inlineBase + (hudSettingsPanel != null ? 52.0F : 0.0F)) * panelUnit;
            Bounds bounds = NotificationLayout.anchored(
                this.panelAnchor, 
                this.panelWidth * var2 / panelUnit, 
                this.panelHeight * var2 / panelUnit, 
                client.getWindow()
                .getGuiScaledWidth(), 
                client.getWindow()
                .getGuiScaledHeight(), 
                4.0F * var2);
            this.panelX = bounds.x();
            this.panelY = bounds.y();
            if (hudSettingsPanel != null) {
                hudSettingsPanel.inlinePanel(
                    "Notifications", 
                    this.panelX, 
                    this.panelY, 
                    this.panelWidth, 
                    panelUnit, 
                    inlineOpacity, 
                    inlineBase);
            }
            GuiRenderer.rect(this.panelX, this.panelY, this.panelWidth, this.panelHeight)
                .radius(11.0F * panelUnit)
                .color(Colors.multiplyAlpha(HUDModule.panelColor(242), inlineOpacity))
                .blur(75.0F * panelUnit, inlineOpacity)
                .blurTintScale(1.0F)
                .draw();
            float scaledXPos = (float) client.mouseHandler.getScaledXPos(client.getWindow());
            float scaledYPos = (float) client.mouseHandler.getScaledYPos(client.getWindow());
            int var12 = NotificationLayout.rowAt(
                new Bounds(this.panelX, this.panelY, this.panelWidth, this.panelHeight), 
                panelUnit, 
                scaledXPos, 
                scaledYPos, 
                SETTINGS.length);
            for (int index = 0; index < SETTINGS.length; index++) {
                Kind kind2 = SETTINGS[index];
                float y = this.panelY + (4.0F + index * 34.0F) * panelUnit;
                if (index == var12) {
                    GuiRenderer.rect(this.panelX + 4.0F * panelUnit, y, this.panelWidth - 8.0F * panelUnit, 34.0F * panelUnit)
                        .radius(7.0F * panelUnit)
                        .color(Colors.multiplyAlpha(AccentColors.getAccent(), 0.08F * inlineOpacity))
                        .draw();
                }
                Identifier identifier = kind2 == Kind.SWAP ? IconFonts.OUTLINE_FONT : ICON_FONT;
                SdfTextRenderer.draw(
                    identifier, 
                    kind2.glyph, 
                    this.panelX + 12.0F * panelUnit, 
                    y + 9.0F * panelUnit, 
                    16.0F, 
                    16.0F, 
                    panelUnit, 
                    Colors.multiplyAlpha(AccentColors.getAccent(), inlineOpacity));
                GuiRenderer.text(this.panelX + 38.0F * panelUnit, sdfFont.centeredTextY(y + 17.0F * panelUnit, 15.0F * panelUnit), 15.0F * panelUnit, kind2.label())
                    .font(sdfFont)
                    .style(FontWeight.MEDIUM)
                    .color(Colors.multiplyAlpha(-1, inlineOpacity))
                    .draw();
                float x = this.panelX + this.panelWidth - 29.0F * panelUnit;
                float y2 = y + 8.5F * panelUnit;
                boolean var19 = kind2.enabled();
                GuiRenderer.rect(x, y2, 17.0F * panelUnit, 17.0F * panelUnit)
                    .radius(5.0F * panelUnit)
                    .color(Colors.multiplyAlpha(var19 ? Colors.multiplyAlpha(AccentColors.getAccent(), 0.24F) : 167772159, inlineOpacity))
                    .border(panelUnit, Colors.multiplyAlpha(var19 ? Colors.multiplyAlpha(AccentColors.getAccent(), 0.65F) : 637534207, inlineOpacity))
                    .draw();
                if (var19) {
                    SdfTextRenderer.draw(
                        ICON_FONT, 
                        "M", 
                        x + 2.5F * panelUnit, 
                        y2 + 2.5F * panelUnit, 
                        12.0F, 
                        12.0F, 
                        panelUnit, 
                        Colors.multiplyAlpha(-1, inlineOpacity));
                }
            }
            if (hudSettingsPanel != null) {
                hudSettingsPanel.renderInlineSlider(client);
            }
        }
    }

    public static void item(ItemStack stack, String text) {
        if (stack != null && !stack.isEmpty() && text != null && !text.isBlank()) {
            push(new Toast(text, null, System.currentTimeMillis(), stack.copy(), null, Kind.SWAP));
        }
    }

    public NotificationsHud() {
        this.durabilityItems = new ArrayList<>(41);
        this.toastBounds = new ArrayList<>();
    }

    public void renderSettings(Minecraft client, float var2) {
        this.renderSettings(client, var2, null);
    }

    public static void effect(Identifier identifier, String text) {
        push(new Toast(text, null, System.currentTimeMillis(), ItemStack.EMPTY, identifier, Kind.POTION));
    }

    private static float easeOutCubic(float var0) {
        float var1 = 1.0F - InterpolationMath.clamp01(var0);
        return 1.0F - var1 * var1 * var1;
    }

    public static void info(String text) {
        if (text != null && !text.isBlank()) {
            push(new Toast(text, null, System.currentTimeMillis()));
        }
    }

    public void closeSettings() {
        this.settingsOpen = false;
    }

    private static float toastTextWidth(SdfFont sdfFont, Toast toast, float var2) {
        if (toast.segments() == null) {
            return sdfFont.measureWidth(toast.text(), var2, 0.0F);
        } else {
            float var3 = 0.0F;
            for (NameSegment nameSegment : toast.segments()) {
                var3 += sdfFont.measureWidth(nameSegment.text(), var2, 0.0F);
            }
            return var3;
        }
    }

    public void render(Minecraft client, float width) {
        long createdAt = System.currentTimeMillis();
        this.toastBounds.clear();
        if (!(client.gui.screen() instanceof ChatScreen)) {
            this.closeSettings();
        }
        TOASTS.removeIf(toast -> !toast.kind().enabled() || createdAt - toast.createdAt() >= 2720L);
        boolean var5 = TOASTS.isEmpty() && client.gui.screen() instanceof ChatScreen;
        List<Toast> toasts = var5 ? List.of(new Toast(Translations.localized("Right-click to open settings.", "Нажмите ПКМ для открытия настроек."), null, createdAt)) : List.copyOf(TOASTS);
        SdfFont sdfFont = Fonts.sfPro(500);
        float var8 = 15.0F * width;
        float y = client.getWindow().getGuiScaledHeight() * 0.5F + 28.0F * width;
        for (Toast toast2 : toasts) {
            long var12 = createdAt - toast2.createdAt();
            if (!var5 && var12 >= 2720L) {
                TOASTS.remove(toast2);
            } else {
                float var14 = var5 ? 1.0F : presence(var12);
                if (!(var14 <= 0.001F)) {
                    float var15 = easeOutCubic(var14);
                    float var17 = toastTextWidth(sdfFont, toast2, var8) / width;
                    float var18 = 55.0F + var17 + 20.0F;
                    float x = (client.getWindow().getGuiScaledWidth() - var18 * width) * 0.5F;
                    float y2 = y - (1.0F - var15) * 8.0F * width;
                    drawToast(sdfFont, toast2, x, y2, var18, width, var15);
                    HudBoundsRegistry.add("Notifications", x, y2, var18 * width, 37.0F * width);
                    this.toastBounds.add(new Bounds(x, y2, var18 * width, 37.0F * width));
                    y += 41.0F * width * var14;
                }
            }
        }
        for (Toast toast3 : PERSISTENT) {
            float var23 = toastTextWidth(sdfFont, toast3, var8) / width;
            float var13 = 55.0F + var23 + 20.0F;
            float x2 = (client.getWindow().getGuiScaledWidth() - var13 * width) * 0.5F;
            drawToast(sdfFont, toast3, x2, y, var13, width, 1.0F);
            HudBoundsRegistry.add("Notifications", x2, y, var13 * width, 37.0F * width);
            this.toastBounds.add(new Bounds(x2, y, var13 * width, 37.0F * width));
            y += 41.0F * width;
        }
    }

    private static void drawToast(SdfFont sdfFont, Toast toast, float x, float y, float var4, float width, float var6) {
        GuiRenderer.rect(x, y, var4 * width, 37.0F * width)
            .color(Colors.multiplyAlpha(HUDModule.panelColor(), var6))
            .radius(15.0F * width)
            .blur(75.0F * width, var6)
            .blurTintScale(1.0F)
            .draw();
        if (!toast.item().isEmpty()) {
            GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
            if (guiGraphicsExtractor != null) {
                GuiRenderer.flush();
                Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                pose.pushMatrix();
                try {
                    pose.translate(x + 11.0F * width, y + 7.5F * width);
                    pose.scale(22.0F * width / 16.0F);
                    guiGraphicsExtractor.item(Minecraft.getInstance().player, toast.item(), 0, 0, 0);
                } finally {
                    pose.popMatrix();
                }
            }
        } else if (toast.icon() != null) {
            GuiRenderer.texture(
                x + 11.0F * width, 
                y + 7.5F * width, 
                22.0F * width, 
                22.0F * width, 
                toast.icon())
                .managed()
                .color(Colors.multiplyAlpha(-1, var6))
                .draw();
        } else {
            String var14 = categoryGlyph(toast.category());
            GlowIconRenderer.drawFont(
                ICON_FONT, 
                var14, 
                x + 13.0F * width, 
                y + 9.0F * width, 
                15.0F, 
                19.0F, 
                width, 
                15.0F, 
                Colors.multiplyAlpha(AccentColors.getAccent(), var6));
        }
        GuiRenderer.rect(x + 43.0F * width, y, width, 37.0F * width).color(Colors.multiplyAlpha(DIVIDER_COLOR, var6)).draw();
        float size = 15.0F * width;
        if (toast.segments() != null) {
            float x2 = x + 55.0F * width;
            float y2 = sdfFont.centeredTextY(y + 18.5F * width, size);
            for (NameSegment nameSegment : toast.segments()) {
                GuiRenderer.text(x2, y2, size, nameSegment.text())
                    .font(sdfFont)
                    .style(FontWeight.MEDIUM)
                    .color(Colors.multiplyAlpha(nameSegment.color() == 0 ? -1 : nameSegment.color(), var6))
                    .draw();
                x2 += sdfFont.measureWidth(nameSegment.text(), size, 0.0F);
            }
        } else {
            GuiRenderer.text(x + 55.0F * width, sdfFont.centeredTextY(y + 18.5F * width, size), size, toast.text())
                .font(sdfFont)
                .style(FontWeight.MEDIUM)
                .color(Colors.multiplyAlpha(-1, var6))
                .draw();
        }
    }

    private static void push(Toast toast) {
        if (toast.kind().enabled()) {
            while (TOASTS.size() >= 6) {
                TOASTS.removeFirst();
            }
            TOASTS.add(toast);
        }
    }

    public static void clearPersistent() {
        PERSISTENT.clear();
    }

    public static void staffArrived(String var0) {
        push(new Toast(
            Translations.localized("Staff joined the server: ", "На сервер зашёл персонал ") + var0, 
            ModuleCategory.PLAYER, 
            System.currentTimeMillis(), 
            ItemStack.EMPTY, 
            null, 
            Kind.STAFF));
    }

    public static void useTracker(String var0) {
        if (var0 != null && !var0.isBlank()) {
            useTracker(Component.literal(var0));
        }
    }

    public void tickDurability(Minecraft client, boolean var2) {
        if (var2 && 
            Kind.LOW_DURABILITY.enabled() && 
            client != null && 
            client.player != null && 
            client.level != null && 
            client.player.isAlive() && 
            !client.player.isSpectator()) {
            if (this.durabilityPlayer != client.player || this.durabilityLevel != client.level) {
                this.resetDurabilityWarnings();
                this.durabilityPlayer = client.player;
                this.durabilityLevel = client.level;
            }
            this.durabilityItems.clear();
            Inventory inventory = client.player.getInventory();
            for (int index = 0; index < inventory.getContainerSize(); index++) {
                this.durabilityItems.add(inventory.getItem(index));
            }
            for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
                this.durabilityItems.add(client.player.getItemBySlot(equipmentSlot));
            }
            long var12 = TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
            for (ItemStack stack : this.durabilityWarnings.poll(this.durabilityItems, var12)) {
                int var8 = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
                int var9 = (int) Math.ceil(var8 * 100.0 / stack.getMaxDamage());
                String text = stack.getHoverName()
                    .getString() + Translations.localized(": durability ", ": прочность ") + var9 + "% (" + var8 + "/" + stack.getMaxDamage() + ")";
                push(new Toast(text, null, System.currentTimeMillis(), stack, null, Kind.LOW_DURABILITY));
            }
        } else {
            this.resetDurabilityWarnings();
        }
    }

    public static void module(Module module, boolean var1) {
        if (module != null) {
            push(new Toast(Translations.moduleToggle(module.getName(), var1), module.getCategory(), System.currentTimeMillis()));
        }
    }

    public static enum Kind {

        GENERAL(null, "", "", "g"),
        USE_TRACKER("useTracker", "Notifications from UseTracker", "Уведомления от UseTracker", "i"),
        POTION("potion", "Potion expiration notification", "Уведомление об окончании зелья", "5"),
        SWAP("swap", "Swap notification", "Уведомление о свапе", "E"),
        SHIELD("shield", "Shield break notification", "Уведомление о сломанном щите", "J"),
        LOW_DURABILITY("lowDurability", "Low durability notification", "Уведомление о низкой прочности", "g"),
        STAFF("staff", "Staff arrival notification", "Уведомление о появлении персонала", "v");

        private final String russian;

        private final String english;

        private final String glyph;

        private final String key;

        private void toggle() {
            boolean var1 = !this.enabled();
            MenuConfig.save(json -> json.addProperty("hud.notifications." + this.key, var1));
        }

        private Kind(String key, String english, String russian, String glyph) {
            this.key = key;
            this.english = english;
            this.russian = russian;
            this.glyph = glyph;
        }

        public boolean enabled() {
            return this.key == null || MenuConfig.getBoolean("hud.notifications." + this.key, true);
        }

        private String label() {
            return Translations.localized(this.english, this.russian);
        }
    }

    record Toast(String text, ModuleCategory category, long createdAt, ItemStack item, Identifier icon, Kind kind, List<NameSegment> segments) {

        private Toast(String text, ModuleCategory moduleCategory, long createdAt) {
            this(text, moduleCategory, createdAt, ItemStack.EMPTY, null, Kind.GENERAL);
        }

        private Toast(String text, ModuleCategory moduleCategory, long createdAt, ItemStack stack, Identifier identifier, Kind kind) {
            this(text, moduleCategory, createdAt, stack, identifier, kind, null);
        }
    }
}
