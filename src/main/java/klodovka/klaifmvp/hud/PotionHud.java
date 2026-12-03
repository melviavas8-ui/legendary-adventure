package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;

public final class PotionHud {

    private static final float BAR_LEFT = 50.0F;

    private static final float RIGHT_PADDING = 34.0F;

    private static final float BAR_WIDTH = 73.0F;

    private static final int LEVEL_COLOR = Colors.rgba(255, 255, 255, 64);

    private final Map<Identifier, Integer> warningDurations;

    private static final int BAR_TRACK_COLOR = Colors.rgba(255, 255, 255, 15);

    private static final float CARD_BLUR = 33.0F;

    private static final float TEXT_LEFT = 50.0F;

    private static final float ICON_SIZE = 23.0F;

    private final Set<Identifier> warnedEffects;

    private static final float ICON_LEFT = 12.0F;

    private static final float BAR_TOP = 58.0F;

    private static final float TIME_CENTER_Y = 38.5F;

    private static final float TEXT_SIZE = 15.0F;

    private static final float CARD_RADIUS = 15.0F;

    private final Set<Identifier> activeCache;

    private static final float NAME_CENTER_Y = 22.0F;

    private static final Map<Identifier, Identifier> ICON_CACHE = new HashMap<>();

    private final Set<Identifier> activeWarnings;

    private static final float CARD_GAP = 11.0F;

    private static final float CARD_HEIGHT = 61.0F;

    private LocalPlayer warningPlayer;

    private static final float BAR_RADIUS = 2.0F;

    private static final float SCREEN_CENTER_Y = 0.42F;

    private static final float SCALE = 0.85F;

    private static final float BAR_HEIGHT = 3.0F;

    private final List<Card> cardsCache;

    private static final float ICON_TOP = 19.0F;

    private static final float LEVEL_GAP = 6.0F;

    private static final float MIN_CARD_WIDTH = 136.0F;

    private static final float LEFT = 20.0F;

    private static final int PRIMARY_COLOR = -1;

    private final Map<Identifier, Integer> maximumDurations = new HashMap<>();

    private static Identifier getEffectIcon(Identifier identifier) {
        Identifier identifier2 = ICON_CACHE.get(identifier);
        if (identifier2 == null) {
            identifier2 = identifier.withPath(var0x -> "textures/mob_effect/" + var0x + ".png");
            ICON_CACHE.put(identifier, identifier2);
        }
        return identifier2;
    }

    public PotionHud() {
        this.cardsCache = new ArrayList<>();
        this.activeCache = new HashSet<>();
        this.warningDurations = new HashMap<>();
        this.warnedEffects = new HashSet<>();
        this.activeWarnings = new HashSet<>();
    }

    public void render(Minecraft client, float var2) {
        if (client.player != null) {
            List<Card> cards = this.collectCards(client);
            if (!cards.isEmpty()) {
                float var21 = var2 * 0.85F;
                float var4 = (cards.size() * 61.0F + (cards.size() - 1) * 11.0F) * var21;
                float x = 20.0F * var21;
                float y = client.getWindow().getGuiScaledHeight() * 0.42F - var4 * 0.5F;
                SdfFont sdfFont = Fonts.sfPro(500);
                float size = 15.0F * var21;
                for (Card card : cards) {
                    SdfFont sdfFont2 = effectNameFont(card.name());
                    float var12 = sdfFont2.measureWidth(card.name(), size, 0.0F) / var21;
                    float var13 = sdfFont.measureWidth(card.level(), size, 0.0F) / var21;
                    float var14 = card.level().isEmpty() ? 0.0F : 6.0F;
                    float var15 = Math.max(136.0F, 50.0F + var12 + var14 + var13 + 34.0F);
                    HudBoundsRegistry.add("Potions", x, y, var15 * var21, 61.0F * var21);
                    GuiRenderer.rect(x, y, var15 * var21, 61.0F * var21)
                        .color(HUDModule.panelColor())
                        .radius(15.0F * var21)
                        .blur(33.0F * var21)
                        .blurTintScale(1.0F)
                        .draw();
                    GuiRenderer.texture(
                        x + 12.0F * var21, 
                        y + 19.0F * var21, 
                        23.0F * var21, 
                        23.0F * var21, 
                        card.icon())
                        .managed()
                        .color(-1)
                        .draw();
                    float y2 = sdfFont2.centeredTextY(y + 22.0F * var21, size);
                    float x2 = x + 50.0F * var21;
                    GuiRenderer.text(x2, y2, size, card.name()).font(sdfFont2).style(FontWeight.MEDIUM).color(-1).draw();
                    if (!card.level().isEmpty()) {
                        GuiRenderer.text(x2 + (var12 + 6.0F) * var21, sdfFont.centeredTextY(y + 22.0F * var21, size), size, card.level())
                            .font(sdfFont)
                            .style(FontWeight.MEDIUM)
                            .color(LEVEL_COLOR)
                            .draw();
                    }
                    GuiRenderer.text(x2, sdfFont.centeredTextY(y + 38.5F * var21, size), size, card.time())
                        .font(sdfFont)
                        .style(FontWeight.MEDIUM)
                        .color(AccentColors.getAccent())
                        .draw();
                    float x3 = x + 50.0F * var21;
                    float y3 = y + 58.0F * var21;
                    GuiRenderer.rect(x3, y3, 73.0F * var21, 3.0F * var21).color(BAR_TRACK_COLOR).radius(2.0F * var21).draw();
                    float width = 73.0F * Math.max(0.0F, Math.min(1.0F, card.fraction())) * var21;
                    if (width > 0.0F) {
                        GuiRenderer.rect(x3, y3, width, 3.0F * var21)
                            .color(AccentColors.getAccent())
                            .radius(Math.min(2.0F * var21, width * 0.5F))
                            .draw();
                    }
                    y += 72.0F * var21;
                }
            }
        }
    }

