package klodovka.klaifmvp.hud;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.Locale;
import klodovka.klaifmvp.animation.HudVisibilityAnimation;
import klodovka.klaifmvp.animation.SpringAnimation;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.irc.IrcInbox.Notice;
import klodovka.klaifmvp.irc.IrcNotifications;
import klodovka.klaifmvp.irc.IrcScreen;
import klodovka.klaifmvp.mixin.BossHealthEventsAccessor;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.music.CurrentLyricsPhrase;
import klodovka.klaifmvp.music.SpotifyLyricsClient;
import klodovka.klaifmvp.music.SpotifyLyricsClient.Playback;
import klodovka.klaifmvp.music.TimedLyrics;
import klodovka.klaifmvp.music.TimedLyrics.Word;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.ProfileAvatarRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class DynamicIslandHud {

    private boolean expanded;

    private float settingsX;

    private float y;

    private boolean lyricsMode;

    private final SpringAnimation music;

    private CurrentLyricsPhrase cachedActiveLine;

    private boolean hasCover;

    private SpringAnimation vertical;

    private String lyricTrack;

    private final SpringAnimation[] hover;

    private SpringAnimation settingsAnimation;

    private Notice lastNotice;

    private SpotifyLyricsClient media;

    private final SpringAnimation width = new SpringAnimation(104.0F);

    private long lastFrame;

    private int cachedLyricIndex;

    private String lastCover;

    private float noticeOpacity;

    private String cachedCompactText;

    private CurrentLyricsPhrase compactTextLine;

    private final SpringAnimation noticeAnimation;

    private float open;

    private float unit;

    private long lyricChanged;

    private final SpringAnimation height = new SpringAnimation(36.0F);

    private float settingsY;

    private float settingsOpacity;

    private long lastClick;

    private int accent;

    private static final Identifier LOGO = Identifier.parse("daamky:textures/hud/logo.svg");

    private TimedLyrics cachedLyricTimeline;

    private static final Identifier COVER = Identifier.parse("daamky:dynamic/island_cover");

    private final SpringAnimation[] settingsHover;

    private final SpringAnimation expansion = new SpringAnimation(0.0F);

    private int artColor;

    private float w;

    private SpringAnimation lyricScroll;

    private final SpringAnimation backgroundSelection;

    private boolean settingsOpen;

    private long lyricStart;

    private boolean songBackground;

    private float h;

    private float x;

    private final SpringAnimation backgroundMix;

    public void close(Minecraft client) {
        this.expanded = false;
        this.settingsOpen = false;
        this.settingsAnimation = new SpringAnimation(0.0F);
        this.lastFrame = 0L;
        this.vertical = new SpringAnimation(12.0F);
        if (this.media != null) {
            this.media.close();
            this.media = null;
        }
        if (this.hasCover) {
            client.getTextureManager().release(COVER);
            this.hasCover = false;
        }
        this.lastCover = "";
    }

    private boolean renderLyrics(
        float var1, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        Playback playback, 
        CurrentLyricsPhrase currentLyricsPhrase, 
        long var8, 
        long lyricChanged, 
        float var12) {
        if (currentLyricsPhrase.start() != this.lyricStart || !playback.key().equals(this.lyricTrack)) {
            this.lyricStart = currentLyricsPhrase.start();
            this.lyricTrack = playback.key();
            this.lyricChanged = lyricChanged;
            this.lyricScroll = new SpringAnimation(0.0F);
        }
        float var13 = this.measure(" ", var4);
        float var14 = 0.0F;
        float var15 = 0.0F;
        for (Word word : currentLyricsPhrase.words()) {
            float var18 = this.measure(word.text(), var4);
            if (var8 >= word.start()) {
                var15 = var14 + var18 * 0.5F;
            }
            var14 += var18 + var13;
        }
        float var32 = Math.clamp(var15 - var3 * 0.42F, 0.0F, Math.max(0.0F, var14 - var13 - var3));
        float var33 = this.lyricScroll.step(var32, var12);
        float var34 = Math.clamp((float) (lyricChanged - this.lyricChanged) / 1.6E8F, 0.0F, 1.0F) * var5;
        GuiRenderer.pushScissor(var1 * this.unit, (var2 - 2.0F) * this.unit, var3 * this.unit, (var4 + 6.0F) * this.unit);
        try {
            float var19 = var1 - var33;
            for (Word word2 : currentLyricsPhrase.words()) {
                float var22 = this.measure(word2.text(), var4);
                if (var19 + var22 > var1 && var19 < var1 + var3) {
                    this.text(var19, var2, var4, word2.text(), alpha(-8949123, var34));
                    float var23 = Math.clamp((float) (var8 - word2.start()) / (float) Math.max(1L, word2.end() - word2.start()), 0.0F, 1.0F);
                    if (var23 > 0.0F) {
                        GuiRenderer.pushScissor(var19 * this.unit, (var2 - 2.0F) * this.unit, var22 * var23 * this.unit, (var4 + 6.0F) * this.unit);
                        try {
                            this.text(var19, var2, var4, word2.text(), alpha(-461316, var34));
                        } finally {
                            GuiRenderer.popScissor();
                        }
                    }
                }
                var19 += var22 + var13;
            }
        } finally {
            GuiRenderer.popScissor();
        }
        return true;
    }

    private void text(float var1, float var2, float var3, String var4, int color) {
        GuiRenderer.text(var1 * this.unit, var2 * this.unit, var3 * this.unit, var4)
            .font(Fonts.getFontForText(var4, 500))
            .atlasOnly()
            .color(color)
            .draw();
    }

    private void updateCover(Minecraft client) {
        String lastCover = this.media.cover();
        if (!lastCover.equals(this.lastCover)) {
            this.lastCover = lastCover;
            if (this.hasCover) {
                client.getTextureManager().release(COVER);
                this.hasCover = false;
            }
            if (!lastCover.isEmpty() && lastCover.length() <= 2800000) {
                try {
                    NativeImage nativeImage = NativeImage.read(new ByteArrayInputStream(Base64.getDecoder().decode(lastCover)));
                    if (nativeImage.getWidth() > 2048 || nativeImage.getHeight() > 2048) {
                        nativeImage.close();
                        return;
                    }
                    long var4 = 0L;
                    long var6 = 0L;
                    long var8 = 0L;
                    long var10 = 0L;
                    for (byte var12 = 0; var12 < nativeImage.getHeight(); var12 += 4) {
                        for (byte var13 = 0; var13 < nativeImage.getWidth(); var13 += 4) {
                            int pixel = nativeImage.getPixel(var13, var12);
                            int var15 = pixel >>> 16 & 0xFF;
                            int var16 = pixel >>> 8 & 0xFF;
                            int var17 = pixel & 0xFF;
                            int var18 = Math.max(var15, Math.max(var16, var17)) - Math.min(var15, Math.min(var16, var17));
                            int var19 = 1 + var18;
                            var4 += (long) var15 * var19;
                            var6 += (long) var16 * var19;
                            var8 += (long) var17 * var19;
                            var10 += var19;
                        }
                    }
                    if (var10 > 0L) {
                        int var21 = 0xFF000000 | (int) (var4 / var10) << 16 | (int) (var6 / var10) << 8 | (int) (var8 / var10);
                        this.artColor = Colors.lerp(var21, -926471, 0.35F);
                    }
                    DynamicTexture dynamicTexture = new DynamicTexture(() -> "Dynamic Island artwork", nativeImage);
                    dynamicTexture.upload();
                    client.getTextureManager().register(COVER, dynamicTexture);
                    this.hasCover = true;
                } catch (Exception failure) {
                }
            } else {
                this.artColor = AccentColors.getAccent();
            }
        }
    }

    private String fit(String var1, float var2, float var3) {
        if (this.measure(var1, var2) <= var3) {
            return var1;
        } else if (var3 < this.measure("...", var2)) {
            return "";
        } else {
            while (!var1.isEmpty() && this.measure(var1 + "...", var2) > var3) {
                var1 = var1.substring(0, var1.offsetByCodePoints(var1.length(), -1));
            }
            return var1 + "...";
        }
    }

    public DynamicIslandHud() {
        this.music = new SpringAnimation(0.0F);
        this.vertical = new SpringAnimation(12.0F);
        this.songBackground = MenuConfig.getBoolean("islandSongBackground", false);
        this.settingsAnimation = new SpringAnimation(0.0F);
        this.backgroundSelection = new SpringAnimation(this.songBackground ? 1.0F : 0.0F);
        this.settingsHover = new SpringAnimation[] { new SpringAnimation(0.0F), new SpringAnimation(0.0F) };
        this.backgroundMix = new SpringAnimation(0.0F);
        this.noticeAnimation = new SpringAnimation(0.0F);
        this.lyricsMode = MenuConfig.getBoolean("islandLyrics", false);
        this.lyricScroll = new SpringAnimation(0.0F);
        this.lyricStart = Long.MIN_VALUE;
        this.lyricTrack = "";
        this.cachedLyricIndex = -1;
        this.cachedCompactText = "";
        this.lastCover = "";
        this.artColor = AccentColors.getAccent();
        this.accent = AccentColors.getAccent();
        this.hover = new SpringAnimation[] { new SpringAnimation(0.0F), new SpringAnimation(0.0F), new SpringAnimation(0.0F) };
        this.unit = 1.0F;
    }

    private void rect(float var1, float var2, float var3, float var4, float var5, int topLeftColor) {
        GuiRenderer.rect(var1 * this.unit, var2 * this.unit, var3 * this.unit, var4 * this.unit)
            .radius(var5 * this.unit)
            .color(topLeftColor)
            .draw();
    }

    public boolean showingNotice() {
        return this.noticeOpacity > 0.005F;
    }

    private String noticeText() {
        return this.lastNotice == null ? "" : this.lastNotice.sender() + ": " + this.lastNotice.preview().replaceAll("\\s+", " ").strip();
    }

    public boolean click(float var1, float var2, int var3) {
        float var4 = var1 / this.unit;
        float var5 = var2 / this.unit;
        if (this.noticeOpacity > 0.5F && 
            this.lastNotice != null && 
            var4 >= this.x && 
            var4 <= this.x + this.w && 
            var5 >= this.y && 
            var5 <= this.y + this.h) {
            if (var3 == 1) {
                IrcScreen.openDirect(this.lastNotice.sender());
            } else if (var3 == 3) {
                IrcNotifications.dismiss(this.lastNotice.sender());
            }
            return true;
        } else if (this.settingsOpen && 
            this.settingsOpacity > 0.5F && 
            var4 >= this.settingsX && 
            var4 <= this.settingsX + 208.0F && 
            var5 >= this.settingsY && 
            var5 <= this.settingsY + 94.0F) {
            if (var3 == 1 && var4 >= this.settingsX + 6.0F && var4 <= this.settingsX + 202.0F) {
                for (int index = 0; index < 2; index++) {
                    if (var5 >= this.settingsY + 29.0F + index * 29 && var5 <= this.settingsY + 56.0F + index * 29) {
                        this.songBackground = index == 1;
                        MenuConfig.save(json -> json.addProperty("islandSongBackground", this.songBackground));
                        return true;
                    }
                }
            }
            return true;
        } else if (var3 == 3) {
            if (var4 >= this.x && var4 <= this.x + this.w && var5 >= this.y && var5 <= this.y + this.h) {
                this.settingsOpen = !this.settingsOpen;
                return true;
            } else {
                this.settingsOpen = false;
                return false;
            }
        } else {
            this.settingsOpen = false;
            if (!(var4 < this.x) && !(var4 > this.x + this.w) && !(var5 < this.y) && !(var5 > this.y + this.h)) {
                Playback playback = this.media == null ? null : this.media.playback();
                if (playback != null && playback.fresh()) {
                    if (this.expanded && 
                        this.open > 0.9F && 
                        var5 >= this.y + 81.0F && 
                        var5 <= this.y + 113.0F && 
                        playback.duration() > 0L) {
                        this.media.seek((long) (Math.clamp((var4 - this.x - 18.0F) / (this.w - 36.0F), 0.0F, 1.0F) * (float) playback.duration()));
                        return true;
                    } else {
                        if (this.expanded && this.open > 0.9F && var5 >= this.y + 117.0F && var5 <= this.y + 157.0F) {
                            if (var4 >= this.x + 10.0F && var4 <= this.x + 44.0F) {
                                this.lyricsMode = !this.lyricsMode;
                                MenuConfig.save(json2 -> json2.addProperty("islandLyrics", this.lyricsMode));
                                this.expanded = false;
                                return true;
                            }
                            if (var4 > this.x + this.w - 45.0F) {
                                this.expanded = false;
                                return true;
                            }
                            long lastClick = System.nanoTime();
                            if (lastClick - this.lastClick < 350000000L) {
                                return true;
                            }
                            this.lastClick = lastClick;
                            float var9 = this.x + this.w / 2.0F;
                            if (Math.abs(var4 - var9) < 22.0F) {
                                this.media.control("toggle");
                            } else if (Math.abs(var4 - (var9 - 52.0F)) < 20.0F) {
                                this.media.control("previous");
                            } else if (Math.abs(var4 - (var9 + 52.0F)) < 20.0F) {
                                this.media.control("next");
                            }
                        } else {
                            this.expanded = !this.expanded;
                        }
                        return true;
                    }
                } else {
                    return true;
                }
            } else {
                this.expanded = false;
                return false;
            }
        }
    }

    public void render(Minecraft client, float unit) {
        if (this.media == null) {
            this.media = new SpotifyLyricsClient(true, true);
            this.media.start();
        }
        this.unit = unit;
        long lastFrame = System.nanoTime();
        float var5 = this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float) (lastFrame - this.lastFrame) / 1.0E9F);
        this.lastFrame = lastFrame;
        Notice lastNotice = IrcNotifications.active();
        if (lastNotice != null) {
            this.lastNotice = lastNotice;
        }
        this.noticeOpacity = this.noticeAnimation.step(lastNotice != null ? 1.0F : 0.0F, var5);
        Playback playback = this.media.playback();
        boolean var8 = playback != null && playback.fresh();
        if (!var8) {
            this.expanded = false;
        }
        boolean var9 = var8 && (playback.playing() || this.expanded);
        this.open = this.expansion.step(this.expanded && lastNotice == null ? 1.0F : 0.0F, var5);
        float var10 = this.music.step(var9 ? 1.0F : 0.0F, var5);
        String var11 = var8 ? playback.key().split("\n", 3)[0] : "";
        long var12 = var8 ? playback.now() : 0L;
        CurrentLyricsPhrase compactTextLine = null;
        if (var8 && this.lyricsMode) {
            TimedLyrics cachedLyricTimeline = this.media.timeline();
            int cachedLyricIndex = cachedLyricTimeline == null ? -1 : cachedLyricTimeline.indexAt(var12);
            if (cachedLyricTimeline != this.cachedLyricTimeline || cachedLyricIndex != this.cachedLyricIndex) {
                this.cachedLyricTimeline = cachedLyricTimeline;
                this.cachedLyricIndex = cachedLyricIndex;
                this.cachedActiveLine = cachedLyricTimeline != null && 
                    cachedLyricIndex >= 0 ? CurrentLyricsPhrase.at(cachedLyricTimeline, var12) : null;
            }
            compactTextLine = this.cachedActiveLine;
        } else {
            this.cachedLyricTimeline = null;
            this.cachedLyricIndex = -1;
            this.cachedActiveLine = null;
        }
        String cachedCompactText;
        if (compactTextLine == null) {
            cachedCompactText = var11;
        } else if (compactTextLine == this.compactTextLine) {
            cachedCompactText = this.cachedCompactText;
        } else {
            StringBuilder textBuilder = new StringBuilder();
            for (Word word : compactTextLine.words()) {
                if (textBuilder.length() > 0) {
                    textBuilder.append(' ');
                }
                textBuilder.append(word.text());
            }
            cachedCompactText = textBuilder.toString();
            this.compactTextLine = compactTextLine;
            this.cachedCompactText = cachedCompactText;
        }
        float var51 = Math.min(300.0F, 78.0F + (float) Math.ceil(this.measure(cachedCompactText, 16.0F)));
        float var52 = this.expanded ? 300.0F : (var9 ? var51 : 104.0F);
        float var53 = this.expanded ? 166.0F : 36.0F;
        float var19 = Math.min(client.getWindow()
            .getGuiScaledWidth() / this.unit - 20.0F, Math.clamp(78.0F + (float) Math.ceil(this.measure(this.noticeText(), 16.0F)), 104.0F, 300.0F));
        this.w = this.width.step(var52 + (var19 - var52) * this.noticeOpacity, var5);
        this.h = this.height.step(var53 + (36.0F - var53) * this.noticeOpacity, var5);
        this.x = (client.getWindow().getGuiScaledWidth() / this.unit - this.w) / 2.0F;
        int var20 = RemovalsModule.shouldRemoveBossBar() ? 0 : ((BossHealthEventsAccessor) client.gui.hud.getBossOverlay()).blade$getEvents()
            .size();
        this.y = this.vertical.step(HudVerticalAnchor.top(var20, client.getWindow().getGuiScaledHeight(), this.unit), var5);
        HudVisibilityAnimation hudVisibilityAnimation = HudVisibilityAnimation.INSTANCE;
        this.y = this.y + Math.max(hudVisibilityAnimation.bossOffset(), hudVisibilityAnimation.offset(
            this.x * this.unit, 
            this.y * this.unit, 
            this.w * this.unit, 
            this.h * this.unit, 
            client.getWindow()
            .getGuiScaledHeight())) / this.unit;
        if (hudVisibilityAnimation.visible()) {
            this.y = Math.min(this.y, Math.max(0.0F, client.getWindow().getGuiScaledHeight() / this.unit - this.h - 2.0F / this.unit));
        }
        if (var10 > 0.005F) {
            this.updateCover(client);
        }
        int var22 = this.songBackground ? this.artColor : AccentColors.getAccent();
        this.accent = Colors.lerp(this.accent, var22, (float) (-Math.expm1(-var5 * 5.0F)));
        float var23 = this.backgroundMix.step(this.songBackground ? var10 : 0.0F, var5);
        GuiRenderer.rect(this.x * this.unit, this.y * this.unit, this.w * this.unit, this.h * this.unit)
            .radius((13.0F + this.open * 9.0F) * this.unit)
            .color(HUDModule.panelColor(224))
            .blur(33.0F * this.unit)
            .blurTintScale(1.0F)
            .border(0.7F * this.unit, 385875967)
            .draw();
        GuiRenderer.rect(this.x * this.unit, this.y * this.unit, this.w * this.unit, this.h * this.unit)
            .radius((13.0F + this.open * 9.0F) * this.unit)
            .color(alpha(this.accent, 0.14F * var23), alpha(this.accent, 0.035F * var23), 0, alpha(this.accent, 0.035F * var23))
            .draw();
        if (this.noticeOpacity > 0.005F) {
            this.renderNotice(client);
        }
        if (this.noticeOpacity < 0.01F) {
            this.renderSettings(client, var5);
        }
        float var24 = 1.0F - this.noticeOpacity;
        if (var10 < 0.99F) {
            GuiRenderer.texture(
                (this.x + this.w / 2.0F - 11.0F) * this.unit, 
                (this.y + this.h / 2.0F - 11.0F) * this.unit, 
                22.0F * this.unit, 
                22.0F * this.unit, 
                LOGO)
                .color(alpha(this.accent, (1.0F - var10) * var24))
                .draw();
        }
        float var48 = var10 * var24;
        if (!(var48 < 0.005F)) {
            float var25 = 26.0F + this.open * 30.0F;
            float var26 = this.x + 5.0F + this.open * 11.0F;
            float var27 = this.y + 5.0F + this.open * 11.0F;
            if (this.hasCover) {
                GuiRenderer.texture(
                    var26 * this.unit, 
                    var27 * this.unit, 
                    var25 * this.unit, 
                    var25 * this.unit, 
                    COVER)
                    .managed()
                    .radius((8.0F + this.open * 5.0F) * this.unit)
                    .color(alpha(-1, var48))
                    .draw();
            } else {
                this.rect(var26, var27, var25, var25, 8.0F, alpha(-14278609, var48));
                GuiRenderer.texture(
                    (var26 + var25 * 0.25F) * this.unit, 
                    (var27 + var25 * 0.25F) * this.unit, 
                    var25 * 0.5F * this.unit, 
                    var25 * 0.5F * this.unit, 
                    LOGO)
                    .color(alpha(this.accent, var48))
                    .draw();
            }
            float var28 = this.x + this.w - 30.0F - this.open * 1.0F;
            float var29 = this.y + 18.0F + this.open * 22.0F;
            for (int index = 0; index < 5; index++) {
                float var31 = var8 && playback.playing() ? 0.5F + 0.5F * (float) Math.sin(lastFrame / 1.0E9 * 5.4 + index * 1.7) : 0.0F;
                float var32 = 3.0F + var31 * (6 + index % 3 * 3);
                this.rect(var28 + index * 3.6F, var29 - var32 / 2.0F, 2.2F, var32, 1.1F, alpha(this.accent, var48));
            }
            float var54 = Math.clamp((this.open - 0.35F) / 0.65F, 0.0F, 1.0F) * var48;
            if (var8) {
                String[] values = playback.key().split("\n", 3);
                float var56 = this.x + 39.0F + this.open * 41.0F;
                float var33 = 16.0F + this.open;
                float var34 = Fonts.getFontForText(var11, 500).centeredTextY(this.y + 18.0F + this.open * 25.0F, var33);
                float var35 = Math.max(0.0F, this.w - 78.0F - this.open * 45.0F);
                boolean var36 = compactTextLine != null && 
                    this.open < 0.1F && 
                    this.renderLyrics(
                    var56, 
                    Fonts.getFontForText(cachedCompactText, 500)
                    .centeredTextY(this.y + 18.0F, 16.0F), 
                    var35, 
                    16.0F, 
                    var48, 
                    playback, 
                    compactTextLine, 
                    var12, 
                    lastFrame, 
                    var5);
                if (!var36) {
                    this.text(var56, var34, var33, this.fit(values[0], var33, var35), alpha(-460550, var48));
                }
                if (var54 > 0.005F) {
                    this.text(
                        this.x + 80.0F, 
                        this.y + 17.0F, 
                        9.0F, 
                        playback.playing() ? "СЕЙЧАС ИГРАЕТ" : "НА ПАУЗЕ", 
                        alpha(this.accent, var54));
                    float var37 = this.w - 36.0F;
                    float var38 = playback.duration() > 0L ? Math.clamp((float) playback.now() / (float) playback.duration(), 0.0F, 1.0F) : 0.0F;
                    this.rect(this.x + 18.0F, this.y + 88.0F, var37, 4.0F, 2.0F, alpha(-11975858, var54));
                    if (var38 > 0.0F) {
                        GuiRenderer.rect((this.x + 18.0F) * this.unit, (this.y + 88.0F) * this.unit, var37 * var38 * this.unit, 4.0F * this.unit)
                            .radius(2.0F * this.unit)
                            .color(alpha(this.accent, var54), alpha(-791816, var54), alpha(-791816, var54), alpha(this.accent, var54))
                            .draw();
                        this.rect(this.x + 18.0F + var37 * var38 - 3.0F, this.y + 87.0F, 6.0F, 6.0F, 3.0F, alpha(-659975, var54));
                    }
                    this.text(this.x + 18.0F, this.y + 99.0F, 10.0F, time(playback.now()), alpha(-5923412, var54));
                    String var39 = playback.duration() > 0L ? "−" + time(Math.max(0L, playback.duration() - playback.now())) : "LIVE";
                    this.text(this.x + this.w - 18.0F - this.measure(var39, 10.0F), this.y + 99.0F, 10.0F, var39, alpha(-5923412, var54));
                    float var40 = (float) client.mouseHandler.getScaledXPos(client.getWindow()) / this.unit;
                    float var41 = (float) client.mouseHandler.getScaledYPos(client.getWindow()) / this.unit;
                    for (int index2 = 0; index2 < 3; index2++) {
                        float var43 = this.x + this.w / 2.0F + (index2 - 1) * 52;
                        float var44 = index2 == 1 ? 36.0F : 30.0F;
                        boolean var45 = client.gui.screen() instanceof ChatScreen && 
                            Math.abs(var40 - var43) < var44 / 2.0F && 
                            Math.abs(var41 - this.y - 136.0F) < var44 / 2.0F;
                        float var46 = this.hover[index2].step(var45 ? 1.0F : 0.0F, var5);
                        this.rect(
                            var43 - var44 / 2.0F, 
                            this.y + 136.0F - var44 / 2.0F, 
                            var44, 
                            var44, 
                            var44 / 2.0F, 
                            alpha(index2 == 1 ? Colors.lerp(-1120268, this.accent, var46 * 0.35F) : -9411976, var54 * (index2 == 1 ? 1.0F : 0.12F + var46 * 0.15F)));
                        String var47 = index2 == 0 ? "previous" : (index2 == 2 ? "next" : (playback.playing() ? "pause" : "play"));
                        this.icon(var47, var43 - 10.0F, this.y + 126.0F, 20.0F, var54, index2 == 1 ? -14147282 : -856586);
                    }
                    this.rect(
                        this.x + 13.0F, 
                        this.y + 122.0F, 
                        28.0F, 
                        28.0F, 
                        8.0F, 
                        alpha(this.accent, var54 * (this.lyricsMode ? 0.2F : 0.05F)));
                    this.icon("lyrics", this.x + 19.0F, this.y + 128.0F, 16.0F, var54, this.lyricsMode ? this.accent : -4673345);
                    this.icon("collapse", this.x + this.w - 35.0F, this.y + 128.0F, 16.0F, var54 * 0.7F, -1778453);
                }
            }
        }
    }

    static String time(long var0) {
        long var2 = Math.max(0L, var0) / 1000L;
        return var2 / 60L + ":" + String.format(Locale.ROOT, "%02d", var2 % 60L);
    }

    private void icon(String var1, float var2, float var3, float var4, float var5, int var6) {
        GuiRenderer.texture(
            var2 * this.unit, 
            var3 * this.unit, 
            var4 * this.unit, 
            var4 * this.unit, 
            Identifier.parse("daamky:textures/hud/island/" + var1 + ".svg"))
            .color(alpha(var6, var5))
            .draw();
    }

    // $VF: Removed empty exception range
    private void renderNotice(Minecraft client) {
        if (this.lastNotice != null) {
            float var2 = Math.clamp((this.noticeOpacity - 0.2F) / 0.8F, 0.0F, 1.0F);
            float var3 = this.y + (1.0F - var2) * 6.0F;
            GuiRenderer.pushScissor((this.x + 4.0F) * this.unit, (this.y + 4.0F) * this.unit, Math.max(0.0F, this.w - 8.0F) * this.unit, Math.max(0.0F, this.h - 8.0F) * this.unit);
            try {
                ProfileAvatarRenderer.draw(
                    (this.x + 5.0F) * this.unit, 
                    (var3 + 5.0F) * this.unit, 
                    26.0F * this.unit, 
                    8.0F * this.unit, 
                    alpha(-1, var2));
                String var4 = this.noticeText();
                this.text(
                    this.x + 39.0F, 
                    Fonts.getFontForText(var4, 500)
                    .centeredTextY(var3 + 18.0F, 16.0F), 
                    16.0F, 
                    this.fit(var4, 16.0F, Math.max(0.0F, this.w - 78.0F)), 
                    alpha(-460550, var2));
                float var5 = (float) Math.max(0.0, (System.nanoTime() / 1000000.0 - this.lastNotice.started()) / 1000.0);
                float var6 = 1.0F + 0.08F * (float) (Math.sin(var5 * 10.0F) * Math.exp(-var5 * 3.0F));
                float var7 = 18.0F * var6;
                this.icon("message", this.x + this.w - 21.0F - var7 / 2.0F, var3 + 18.0F - var7 / 2.0F, var7, var2, this.accent);
            } finally {
                GuiRenderer.popScissor();
            }
        }
    }

    private static int alpha(int var0, float var1) {
        return var0 & 16777215 | Math.clamp((long) Math.round((var0 >>> 24) * var1), 0, 255) << 24;
    }

    private float measure(String var1, float var2) {
        return Fonts.getFontForText(var1, 500).measureWidth(var1, var2);
    }

    private void renderSettings(Minecraft client, float var2) {
        if (!(client.gui.screen() instanceof ChatScreen)) {
            this.settingsOpen = false;
        }
        this.settingsOpacity = this.settingsAnimation.step(this.settingsOpen ? 1.0F : 0.0F, var2);
        float var3 = Math.clamp(this.backgroundSelection.step(this.songBackground ? 1.0F : 0.0F, var2), 0.0F, 1.0F);
        this.settingsX = this.x + this.w / 2.0F - 104.0F;
        this.settingsY = this.y + this.h + 8.0F - 6.0F * (1.0F - this.settingsOpacity);
        if (!(this.settingsOpacity < 0.005F)) {
            GuiRenderer.rect(this.settingsX * this.unit, this.settingsY * this.unit, 208.0F * this.unit, 94.0F * this.unit)
                .radius(12.0F * this.unit)
                .color(alpha(HUDModule.panelColor(240), this.settingsOpacity))
                .blur(33.0F * this.unit, this.settingsOpacity)
                .border(0.7F * this.unit, alpha(637534207, this.settingsOpacity))
                .draw();
            this.text(this.settingsX + 12.0F, this.settingsY + 9.0F, 12.0F, "Фон острова", alpha(-5397067, this.settingsOpacity));
            float var4 = (float) client.mouseHandler.getScaledXPos(client.getWindow()) / this.unit;
            float var5 = (float) client.mouseHandler.getScaledYPos(client.getWindow()) / this.unit;
            this.rect(
                this.settingsX + 6.0F, 
                this.settingsY + 29.0F + 29.0F * var3, 
                196.0F, 
                27.0F, 
                7.0F, 
                alpha(-11124385, this.settingsOpacity * 0.55F));
            for (int index = 0; index < 2; index++) {
                float var7 = this.settingsY + 29.0F + index * 29;
                float var8 = index == 0 ? 1.0F - var3 : var3;
                boolean var9 = var4 >= this.settingsX + 6.0F && var4 <= this.settingsX + 202.0F && var5 >= var7 && var5 <= var7 + 27.0F;
                float var10 = this.settingsHover[index].step(var9 && this.settingsOpen ? 1.0F : 0.0F, var2);
                this.rect(
                    this.settingsX + 6.0F, 
                    var7, 
                    196.0F, 
                    27.0F, 
                    7.0F, 
                    alpha(-11450029, this.settingsOpacity * (0.08F + 0.22F * var10) * (1.0F - var8)));
                this.text(
                    this.settingsX + 14.0F, 
                    var7 + 4.0F, 
                    14.0F, 
                    index == 0 ? "Обычный" : "От песни", 
                    alpha(-593414, this.settingsOpacity));
                GuiRenderer.rect((this.settingsX + 177.0F) * this.unit, (var7 + 6.0F) * this.unit, 15.0F * this.unit, 15.0F * this.unit)
                    .radius(4.0F * this.unit)
                    .color(alpha(Colors.lerp(-13620427, this.accent, var8), this.settingsOpacity))
                    .border(0.8F * this.unit, alpha(Colors.lerp(-8358520, this.accent, var8), this.settingsOpacity))
                    .draw();
                float var11 = 11.0F * (0.65F + 0.35F * var8);
                if (var8 > 0.005F) {
                    this.icon(
                        "check", 
                        this.settingsX + 184.5F - var11 / 2.0F, 
                        var7 + 13.5F - var11 / 2.0F, 
                        var11, 
                        this.settingsOpacity * var8, 
                        -13623239);
                }
            }
        }
    }
}
