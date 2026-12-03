package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import klodovka.klaifmvp.autobuy.AuctionText;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.mixin.CooldownInstanceAccessor;
import klodovka.klaifmvp.mixin.ItemCooldownsAccessor;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.GlowIconRenderer;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiAnimation;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class CooldownHud {

    private final List<ItemDraw> itemDrawList;

    private final List<Entry<Identifier, ?>> cooldownEntryCache;

    private static final float ROW_STEP = 24.0F;

    private float x;

    private static final float HEADER_HEIGHT = 44.0F;

    private static final float CHIP_HEIGHT = 16.0F;

    private static final float RIGHT_PADDING = 10.0F;

    private float dragOffsetY;

    private boolean initialized;

    private final List<Row> rowsCache;

    private final Map<Identifier, AnimatedRow> animatedRows;

    private float height;

    private boolean dragging;

    private boolean cooldownKeysInitialized;

    private float animatedWidth;

    private static final Comparator<Entry<Identifier, ?>> ENTRY_COMPARATOR = (var0, var1) -> var0.getKey().compareTo(var1.getKey());

    private final Map<Identifier, ItemStack> knownItems = new HashMap<>();

    private float panelVisibility;

    private ItemCooldowns currentCooldowns;

    private float y;

    private static final float MIN_WIDTH = 211.0F;

    private float width;

    private static final float TEXT_LEFT = 35.0F;

    private float dragOffsetX;

    private static final float ROW_TOP = 54.0F;

    private long previousFrame;

    public void clearAnimation() {
        this.animatedRows.clear();
        this.knownItems.clear();
        this.rowsCache.clear();
        this.cooldownEntryCache.clear();
        this.itemDrawList.clear();
        this.cooldownKeysInitialized = false;
        this.currentCooldowns = null;
        this.panelVisibility = this.width = this.height = 0.0F;
        this.animatedWidth = 211.0F;
        this.previousFrame = 0L;
        this.dragging = false;
    }

    private static void drawText(SdfFont sdfFont, String var1, float x, float var3, float size, float var5) {
        GuiRenderer.text(x, sdfFont.centeredTextY(var3, size), size, var1)
            .font(sdfFont)
            .style(FontWeight.MEDIUM)
            .color(Colors.multiplyAlpha(-1, var5))
            .draw();
    }

    public boolean startDrag(float var1, float var2) {
        if (!(this.width <= 0.0F) && 
            !(this.height <= 0.0F) && 
            !(var1 < this.x) && 
            !(var1 > this.x + this.width) && 
            !(var2 < this.y) && 
            !(var2 > this.y + this.height)) {
            this.dragging = true;
            this.dragOffsetX = var1 - this.x;
            this.dragOffsetY = var2 - this.y;
            return true;
        } else {
            return false;
        }
    }

    private static SdfFont nameFont(String var0) {
        return hasCyrillic(var0) ? Fonts.googleSans(500) : Fonts.sfPro(500);
    }

    public void resetPosition() {
        this.dragging = false;
        this.initialized = false;
    }

    public void stopDrag(Minecraft client) {
        if (this.dragging) {
            this.dragging = false;
            float var2 = Math.max(1.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(1.0F, client.getWindow().getGuiScaledHeight() - this.height);
            MenuConfig.save(json -> {
                json.addProperty("hud.cooldowns.x", InterpolationMath.clamp01(this.x / var2));
                json.addProperty("hud.cooldowns.y", InterpolationMath.clamp01(this.y / var3));
            });
        }
    }

    public void render(Minecraft client, float height, boolean var3) {
        if (client.player == null) {
            this.clearAnimation();
        } else {
            if (this.currentCooldowns != client.player.getCooldowns()) {
                this.clearAnimation();
                this.currentCooldowns = client.player.getCooldowns();
            }
            long previousFrame = System.nanoTime();
            float var6 = this.previousFrame == 0L ? 0.016666668F : Math.min(0.1F, (float) (previousFrame - this.previousFrame) / 1.0E9F);
            this.previousFrame = previousFrame;
            List<Row> rows = var3 ? this.collectRows(client) : Collections.emptyList();
            for (AnimatedRow animatedRow : this.animatedRows.values()) {
                animatedRow.present = false;
            }
            for (Row row : rows) {
                AnimatedRow animatedRow2 = this.animatedRows.computeIfAbsent(row.id(), identifier -> new AnimatedRow(row));
                animatedRow2.row = row;
                animatedRow2.present = true;
            }
            var iterator = this.animatedRows.values().iterator();
            while (iterator.hasNext()) {
                AnimatedRow animatedRow3 = (AnimatedRow) iterator.next();
                animatedRow3.visibility = ClickGuiAnimation.approach(animatedRow3.visibility, animatedRow3.present ? 1.0F : 0.0F, var6, 16.0F);
                if (!animatedRow3.present) {
                    if (var3) {
                        Row row2 = animatedRow3.row;
                        animatedRow3.row = new Row(row2.id(), row2.stack(), row2.name(), "0:00", 0.0F);
                    }
                    if (animatedRow3.visibility == 0.0F) {
                        iterator.remove();
                    }
                }
            }
            boolean var44 = var3 && client.gui.screen() instanceof ChatScreen;
            boolean var47 = !rows.isEmpty() || var44;
            this.panelVisibility = ClickGuiAnimation.approach(this.panelVisibility, var47 ? 1.0F : 0.0F, var6, 14.0F);
            if (this.animatedRows.isEmpty() && this.panelVisibility == 0.0F) {
                this.width = this.height = 0.0F;
                this.animatedWidth = 211.0F;
            } else {
                SdfFont sdfFont = Fonts.sfPro(500);
                float var11 = 211.0F;
                float var12 = 0.0F;
                for (AnimatedRow animatedRow4 : this.animatedRows.values()) {
                    Row row3 = animatedRow4.row;
                    float var16 = nameFont(row3.name()).measureWidth(row3.name(), 14.0F * height, 0.0F) / height;
                    animatedRow4.chipWidth = ClickGuiAnimation.approach(animatedRow4.chipWidth, chipWidth(sdfFont, row3.time(), height), var6, 18.0F);
                    var11 = Math.max(var11, 35.0F + var16 + 12.0F + animatedRow4.chipWidth + 10.0F);
                    var12 += animatedRow4.visibility;
                }
                this.animatedWidth = ClickGuiAnimation.approach(this.animatedWidth, var11, var6, 18.0F);
                this.width = this.animatedWidth * height;
                float var50 = var12 <= 0.001F ? 44.0F : 54.0F + Math.max(0.0F, var12 - 1.0F) * 24.0F + 16.0F + 11.0F;
                this.height = var50 * height;
                this.initialize(client, height);
                this.clamp(client);
                HudBoundsRegistry.add("Cooldowns", this.x, this.y, this.width, this.height);
                int accent = AccentColors.getAccent();
                GuiRenderer.rect(this.x, this.y, this.width, this.height)
                    .color(Colors.multiplyAlpha(HUDModule.panelColor(), this.panelVisibility))
                    .radius(15.0F * height)
                    .blur(33.0F * height, this.panelVisibility)
                    .blurTintScale(1.0F)
                    .draw();
                GlowIconRenderer.drawFont(
                    IconFonts.FILLED_FONT, 
                    "5", 
                    this.x + 15.0F * height, 
                    this.y + 16.5F * height, 
                    11.0F, 
                    12.5F, 
                    height, 
                    15.0F, 
                    Colors.multiplyAlpha(accent, this.panelVisibility));
                drawText(sdfFont, "Cooldowns", this.x + 35.0F * height, this.y + 23.0F * height, 15.0F * height, this.panelVisibility);
                GuiRenderer.rect(this.x, this.y + 43.0F * height, this.width, height)
                    .color(Colors.multiplyAlpha(Colors.rgba(255, 255, 255, 5), this.panelVisibility))
                    .draw();
                float var52 = this.y + 44.0F * height;
                float var53 = Math.max(0.0F, this.height - 49.0F * height);
                this.itemDrawList.clear();
                GuiRenderer.pushScissor(this.x, var52, this.width, var53);
                try {
                    float var17 = 54.0F;
                    for (AnimatedRow animatedRow5 : this.animatedRows.values()) {
                        Row row4 = animatedRow5.row;
                        float visibility = this.panelVisibility * animatedRow5.visibility;
                        float y = this.y + (var17 + 6.0F * (1.0F - animatedRow5.visibility)) * height;
                        drawText(
                            nameFont(row4.name()), 
                            row4.name(), 
                            this.x + 35.0F * height, 
                            y + 8.0F * height, 
                            14.0F * height, 
                            visibility);
                        float width = animatedRow5.chipWidth * height;
                        float x = this.x + this.width - 10.0F * height - width;
                        GuiRenderer.rect(x, y, width, 16.0F * height)
                            .radius(4.0F * height)
                            .color(Colors.multiplyAlpha(accent, visibility))
                            .draw();
                        drawText(sdfFont, row4.time(), x + 3.0F * height, y + 8.0F * height, 11.0F * height, visibility);
                        float var25 = this.x + this.width - 20.0F * height;
                        float var26 = y + 5.0F * height;
                        GuiRenderer.roundedProgressBorder(
                            var25 + 0.5F * height, 
                            var26 + 0.5F * height, 
                            6.0F * height, 
                            6.0F * height, 
                            3.0F * height, 
                            height, 
                            1.0F, 
                            Colors.multiplyAlpha(956301311, visibility));
                        GuiRenderer.roundedProgressBorder(
                            var25 + 0.5F * height, 
                            var26 + 0.5F * height, 
                            6.0F * height, 
                            6.0F * height, 
                            3.0F * height, 
                            height, 
                            row4.fraction(), 
                            Colors.multiplyAlpha(-1, visibility));
                        this.itemDrawList.add(new ItemDraw(row4.stack(), y + height, visibility));
                        var17 += 24.0F * animatedRow5.visibility;
                    }
                } finally {
                    GuiRenderer.popScissor();
                }
                GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
                if (guiGraphicsExtractor != null) {
                    GuiRenderer.nextLayer();
                    guiGraphicsExtractor.enableScissor(Math.round(this.x), Math.round(var52), Math.round(this.x + this.width), Math.round(var52 + var53));
                    try {
                        for (int index = 0; index < this.itemDrawList.size(); index++) {
                            ItemDraw itemDraw = this.itemDrawList.get(index);
                            float var57 = 13.0F * height * (float) Math.sqrt(itemDraw.visibility());
                            if (!(var57 < 0.1F)) {
                                float var58 = (13.0F * height - var57) / 2.0F;
                                Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                                pose.pushMatrix();
                                try {
                                    pose.translate(this.x + 14.0F * height + var58, itemDraw.y() + var58);
                                    pose.scale(var57 / 16.0F);
                                    guiGraphicsExtractor.item(client.player, itemDraw.stack(), 0, 0, index);
                                } finally {
                                    pose.popMatrix();
                                }
                            }
                        }
                    } finally {
                        guiGraphicsExtractor.disableScissor();
                    }
                    GuiRenderer.nextLayer();
                }
            }
        }
    }

    private static boolean hasCyrillic(String var0) {
        for (int index = 0; index < var0.length(); index++) {
            char var2 = var0.charAt(index);
            if (var2 >= 1024 && var2 <= 1279) {
                return true;
            }
        }
        return false;
    }

    public CooldownHud() {
        this.animatedRows = new LinkedHashMap<>();
        this.rowsCache = new ArrayList<>();
        this.cooldownEntryCache = new ArrayList<>();
        this.itemDrawList = new ArrayList<>();
        this.animatedWidth = 211.0F;
    }

    private List<Row> collectRows(Minecraft client) {
        ItemCooldowns cooldowns = client.player.getCooldowns();
        Inventory inventory = client.player.getInventory();
        for (int index = 0; index < inventory.getContainerSize(); index++) {
            ItemStack item = inventory.getItem(index);
            if (!item.isEmpty()) {
                Identifier cooldownGroup = cooldowns.getCooldownGroup(item);
                if (!this.knownItems.containsKey(cooldownGroup)) {
                    this.knownItems.put(cooldownGroup, item.copyWithCount(1));
                }
            }
        }
        ItemCooldownsAccessor itemCooldownsAccessor = (ItemCooldownsAccessor) cooldowns;
        float gameTimeDeltaPartialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        this.rowsCache.clear();
        var map = itemCooldownsAccessor.daamky$getCooldowns();
        if (map.isEmpty()) {
            return this.rowsCache;
        } else {
            boolean var7 = !this.cooldownKeysInitialized || this.cooldownEntryCache.size() != map.size();
            if (!var7) {
                for (Entry entry : this.cooldownEntryCache) {
                    if (!map.containsKey(entry.getKey())) {
                        var7 = true;
                        break;
                    }
                }
            }
            if (var7) {
                this.cooldownEntryCache.clear();
                this.cooldownEntryCache.addAll(map.entrySet());
                this.cooldownEntryCache.sort(ENTRY_COMPARATOR);
                this.cooldownKeysInitialized = true;
            }
            for (int index2 = 0; index2 < this.cooldownEntryCache.size(); index2++) {
                Entry entry2 = this.cooldownEntryCache.get(index2);
                CooldownInstanceAccessor cooldownInstanceAccessor = (CooldownInstanceAccessor) entry2.getValue();
                CooldownValue cooldownValue = CooldownValue.at(cooldownInstanceAccessor.daamky$getStartTime(), cooldownInstanceAccessor.daamky$getEndTime(), itemCooldownsAccessor.daamky$getTickCount(), gameTimeDeltaPartialTick);
                if (!(cooldownValue.remainingTicks() <= 0.0F)) {
                    ItemStack stack = this.knownItems.computeIfAbsent((Identifier) entry2.getKey(), identifier -> BuiltInRegistries.ITEM.getOptional(identifier)
                        .map(ItemStack::new)
                        .orElse(ItemStack.EMPTY));
                    if (!stack.isEmpty()) {
                        int var13 = cooldownValue.seconds();
                        String time = formatTime(var13);
                        this.rowsCache.add(new Row(
                            (Identifier) entry2.getKey(), 
                            stack, 
                            AuctionText.displayText(stack.getHoverName()
                            .getString()), 
                            time, 
                            cooldownValue.fraction()));
                    }
                }
            }
            return this.rowsCache;
        }
    }

    private void clamp(Minecraft client) {
        this.x = InterpolationMath.clamp(this.x, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width));
        this.y = InterpolationMath.clamp(this.y, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height));
    }

    public void dragTo(Minecraft client, float var2, float var3) {
        if (this.dragging) {
            this.x = var2 - this.dragOffsetX;
            this.y = var3 - this.dragOffsetY;
            this.clamp(client);
        }
    }

    private void initialize(Minecraft client, float var2) {
        if (!this.initialized) {
            this.initialized = true;
            float var3 = Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var4 = Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height);
            this.x = MenuConfig.getFloat("hud.cooldowns.x", 20.0F * var2 / Math.max(1.0F, var3)) * var3;
            this.y = MenuConfig.getFloat("hud.cooldowns.y", 250.0F * var2 / Math.max(1.0F, var4)) * var4;
        }
    }

    private static String formatTime(int var0) {
        int var1 = var0 / 60;
        int var2 = var0 % 60;
        return var2 < 10 ? var1 + ":0" + var2 : var1 + ":" + var2;
    }

    private static float chipWidth(SdfFont sdfFont, String var1, float var2) {
        return Math.max(37.0F, 3.0F + sdfFont.measureWidth(var1, 11.0F * var2, 0.0F) / var2 + 13.0F);
    }

    public boolean isDragging() {
        return this.dragging;
    }

    static final class AnimatedRow {

        private Row row;

        private float chipWidth = 37.0F;

        private float visibility;

        private boolean present;

        private AnimatedRow(Row row) {
            this.row = row;
        }
    }

    record ItemDraw(ItemStack stack, float y, float visibility) {
    }

    record Row(Identifier id, ItemStack stack, String name, String time, float fraction) {
    }
}