    private List<Card> collectCards(Minecraft client) {
        this.cardsCache.clear();
        this.activeCache.clear();
        for (MobEffectInstance mobEffectInstance : client.player.getActiveEffects()) {
            Identifier identifier = mobEffectInstance.getEffect().unwrapKey().orElseThrow().identifier();
            this.activeCache.add(identifier);
            Identifier effectIcon = getEffectIcon(identifier);
            String string = mobEffectInstance.getEffect().value().getDisplayName().getString();
            String level = mobEffectInstance.getAmplifier() > 0 ? Integer.toString(mobEffectInstance.getAmplifier() + 1) : "";
            String time;
            float fraction;
            if (mobEffectInstance.isInfiniteDuration()) {
                time = "∞";
                fraction = 1.0F;
            } else {
                int var10 = Math.max(0, mobEffectInstance.getDuration());
                int var11 = Math.max(var10, this.maximumDurations.getOrDefault(identifier, var10));
                this.maximumDurations.put(identifier, var11);
                fraction = var11 > 0 ? (float) var10 / var11 : 0.0F;
                int var12 = (int) Math.ceil(var10 / 20.0);
                time = formatTime(var12);
            }
            this.cardsCache.add(new Card(identifier, effectIcon, string, level, time, fraction));
        }
        this.maximumDurations.keySet().retainAll(this.activeCache);
        return this.cardsCache;
    }

    private static String formatTime(int var0) {
        int var1 = var0 / 60;
        int var2 = var0 % 60;
        return var2 < 10 ? var1 + ":0" + var2 : var1 + ":" + var2;
    }

    public void tickWarnings(Minecraft client, boolean var2) {
        if (!var2 || client.player == null || client.player != this.warningPlayer) {
            this.warningDurations.clear();
            this.warnedEffects.clear();
            this.warningPlayer = client.player;
        }
        if (var2 && client.player != null) {
            var identifiers = this.activeWarnings;
            identifiers.clear();
            for (MobEffectInstance mobEffectInstance : client.player.getActiveEffects()) {
                Identifier identifier = mobEffectInstance.getEffect().unwrapKey().orElseThrow().identifier();
                identifiers.add(identifier);
                int duration = mobEffectInstance.getDuration();
                Integer var8 = this.warningDurations.put(identifier, duration);
                if (mobEffectInstance.isInfiniteDuration() || duration > 200) {
                    this.warnedEffects.remove(identifier);
                } else if (duration > 0 && var8 != null && var8 > 200 && !this.warnedEffects.contains(identifier)) {
                    this.warnedEffects.add(identifier);
                    String string = mobEffectInstance.getEffect().value().getDisplayName().getString();
                    if (mobEffectInstance.getAmplifier() > 0) {
                        string = string + " " + (mobEffectInstance.getAmplifier() + 1);
                    }
                    NotificationsHud.effect(getEffectIcon(identifier), Translations.localized("Effect " + string + " will expire soon!", "Эффект " + string + " скоро закончится!"));
                }
            }
            this.warningDurations.keySet().retainAll(identifiers);
            this.warnedEffects.retainAll(identifiers);
        }
    }

    private static SdfFont effectNameFont(String var0) {
        for (int index = 0; index < var0.length(); index++) {
            char var2 = var0.charAt(index);
            if (var2 >= 1024 && var2 <= 1279) {
                return Fonts.googleSans(500);
            }
        }
        return Fonts.sfPro(500);
    }

    record Card(Identifier id, Identifier icon, String name, String level, String time, float fraction) {
    }
}
