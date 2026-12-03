package klodovka.klaifmvp.module.impl.visual;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import klodovka.klaifmvp.autobuy.AuctionText;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.dance.SpeakingNameTag;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.module.impl.misc.ScoreboardHealthModule;
import klodovka.klaifmvp.module.impl.misc.StreamerModeModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.EntityRenderGeometry;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenPoint;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.PlayerHeadRenderer;
import klodovka.klaifmvp.render.nametag.NameTagDetails;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import org.joml.Matrix3x2fStack;

public final class NameTagsModule extends Module {

    public final ModeSetting design = this.register(new ModeSetting("Вид дизайна", "Максимализм", "Минимализм", "Максимализм"));

    private static final float RADIUS = 16.0F;

    private static final float DAAMKY_BADGE_WIDTH = 43.0F;

    private static final float GAP = 8.0F;

    private static final float DAAMKY_LOGO_WIDTH = 18.0F;

    public final MultiSelectSetting targets;

    private static final float TEXT_SIZE = 12.0F;

    private static final Identifier DAAMKY_LOGO = Identifier.parse("daamky:textures/hud/logo.svg");

    private static final float HEAD_OFFSET = 0.25F;

    public final BooleanSetting removeGlowBlur;

    private final NameTagDetails minimalRenderer;

    private static final Identifier CROSS_ICON = Identifier.parse("daamky:textures/menu/clickgui/cross.svg");

    private static ResourceManager cachedFontResources;

    private static final float DIVIDER_HEIGHT = 12.0F;

    private static final float PADDING = 10.0F;

    public final MultiSelectSetting elements = this.register(new MultiSelectSetting(
        "Элементы", 
        List.of("Ранг", "Здоровье", "Предметы"), 
        "Ранг", 
        "Здоровье", 
        "Предметы", 
        "Зачарования", 
        "Зелья", 
        "Индикатор Voice", 
        "Левая/Правая рука").optionVisibleWhen("Левая/Правая рука", () -> this.design.is("Минимализм")));

    private static final float DAAMKY_LOGO_LEFT = 13.0F;

    private static final float SCALE = 1.1F;

    public final NumberSetting scale = this.register(new NumberSetting("Scale", 1.0, 0.8, 1.2, 0.05, "x"));

    private static final int DIVIDER_COLOR = Colors.rgba(255, 255, 255, 20);

    private float[] segmentWidths;

