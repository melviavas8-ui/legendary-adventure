package klodovka.klaifmvp.render.nametag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import klodovka.klaifmvp.autobuy.AuctionText;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.module.impl.misc.ScoreboardHealthModule;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule.NameSegment;
import klodovka.klaifmvp.render.EntityRenderGeometry;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenPoint;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.font.SdfFont.Bounds;
import klodovka.klaifmvp.render.font.SdfFont.Glyph;
import klodovka.klaifmvp.render.font.StyledTextLayout;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.PlayerHeadRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

public final class NameTagDetails {

    private static final int BACKGROUND = Integer.MIN_VALUE;

    private long scanTick;

    private static final Identifier DAAMKY_LOGO = Identifier.parse("daamky:textures/hud/logo.svg");

    private static final String FRIEND_PREFIX = "[F] ";

    private static final int FRIEND_BACKGROUND = -652789466;

    private final List<Entity> candidates = new ArrayList<>();

    private Entity observer;

    private Set<String> scanTargets;

    private static final EquipmentSlot[] SLOTS = new EquipmentSlot[] { EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND };

    private static final Map<String, String> ENCHANT_NAMES = Map.ofEntries(
        Map.entry("protection", "P"), 
        Map.entry("fire_protection", "FP"), 
        Map.entry("blast_protection", "BP"), 
        Map.entry("projectile_protection", "PP"), 
        Map.entry("unbreaking", "U"), 
        Map.entry("mending", "M"), 
        Map.entry("thorns", "T"), 
        Map.entry("feather_falling", "FF"), 
        Map.entry("depth_strider", "DS"), 
        Map.entry("frost_walker", "FW"), 
        Map.entry("respiration", "R"), 
        Map.entry("aqua_affinity", "A"), 
        Map.entry("sharpness", "S"), 
        Map.entry("smite", "Sm"), 
        Map.entry("fire_aspect", "FA"), 
        Map.entry("knockback", "K"), 
        Map.entry("looting", "L"), 
        Map.entry("sweeping_edge", "SW"), 
        Map.entry("efficiency", "E"), 
        Map.entry("fortune", "F"), 
        Map.entry("silk_touch", "ST"), 
        Map.entry("power", "Pw"), 
        Map.entry("punch", "Pu"), 
        Map.entry("flame", "Fl"), 
        Map.entry("infinity", "I"), 
        Map.entry("quick_charge", "QC"), 
        Map.entry("multishot", "MS"), 
        Map.entry("piercing", "Pi"), 
        Map.entry("loyalty", "Ly"), 
        Map.entry("riptide", "Rt"), 
        Map.entry("impaling", "Im"), 
        Map.entry("channeling", "Ch"), 
        Map.entry("density", "D"), 
        Map.entry("breach", "B"), 
        Map.entry("wind_burst", "WB"), 
        Map.entry("soul_speed", "SS"), 
        Map.entry("swift_sneak", "SN"), 
        Map.entry("binding_curse", "BC"), 
        Map.entry("vanishing_curse", "VC"));

    private double scanRange;