    private static final EquipmentSlot[] EQUIPMENT_ORDER = new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND };

    private static final float ICON_SIZE = 16.0F;

    private static final float PILL_HEIGHT = 40.0F;

    private static final float HEAD_SIZE = 20.0F;

    private static final float DAAMKY_LOGO_HEIGHT = 15.0F;

    private static final Map<Integer, Privilege> SERVER_RANKS = Map.ofEntries(
        rank(
        'ꔀ', 
        "PLAYER", 
        120, 
        120, 
        120), 
        rank(
        'ꔄ', 
        "HERO", 
        100, 
        113, 
        251), 
        rank(
        'ꔈ', 
        "TITAN", 
        214, 
        200, 
        42), 
        rank(
        'ꔒ', 
        "AVENGER", 
        101, 
        189, 
        56), 
        rank(
        'ꔖ', 
        "OVERLORD", 
        85, 
        255, 
        255), 
        rank(
        'ꔠ', 
        "MAGISTER", 
        202, 
        130, 
        60), 
        rank(
        'ꔤ', 
        "IMPERATOR", 
        202, 
        60, 
        60), 
        rank(
        'ꔨ', 
        "DRAGON", 
        245, 
        51, 
        238), 
        rank(
        'ꕅ', 
        "DIABLO", 
        255, 
        40, 
        40), 
        rank(
        'ꕠ', 
        "D.HELPER", 
        214, 
        200, 
        42), 
        rank(
        'ꔲ', 
        "BULL", 
        121, 
        81, 
        202), 
        rank(
        'ꔶ', 
        "TIGER", 
        202, 
        130, 
        60), 
        rank(
        'ꕄ', 
        "DRACULA", 
        202, 
        60, 
        60), 
        rank(
        'ꕖ', 
        "BUNNY", 
        68, 
        65, 
        66), 
        rank(
        'ꕈ', 
        "COBRA", 
        127, 
        214, 
        86), 
        rank(
        'ꕀ', 
        "HYDRA", 
        92, 
        120, 
        7), 
        rank(
        'ꕉ', 
        "PEGAS", 
        255, 
        208, 
        64), 
        rank(
        'ꕒ', 
        "RABBIT", 
        120, 
        120, 
        120), 
        rank(
        'ꔉ', 
        "HELPER", 
        214, 
        200, 
        42), 
        rank(
        'ꔓ', 
        "ML.MODER", 
        100, 
        113, 
        251), 
        rank(
        'ꔗ', 
        "MODER", 
        100, 
        113, 
        251), 
        rank(
        'ꔡ', 
        "MODER+", 
        121, 
        81, 
        202), 
        rank(
        'ꔥ', 
        "ST.MODER", 
        100, 
        113, 
        251), 
        rank(
        'ꔩ', 
        "GL.MODER", 
        121, 
        81, 
        202), 
        rank(
        'ꔳ', 
        "ML.ADMIN", 
        64, 
        151, 
        214), 
        rank(
        'ꔷ', 
        "ADMIN", 
        202, 
        60, 
        60), 
        rank(
        'ꔁ', 
        "MEDIA", 
        121, 
        81, 
        202), 
        rank(
        'ꔅ', 
        "YT", 
        255, 
        255, 
        255), 
        rank(
        'ꕁ', 
        "GOD", 
        214, 
        200, 
        42), 
        rank(
        'ꕗ', 
        "D.ADMIN", 
        202, 
        60, 
        60), 
        rank(
        'ꔦ', 
        "D.ML.ADMIN", 
        64, 
        151, 
        214), 
        rank(
        'ꔘ', 
        "D.ST.MODER", 
        100, 
        113, 
        251), 
        rank(
        'ꔐ', 
        "D.GL.MODER", 
        121, 
        81, 
        202), 
        rank(
        'ꔂ', 
        "D.MODER", 
        202, 
        60, 
        60));

    private static final Map<Integer, CachedName> NAME_CACHE = new LinkedHashMap<Integer, CachedName>(64, 0.75F, true) {

        @Override
        protected boolean removeEldestEntry(Entry<Integer, CachedName> entry) {
            return this.size() > 256;
        }
    };

    private final List<ItemEntity> itemsToCluster;

    private static Map<Integer, String> cachedServerGlyphs = Map.of();

    public final NumberSetting distance;

    private static final float ITEM_SIZE = 16.0F;

    public final BooleanSetting groupItems = this.register(new BooleanSetting("Группировать предметы", true).visibleWhen(() -> this.design.is("Максимализм")));

    @Override
    public void onDisable() {
        this.minimalRenderer.clear();
        this.itemsToCluster.clear();
    }

    public void renderMinimalHud(Render2DEvent event) {
        if (this.design.is("Минимализм")) {
            this.minimalRenderer.render(event, this);
        }
    }

    private static String normalizeDecorativeCodePoint(int var0) {
        return switch(var0) {
            case 491, 42927 ->
                "Q";
            case 610 ->
                "G";
            case 618 ->
                "I";
            case 628 ->
                "N";
            case 640 ->
                "R";
            case 655 ->
                "Y";
            case 665 ->
                "B";
            case 668 ->
                "H";
            case 671 ->
                "L";
            case 739 ->
                "X";
            case 954, 7435 ->
                "K";
            case 1109 ->
                "S";
            case 7424 ->
                "A";
            case 7428 ->
                "C";
            case 7429 ->
                "D";
            case 7431 ->
                "E";
            case 7434 ->
                "J";
            case 7437 ->
                "M";
            case 7439 ->
                "O";
            case 7448 ->
                "P";
            case 7451 ->
                "T";
            case 7452 ->
                "U";
            case 7456 ->
                "V";
            case 7457 ->
                "W";
            case 7458 ->
                "Z";
            case 42800 ->
                "F";
            default ->
                null;
        };
    }

    private static void appendStyledSegments(List<NameSegment> nameSegments, String var1, Style style) {
        if (var1 != null && !var1.isEmpty()) {
            String var3 = Normalizer.normalize(var1, Form.NFKC);
            StringBuilder textBuilder = new StringBuilder();
            var map = serverGlyphs();
            int var6 = 0;
            while (var6 < var3.length()) {
                int var7 = var3.codePointAt(var6);
                var6 += Character.charCount(var7);
                Privilege privilege = SERVER_RANKS.get(var7);
                if (privilege != null) {
                    appendLegacySegments(nameSegments, textBuilder.toString(), styleColor(style));
                    textBuilder.setLength(0);
                    flushSegment(nameSegments, new StringBuilder(privilege.name()), privilege.color());
                } else {
                    String var9 = (String) map.get(var7);
                    if (var9 != null) {
                        textBuilder.append(var9);
                    } else {
                        String var10 = normalizeDecorativeCodePoint(var7);
                        if (var10 != null) {
                            textBuilder.append(var10);
                        } else {
                            int type = Character.getType(var7);
                            if (type != 18 && 
                                type != 19 && 
                                type != 0 && 
                                type != 16 && 
                                (!Character.isISOControl(var7) || 
                                Character.isWhitespace(var7))) {
                                textBuilder.appendCodePoint(var7);
                            }
                        }
                    }
                }
            }
            appendLegacySegments(nameSegments, textBuilder.toString(), styleColor(style));
        }
    }

    private static void appendLegacySegments(List<NameSegment> nameSegments, String var1, int var2) {
        String var12 = var1.replace("�", "").replaceAll("(^|\\s)\\?\\s+(?=[\\p{L}\\p{N}_])", "$1");
        int color = var2;
        StringBuilder textBuilder = new StringBuilder();
        for (int index = 0; index < var12.length(); index++) {
            char var6 = var12.charAt(index);
            if (var6 != 194 && var6 != 1042 || index + 1 >= var12.length() || var12.charAt(index + 1) != 167) {
                if (var6 == 167 && index + 1 < var12.length()) {
                    flushSegment(nameSegments, textBuilder, color);
                    char var7 = Character.toLowerCase(var12.charAt(++index));
                    if (var7 == '#' && index + 6 < var12.length()) {
                        String var8 = var12.substring(index + 1, index + 7);
                        try {
                            color = 0xFF000000 | Integer.parseInt(var8, 16);
                            index += 6;
                            continue;
                        } catch (NumberFormatException failure) {
                        }
                    }
                    if (var7 == 'x') {
                        StringBuilder textBuilder2 = new StringBuilder(6);
                        int var9;
                        for (var9 = index + 1; textBuilder2.length() < 6 && 
                            var9 + 1 < var12.length() && 
                            var12.charAt(var9) == 167; var9 += 2) {
                            textBuilder2.append(var12.charAt(var9 + 1));
                        }
                        if (textBuilder2.length() == 6) {
                            try {
                                color = 0xFF000000 | Integer.parseInt(textBuilder2.toString(), 16);
                                index = var9 - 1;
                                continue;
                            } catch (NumberFormatException failure2) {
                            }
                        }
                    }
                    ChatFormatting byCode = ChatFormatting.getByCode(var7);
                    if (byCode == ChatFormatting.RESET) {
                        color = var2;
                    } else if (byCode != null) {
                        TextColor textColor = TextColor.fromLegacyFormat(byCode);
                        if (textColor != null) {
                            color = 0xFF000000 | textColor.getValue();
                        }
                    }
                } else {
                    textBuilder.append(var6);
                }
            }
        }
        flushSegment(nameSegments, textBuilder, color);
    }

    private void readLegacyElement(JsonObject json, String var2, String var3) {
        JsonElement element = json.get(var2);
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
            if (element.getAsBoolean()) {
                this.elements.select(var3);
            } else {
                this.elements.deselect(var3);
            }
        }
    }

    private static String glyphKey(String var0, int var1, int var2) {
        return var0 + var1 + var2;
    }

    public static boolean shouldHideVanillaTag() {
        return ModuleManager.INSTANCE.getEnabled(NameTagsModule.class) != null;
    }

    private void drawGroupedPills(Render2DEvent event, ScreenPoint screenPoint, List<GroupedItemEntry> groupedItemEntries, float var4) {
        float var5;
        byte var6;
        if (groupedItemEntries.size() <= 4) {
            var5 = 1.0F;
            var6 = 4;
        } else if (groupedItemEntries.size() <= 8) {
            float var7 = (groupedItemEntries.size() - 4) / 4.0F;
            var5 = 1.0F - var7 * 0.12F;
            var6 = 4;
        } else if (groupedItemEntries.size() <= 16) {
            float var29 = (groupedItemEntries.size() - 8) / 8.0F;
            var5 = 0.88F - var29 * 0.14F;
            var6 = 5;
        } else {
            float var30 = Math.min(1.0F, (groupedItemEntries.size() - 16) / 14.0F);
            var5 = 0.74F - var30 * 0.12F;
            var6 = 6;
        }
        float width3 = var4 * var5;
        float var31 = 12.0F * width3;
        float var8 = 10.0F;
        float var9 = 38.0F;
        float var10 = 38.0F * width3;
        float var11 = 6.0F * width3;
        float var12 = 5.0F * width3;
        byte var13 = 30;
        boolean var14 = groupedItemEntries.size() > var13;
        int var15 = var14 ? var13 - 1 : groupedItemEntries.size();
        ArrayList<PillData> pillDatas = new ArrayList();
        for (int index = 0; index < var15; index++) {
            GroupedItemEntry groupedItemEntry = (GroupedItemEntry) groupedItemEntries.get(index);
            String label = groupedItemEntry.name + (groupedItemEntry.count > 1 ? " x" + groupedItemEntry.count : "");
            SdfFont fontForText = Fonts.getFontForText(label, 500);
            float var21 = fontForText.measureWidth(label, var31) / width3 + var8 * 2.0F;
            float width = (var9 + var21) * width3;
            pillDatas.add(new PillData(groupedItemEntry.stack, label, width));
        }
        if (var14) {
            int var32 = groupedItemEntries.size() - var15;
            String label2 = "+ ещё " + var32;
            SdfFont fontForText2 = Fonts.getFontForText(label2, 500);
            float width2 = (fontForText2.measureWidth(label2, var31) / width3 + var8 * 2.0F) * width3;
            pillDatas.add(new PillData(null, label2, width2));
        }
        ArrayList<ArrayList> lists = new ArrayList();
        ArrayList<PillData> pillDatas2 = new ArrayList();
        for (PillData pillData : pillDatas) {
            if (pillDatas2.size() >= var6) {
                lists.add(pillDatas2);
                pillDatas2 = new ArrayList();
            }
            pillDatas2.add(pillData);
        }
        if (!pillDatas2.isEmpty()) {
            lists.add(pillDatas2);
        }
        int var38 = lists.size();
        for (int index2 = 0; index2 < var38; index2++) {
            List<PillData> pillDatas3 = (List) lists.get(index2);
            float var43 = 0.0F;
            for (PillData pillData2 : pillDatas3) {
                var43 += pillData2.width;
            }
            var43 += (pillDatas3.size() - 1) * var11;
            float var45 = screenPoint.x() - var43 / 2.0F;
            float y = screenPoint.y() - (var38 - index2) * (var10 + var12);
            float x = var45;
            for (PillData pillData3 : pillDatas3) {
                if (pillData3.stack != null) {
                    this.drawItemPill(event, x, y, pillData3.stack, pillData3.label, pillData3.width, width3);
                } else {
                    this.drawOverflowPill(x, y, pillData3.label, pillData3.width, width3);
                }
                x += pillData3.width + var11;
            }
        }
    }

    private void drawSimpleTag(Render2DEvent event, Entity entity, String var3, Vec3 vector, float width) {
        Minecraft client = event.getClient();
        Vec3 vector2 = vector.add(0.0, EntityRenderGeometry.height(entity) + 0.25F, 0.0);
        ScreenPoint screenPoint = WorldProjection.projectToScreen(client, vector2);
        if (screenPoint != null) {
            String var30 = NameProtection.protect(var3);
            SdfFont fontForText = Fonts.getFontForText(var30, 500);
            float size = 12.0F * width;
            float var11 = 10.0F;
            float var12 = fontForText.measureWidth(var30, size) / width + var11 * 2.0F;
            String var13 = "";
            float var14 = 0.0F;
            if (this.elements.isSelected("Здоровье") && entity instanceof LivingEntity entity2) {
                var13 = String.valueOf((int) Math.ceil(ScoreboardHealthModule.getEffectiveHealth(entity2)));
                var14 = fontForText.measureWidth(var13 + "hp", size) / width + var11 * 2.0F;
            }
            boolean var31 = entity instanceof ItemEntity itemEntity && !itemEntity.getItem().isEmpty();
            float var32 = var31 ? 38.0F : 0.0F;
            float width2 = (var32 + var12 + var14) * width;
            float height = 38.0F * width;
            float x = screenPoint.x() - width2 / 2.0F;
            float y = screenPoint.y() - height;
            float var21 = 160.0F * width;
            if (!(x + width2 + var21 < 0.0F) && 
                !(x - var21 > client.getWindow()
                .getGuiScaledWidth()) && 
                !(y + height + var21 < 0.0F) && 
                !(y - var21 > client.getWindow()
                .getGuiScaledHeight())) {
                if (entity instanceof LivingEntity entity3) {
                    this.minimalRenderer.renderExtras(event, entity3, screenPoint.x(), y, width * 1.0909091F, this);
                }
                GuiRenderer.rect(x, y, width2, height)
                    .radius(12.0F * width)
                    .color(-651417817)
                    .blur(33.0F * width)
                    .blurTintScale(1.0F)
                    .draw();
                float x2 = x;
                if (var31) {
                    if (event.getGuiGraphicsExtractor() != null) {
                        float var23 = 22.0F * width;
                        float var24 = x + (38.0F * width - var23) / 2.0F;
                        float var25 = y + (height - var23) / 2.0F;
                        GuiRenderer.flush();
                        Matrix3x2fStack pose = event.getGuiGraphicsExtractor().pose();
                        pose.pushMatrix();
                        try {
                            pose.translate(var24, var25);
                            pose.scale(var23 / 16.0F);
                            event.getGuiGraphicsExtractor().item(((ItemEntity) entity).getItem(), 0, 0);
                        } finally {
                            pose.popMatrix();
                        }
                    }
                    x2 = x + 38.0F * width;
                    tagDivider(x2, y, width);
                }
                float y2 = fontForText.centeredTextY(y + height / 2.0F, size);
                GuiRenderer.text(x2 + var11 * width, y2, size, var30).font(fontForText).color(-460552).draw();
                float x3 = x2 + var12 * width;
                if (!var13.isEmpty()) {
                    tagDivider(x3, y, width);
                    float x4 = x3 + var11 * width;
                    GuiRenderer.text(x4, y2, size, var13).font(fontForText).color(-460552).draw();
                    GuiRenderer.text(x4 + fontForText.measureWidth(var13, size), y2, size, "hp")
                        .font(fontForText)
                        .color(AccentColors.getAccent())
                        .draw();
                }
            }
        }
    }

    private void clearTagCaches() {
        this.minimalRenderer.clear();
        this.itemsToCluster.clear();
        NAME_CACHE.clear();
        cachedFontResources = null;
        cachedServerGlyphs = Map.of();
    }

    private void drawTag(Render2DEvent event, AbstractClientPlayer player, Vec3 vector, float width) {
        Minecraft client = event.getClient();
        Vec3 vector2 = vector.add(0.0, EntityRenderGeometry.height(player) + 0.25F, 0.0);
        ScreenPoint screenPoint = WorldProjection.projectToScreen(client, vector2);
        if (screenPoint != null) {
            String text = profileName(player);
            CachedName cachedName = resolveNameSegments(player, text);
            boolean selected = this.elements.isSelected("Ранг");
            var nameSegments = selected ? cachedName.segments : cachedName.playerSegments;
            String var12 = selected ? cachedName.fullText : cachedName.playerText;
            SdfFont fontForText = Fonts.getFontForText(var12, 500);
            float size = 12.0F * width;
            float var15 = 10.0F;
            float var16 = 0.0F;
            if (this.segmentWidths.length < nameSegments.size()) {
                this.segmentWidths = new float[nameSegments.size()];
            }
            for (int index = 0; index < nameSegments.size(); index++) {
                this.segmentWidths[index] = fontForText.measureWidth(((NameSegment) nameSegments.get(index)).text(), size);
                var16 += this.segmentWidths[index];
            }
            float var41 = var16 / width + var15 * 2.0F;
            float var42 = this.elements.isSelected("Предметы") ? 144.0F : 0.0F;
            String var18 = this.elements.isSelected("Здоровье") ? String.valueOf((int) Math.ceil(ScoreboardHealthModule.getEffectiveHealth(player))) : "";
            float var19 = this.elements.isSelected("Здоровье") ? fontForText.measureWidth(var18 + "hp", size) / width + var15 * 2.0F : 0.0F;
            boolean shouldMark = GlobalsModule.shouldMark(player.getUUID());
            float var21 = shouldMark ? 43.0F : 0.0F;
            int topLeftColor = this.elements.isSelected("Индикатор Voice") ? cachedName.voiceColor : 0;
            float var23 = topLeftColor != 0 ? 18.0F : 0.0F;
            float width2 = (var23 + var21 + 38.0F + var41 + var42 + var19) * width;
            float height = 38.0F * width;
            float x = screenPoint.x() - width2 / 2.0F;
            float y = screenPoint.y() - height;
            float var28 = 160.0F * width;
            if (!(x + width2 + var28 < 0.0F) && 
                !(x - var28 > client.getWindow()
                .getGuiScaledWidth()) && 
                !(y + height + var28 < 0.0F) && 
                !(y - var28 > client.getWindow()
                .getGuiScaledHeight())) {
                this.minimalRenderer.renderExtras(event, player, screenPoint.x(), y, width * 1.0909091F, this);
                if (SpeakingNameTag.isSpeaking(player.getUUID())) {
                    SpeakingNameTag.draw(screenPoint.x(), y, width);
                }
                boolean friend = FriendManager.INSTANCE.isFriend(profileName(player));
                if (friend) {
                    GuiRenderer.rect(x, y, width2, height)
                        .radius(12.0F * width)
                        .color(-652789466)
                        .border(Math.max(1.0F, width), 1078648448)
                        .shadow(621853057, 10.0F * width)
                        .blur(33.0F * width)
                        .blurTintScale(1.0F)
                        .draw();
                    GuiRenderer.rect(x, y, width2, height).radius(12.0F * width).color(892654489, 403019369, 268728407, 621853057).draw();
                } else {
                    GuiRenderer.rect(x, y, width2, height)
                        .radius(12.0F * width)
                        .color(-651417817)
                        .blur(33.0F * width)
                        .blurTintScale(1.0F)
                        .draw();
                }
                float x2 = x;
                if (topLeftColor != 0) {
                    GuiRenderer.rect(x + 6.0F * width, y + height * 0.5F - 3.0F * width, 6.0F * width, 6.0F * width)
                        .radius(3.0F * width)
                        .color(topLeftColor)
                        .draw();
                    x2 = x + var23 * width;
                }
                if (shouldMark) {
                    GuiRenderer.texture(x2 + 13.0F * width, y + 11.5F * width, 18.0F * width, 15.0F * width, DAAMKY_LOGO).color(-1).draw();
                    x2 += 43.0F * width;
                    tagDivider(x2, y, width);
                }
                drawHead(player, x2 + 8.0F * width, y + 8.0F * width, 22.0F * width);
                float x3 = x2 + 38.0F * width;
                tagDivider(x3, y, width);
                float y2 = fontForText.centeredTextY(y + height / 2.0F, size);
                float x4 = x3 + var15 * width;
                for (int index2 = 0; index2 < nameSegments.size(); index2++) {
                    NameSegment nameSegment = (NameSegment) nameSegments.get(index2);
                    int color = nameSegment.color() != 0 ? nameSegment.color() : -460552;
                    GuiRenderer.text(x4, y2, size, nameSegment.text()).font(fontForText).color(color).draw();
                    x4 += this.segmentWidths[index2];
                }
                float x5 = x3 + var41 * width;
                if (this.elements.isSelected("Предметы")) {
                    tagDivider(x5, y, width);
                    for (int index3 = 0; index3 < EQUIPMENT_ORDER.length; index3++) {
                        ItemStack itemBySlot = player.getItemBySlot(EQUIPMENT_ORDER[index3]);
                        float var48 = x5 + (10 + index3 * 22) * width;
                        float var36 = y + 13.0F * width;
                        if (itemBySlot.isEmpty()) {
                            GuiRenderer.texture(
                                var48 + 3.0F * width, 
                                var36 + 3.0F * width, 
                                8.0F * width, 
                                8.0F * width, 
                                CROSS_ICON)
                                .color(-3685433)
                                .draw();
                        } else {
                            GuiRenderer.flush();
                            Matrix3x2fStack pose = event.getGuiGraphicsExtractor().pose();
                            pose.pushMatrix();
                            try {
                                pose.translate(var48, var36);
                                pose.scale(12.0F * width / 16.0F);
                                event.getGuiGraphicsExtractor().item(itemBySlot, 0, 0);
                            } finally {
                                pose.popMatrix();
                            }
                        }
                    }
                    x5 += var42 * width;
                }
                if (this.elements.isSelected("Здоровье")) {
                    tagDivider(x5, y, width);
                    float x6 = x5 + var15 * width;
                    GuiRenderer.text(x6, y2, size, var18).font(fontForText).color(-460552).draw();
                    GuiRenderer.text(x6 + fontForText.measureWidth(var18, size), y2, size, "hp")
                        .font(fontForText)
                        .color(friend ? -11870592 : AccentColors.getAccent())
                        .draw();
                }
            }
        }
    }

    private static void protectNameSegments(List<NameSegment> nameSegments) {
        for (int index = 0; index < nameSegments.size(); index++) {
            NameSegment nameSegment = (NameSegment) nameSegments.get(index);
            String text = NameProtection.protect(nameSegment.text());
            if (!nameSegment.text().equals(text)) {
                nameSegments.set(index, new NameSegment(text, nameSegment.color()));
            }
        }
    }

    public static int voiceIndicatorColor(AbstractClientPlayer player) {
        return resolveNameSegments(player, profileName(player)).voiceColor;
    }

    private static String joinedSegments(List<NameSegment> nameSegments) {
        StringBuilder textBuilder = new StringBuilder();
        for (NameSegment nameSegment : nameSegments) {
            textBuilder.append(nameSegment.text());
        }
        return textBuilder.toString();
    }

    private static void drawHead(AbstractClientPlayer player, float x, float y, float width) {
        PlayerHeadRenderer.draw(x, y, width, player.getSkin().body().texturePath(), width * 0.2F, -1);
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clearTagCaches();
    }

    private static List<ItemStack> equipment(AbstractClientPlayer player) {
        ArrayList<ItemStack> stacks = new ArrayList(EQUIPMENT_ORDER.length);
        for (EquipmentSlot equipmentSlot : EQUIPMENT_ORDER) {
            ItemStack itemBySlot = player.getItemBySlot(equipmentSlot);
            if (!itemBySlot.isEmpty()) {
                stacks.add(itemBySlot);
            }
        }
        return stacks;
    }

    private static String jsonString(JsonObject json, String var1) {
        JsonElement element = json.get(var1);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
    }

    private static CachedName resolveNameSegments(AbstractClientPlayer player, String text2) {
        Minecraft client = Minecraft.getInstance();
        boolean var3 = client.player != null && player.getUUID().equals(client.player.getUUID());
        Component displayName = player.getDisplayName();
        if (var3) {
            displayName = StreamerModeModule.filterOwnTag(displayName);
        }
        Component text = null;
        if (client.getConnection() != null) {
            PlayerInfo playerInfo = client.getConnection().getPlayerInfo(player.getUUID());
            if (playerInfo != null) {
                text = playerInfo.getTabListDisplayName();
                if (text == null && playerInfo.getTeam() != null) {
                    text = PlayerTeam.formatNameForTeam(playerInfo.getTeam(), Component.literal(playerInfo.getProfile().name()));
                }
                if (var3 && text != null) {
                    text = StreamerModeModule.filterOwnTag((Component) text);
                }
            }
        }
        ResourceManager resourceManager = client.getResourceManager();
        String profileName = NameProtection.protect(text2);
        CachedName cachedName = NAME_CACHE.get(player.getId());
        if (cachedName != null && cachedName.matches(displayName, (Component) text, profileName, resourceManager)) {
            return cachedName;
        } else {
            var nameSegments = styledName(displayName, text2);
            var nameSegments2 = nameSegments;
            if (text != null) {
                var nameSegments3 = styledName((Component) text, text2);
                if (readablePrefixLength(nameSegments3, text2) > readablePrefixLength(nameSegments, text2)) {
                    nameSegments2 = nameSegments3;
                }
            }
            if (var3) {
                applyStreamerIdentity(nameSegments2, text2);
            }
            var nameSegments4 = List.copyOf(playerOnlySegments(nameSegments2, text2));
            CachedName cachedName2 = new CachedName(
                displayName != null ? displayName.copy() : null, 
                text != null ? text.copy() : null, 
                profileName, 
                resourceManager, 
                List.copyOf(nameSegments2), 
                nameSegments4, 
                joinedSegments(nameSegments2), 
                joinedSegments(nameSegments4), 
                NameProtection.cacheKey(), 
                tabVoiceColor((Component) text));
            NAME_CACHE.put(player.getId(), cachedName2);
            return cachedName2;
        }
    }

    public void readLegacyElements(JsonObject json) {
        if (!json.has(this.elements.getConfigKey())) {
            this.readLegacyElement(json, "Privilege", "Ранг");
            this.readLegacyElement(json, "Health", "Здоровье");
            this.readLegacyElement(json, "Items", "Предметы");
        }
    }

    private static void applyStreamerIdentity(List<NameSegment> nameSegments, String var1) {
        if (!nameSegments.isEmpty() && 
            var1 != null && 
            !var1.isBlank() && 
            (StreamerModeModule.replacesOwnDonate() || 
            StreamerModeModule.replacesOwnClan())) {
            StringBuilder textBuilder = new StringBuilder();
            for (NameSegment nameSegment : nameSegments) {
                textBuilder.append(nameSegment.text());
            }
            String var7 = textBuilder.toString();
            int var8 = var7.toLowerCase(Locale.ROOT).indexOf(var1.toLowerCase(Locale.ROOT));
            if (var8 >= 0) {
                int var5 = var8 + var1.length();
                ArrayList<NameSegment> nameSegments2 = new ArrayList();
                if (StreamerModeModule.replacesOwnDonate()) {
                    nameSegments2.add(new NameSegment(StreamerModeModule.selectedDonateName(), -921608));
                } else {
                    appendSegmentRange(nameSegments2, nameSegments, 0, var8);
                    trimTrailingWhitespace(nameSegments2);
                }
                if (!nameSegments2.isEmpty()) {
                    nameSegments2.add(new NameSegment(" ", -921608));
                }
                appendSegmentRange(nameSegments2, nameSegments, var8, var5);
                if (StreamerModeModule.replacesOwnClan()) {
                    nameSegments2.add(new NameSegment(" бурмалда", -11141121));
                } else {
                    appendSegmentRange(nameSegments2, nameSegments, var5, var7.length());
                }
                nameSegments.clear();
                nameSegments.addAll(nameSegments2);
            }
        }
    }

    @Override
    public void onEnable() {
        this.clearTagCaches();
    }

    static int tabVoiceColor(Component text) {
        if (text == null) {
            return 0;
        } else {
            ArrayList<NameSegment> nameSegments = new ArrayList();
            text.visit((style, var2) -> {
                appendLegacySegments(nameSegments, var2, styleColor(style));
                return Optional.empty();
            }, Style.EMPTY);
            for (NameSegment nameSegment : nameSegments) {
                int var4 = 0;
                while (var4 < nameSegment.text().length()) {
                    int var5 = nameSegment.text().codePointAt(var4);
                    var4 += Character.charCount(var5);
                    if (!Character.isWhitespace(var5) && Character.getType(var5) != 16) {
                        if (var5 == 128994) {
                            return -11141291;
                        }
                        if (var5 == 128308) {
                            return -43691;
                        }
                        boolean var6 = switch(var5) {
                            case 43, 8226, 8729, 9210, 9642, 9673, 9675, 9679, 9702, 9898, 9899, 11044 ->
                                true;
                            default ->
                                false;
                        };
                        if (!var6) {
                            return 0;
                        }
                        int var7 = nameSegment.color();
                        int var8 = var7 >> 16 & 0xFF;
                        int var9 = var7 >> 8 & 0xFF;
                        int var10 = var7 & 0xFF;
                        if ((var8 <= var9 + 40 || var8 <= var10 + 40) && (var9 <= var8 + 40 || var9 <= var10 + 40)) {
                            return 0;
                        }
                        return var7;
                    }
                }
            }
            return 0;
        }
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (!this.design.is("Минимализм")) {
            GuiRenderer.withEffects(!this.removeGlowBlur.getValue(), () -> this.renderTags(event));
        }
    }

    private static boolean isListedPlayer(AbstractClientPlayer player, PlayerInfo playerInfo, Collection<PlayerInfo> playerInfos) {
        return playerInfo != null && playerInfos.contains(playerInfo);
    }

    private static void trimTrailingWhitespace(List<NameSegment> nameSegments) {
        while (!nameSegments.isEmpty()) {
            NameSegment last = (NameSegment) nameSegments.getLast();
            int var2 = last.text().length();
            while (var2 > 0 && Character.isWhitespace(last.text().charAt(var2 - 1))) {
                var2--;
            }
            if (var2 != 0) {
                if (var2 < last.text().length()) {
                    nameSegments.set(nameSegments.size() - 1, new NameSegment(last.text().substring(0, var2), last.color()));
                }
                return;
            }
            nameSegments.removeLast();
        }
    }

    private static int rankPrefixEnd(String var0) {
        int var1 = 0;
        while (var1 < var0.length() && Character.isWhitespace(var0.charAt(var1))) {
            var1++;
        }
        int var2 = -1;
        for (Privilege privilege : SERVER_RANKS.values()) {
            if (var0.regionMatches(true, var1, privilege.name(), 0, privilege.name().length())) {
                var2 = Math.max(var2, var1 + privilege.name().length());
            }
        }
        return var2;
    }

    public NameTagsModule() {
        super("NameTags", "Draws styled nametags above entities", ModuleCategory.VISUAL, -1);
        this.removeGlowBlur = this.register(new BooleanSetting("Удалять свечение/блюр", false).visibleWhen(() -> this.design.is("Максимализм")));
        this.distance = this.register(new NumberSetting("Distance", 64.0, 16.0, 128.0, 8.0, " blocks"));
        this.targets = this.register(new MultiSelectSetting(
            "Targets", 
            List.of("Players", "Friends", "Naked", "Self"), 
            "Players", 
            "Friends", 
            "Naked", 
            "Animals", 
            "Monsters", 
            "Items", 
            "Self"));
        this.minimalRenderer = new NameTagDetails();
        this.itemsToCluster = new ArrayList<>();
        this.segmentWidths = new float[8];
    }

    private static void insertSpaceBeforeProfileName(List<NameSegment> nameSegments, String var1) {
        if (var1 != null && !var1.isBlank() && !nameSegments.isEmpty()) {
            StringBuilder textBuilder = new StringBuilder();
            for (NameSegment nameSegment : nameSegments) {
                textBuilder.append(nameSegment.text());
            }
            int var11 = textBuilder.indexOf(var1);
            if (var11 > 0 && !Character.isWhitespace(textBuilder.charAt(var11 - 1))) {
                int var12 = 0;
                for (int index = 0; index < nameSegments.size(); index++) {
                    NameSegment nameSegment2 = (NameSegment) nameSegments.get(index);
                    int var7 = var12 + nameSegment2.text().length();
                    if (var11 <= var7) {
                        int var8 = var11 - var12;
                        if (var8 == 0) {
                            nameSegments.add(index, new NameSegment(" ", nameSegment2.color()));
                        } else if (var8 == nameSegment2.text().length()) {
                            nameSegments.add(index + 1, new NameSegment(" ", nameSegment2.color()));
                        } else {
                            String text = nameSegment2.text().substring(0, var8);
                            String text2 = nameSegment2.text().substring(var8);
                            nameSegments.set(index, new NameSegment(text, nameSegment2.color()));
                            nameSegments.add(index + 1, new NameSegment(" ", nameSegment2.color()));
                            nameSegments.add(index + 2, new NameSegment(text2, nameSegment2.color()));
                        }
                        return;
                    }
                    var12 = var7;
                }
            }
        }
    }

    private static void appendSegmentRange(List<NameSegment> nameSegments, List<NameSegment> nameSegments2, int var2, int var3) {
        int var4 = 0;
        for (NameSegment nameSegment : nameSegments2) {
            int var8 = var4 + nameSegment.text().length();
            int var9 = Math.max(var2, var4);
            int var10 = Math.min(var3, var8);
            if (var9 < var10) {
                nameSegments.add(new NameSegment(nameSegment.text().substring(var9 - var4, var10 - var4), nameSegment.color()));
            }
            var4 = var8;
        }
    }

    private static int styleColor(Style style) {
        return style != null && style.getColor() != null ? 0xFF000000 | style.getColor().getValue() : -921608;
    }

    private static int readablePrefixLength(List<NameSegment> nameSegments, String var1) {
        StringBuilder textBuilder = new StringBuilder();
        for (NameSegment nameSegment : nameSegments) {
            textBuilder.append(nameSegment.text());
        }
        String var7 = textBuilder.toString();
        if (var1 != null && !var1.isBlank()) {
            int var8 = var7.toLowerCase(Locale.ROOT).indexOf(var1.toLowerCase(Locale.ROOT));
            if (var8 >= 0) {
                var7 = var7.substring(0, var8);
            }
        }
        int var9 = 0;
        int var5 = 0;
        while (var5 < var7.length()) {
            int var6 = var7.codePointAt(var5);
            var5 += Character.charCount(var6);
            if (Character.isLetterOrDigit(var6)) {
                var9++;
            }
        }
        return var9;
    }

    private static void flushSegment(List<NameSegment> nameSegments, StringBuilder textBuilder, int color) {
        if (!textBuilder.isEmpty()) {
            String text = textBuilder.toString();
            textBuilder.setLength(0);
            if (!nameSegments.isEmpty() && ((NameSegment) nameSegments.getLast()).color() == color) {
                NameSegment nameSegment = (NameSegment) nameSegments.removeLast();
                nameSegments.add(new NameSegment(nameSegment.text() + text, color));
            } else {
                nameSegments.add(new NameSegment(text, color));
            }
        }
    }

    @Subscribe
    public void onResourceReload(ResourceReloadEvent event) {
        this.clearTagCaches();
    }

    private void renderTags(Render2DEvent event) {
        Minecraft client = event.getClient();
        if (client != null && client.level != null && client.player != null) {
            float gameTimeDeltaPartialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            float var4 = (float) (1.1F * this.scale.getValue() / client.getWindow().getGuiScale());
            double var5 = this.distance.getValue() * this.distance.getValue();
            ClientPacketListener connection = client.getConnection();
            if (connection != null) {
                var listedOnlinePlayers = connection.getListedOnlinePlayers();
                for (AbstractClientPlayer player : client.level.players()) {
                    if ((player == client.player || 
                        FakePlayers.isFakePlayer(player) || 
                        isListedPlayer(player, connection.getPlayerInfo(player.getUUID()), listedOnlinePlayers)) && 
                        (player == client.player ? this.targets.isSelected("Self") && 
                        !client.options.getCameraType()
                        .isFirstPerson() : this.targets.isSelected("Players") && 
                        (!FriendManager.INSTANCE.isFriend(profileName(player)) || 
                        this.targets.isSelected("Friends")) && 
                        (player.getArmorValue() != 0 || 
                        this.targets.isSelected("Naked"))) && 
                        !player.isRemoved() && 
                        player.isAlive() && 
                        !player.isSpectator() && 
                        !(client.player.distanceToSqr(player) > var5)) {
                        Vec3 vector = WorldProjection.interpolatedPosition(player, gameTimeDeltaPartialTick);
                        double var12 = vector.distanceTo(client.gameRenderer.mainCamera().position());
                        this.drawTag(event, player, vector, var4 * distanceScale(var12));
                    }
                }
                if (this.targets.isSelected("Animals") || this.targets.isSelected("Monsters") || this.targets.isSelected("Items")) {
                    this.itemsToCluster.clear();
                    for (Entity entity : client.level.entitiesForRendering()) {
                        if (entity != null && 
                            entity != client.player && 
                            !(entity instanceof AbstractClientPlayer) && 
                            !(entity instanceof ArmorStand) && 
                            !entity.isRemoved()) {
                            if (entity instanceof LivingEntity entity2) {
                                if (entity2.isAlive() && !entity2.isSpectator()) {
                                    boolean var13 = entity2 instanceof Animal || 
                                        entity2 instanceof AmbientCreature || 
                                        entity2 instanceof Villager;
                                    if ((!var13 || 
                                        this.targets.isSelected("Animals")) && 
                                        (var13 || 
                                        this.targets.isSelected("Monsters")) && 
                                        !(client.player.distanceToSqr(entity) > var5)) {
                                        Vec3 vector2 = WorldProjection.interpolatedPosition(entity, gameTimeDeltaPartialTick);
                                        double var15 = vector2.distanceTo(client.gameRenderer.mainCamera().position());
                                        this.drawSimpleTag(
                                            event, 
                                            entity, 
                                            entity2.getName()
                                            .getString(), 
                                            vector2, 
                                            var4 * distanceScale(var15));
                                    }
                                }
                            } else if (entity instanceof ItemEntity itemEntity && this.targets.isSelected("Items")) {
                                ItemStack item = itemEntity.getItem();
                                if (!item.isEmpty() && !(client.player.distanceToSqr(entity) > var5)) {
                                    if (this.groupItems.getValue()) {
                                        this.itemsToCluster.add(itemEntity);
                                    } else {
                                        String var23 = AuctionText.displayText(item.getHoverName()
                                            .getString()) + (item.getCount() > 1 ? " x" + item.getCount() : "");
                                        Vec3 vector3 = WorldProjection.interpolatedPosition(entity, gameTimeDeltaPartialTick);
                                        double var16 = vector3.distanceTo(client.gameRenderer.mainCamera().position());
                                        this.drawSimpleTag(event, entity, var23, vector3, var4 * distanceScale(var16));
                                    }
                                }
                            }
                        }
                    }
                    if (this.groupItems.getValue() && !this.itemsToCluster.isEmpty()) {
                        this.renderGroupedItems(event, this.itemsToCluster, gameTimeDeltaPartialTick, var4);
                    }
                    this.itemsToCluster.clear();
                }
            }
        }
    }

    private static Entry<Integer, Privilege> rank(char var0, String name, int var2, int var3, int var4) {
        return Map.entry(Integer.valueOf(var0), new Privilege(name, 0xFF000000 | var2 << 16 | var3 << 8 | var4));
    }

    private void drawOverflowPill(float x, float y, String var3, float width, float var5) {
        float height = 38.0F * var5;
        GuiRenderer.rect(x, y, width, height).radius(12.0F * var5).color(-651417817).blur(33.0F * var5).blurTintScale(1.0F).draw();
        SdfFont fontForText = Fonts.getFontForText(var3, 500);
        float size = 12.0F * var5;
        float x2 = x + (width - fontForText.measureWidth(var3, size)) / 2.0F;
        float y2 = fontForText.centeredTextY(y + height / 2.0F, size);
        GuiRenderer.text(x2, y2, size, var3).font(fontForText).color(-3355444).draw();
    }

    private static void tagDivider(float x, float y, float width) {
        GuiRenderer.rect(x, y, width, 38.0F * width).color(318767103).draw();
    }

    private static void stripLeadingDecoration(List<NameSegment> nameSegments) {
        while (!nameSegments.isEmpty()) {
            NameSegment first = (NameSegment) nameSegments.getFirst();
            int var2 = 0;
            while (var2 < first.text().length()) {
                int var3 = first.text().codePointAt(var2);
                if (Character.isLetterOrDigit(var3) || var3 == 91 || var3 == 40) {
                    break;
                }
                var2 += Character.charCount(var3);
            }
            if (var2 < first.text().length()) {
                if (var2 > 0) {
                    nameSegments.set(0, new NameSegment(first.text().substring(var2), first.color()));
                }
                return;
            }
            nameSegments.removeFirst();
        }
    }

    public static List<NameSegment> minimalName(AbstractClientPlayer player, boolean var1) {
        CachedName cachedName = resolveNameSegments(player, profileName(player));
        return var1 ? cachedName.segments : cachedName.playerSegments;
    }

    private void renderGroupedItems(Render2DEvent event, List<ItemEntity> itemEntities, float var3, float var4) {
        Minecraft client = event.getClient();
        ArrayList<ItemCluster> itemClusters = new ArrayList();
        double var7 = 9.0;
        for (ItemEntity itemEntity : itemEntities) {
            Vec3 vector = itemEntity.position();
            ItemCluster itemCluster = null;
            double var13 = var7;
            for (ItemCluster itemCluster2 : itemClusters) {
                double var17 = itemCluster2.roughCenter.distanceToSqr(vector);
                if (var17 < var13) {
                    var13 = var17;
                    itemCluster = itemCluster2;
                }
            }
            if (itemCluster != null) {
                itemCluster.add(itemEntity);
            } else {
                itemClusters.add(new ItemCluster(itemEntity));
            }
        }
        for (ItemCluster itemCluster3 : itemClusters) {
            double var35 = 0.0;
            double var36 = 0.0;
            double var37 = 0.0;
            double var38 = 0.0;
            for (ItemEntity itemEntity2 : itemCluster3.items) {
                Vec3 vector2 = WorldProjection.interpolatedPosition(itemEntity2, var3);
                var35 += vector2.x;
                var36 += vector2.y;
                var37 += vector2.z;
                var38 = Math.max(var38, (double) itemEntity2.getBbHeight());
            }
            int var39 = itemCluster3.items.size();
            Vec3 vector3 = new Vec3(var35 / var39, var36 / var39, var37 / var39);
            double var41 = vector3.distanceTo(client.gameRenderer.mainCamera().position());
            float var23 = var4 * distanceScale(var41);
            Vec3 vector4 = vector3.add(0.0, var38 + 0.25, 0.0);
            ScreenPoint screenPoint = WorldProjection.projectToScreen(client, vector4);
            if (screenPoint != null) {
                LinkedHashMap<String, GroupedItemEntry> map = new LinkedHashMap();
                for (ItemEntity itemEntity3 : itemCluster3.items) {
                    ItemStack item = itemEntity3.getItem();
                    if (!item.isEmpty()) {
                        String name = AuctionText.displayText(NameProtection.protect(item.getHoverName().getString()));
                        String var31 = item.getItem().toString() + ":" + name;
                        GroupedItemEntry groupedItemEntry = (GroupedItemEntry) map.get(var31);
                        if (groupedItemEntry != null) {
                            groupedItemEntry.count = groupedItemEntry.count + item.getCount();
                        } else {
                            map.put(var31, new GroupedItemEntry(item, name, item.getCount()));
                        }
                    }
                }
                if (!map.isEmpty()) {
                    ArrayList<GroupedItemEntry> groupedItemEntries = new ArrayList<>(map.values());
                    groupedItemEntries.sort((groupedItemEntry2, groupedItemEntry3) -> Integer.compare(groupedItemEntry3.count, groupedItemEntry2.count));
                    this.drawGroupedPills(event, screenPoint, groupedItemEntries, var23);
                }
            }
        }
    }

    private static void useProfileName(List<NameSegment> nameSegments, String text) {
        if (text != null && !text.isBlank()) {
            StringBuilder textBuilder = new StringBuilder();
            for (NameSegment nameSegment : nameSegments) {
                textBuilder.append(nameSegment.text());
            }
            String var11 = textBuilder.toString();
            if (var11.toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT))) {
                insertSpaceBeforeProfileName(nameSegments, text);
            } else {
                int var12 = rankPrefixEnd(var11);
                if (var12 < 0) {
                    for (int index = var11.length() - 1; index >= 0; index--) {
                        if (Character.isWhitespace(var11.charAt(index))) {
                            var12 = index;
                            break;
                        }
                    }
                }
                int color = nameSegments.isEmpty() ? -921608 : ((NameSegment) nameSegments.getLast()).color();
                ArrayList<NameSegment> nameSegments2 = new ArrayList();
                int var7 = Math.max(0, var12);
                for (NameSegment nameSegment2 : nameSegments) {
                    if (var7 <= 0) {
                        break;
                    }
                    int var10 = Math.min(var7, nameSegment2.text().length());
                    if (var10 > 0) {
                        nameSegments2.add(new NameSegment(nameSegment2.text().substring(0, var10), nameSegment2.color()));
                    }
                    var7 -= var10;
                }
                trimTrailingWhitespace(nameSegments2);
                nameSegments.clear();
                nameSegments.addAll(nameSegments2);
                if (!nameSegments.isEmpty()) {
                    nameSegments.add(new NameSegment(" ", color));
                }
                nameSegments.add(new NameSegment(text, color));
            }
        }
    }

    public static Privilege resolvePrivilege(AbstractClientPlayer player) {
        Minecraft client = Minecraft.getInstance();
        boolean var2 = client.player != null && player.getUUID().equals(client.player.getUUID());
        if (var2 && StreamerModeModule.replacesOwnDonate()) {
            return new Privilege(StreamerModeModule.selectedDonateName(), -921608);
        } else {
            CachedName cachedName = resolveNameSegments(player, profileName(player));
            if (cachedName != null && !cachedName.segments.isEmpty()) {
                for (NameSegment nameSegment : cachedName.segments) {
                    String var6 = nameSegment.text().trim();
                    for (Privilege privilege : SERVER_RANKS.values()) {
                        if (var6.equalsIgnoreCase(privilege.name())) {
                            return privilege;
                        }
                    }
                }
                String var12 = profileName(player);
                String var13 = NameProtection.protect(var12);
                for (NameSegment nameSegment2 : cachedName.segments) {
                    String var16 = nameSegment2.text().trim();
                    if (!var16.isEmpty() && !var16.equalsIgnoreCase(var12) && !var16.equalsIgnoreCase(var13)) {
                        String name = var16.replaceAll("[\\[\\]()<>]", "").trim();
                        if (!name.isEmpty()) {
                            for (Privilege privilege2 : SERVER_RANKS.values()) {
                                if (name.equalsIgnoreCase(privilege2.name())) {
                                    return privilege2;
                                }
                            }
                            return new Privilege(name, nameSegment2.color());
                        }
                    }
                }
                return null;
            } else {
                return null;
            }
        }
    }

    private static void rebuildServerGlyphs(ResourceManager cachedFontResources2) {
        HashMap<String, Integer> map = new HashMap();
        HashMap<String, Integer> map2 = new HashMap();
        var map3 = cachedFontResources2.listResourceStacks("font", identifier -> identifier.getPath().endsWith(".json"));
        for (List<Resource> resources : map3.values()) {
            for (Resource resource : resources) {
                try (InputStreamReader inputStreamReader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                    JsonObject asJsonObject = JsonParser.parseReader(inputStreamReader).getAsJsonObject();
                    JsonArray asJsonArray = asJsonObject.getAsJsonArray("providers");
                    if (asJsonArray != null) {
                        for (JsonElement element : asJsonArray) {
                            if (element.isJsonObject()) {
                                JsonObject asJsonObject2 = element.getAsJsonObject();
                                if ("bitmap".equals(jsonString(asJsonObject2, "type"))) {
                                    String var14 = jsonString(asJsonObject2, "file");
                                    JsonArray asJsonArray2 = asJsonObject2.getAsJsonArray("chars");
                                    if (var14 != null && asJsonArray2 != null) {
                                        for (int index = 0; index < asJsonArray2.size(); index++) {
                                            String asString = asJsonArray2.get(index).getAsString();
                                            int var18 = 0;
                                            for (int index2 = 0; index2 < asString.length(); var18++) {
                                                int var20 = asString.codePointAt(index2);
                                                index2 += Character.charCount(var20);
                                                if (var20 != 0) {
                                                    String var21 = glyphKey(var14, index, var18);
                                                    if (var20 >= 32 && var20 <= 126) {
                                                        map.putIfAbsent(var21, var20);
                                                    } else {
                                                        map2.putIfAbsent(var21, var20);
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception failure) {
                }
            }
        }
        HashMap<Integer, String> map4 = new HashMap();
        for (Entry entry : map2.entrySet()) {
            Integer var28 = (Integer) map.get(entry.getKey());
            if (var28 != null) {
                map4.put((Integer) entry.getValue(), new String(Character.toChars(var28)));
            }
        }
        cachedFontResources = cachedFontResources2;
        cachedServerGlyphs = Map.copyOf(map4);
    }

    private static float distanceScale(double var0) {
        return Math.max(0.5F, (float) (1.0 / Math.sqrt(1.0 + var0 * var0 / 144.0)));
    }

    private static String profileName(AbstractClientPlayer player) {
        if (player == null) {
            return "";
        } else {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.getConnection() != null) {
                PlayerInfo playerInfo = client.getConnection().getPlayerInfo(player.getUUID());
                if (playerInfo != null && 
                    playerInfo.getProfile() != null && 
                    playerInfo.getProfile()
                    .name() != null && 
                    !playerInfo.getProfile()
                    .name()
                    .isBlank()) {
                    return playerInfo.getProfile().name();
                }
            }
            return player.getGameProfile().name();
        }
    }

    public static List<NameSegment> readableNotificationText(Component text, String var1) {
        ArrayList list = new ArrayList();
        if (text == null) {
            return List.of();
        } else {
            text.visit((style, var2x) -> {
                appendStyledSegments(list, var2x, style);
                return Optional.empty();
            }, Style.EMPTY);
            stripLeadingDecoration(list);
            insertSpaceBeforeProfileName(list, var1);
            return List.copyOf(list);
        }
    }

    // $VF: Removed empty exception range
    private void drawItemPill(Render2DEvent event, float x, float y, ItemStack stack, String var5, float width, float width2) {
        float height = 38.0F * width2;
        GuiRenderer.rect(x, y, width, height).radius(12.0F * width2).color(-651417817).blur(33.0F * width2).blurTintScale(1.0F).draw();
        if (event.getGuiGraphicsExtractor() != null && stack != null && !stack.isEmpty()) {
            float var9 = 22.0F * width2;
            float var10 = x + (38.0F * width2 - var9) / 2.0F;
            float var11 = y + (height - var9) / 2.0F;
            GuiRenderer.flush();
            Matrix3x2fStack pose = event.getGuiGraphicsExtractor().pose();
            pose.pushMatrix();
            try {
                pose.translate(var10, var11);
                pose.scale(var9 / 16.0F);
                event.getGuiGraphicsExtractor().item(stack, 0, 0);
            } finally {
                pose.popMatrix();
            }
        }
        float x2 = x + 38.0F * width2;
        tagDivider(x2, y, width2);
        SdfFont fontForText = Fonts.getFontForText(var5, 500);
        float size = 12.0F * width2;
        float var19 = 10.0F * width2;
        float y2 = fontForText.centeredTextY(y + height / 2.0F, size);
        GuiRenderer.text(x2 + var19, y2, size, var5).font(fontForText).color(-460552).draw();
    }

    private static List<NameSegment> styledName(Component text, String text2) {
        ArrayList<NameSegment> nameSegments = new ArrayList();
        if (text == null) {
            return nameSegments;
        } else {
            text.visit((style, var2x) -> {
                appendStyledSegments(nameSegments, var2x, style);
                return Optional.empty();
            }, Style.EMPTY);
            stripLeadingDecoration(nameSegments);
            useProfileName(nameSegments, text2);
            protectNameSegments(nameSegments);
            return nameSegments;
        }
    }

    private static List<NameSegment> playerOnlySegments(List<NameSegment> nameSegments, String var1) {
        if (var1 != null && !var1.isBlank()) {
            String text = NameProtection.protect(var1);
            StringBuilder textBuilder = new StringBuilder();
            for (NameSegment nameSegment : nameSegments) {
                textBuilder.append(nameSegment.text());
            }
            String var7 = textBuilder.toString();
            int var8 = var7.toLowerCase(Locale.ROOT).indexOf(text.toLowerCase(Locale.ROOT));
            if (var8 >= 0) {
                ArrayList<NameSegment> nameSegments2 = new ArrayList();
                appendSegmentRange(nameSegments2, nameSegments, var8, var8 + text.length());
                if (!nameSegments2.isEmpty()) {
                    return nameSegments2;
                }
            }
            return List.of(new NameSegment(text, -460552));
        } else {
            return nameSegments;
        }
    }

    // $VF: Removed empty exception range
    private static Map<Integer, String> serverGlyphs() {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return Map.of();
        } else {
            ResourceManager resourceManager = client.getResourceManager();
            if (resourceManager == cachedFontResources) {
                return cachedServerGlyphs;
            } else {
                synchronized (NameTagsModule.class) {
                    if (resourceManager == cachedFontResources) {
                        return cachedServerGlyphs;
                    } else {
                        rebuildServerGlyphs(resourceManager);
                        return cachedServerGlyphs;
                    }
                }
            }
        }
    }

    record CachedName(Component entityText, Component tabText, String profileName, ResourceManager resources, List<NameSegment> segments, List<NameSegment> playerSegments, String fullText, String playerText, Object protectionKey, int voiceColor) {

        private boolean matches(Component text, Component text2, String var3, ResourceManager resourceManager) {
            return this.protectionKey == NameProtection.cacheKey() && 
                this.resources == resourceManager && 
                Objects.equals(this.profileName, var3) && 
                Objects.equals(this.entityText, text) && 
                Objects.equals(this.tabText, text2);
        }
    }

    static final class GroupedItemEntry {

        final ItemStack stack;

        final String name;

        int count;

        GroupedItemEntry(ItemStack stack, String name, int count) {
            this.stack = stack;
            this.name = name;
            this.count = count;
        }
    }

    static final class ItemCluster {

        double sumY;

        Vec3 roughCenter;

        double sumZ;

        double sumX;

        final List<ItemEntity> items = new ArrayList<>();

        void add(ItemEntity itemEntity) {
            this.items.add(itemEntity);
            this.sumX = this.sumX + itemEntity.getX();
            this.sumY = this.sumY + itemEntity.getY();
            this.sumZ = this.sumZ + itemEntity.getZ();
            this.roughCenter = new Vec3(this.sumX / this.items.size(), this.sumY / this.items.size(), this.sumZ / this.items.size());
        }

        ItemCluster(ItemEntity itemEntity) {
            this.roughCenter = itemEntity.position();
            this.sumX = itemEntity.getX();
            this.sumY = itemEntity.getY();
            this.sumZ = itemEntity.getZ();
            this.items.add(itemEntity);
        }
    }

    public record NameSegment(String text, int color) {
    }

    record PillData(ItemStack stack, String label, float width) {
    }

    public record Privilege(String name, int color) {
    }
}