    private final Map<Integer, klodovka.klaifmvp.render.nametag.NameTagDetails.Entry> labels = new LinkedHashMap<Integer, klodovka.klaifmvp.render.nametag.NameTagDetails.Entry>(128, 0.75F, true) {

        {
            Objects.requireNonNull(NameTagDetails.this);
        }

        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Integer, klodovka.klaifmvp.render.nametag.NameTagDetails.Entry> entry) {
            return this.size() > 1024;
        }
    };

    private static final int WHITE = -921103;

    private ClientLevel level;

    private static final int FRIEND_PREFIX_COLOR = -7278960;

    private static final float TEXT_SIZE = 10.0F;

    private static void smallText(Line line, float var1, float var2, float var3) {
        float size = 10.0F * var3;
        GuiRenderer.text(var1 - line.width * var3 * 0.5F, line.font.centeredTextY(var2 + size * 0.5F, size), size, line.text)
            .font(line.font)
            .color(-921103)
            .draw();
    }

    // $VF: Removed empty exception range
    public void renderExtras(Render2DEvent event, LivingEntity entity, float var3, float var4, float var5, NameTagsModule nameTagsModule) {
        if (nameTagsModule.elements.isSelected("Зачарования") || nameTagsModule.elements.isSelected("Зелья")) {
            Minecraft client = event.getClient();
            GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
            if (guiGraphicsExtractor != null && client != null && client.level != null) {
                klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entry = this.entry(client, entity, nameTagsModule);
                GuiRenderer.flush();
                Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                pose.pushMatrix();
                try {
                    pose.translate(var3, var4);
                    pose.scale(var5, var5);
                    drawDetails(guiGraphicsExtractor, entry, 0.0F, 0.0F, nameTagsModule, false);
                } finally {
                    pose.popMatrix();
                }
            }
        }
    }

    public NameTagDetails() {
        this.scanTick = Long.MIN_VALUE;
    }

    private klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entry(Minecraft client, Entity entity, NameTagsModule nameTagsModule) {
        klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entry = this.entryFor(entity);
        var elements = nameTagsModule.elements.getValue();
        Object protectionKey = NameProtection.cacheKey();
        ResourceManager resources = client.getResourceManager();
        long tick = client.player.tickCount;
        boolean var10 = entry.font == null || 
            entry.resources != resources || 
            entry.protectionKey != protectionKey || 
            !Objects.equals(entry.elements, elements);
        if (!var10 && entry.tick == tick) {
            return entry;
        } else {
            entry.tick = tick;
            entry.resources = resources;
            entry.protectionKey = protectionKey;
            entry.elements = elements;
            int amount = elements.contains("Здоровье") && 
                entity instanceof LivingEntity entity2 ? Math.max(0, (int) Math.ceil(ScoreboardHealthModule.getEffectiveHealth(entity2))) : -1;
            Object var11;
            if (entity instanceof AbstractClientPlayer player) {
                var11 = NameTagsModule.minimalName(player, elements.contains("Ранг"));
                entry.voiceColor = elements.contains("Индикатор Voice") ? NameTagsModule.voiceIndicatorColor(player) : 0;
            } else if (entity instanceof ItemEntity itemEntity) {
                var11 = itemEntity.getItem().getHoverName();
                amount = itemEntity.getItem().getCount();
            } else {
                var11 = entity.getName();
            }
            if (var10 || !Objects.equals(entry.nameKey, var11) || entry.amount != amount) {
                ArrayList<NameSegment> nameSegments = new ArrayList();
                if (entity instanceof AbstractClientPlayer) {
                    nameSegments.addAll(NameTagsModule.minimalName((AbstractClientPlayer) entity, elements.contains("Ранг")));
                } else {
                    String text3 = AuctionText.displayText(NameProtection.protect(((Component) var11).getString()));
                    nameSegments.add(new NameSegment(text3, -921103));
                }
                int nameSegmentCount = nameSegments.size();
                if (entity instanceof ItemEntity) {
                    nameSegments.add(new NameSegment(" x" + amount, -2236963));
                } else if (amount >= 0) {
                    nameSegments.add(new NameSegment(" [", -5592406));
                    nameSegments.add(new NameSegment(Integer.toString(amount), -43691));
                    nameSegments.add(new NameSegment("]", -5592406));
                }
                entry.nameKey = var11 instanceof Component text ? text.copy() : var11;
                entry.amount = amount;
                StringBuilder textBuilder = new StringBuilder();
                int var16 = 0;
                for (int index = 0; index < nameSegments.size(); index++) {
                    textBuilder.append(((NameSegment) nameSegments.get(index)).text());
                    if (index < nameSegmentCount) {
                        var16 = textBuilder.length();
                    }
                }
                entry.font = Fonts.getFontForText(textBuilder.toString(), 500);
                float var40 = Float.POSITIVE_INFINITY;
                float var18 = Float.NEGATIVE_INFINITY;
                float var19 = Float.POSITIVE_INFINITY;
                float var20 = Float.NEGATIVE_INFINITY;
                float var21 = Float.POSITIVE_INFINITY;
                float var22 = Float.NEGATIVE_INFINITY;
                float var23 = entry.font.ascender(10.0F);
                int var24 = 0;
                while (var24 < textBuilder.length()) {
                    int var25 = textBuilder.codePointAt(var24);
                    var24 += Character.charCount(var25);
                    Glyph glyph = entry.font.glyph(var25);
                    if (glyph != null) {
                        Bounds bounds = glyph.planeBounds();
                        if (bounds != null) {
                            float var28 = var23 - bounds.top() * 10.0F;
                            float var29 = var23 - bounds.bottom() * 10.0F;
                            var40 = Math.min(var40, var28);
                            var18 = Math.max(var18, var29);
                            if (var24 <= var16) {
                                var19 = Math.min(var19, var28);
                                var20 = Math.max(var20, var29);
                            } else {
                                var21 = Math.min(var21, var28);
                                var22 = Math.max(var22, var29);
                            }
                        }
                    }
                }
                if (!Float.isFinite(var40) || !Float.isFinite(var18)) {
                    var40 = 0.0F;
                    var18 = entry.font.textHeight(10.0F);
                }
                entry.height = Math.max(10.0F, var18 - var40) + 4.0F;
                entry.textOffsetY = -(var40 + var18) * 0.5F;
                entry.nameSegmentCount = nameSegmentCount;
                entry.nameTextOffsetY = Float.isFinite(var19) && Float.isFinite(var20) ? -(var19 + var20) * 0.5F : entry.textOffsetY;
                if (entity instanceof ItemEntity && Float.isFinite(var21) && Float.isFinite(var22)) {
                    entry.textOffsetY = -(var21 + var22) * 0.5F;
                }
                entry.segments = List.copyOf(nameSegments);
                entry.segmentWidths = new float[nameSegments.size()];
                entry.width = 0.0F;
                for (int index2 = 0; index2 < nameSegments.size(); index2++) {
                    entry.segmentWidths[index2] = entry.font.measureWidth(((NameSegment) nameSegments.get(index2)).text(), 10.0F);
                    entry.width = entry.width + entry.segmentWidths[index2];
                }
            }
            if (entity instanceof LivingEntity entity3) {
                updateGear(entity3, entry, var10);
                entry.potions = elements.contains("Зелья") ? potionLines(entity3) : List.of();
            }
            boolean var33 = entity instanceof AbstractClientPlayer && 
                nameTagsModule.design.is("Минимализм") && 
                elements.contains("Левая/Правая рука");
            for (int index3 = 0; index3 < entry.hands.length; index3++) {
                HandName handName = entry.hands[index3];
                ItemStack stack = var33 ? entry.gear[index3 == 0 ? 0 : SLOTS.length - 1].stack : ItemStack.EMPTY;
                if (stack.isEmpty()) {
                    handName.name = null;
                    handName.label = null;
                } else {
                    MutableComponent text2 = Component.empty().withStyle(stack.getRarity().color()).append(stack.getHoverName());
                    if (var10 || !Objects.equals(handName.name, text2)) {
                        handName.name = text2.copy();
                        handName.label = StyledTextLayout.prepare(client, text2);
                    }
                }
            }
            return entry;
        }
    }

    private static Line line(String text) {
        SdfFont fontForText = Fonts.getFontForText(text, 500);
        return new Line(text, fontForText, fontForText.measureWidth(text, 10.0F));
    }

    private static List<Line> potionLines(LivingEntity entity) {
        if (entity.getActiveEffects().isEmpty()) {
            return List.of();
        } else {
            ArrayList<Line> lines = new ArrayList();
            for (MobEffectInstance mobEffectInstance : entity.getActiveEffects()) {
                if (lines.size() >= 8) {
                    break;
                }
                int var4 = Math.max(0, mobEffectInstance.getDuration() / 20);
                String var5 = mobEffectInstance.isInfiniteDuration() ? "∞" : var4 / 60 + ":" + (var4 % 60 < 10 ? "0" : "") + var4 % 60;
                String text = mobEffectInstance.getEffect()
                    .value()
                    .getDisplayName()
                    .getString() + " " + (mobEffectInstance.getAmplifier() + 1) + " " + var5;
                lines.add(line(text));
            }
            return lines;
        }
    }

    public static float labelScale(double var0, double var2, double var4) {
        float var6 = (float) (1.2 * (var0 * 1.125) / var4);
        return var6 * Math.max(0.8F, (float) (1.0 / Math.sqrt(1.0 + var2 / 144.0)));
    }

    public void clear() {
        this.candidates.clear();
        this.labels.clear();
        this.level = null;
        this.observer = null;
        this.scanTick = Long.MIN_VALUE;
        this.scanTargets = null;
    }

    public void render(Render2DEvent event, NameTagsModule nameTagsModule) {
        Minecraft client = event.getClient();
        GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
        if (client != null && 
            client.player != null && 
            client.level != null && 
            guiGraphicsExtractor != null && 
            client.getConnection() != null) {
            this.collectCandidates(client, nameTagsModule);
            GuiRenderer.flush();
            LevelRenderState levelRenderState = client.gameRenderer.gameRenderState().levelRenderState;
            float var6 = levelRenderState.cameraRenderState.initialized ? levelRenderState.worldPartialTicks : event.getDeltaTracker()
                .getGameTimeDeltaPartialTick(false);
            double var7 = nameTagsModule.distance.getValue() * nameTagsModule.distance.getValue();
            Vec3 vector = levelRenderState.cameraRenderState.pos;
            for (Entity entity : this.candidates) {
                if (!entity.isRemoved() && 
                    entity.level() == client.level && 
                    entity.isAlive() && 
                    !(client.player.distanceToSqr(entity) > var7) && 
                    (entity != client.player || 
                    !client.options.getCameraType()
                    .isFirstPerson()) && 
                    (!(entity instanceof ItemEntity itemEntity) || 
                    !itemEntity.getItem()
                    .isEmpty())) {
                    double var49 = Mth.lerp((double) var6, entity.xOld, entity.getX());
                    double var14 = Mth.lerp((double) var6, entity.yOld, entity.getY());
                    double var16 = Mth.lerp((double) var6, entity.zOld, entity.getZ());
                    ScreenPoint screenPoint = WorldProjection.projectToScreen(client, var49, var14 + EntityRenderGeometry.height(entity) + 0.25, var16);
                    boolean var19 = entity instanceof AbstractClientPlayer && nameTagsModule.elements.isSelected("Левая/Правая рука");
                    if (screenPoint != null || var19) {
                        double var20 = var49 - vector.x;
                        double var22 = var14 - vector.y;
                        double var24 = var16 - vector.z;
                        float var26 = labelScale(nameTagsModule.scale.getValue(), var20 * var20 + var22 * var22 + var24 * var24, client.getWindow()
                            .getGuiScale());
                        klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entry = this.entry(client, entity, nameTagsModule);
                        if (var19) {
                            drawHandNames(client, guiGraphicsExtractor, entry, var49, var14, var16, var26);
                        }
                        if (screenPoint != null) {
                            boolean var28 = entity instanceof AbstractClientPlayer player && GlobalsModule.shouldMark(player.getUUID());
                            float var50 = var28 ? 15.0F : 0.0F;
                            float var30 = entry.voiceColor != 0 ? 9.0F : 0.0F;
                            float var31 = entity instanceof AbstractClientPlayer ? 13.0F : 0.0F;
                            boolean var32 = entity instanceof AbstractClientPlayer player2 && 
                                FriendManager.INSTANCE.isFriend(player2.getGameProfile()
                                .name());
                            float var51 = var32 ? entry.font.measureWidth("[F] ", 10.0F) : 0.0F;
                            float width = entry.width + 6.0F + var50 + var30 + var31 + var51;
                            float height = entry.height;
                            float var36 = width * var26;
                            float var37 = height * var26;
                            float var38 = screenPoint.x() - var36 * 0.5F;
                            float var39 = screenPoint.y() - var37;
                            float var40 = Math.max(var36 * 0.5F, 60.0F * var26);
                            for (Line line : entry.potions) {
                                var40 = Math.max(var40, line.width * 0.4F * var26);
                            }
                            if (!(screenPoint.x() + var40 < 0.0F) && 
                                !(screenPoint.x() - var40 > client.getWindow()
                                .getGuiScaledWidth()) && 
                                !(var39 > client.getWindow()
                                .getGuiScaledHeight() + 160.0F * var26) && 
                                !(var39 + var37 < 0.0F)) {
                                Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                                pose.pushMatrix();
                                try {
                                    pose.translate(var38, var39);
                                    pose.scale(var26, var26);
                                    GuiRenderer.rect(0.0F, 0.0F, width, height).color(var32 ? -652789466 : Integer.MIN_VALUE).draw();
                                    float x = 3.0F;
                                    if (var28) {
                                        GuiRenderer.texture(x, height * 0.5F - 5.0F, 12.0F, 10.0F, DAAMKY_LOGO).color(-1).draw();
                                        x += var50;
                                    }
                                    if (entry.voiceColor != 0) {
                                        GuiRenderer.rect(x, height * 0.5F - 3.0F, 6.0F, 6.0F).radius(3.0F).color(entry.voiceColor).draw();
                                        x += var30;
                                    }
                                    if (entity instanceof AbstractClientPlayer player3) {
                                        PlayerHeadRenderer.draw(
                                            x, 
                                            height * 0.5F - 5.0F, 
                                            10.0F, 
                                            player3.getSkin()
                                            .body()
                                            .texturePath(), 
                                            0.0F, 
                                            -1);
                                        x += var31;
                                    }
                                    if (var32) {
                                        GuiRenderer.text(x, height * 0.5F + entry.nameTextOffsetY, 10.0F, "[F] ")
                                            .font(entry.font)
                                            .color(-7278960)
                                            .draw();
                                        x += entry.font.measureWidth("[F] ", 10.0F);
                                    }
                                    for (int index = 0; index < entry.segments.size(); index++) {
                                        NameSegment nameSegment = entry.segments.get(index);
                                        float y = height * 0.5F + (index < entry.nameSegmentCount ? entry.nameTextOffsetY : entry.textOffsetY);
                                        GuiRenderer.text(x, y, 10.0F, nameSegment.text())
                                            .font(entry.font)
                                            .color(nameSegment.color())
                                            .draw();
                                        x += entry.segmentWidths[index];
                                    }
                                    drawDetails(guiGraphicsExtractor, entry, width * 0.5F, 0.0F, nameTagsModule, true);
                                } finally {
                                    pose.popMatrix();
                                }
                            }
                        }
                    }
                }
            }
        } else {
            this.clear();
        }
    }

    private static void updateGear(LivingEntity entity, klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entry, boolean var2) {
        for (int index = 0; index < SLOTS.length; index++) {
            Gear gear = entry.gear[index];
            gear.stack = entity.getItemBySlot(SLOTS[index]);
            ItemEnchantments enchantments = gear.stack.getEnchantments();
            if (var2 || !Objects.equals(gear.enchantments, enchantments)) {
                gear.enchantments = enchantments;
                gear.lines = entry.elements.contains("Зачарования") ? enchantmentLines(gear.stack) : List.of();
                gear.width = 18.0F;
                for (Line line : gear.lines) {
                    gear.width = Math.max(gear.width, line.width * 0.65F + 4.0F);
                }
            }
        }
    }

    private static void drawHandNames(
        Minecraft client, 
        GuiGraphicsExtractor guiGraphicsExtractor, 
        klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entry, 
        double var3, 
        double var5, 
        double var7, 
        float var9) {
        if (entry.hands[0].label != null || entry.hands[1].label != null) {
            ScreenPoint screenPoint = WorldProjection.projectToScreen(client, var3, var5, var7);
            if (screenPoint != null) {
                float var11 = 0.0F;
                float var12 = 0.0F;
                for (HandName handName : entry.hands) {
                    if (handName.label != null) {
                        var11 = Math.max(var11, handName.label.width + 6.0F);
                        var12 += handName.label.height + 2.0F;
                    }
                }
                float var23 = screenPoint.y() + 3.0F * var9;
                if (!(screenPoint.x() + var11 * var9 * 0.5F < 0.0F) && 
                    !(screenPoint.x() - var11 * var9 * 0.5F > client.getWindow()
                    .getGuiScaledWidth()) && 
                    !(var23 > client.getWindow()
                    .getGuiScaledHeight()) && 
                    !(var23 + var12 * var9 < 0.0F)) {
                    Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                    pose.pushMatrix();
                    try {
                        pose.translate(screenPoint.x(), var23);
                        pose.scale(var9, var9);
                        float y = 0.0F;
                        for (HandName handName2 : entry.hands) {
                            if (handName2.label != null) {
                                handName2.label.draw(client, guiGraphicsExtractor, 0.0F, y, Integer.MIN_VALUE);
                                y += handName2.label.height + 2.0F;
                            }
                        }
                    } finally {
                        pose.popMatrix();
                    }
                }
            }
        }
    }

    private klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entryFor(Entity entity) {
        klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entry = this.labels.get(entity.getId());
        if (entry == null || entry.entity != entity) {
            entry = new klodovka.klaifmvp.render.nametag.NameTagDetails.Entry(entity);
            this.labels.put(entity.getId(), entry);
        }
        return entry;
    }

    private static List<Line> enchantmentLines(ItemStack stack) {
        if (!stack.isEmpty() && !stack.getEnchantments().isEmpty()) {
            ArrayList<String> list = new ArrayList();
            for (it.unimi.dsi.fastutil.objects.Object2IntMap.Entry entry : stack.getEnchantments().entrySet()) {
                if (list.size() >= 8) {
                    break;
                }
                var optional = ((Holder<?>) entry.getKey()).unwrapKey();
                if (!optional.isEmpty()) {
                    String path = ((ResourceKey) optional.get()).identifier().getPath();
                    String orDefault = ENCHANT_NAMES.getOrDefault(path, path.substring(0, Math.min(2, path.length()))
                        .toUpperCase(Locale.ROOT));
                    list.add(orDefault + entry.getIntValue());
                }
            }
            list.sort(Comparator.naturalOrder());
            ArrayList<Line> lines = new ArrayList(list.size());
            for (String text : list) {
                lines.add(line(text));
            }
            return lines;
        } else {
            return List.of();
        }
    }

    private void collectCandidates(Minecraft client, NameTagsModule nameTagsModule) {
        if (this.level != client.level || this.observer != client.player) {
            this.clear();
            this.level = client.level;
            this.observer = client.player;
        }
        long scanTick = client.player.tickCount;
        double scanRange = nameTagsModule.distance.getValue();
        Set<String> scanTargets = nameTagsModule.targets.getValue();
        if (this.scanTick != scanTick || this.scanRange != scanRange || !Objects.equals(this.scanTargets, scanTargets)) {
            this.scanTick = scanTick;
            this.scanRange = scanRange;
            this.scanTargets = scanTargets;
            this.candidates.clear();
            double var8 = scanRange * scanRange;
            ClientPacketListener connection = client.getConnection();
            var listedOnlinePlayers = connection.getListedOnlinePlayers();
            for (AbstractClientPlayer player : client.level.players()) {
                if (player.isAlive() && !player.isRemoved() && !player.isSpectator() && !(client.player.distanceToSqr(player) > var8)) {
                    if (player == client.player) {
                        if (!scanTargets.contains("Self")) {
                            continue;
                        }
                    } else {
                        if (!scanTargets.contains("Players") || 
                            !scanTargets.contains("Friends") && 
                            FriendManager.INSTANCE.isFriend(player.getGameProfile()
                            .name()) || 
                            !scanTargets.contains("Naked") && 
                            player.getArmorValue() == 0) {
                            continue;
                        }
                        PlayerInfo playerInfo = connection.getPlayerInfo(player.getUUID());
                        if (!FakePlayers.isFakePlayer(player) && 
                            (playerInfo == null || 
                            !listedOnlinePlayers.contains(playerInfo) || 
                            !player.getGameProfile()
                            .name()
                            .equals(playerInfo.getProfile()
                            .name()))) {
                            continue;
                        }
                    }
                    this.candidates.add(player);
                }
            }
            if (scanTargets.contains("Items") || scanTargets.contains("Animals") || scanTargets.contains("Monsters")) {
                this.candidates.addAll(client.level.getEntities((Entity) null, client.player.getBoundingBox()
                    .inflate(scanRange), entity -> {
                    if (entity instanceof AbstractClientPlayer || 
                        entity instanceof ArmorStand || 
                        entity.isRemoved() || 
                        !entity.isAlive() || 
                        client.player.distanceToSqr(entity) > var8) {
                        return false;
                    } else if (entity instanceof ItemEntity itemEntity) {
                        return scanTargets.contains("Items") && !itemEntity.getItem().isEmpty();
                    } else if (entity instanceof LivingEntity entity2 && !entity2.isSpectator()) {
                        boolean var6 = entity2 instanceof Animal || entity2 instanceof AmbientCreature || entity2 instanceof Villager;
                        return scanTargets.contains(var6 ? "Animals" : "Monsters");
                    } else {
                        return false;
                    }
                }));
            }
        }
    }

    private static void drawDetails(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        klodovka.klaifmvp.render.nametag.NameTagDetails.Entry entry, 
        float var2, 
        float var3, 
        NameTagsModule nameTagsModule, 
        boolean var5) {
        boolean var6 = var5 && nameTagsModule.elements.isSelected("Предметы");
        boolean selected = nameTagsModule.elements.isSelected("Зачарования");
        int var8 = 0;
        int var9 = 0;
        float var10 = 0.0F;
        float var11 = var5 ? 2.0F : 0.0F;
        for (Gear gear : entry.gear) {
            if (!gear.stack.isEmpty()) {
                var8++;
                var10 += var5 ? gear.width : 18.0F;
                if (selected) {
                    var9 = Math.max(var9, gear.lines.size());
                }
            }
        }
        var10 += Math.max(0, var8 - 1) * var11;
        float var27 = var3 - (var6 && var8 > 0 ? 19 : 2);
        float var28 = var2 - var10 * 0.5F;
        if (var5) {
            float x = var28;
            for (Gear gear2 : entry.gear) {
                if (!gear2.stack.isEmpty()) {
                    int var19 = selected ? gear2.lines.size() : 0;
                    if (var6 || var19 > 0) {
                        float y = var27 - (var19 > 0 ? 3 + var19 * 7 : 1);
                        float var21 = var27 + (var6 ? 17 : -2);
                        GuiRenderer.rect(x, y, gear2.width, var21 - y).color(Integer.MIN_VALUE).draw();
                    }
                    x += gear2.width + var11;
                }
            }
        }
        if (var6 && var8 > 0) {
            GuiRenderer.flush();
        }
        float var30 = var28;
        for (Gear gear3 : entry.gear) {
            if (!gear3.stack.isEmpty()) {
                float var40 = var5 ? gear3.width : 18.0F;
                float var41 = var30 + var40 * 0.5F;
                if (var6) {
                    Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                    pose.pushMatrix();
                    try {
                        pose.translate(var41 - 8.0F, var27);
                        guiGraphicsExtractor.item(gear3.stack, 0, 0);
                    } finally {
                        pose.popMatrix();
                    }
                }
                if (selected) {
                    int var43 = 0;
                    for (Line line : gear3.lines) {
                        smallText(line, var41, var27 - 2.0F - (gear3.lines.size() - var43++) * 7, 0.65F);
                    }
                }
                var30 += var40 + var11;
            }
        }
        float var33 = var27 - var9 * 7 - 3.0F;
        int var35 = 0;
        for (Line line2 : entry.potions) {
            smallText(line2, var2, var33 - (entry.potions.size() - var35++) * 10, 0.8F);
        }
    }

    static final class Entry {

        float textOffsetY;

        Set<String> elements;

        Object nameKey;

        float nameTextOffsetY;

        float[] segmentWidths;

        List<NameSegment> segments;

        float height;

        final HandName[] hands;

        int voiceColor;

        int nameSegmentCount;

        Object resources;

        SdfFont font;

        final Entity entity;

        List<Line> potions;

        float width;

        int amount;

        Object protectionKey;

        final Gear[] gear = new Gear[NameTagDetails.SLOTS.length];

        long tick;

        Entry(Entity entity) {
            this.hands = new HandName[] { new HandName(), new HandName() };
            this.tick = Long.MIN_VALUE;
            this.amount = Integer.MIN_VALUE;
            this.segments = List.of();
            this.segmentWidths = new float[0];
            this.potions = List.of();
            this.entity = entity;
            for (int index = 0; index < this.gear.length; index++) {
                this.gear[index] = new Gear();
            }
        }
    }

    static final class Gear {

        List<Line> lines;

        float width;

        Object enchantments;

        ItemStack stack = ItemStack.EMPTY;

        private Gear() {
            this.width = 18.0F;
            this.lines = List.of();
        }
    }

    static final class HandName {

        StyledTextLayout label;

        Component name;

        private HandName() {
        }
    }

    record Line(String text, SdfFont font, float width) {
    }
}
