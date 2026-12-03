package klodovka.klaifmvp.irc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.irc.IrcMessageParser.Event;
import klodovka.klaifmvp.irc.IrcPanelAnimation.Exit;
import klodovka.klaifmvp.irc.IrcPanelAnimation.Mode;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfTextRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.ProfileAvatarRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class IrcScreen extends Screen {

    private final float[] composerBars;

    private final Map<String, Float> motion;

    private final float[] smoothLiveWave;

    private float x;

    private final List<Hit> hits;

    private static final int WHITE = -395271;

    private float unit;

    private float contactProgress;

    private String pendingVoice;

    private static final int MUTED = -9738138;

    private float tabPosition;

    private long rowRevision;

    private int blockedOffset;

    private float scrollTarget;

    private float sendHover;

    private static final float BODY_HEIGHT = 330.0F;

    private float scroll;

    private boolean addingFriend;

    private IrcEditBox input;

    private String pendingText;

    private String rowChannel;

    private final IrcPanelAnimation composerTransition;

    private List<Event> cachedMessages;

    private boolean blockedList;

    private boolean closing;

    private final String gameChatDraft;

    private float channelReveal;

    private static final float CONTACT_TOP = -53.0F;

    private long pendingReceipt;

    private String recipient;

    private static final float BODY_TOP = 72.0F;

    private String error;

    private final long openedAt;

    private static final float SEND_X = 351.0F;

    private long sendPressedAt;

    private static final float CONTACT_HEIGHT = 49.0F;

    private long closeAt;

    private long cachedRevision;

    private long lastFrame;

    private float friendsHover;

    private List<Row> cachedRows;

    private float contentHeight;

    private String composerTimer;

    private final Map<String, float[]> waveforms;

    private float composerPlayback;

    private float sendPress;

    private final Map<Event, Long> messageArrival;

    private static final float COMPOSER_Y = 427.0F;

    private final IrcPreview demo = IrcPreview.ENABLED ? new IrcPreview(UserProfile.getInstance().username()) : null;

    private float mouseY;

    private static final float INPUT_X = 12.0F;

    private static final float INPUT_WIDTH = 330.0F;

    private float y;

    private static final float CONTACT_SLOT = 54.0F;

    private float maximumScroll;

    private float opacity;

    private static final float SEND_SIZE = 43.0F;

    private final Map<String, String> drafts;

    private int contactOffset;

    private float frameDelta;

    private String pendingChannel;

    private long lastWaveSample;

    private final float[] liveWave;

    private final Map<String, VoiceMotion> voiceMotion;

    private boolean friends;

    private float mouseX;

    private String friendNotice;

    private float rowUnit;

    private float messageShift;

    private final VoiceMessageRecorder voice;

    private float globalHover;

    private static final int VISIBLE_CONTACTS = 3;

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean var2) {
        if (this.closing) {
            return true;
        } else {
            if (mouseEvent.button() == 1) {
                for (int index = this.hits.size() - 1; index >= 0; index--) {
                    Hit hit = this.hits.get(index);
                    if (hit.contains((float) mouseEvent.x() / this.unit, (float) mouseEvent.y() / this.unit)) {
                        hit.action().run();
                        return true;
                    }
                }
            }
            return super.mouseClicked(mouseEvent, var2);
        }
    }

    private float measure(String var1, float var2) {
        return Fonts.sfPro(500).measureWidth(IrcDisplayText.display(var1), var2 * this.unit, 0.0F) / this.unit;
    }

    private void renderContacts() {
        var list = this.contacts();
        if (this.friends && !this.addingFriend && this.recipient.isEmpty() && !list.isEmpty()) {
            this.select(true, (String) list.getFirst());
        }
        this.contactOffset = Math.clamp((long) this.contactOffset, 0, Math.max(0, list.size() - 3));
        int var2 = Math.min(3, list.size() - this.contactOffset);
        float opacity = this.opacity;
        float y = this.y;
        this.opacity = this.opacity * this.contactProgress;
        float var5 = 40.0F + (var2 + 1) * 54.0F;
        float var6 = (402.0F - var5) / 2.0F;
        try {
            this.panel(var6, -53.0F, var5, 49.0F, 15.0F);
            for (int index = 0; index < var2; index++) {
                String recipient = (String) list.get(index + this.contactOffset);
                float var9 = var6 + 32.0F + index * 54.0F;
                float var10 = this.animate("contact:" + recipient, this.inside(var9 - 12.0F, -53.0F, 54.0F, 49.0F) ? 1.0F : 0.0F, 16.0F);
                this.rect(
                    var9 - 4.0F, 
                    -47.5F, 
                    38.0F, 
                    38.0F, 
                    19.0F, 
                    Colors.multiplyAlpha(accent(), 0.1F * var10), 
                    Colors.multiplyAlpha(accent(), recipient.equalsIgnoreCase(this.recipient) ? 0.75F : var10 * 0.35F));
                this.avatar(recipient, var9, -43.5F, 30.0F);
                boolean var11 = this.demo != null || IrcClient.INSTANCE.online(recipient);
                this.rect(var9 + 24.0F, -20.0F, 7.0F, 7.0F, 3.5F, var11 ? -6561088 : -10068883, 0);
                int var12 = IrcNotifications.unread(recipient);
                if (var12 > 0) {
                    this.rect(var9 + 21.0F, -50.0F, 18.0F, 15.0F, 7.5F, accent(), 0);
                    this.centered(var9 + 30.0F, -42.5F, 9.0F, Integer.toString(var12), -14344916);
                }
                if (this.friends && !this.closing) {
                    this.hit(var9 - 12.0F, -53.0F, 54.0F, 49.0F, () -> this.select(true, recipient));
                }
            }
            float var16 = var6 + 32.0F + var2 * 54.0F;
            float var17 = this.animate("contact:add", this.inside(var16 - 12.0F, -53.0F, 54.0F, 49.0F) ? 1.0F : 0.0F, 16.0F);
            this.rect(var16, -43.5F, 30.0F, 30.0F, 15.0F, Colors.multiplyAlpha(accent(), 0.13F + var17 * 0.17F), 0);
            this.plus(var16 + 15.0F, -28.5F, accent());
            if (this.friends && this.demo == null) {
                this.hit(var16 - 12.0F, -53.0F, 54.0F, 49.0F, () -> this.openContacts());
            }
        } finally {
            this.opacity = opacity;
            this.y = y;
        }
    }

    private String self() {
        return this.demo == null ? UserProfile.getInstance().username() : this.demo.self();
    }

    public static void openDirect(String recipient) {
        Minecraft client = Minecraft.getInstance();
        IrcScreen ircScreen = new IrcScreen("");
        ircScreen.friends = true;
        ircScreen.recipient = recipient;
        ircScreen.tabPosition = ircScreen.contactProgress = 1.0F;
        IrcNotifications.read(recipient);
        client.setScreenAndShow(ircScreen);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (this.closing) {
            return true;
        } else if (keyEvent.key() == 41) {
            this.onClose();
            return true;
        } else if (keyEvent.key() == 40 || keyEvent.key() == 88) {
            this.send();
            return true;
        } else if (keyEvent.key() == 43) {
            this.select(!this.friends, this.recipient);
            return true;
        } else {
            return !this.voice.recording() && 
                this.voice.draft()
                .isEmpty() && 
                !this.composerTransition.leaving() ? super.keyPressed(keyEvent) : true;
        }
    }

    private void addFriend(String var1) {
        String recipient = var1.trim();
        if (!IrcContacts.valid(recipient)) {
            this.error = "Ник Daamky: от 1 до 32 символов";
        } else if (!recipient.equalsIgnoreCase(this.self()) && 
            (this.minecraft.player == null || 
            !recipient.equalsIgnoreCase(this.minecraft.player.getGameProfile()
            .name()))) {
            if (IrcContacts.get().contains(recipient)) {
                this.select(true, recipient);
            } else if (!IrcContacts.get().set(recipient, true)) {
                this.error = "Не удалось добавить игрока";
            } else {
                this.select(true, recipient);
                this.input.setValue("");
                this.drafts.put(this.channel(), "");
                this.friendNotice = recipient + " добавлен в друзья";
                this.motion.put("friend:success", 1.0F);
            }
        } else {
            this.error = "Это твой ник";
        }
    }

    private void voiceMessage(String playing, float var2) {
        boolean var3 = this.voice.playing(playing);
        boolean var4 = this.inside(26.0F, var2, 306.0F, 60.0F) && this.mouseY >= 72.0F && this.mouseY < 402.0F;
        float var5 = this.voice.progress(playing);
        VoiceMotion voiceMotion = this.voiceMotion.computeIfAbsent(playing, var0 -> new VoiceMotion());
        if (voiceMotion.updated != this.lastFrame) {
            voiceMotion.updated = this.lastFrame;
            voiceMotion.hover = this.approach(voiceMotion.hover, var4 ? 1.0F : 0.0F, 16.0F);
            voiceMotion.active = this.approach(voiceMotion.active, var3 ? 1.0F : 0.0F, 18.0F);
            voiceMotion.press = this.approach(voiceMotion.press, System.nanoTime() - voiceMotion.clicked < 140000000L ? 1.0F : 0.0F, 24.0F);
            voiceMotion.reveal = this.approach(voiceMotion.reveal, 1.0F, 12.0F);
            if (var3) {
                voiceMotion.progress = this.approach(voiceMotion.progress, var5, 24.0F);
            }
        }
        float opacity = this.opacity;
        this.opacity = this.opacity * voiceMotion.reveal;
        int var8 = accent();
        this.rect(
            26.0F, 
            var2, 
            306.0F, 
            60.0F, 
            18.0F, 
            Colors.lerp(-13620174, var8, 0.025F + voiceMotion.active * 0.095F + voiceMotion.hover * 0.04F), 
            Colors.multiplyAlpha(var8, 0.1F + voiceMotion.active * 0.2F));
        float var9 = voiceMotion.press * 1.8F - voiceMotion.hover * 0.65F;
        this.rect(
            37.0F + var9, 
            var2 + 11.0F + var9, 
            38.0F - var9 * 2.0F, 
            38.0F - var9 * 2.0F, 
            19.0F - var9, 
            Colors.lerp(var8, -395271, voiceMotion.hover * 0.18F), 
            0);
        this.playbackIcon(45.0F + var9, var2 + 19.0F + var9, 22.0F - var9 * 2.0F, voiceMotion.active);
        this.wave(
            89.0F, 
            var2 + 22.0F, 
            226.0F, 
            23.0F * (0.75F + voiceMotion.reveal * 0.25F), 
            this.waveform(playing), 
            voiceMotion.progress, 
            Colors.lerp(-8819327, var8, voiceMotion.active));
        this.text(89.0F, var2 + 41.0F, 10.0F, var3 ? "Воспроизводится" : "Голосовое сообщение", var3 ? -1648145 : -5068616);
        String var10 = var3 ? time(var5 * playing.length() * 3.0F / 4.0F / 16000.0F) + " / " + voiceTime(playing) : voiceTime(playing);
        this.text(315.0F - this.measure(var10, 10.0F), var2 + 41.0F, 10.0F, var10, -1648145);
        this.opacity = opacity;
        float var11 = Math.max(72.0F, var2);
        float var12 = Math.min(402.0F, var2 + 60.0F);
        if (var12 > var11) {
            this.hit(26.0F, var11, 306.0F, var12 - var11, () -> {
                voiceMotion.clicked = System.nanoTime();
                if (!this.voice.playing(playing)) {
                    voiceMotion.progress = 0.0F;
                }
                this.voice.play(playing);
            });
        }
    }

    private String fit(String var1, float var2, float var3) {
        if (this.measure(var1, var2) <= var3) {
            return var1;
        } else {
            while (!var1.isEmpty() && this.measure(var1 + "…", var2) > var3) {
                var1 = var1.substring(0, var1.offsetByCodePoints(var1.length(), -1));
            }
            return var1 + "…";
        }
    }

    private void composer(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        if (!this.friends || this.demo != null || !this.addingFriend && !this.recipient.isEmpty()) {
            boolean var5 = this.voice.recording();
            boolean var6 = !this.voice.draft().isEmpty();
            boolean var7 = var5 || var6;
            this.composerTransition.show(var5 ? Mode.RECORD : (var6 ? Mode.PREVIEW : Mode.TEXT), Exit.NORMAL);
            this.composerTransition.tick(this.frameDelta);
            float var8 = this.composerTransition.voice();
            float var9 = this.composerTransition.weight(Mode.TEXT);
            float var10 = this.composerTransition.weight(Mode.RECORD) / Math.max(0.001F, var8);
            boolean var11 = this.composerTransition.leaving();
            boolean var12 = var11 && this.composerTransition.exit() == Exit.DELETE;
            boolean var13 = var11 && this.composerTransition.exit() == Exit.SEND;
            float opacity = this.opacity;
            String var15 = this.error.isEmpty() && this.demo == null ? IrcClient.INSTANCE.lastError() : this.error;
            if (var15.isEmpty()) {
                var15 = this.voice.error();
            }
            String var16 = var5 ? "Идёт запись · до 15 секунд" : (var6 ? "Прослушай и отправь" : "");
            if (!var11 && this.inside(296.0F, 427.0F, 43.0F, 43.0F)) {
                var16 = var7 ? "Удалить запись" : "Голосовое сообщение · до 15 секунд";
            }
            int var17 = this.input.getValue().codePointCount(0, this.input.getValue().length());
            boolean var18 = !var7 && !var11 && var17 > 500;
            if (var18) {
                var15 = "Не больше 500 символов";
            }
            if (!var15.isEmpty()) {
                this.text(26.0F, 409.0F, 11.0F, this.fit(var15, 11.0F, 350.0F), -28006);
            } else if (!var16.isEmpty()) {
                this.opacity = opacity * (var7 ? var8 : var9);
                this.text(26.0F, 409.0F, 11.0F, var16, var5 ? -28006 : -4279355);
                this.opacity = opacity;
            }
            if (!var7 && !var11 && var17 >= 460) {
                String var19 = var17 + "/500";
                this.text(376.0F - this.measure(var19, 10.0F), 410.0F, 10.0F, var19, var18 ? -28006 : -9738138);
            }
            int var37 = Colors.lerp(accent(), -28006, var10);
            int var20 = var18 ? -1426098307 : Colors.lerp(268435455, Colors.multiplyAlpha(var37, 0.25F), var8);
            this.rect(12.0F, 427.0F, 330.0F, 43.0F, 15.0F, 184549375, 0);
            this.rect(12.0F, 427.0F, 330.0F, 43.0F, 15.0F, Colors.multiplyAlpha(-13620685, var8), var20);
            boolean var21 = !this.closing && 
                !var11 && 
                !var5 && 
                !var18 && 
                (!this.friends || 
                !IrcClient.INSTANCE.sendingDirect()) && 
                (var6 || 
                !this.input.getValue()
                .isBlank()) && 
                (this.demo != null || 
                IrcClient.INSTANCE.connected()) && 
                (!this.friends || 
                !this.recipient.isEmpty() && 
                (this.demo != null || 
                IrcClient.INSTANCE.directSupported()));
            this.sendHover = this.approach(this.sendHover, (var21 || 
                var5) && 
                this.inside(351.0F, 427.0F, 43.0F, 43.0F) ? 1.0F : 0.0F, 18.0F);
            this.sendPress = this.approach(this.sendPress, this.sendPressedAt != 0L && 
                System.nanoTime() - this.sendPressedAt < 130000000L ? 1.0F : 0.0F, 24.0F);
            float var22 = this.animate("send:enabled", !var21 && !var5 ? 0.0F : 1.0F, 16.0F);
            float var23 = this.sendPress * 1.5F;
            int var24 = Colors.lerp(-13620685, accent(), 0.25F + 0.75F * var22);
            var24 = Colors.lerp(var24, -395271, this.sendHover * 0.24F);
            this.rect(
                351.0F + var23, 
                427.0F + var23, 
                43.0F - var23 * 2.0F, 
                43.0F - var23 * 2.0F, 
                15.0F - var23, 
                var24, 
                Colors.multiplyAlpha(905969663, this.sendHover));
            float var25 = this.animate("send:stop", var5 ? 1.0F : 0.0F, 18.0F);
            this.opacity = opacity * var25;
            this.voiceIcon("stop", 361.0F, 437.0F, 23.0F, -395271);
            this.opacity = opacity * (1.0F - var25);
            float var26 = var13 ? (float) Math.sin(this.composerTransition.progress() * Math.PI) * 9.0F : 0.0F;
            SdfTextRenderer.draw(
                IconFonts.FILLED_FONT, 
                "K", 
                (this.x + 351.0F + 12.0F + var26) * this.unit, 
                (this.y + 427.0F + 12.0F - var26) * this.unit, 
                18.0F - this.sendPress, 
                18.0F - this.sendPress, 
                this.unit, 
                this.fade(-395271));
            this.opacity = opacity;
            if (!var11) {
                this.hit(351.0F, 427.0F, 43.0F, 43.0F, this::send);
            }
            if (this.demo == null) {
                if (!var5) {
                    if (var6) {
                        this.composerTimer = voiceTime(this.voice.draft());
                    }
                } else {
                    if (System.nanoTime() - this.lastWaveSample >= 75000000L) {
                        System.arraycopy(this.liveWave, 1, this.liveWave, 0, this.liveWave.length - 1);
                        this.liveWave[this.liveWave.length - 1] = (float) Math.sqrt(this.voice.level());
                        this.lastWaveSample = System.nanoTime();
                    }
                    for (int index = 0; index < this.liveWave.length; index++) {
                        this.smoothLiveWave[index] = this.approach(this.smoothLiveWave[index], this.liveWave[index], 22.0F);
                    }
                    this.composerTimer = time(this.voice.seconds());
                }
                if (var7) {
                    float[] values = var5 ? this.smoothLiveWave : this.waveform(this.voice.draft());
                    for (int index2 = 0; index2 < values.length; index2++) {
                        this.composerBars[index2] = this.approach(this.composerBars[index2], values[index2], 16.0F);
                    }
                    this.composerPlayback = this.approach(this.composerPlayback, var5 ? 1.0F : this.voice.progress(this.voice.draft()), 18.0F);
                }
                if (var8 > 0.001F) {
                    this.opacity = opacity * var8;
                    float var40 = this.animate("preview:hover", !var11 && this.inside(12.0F, 427.0F, 280.0F, 43.0F) ? 1.0F : 0.0F, 18.0F);
                    float var42 = (1.0F - var8) * (!var12 && !var13 ? 3 : 6);
                    this.rect(
                        20.0F + var42, 
                        433.0F + var42, 
                        31.0F - var42 * 2.0F, 
                        31.0F - var42 * 2.0F, 
                        15.5F - var42, 
                        Colors.lerp(var37, -395271, var40 * 0.2F), 
                        0);
                    float var29 = this.animate("preview:active", !var5 && !this.voice.playing(this.voice.draft()) ? 0.0F : 1.0F, 20.0F);
                    this.playbackIcon(26.0F + var42, 439.0F + var42, 19.0F - var42 * 2.0F, var29);
                    float var30 = !var12 && !var13 ? 0.0F : 1.0F - var8;
                    float var31 = 65.0F + var30 * (var13 ? 275 : 250);
                    float var32 = 172.0F * (1.0F - var30 * 0.97F);
                    GuiRenderer.pushScissor((this.x + 12.0F) * this.unit, (this.y + 427.0F) * this.unit, 330.0F * this.unit, 43.0F * this.unit);
                    try {
                        this.wave(
                            var31, 
                            448.5F - (var13 ? var30 * 8.0F : 0.0F), 
                            var32, 
                            3.0F + 19.0F * var8, 
                            this.composerBars, 
                            this.composerPlayback, 
                            var37);
                        this.opacity = opacity * var8 * var8;
                        this.centered(267.0F, 448.5F, 11.0F, this.composerTimer, -395271);
                    } finally {
                        GuiRenderer.popScissor();
                    }
                    this.opacity = opacity * var8;
                    if (!var11) {
                        this.hit(12.0F, 427.0F, 280.0F, 43.0F, () -> {
                            if (this.voice.recording()) {
                                this.voice.finish();
                            } else if (!this.voice.draft().isEmpty()) {
                                this.voice.play(this.voice.draft());
                            }
                        });
                    }
                    float var33 = this.animate("trash:hover", !var11 && this.inside(296.0F, 427.0F, 43.0F, 43.0F) ? 1.0F : 0.0F, 18.0F);
                    this.rect(300.0F, 432.0F, 34.0F, 33.0F, 11.0F, Colors.lerp(150994943, 587174554, var33), 0);
                    float var34 = var12 ? (float) Math.sin(this.composerTransition.progress() * Math.PI) : 0.0F;
                    this.opacity = opacity * var8 * (1.0F - var34);
                    this.voiceIcon("trash", 308.0F, 440.0F, 18.0F, -3359541);
                    this.opacity = opacity * var8 * var34;
                    this.voiceIcon("trash_open", 308.0F, 440.0F - var34 * 2.0F, 18.0F, -28006);
                    this.opacity = opacity;
                }
                if (var9 > 0.001F) {
                    this.opacity = opacity * var9 * var9;
                    float var41 = this.animate("mic:hover", !var11 && this.inside(296.0F, 427.0F, 43.0F, 43.0F) ? 1.0F : 0.0F, 18.0F);
                    this.rect(300.0F, 432.0F, 34.0F, 33.0F, 11.0F, Colors.multiplyAlpha(accent(), 0.07F + var41 * 0.12F), 0);
                    float var43 = 16.0F + 4.0F * var9;
                    GuiRenderer.texture(
                        (this.x + 318.0F - var43 / 2.0F) * this.unit, 
                        (this.y + 427.0F + 22.0F - var43 / 2.0F) * this.unit, 
                        var43 * this.unit, 
                        var43 * this.unit, 
                        Identifier.parse("daamky:textures/hud/microphone.svg"))
                        .color(this.fade(!IrcClient.INSTANCE.voiceSupported() || 
                        this.friends && 
                        !IrcClient.INSTANCE.directSupported() ? -9738138 : accent()))
                        .draw();
                    this.opacity = opacity;
                }
                if (!var11) {
                    this.hit(296.0F, 427.0F, 43.0F, 43.0F, () -> {
                        if (!this.voice.recording() && this.voice.draft().isEmpty()) {
                            if (!IrcClient.INSTANCE.voiceSupported() || this.friends && !IrcClient.INSTANCE.directSupported()) {
                                this.error = "Нет соединения с сервером голосовых";
                            } else {
                                this.error = "";
                                Arrays.fill(this.liveWave, 0.0F);
                                Arrays.fill(this.smoothLiveWave, 0.0F);
                                Arrays.fill(this.composerBars, 0.0F);
                                this.composerTimer = "0:00";
                                this.composerPlayback = 1.0F;
                                this.lastWaveSample = 0L;
                                this.voice.record();
                            }
                        } else {
                            this.discardComposer(Exit.DELETE);
                        }
                    });
                }
            }
            this.input.visible = var9 > 0.001F;
            this.input.active = !var7 && !var11;
            this.input.unit = this.unit;
            this.input.opacity = this.opacity * var9 * var9;
            this.input.placeholder = this.friends ? "Сообщение для " + this.recipient + "…" : "Сообщение в общий чат…";
            this.input.setRectangle(Math.max(1, Math.round((330.0F - (this.demo != null ? 32 : 80)) * this.unit)), Math.max(1, Math.round(43.0F * this.unit)), Math.round((this.x + 12.0F + 16.0F) * this.unit), Math.round((this.y + 427.0F) * this.unit));
            if (this.input.visible) {
                this.input.extractRenderState(guiGraphicsExtractor, var2, var3, var4);
            }
        } else {
            this.friendComposer(guiGraphicsExtractor, var2, var3, var4);
        }
    }

    private boolean inside(float var1, float var2, float var3, float var4) {
        return !this.closing && this.mouseX >= var1 && this.mouseY >= var2 && this.mouseX < var1 + var3 && this.mouseY < var2 + var4;
    }

    private void friendDirectory() {
        this.text(26.0F, 85.0F, 18.0F, this.blockedList ? "Заблокированные" : "Твои друзья", -395271);
        String var1 = this.blockedList ? "← К друзьям" : "Блокировки";
        this.text(282.0F, 90.0F, 10.0F, var1, accent());
        this.hit(272.0F, 77.0F, 112.0F, 30.0F, () -> {
            this.blockedList = !this.blockedList;
            this.blockedOffset = 0;
        });
        var list = this.blockedList ? BlockedContacts.get().names() : IrcContacts.get().names();
        this.blockedOffset = Math.clamp((long) this.blockedOffset, 0, Math.max(0, list.size() - 5));
        if (list.isEmpty()) {
            this.centered(201.0F, 220.0F, 15.0F, this.blockedList ? "Список пуст" : "Добавь первого друга", -395271);
            this.centered(
                201.0F, 
                250.0F, 
                11.0F, 
                this.blockedList ? "Здесь можно снять блокировку" : "Введи его ник Daamky внизу", 
                -4279355);
        }
        for (int index = 0; index < Math.min(5, list.size() - this.blockedOffset); index++) {
            String recipient = (String) list.get(index + this.blockedOffset);
            float var5 = 120 + index * 51;
            float var6 = this.animate("directory:" + recipient, this.inside(22.0F, var5, 360.0F, 45.0F) ? 1.0F : 0.0F, 16.0F);
            this.rect(22.0F, var5, 360.0F, 45.0F, 13.0F, Colors.multiplyAlpha(accent(), 0.04F + 0.07F * var6), 0);
            this.avatar(recipient, 32.0F, var5 + 8.0F, 29.0F);
            this.text(72.0F, var5 + 9.0F, 13.0F, this.fit(recipient, 13.0F, 192.0F), -395271);
            this.text(72.0F, var5 + 28.0F, 9.0F, IrcClient.INSTANCE.online(recipient) ? "В сети" : "Офлайн", -4279355);
            this.hit(22.0F, var5, 254.0F, 45.0F, () -> {
                if (!this.blockedList) {
                    this.select(true, recipient);
                }
            });
            this.text(282.0F, var5 + 18.0F, 10.0F, this.blockedList ? "Разблок." : "Блокировать", this.blockedList ? accent() : -28006);
            this.hit(276.0F, var5, 106.0F, 45.0F, () -> {
                if (!BlockedContacts.get().set(recipient, !this.blockedList)) {
                    this.error = "Не удалось сохранить";
                } else {
                    this.voice.stopPlayback();
                    IrcNotifications.read(recipient);
                    this.rowRevision = -1L;
                }
            });
        }
        this.centered(201.0F, 390.0F, 10.0F, "Нажми на друга, чтобы открыть личные сообщения", -4279355);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
    }

    public IrcScreen(String gameChatDraft) {
        super(Component.literal("IrcChat"));
        this.hits = new ArrayList<>();
        this.drafts = new LinkedHashMap<>();
        this.openedAt = System.nanoTime();
        this.voice = new VoiceMessageRecorder();
        this.waveforms = new LinkedHashMap<String, float[]>(32, 0.75F, true) {

            @Override
            protected boolean removeEldestEntry(Entry<String, float[]> entry) {
                return this.size() > 32;
            }

            {
                Objects.requireNonNull(IrcScreen.this);
            }
        };
        this.liveWave = new float[36];
        this.smoothLiveWave = new float[36];
        this.motion = new LinkedHashMap<String, Float>() {

            {
                Objects.requireNonNull(IrcScreen.this);
            }

            @Override
            protected boolean removeEldestEntry(Entry<String, Float> entry) {
                return this.size() > 192;
            }
        };
        this.voiceMotion = new LinkedHashMap<String, VoiceMotion>(32, 0.75F, true) {

            {
                Objects.requireNonNull(IrcScreen.this);
            }

            @Override
            protected boolean removeEldestEntry(Entry<String, VoiceMotion> entry) {
                return this.size() > 32;
            }
        };
        this.friendNotice = "";
        this.messageArrival = new LinkedHashMap<Event, Long>() {

            {
                Objects.requireNonNull(IrcScreen.this);
            }

            @Override
            protected boolean removeEldestEntry(Entry<Event, Long> entry) {
                return this.size() > 240;
            }
        };
        this.composerTransition = new IrcPanelAnimation();
        this.composerBars = new float[36];
        this.composerTimer = "0:00";
        this.pendingText = "";
        this.pendingVoice = "";
        this.pendingChannel = "";
        this.recipient = "";
        this.error = "";
        this.unit = 1.0F;
        this.cachedMessages = List.of();
        this.cachedRows = List.of();
        this.cachedRevision = -1L;
        this.rowRevision = -1L;
        this.rowChannel = "";
        this.gameChatDraft = gameChatDraft;
        if (this.demo != null) {
            this.friends = true;
            this.recipient = IrcPreview.FRIENDS.getFirst();
            this.tabPosition = this.contactProgress = 1.0F;
        }
    }

    private float approach(float var1, float var2, float var3) {
        float var4 = var2 + (var1 - var2) * (float) Math.exp(-this.frameDelta * var3);
        return Math.abs(var4 - var2) < 0.001F ? var2 : var4;
    }

    private String channel() {
        return this.friends ? (this.addingFriend ? "#add-friend" : "@" + this.recipient.toLowerCase(Locale.ROOT)) : "#global";
    }

    private static int accent() {
        return AccentColors.getAccent();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        long lastFrame = System.nanoTime();
        float frameDelta = this.lastFrame == 0L ? 0.016666668F : Math.min(0.05F, (float) (lastFrame - this.lastFrame) / 1.0E9F);
        this.frameDelta = frameDelta;
        this.channelReveal = this.approach(this.channelReveal, 1.0F, 14.0F);
        this.messageShift = this.approach(this.messageShift, 0.0F, 15.0F);
        this.lastFrame = lastFrame;
        float var8 = Math.clamp((float) (lastFrame - this.openedAt) / 3.0E8F, 0.0F, 1.0F);
        this.opacity = 1.0F - (float) Math.pow(1.0F - var8, 3.0);
        if (this.closing) {
            float var9 = Math.clamp((float) (lastFrame - this.closeAt) / 1.8E8F, 0.0F, 1.0F);
            this.opacity *= 1.0F - var9;
            if (var9 >= 1.0F) {
                this.minecraft.execute(() -> this.minecraft.setScreenAndShow(new ChatScreen(this.gameChatDraft, false)));
                return;
            }
        }
        this.unit = Math.min(this.width / 1920.0F, this.height / 1080.0F);
        this.x = (this.width / this.unit - 402.0F) / 2.0F;
        this.y = (this.height / this.unit - 485.0F) / 2.0F;
        this.mouseX = var2 / this.unit - this.x;
        this.mouseY = var3 / this.unit - this.y;
        this.tabPosition = this.tabPosition + ((this.friends ? 1 : 0) - this.tabPosition) * (1.0F - (float) Math.exp(-18.0F * frameDelta));
        this.contactProgress = this.approach(this.contactProgress, this.friends ? 1.0F : 0.0F, 14.0F);
        this.globalHover = this.approach(this.globalHover, this.inside(20.0F, 12.0F, 180.5F, 40.0F) ? 1.0F : 0.0F, 16.0F);
        this.friendsHover = this.approach(this.friendsHover, this.inside(200.5F, 12.0F, 180.5F, 40.0F) ? 1.0F : 0.0F, 16.0F);
        this.hits.clear();
        RenderContext.enter2D(this.minecraft.gui, guiGraphicsExtractor, this.minecraft.getDeltaTracker());
        try {
            GuiRenderer.beginFrame();
            GuiRenderer.setBackdropBlurScale(1.0F);
            long cachedRevision = this.demo == null ? IrcClient.INSTANCE.revision() : this.demo.revision();
            if (this.cachedRevision != cachedRevision) {
                this.cachedMessages = this.demo == null ? IrcClient.INSTANCE.messages()
                    .stream()
                    .map(message -> new Event(
                    message.role(), 
                    message.username(), 
                    message.recipient(), 
                    message.text(), 
                    message.time(), 
                    message.direct(), 
                    message.voice()))
                    .toList() : this.demo.messages();
                this.cachedRevision = cachedRevision;
            }
            this.panel(0.0F, 0.0F, 402.0F, 485.0F, 25.0F);
            this.rect(20.0F, 12.0F, 361.0F, 40.0F, 15.0F, 184549375, 268435455);
            this.rect(32.0F, 18.0F, 156.0F, 29.0F, 10.0F, Colors.multiplyAlpha(285212671, this.globalHover), 0);
            this.rect(212.0F, 18.0F, 156.0F, 29.0F, 10.0F, Colors.multiplyAlpha(285212671, this.friendsHover), 0);
            this.rect(32.0F + this.tabPosition * 180.0F, 18.0F, 156.0F, 29.0F, 10.0F, accent(), 0);
            this.centered(110.0F, 32.5F, 15.0F, "Globals", Colors.lerp(-395271, -9738138, this.tabPosition));
            this.centered(290.0F, 32.5F, 15.0F, "Friends", Colors.lerp(-9738138, -395271, this.tabPosition));
            this.hit(20.0F, 12.0F, 180.5F, 40.0F, () -> this.select(false, this.recipient));
            this.hit(200.5F, 12.0F, 180.5F, 40.0F, () -> this.select(true, this.recipient));
            if (this.contactProgress > 0.005F) {
                this.renderContacts();
            }
            this.messages();
            this.composer(guiGraphicsExtractor, var2, var3, var4);
            GuiRenderer.flush();
        } finally {
            RenderContext.exit2D();
        }
    }

    private void openContacts() {
        this.drafts.put(this.channel(), this.input.getValue());
        this.voice.discard();
        this.composerTransition.reset();
        this.addingFriend = true;
        this.blockedList = false;
        this.blockedOffset = 0;
        this.input.setValue("");
        this.input.active = true;
        this.setFocused(this.input);
        this.input.setFocused(true);
        this.error = "";
        this.friendNotice = "Ник пользователя Daamky · до 32 символов";
    }

    private int roleColor(String var1) {
        return switch(var1) {
            case "Owner", "Admin" ->
                -37772;
            case "Designer", "Media", "Beta" ->
                accent();
            default ->
                -4277571;
        };
    }

    private float[] waveform(String var1) {
        return this.waveforms.computeIfAbsent(var1, VoiceWaveform::envelope);
    }

    private void plus(float var1, float var2, int var3) {
        this.rect(var1 - 6.0F, var2 - 1.0F, 12.0F, 2.0F, 1.0F, var3, 0);
        this.rect(var1 - 1.0F, var2 - 6.0F, 2.0F, 12.0F, 1.0F, var3, 0);
    }

    @Override
    public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
        if (this.closing) {
            return true;
        } else if (!this.friends || !this.addingFriend && !this.recipient.isEmpty()) {
            float var11 = (float) var1 / this.unit - this.x;
            float var10 = (float) var3 / this.unit - this.y;
            if (this.friends && var10 >= -53.0F && var10 <= -4.0F && var11 >= 0.0F && var11 <= 402.0F) {
                this.contactOffset = Math.clamp((long) (this.contactOffset - (int) Math.signum(var7)), 0, Math.max(0, this.contacts()
                    .size() - 3));
                return true;
            } else if (var11 >= 20.0F && var11 <= 386.0F && var10 >= 72.0F && var10 <= 402.0F) {
                this.scrollTarget = Math.clamp(this.scrollTarget + (float) var7 * 32.0F, 0.0F, this.maximumScroll);
                return true;
            } else {
                return false;
            }
        } else {
            int var9 = this.blockedList ? BlockedContacts.get().names().size() : IrcContacts.get().names().size();
            this.blockedOffset = Math.clamp((long) (this.blockedOffset - (int) Math.signum(var7)), 0, Math.max(0, var9 - 5));
            return true;
        }
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return !this.closing && 
            !this.voice.recording() && 
            this.voice.draft()
            .isEmpty() && 
            !this.composerTransition.leaving() ? super.charTyped(event) : true;
    }

    private float animate(String var1, float var2, float var3) {
        float var4 = this.approach(this.motion.getOrDefault(var1, 0.0F), var2, var3);
        this.motion.put(var1, var4);
        return var4;
    }

    private void messages() {
        if (!this.friends || this.demo != null || !this.addingFriend && !this.recipient.isEmpty()) {
            if (this.friends && this.demo == null) {
                if (this.reading(this.recipient)) {
                    IrcNotifications.read(this.recipient);
                }
                this.text(26.0F, 60.0F, 10.0F, this.fit(this.recipient, 10.0F, 145.0F), -395271);
                boolean var1 = IrcClient.INSTANCE.online(this.recipient);
                this.text(178.0F, 60.0F, 9.0F, var1 ? "В сети" : "Офлайн", var1 ? accent() : -9738138);
                boolean var2 = IrcContacts.get().contains(this.recipient);
                String var3 = var2 ? "− Удалить друга" : "+ В друзья";
                this.text(278.0F, 60.0F, 9.0F, var3, accent());
                this.hit(268.0F, 53.0F, 113.0F, 18.0F, () -> {
                    if (!IrcContacts.get().set(this.recipient, !var2)) {
                        this.error = "Не удалось сохранить друзей";
                    }
                });
            }
            if (this.rowRevision != this.cachedRevision || !this.rowChannel.equals(this.channel()) || this.rowUnit != this.unit) {
                ArrayList<Row> rows = new ArrayList();
                this.contentHeight = 0.0F;
                for (Event event : this.cachedMessages) {
                    if (!BlockedContacts.get()
                        .contains(event.author()) && 
                        IrcMessageParser.matches(event, this.friends, this.recipient, this.self())) {
                        var list = IrcMessageParser.wrap(event.text(), 350.0F, var1x -> this.measure(var1x, 14.0F));
                        float height = event.voice().isEmpty() ? 41 + list.size() * 16 : 110.0F;
                        rows.add(new Row(event, list, height));
                        this.messageArrival.putIfAbsent(event, this.lastFrame);
                        this.contentHeight += height;
                    }
                }
                float var17 = Math.max(0.0F, this.contentHeight - 330.0F);
                if (this.scrollTarget < 1.0F && this.rowChannel.equals(this.channel()) && !this.cachedRows.isEmpty()) {
                    this.messageShift = this.messageShift + Math.max(0.0F, var17 - this.maximumScroll);
                    this.messageShift = Math.min(this.messageShift, 165.0F);
                }
                if (this.scrollTarget > 0.0F && this.rowChannel.equals(this.channel())) {
                    this.scroll = MessageScrollAnchor.adjust(this.cachedRows, rows, Row::height, this.scroll, this.maximumScroll, var17);
                    this.scrollTarget = MessageScrollAnchor.adjust(
                        this.cachedRows, 
                        rows, 
                        Row::height, 
                        this.scrollTarget, 
                        this.maximumScroll, 
                        var17);
                }
                this.cachedRows = List.copyOf(rows);
                this.rowRevision = this.cachedRevision;
                this.rowChannel = this.channel();
                this.rowUnit = this.unit;
            }
            this.maximumScroll = Math.max(0.0F, this.contentHeight - 330.0F);
            this.scrollTarget = Math.clamp(this.scrollTarget, 0.0F, this.maximumScroll);
            this.scroll = this.approach(this.scroll, this.scrollTarget, 18.0F);
            this.scroll = Math.clamp(this.scroll, 0.0F, this.maximumScroll);
            GuiRenderer.pushScissor((this.x + 24.0F) * this.unit, (this.y + 72.0F) * this.unit, 354.0F * this.unit, 330.0F * this.unit);
            float opacity = this.opacity;
            this.opacity = this.opacity * this.channelReveal;
            try {
                if (this.cachedRows.isEmpty()) {
                    this.emptyState();
                }
                float var18 = 72.0F - this.maximumScroll + this.scroll + this.messageShift + (1.0F - this.channelReveal) * 9.0F;
                for (Row row : this.cachedRows) {
                    if (var18 + row.height() >= 72.0F && var18 < 402.0F) {
                        Event event2 = row.event();
                        float var6 = Math.clamp((float) (this.lastFrame - this.messageArrival.getOrDefault(event2, 0L)) / 2.6E8F, 0.0F, 1.0F);
                        var6 = 1.0F - (float) Math.pow(1.0F - var6, 3.0);
                        this.opacity = opacity * this.channelReveal * var6;
                        this.avatar(event2.author(), 26.0F, var18, 29.0F);
                        String var7 = this.fit(event2.author(), 15.0F, 220.0F);
                        this.text(65.0F, var18 + 7.0F, 15.0F, var7, -395271);
                        this.text(
                            65.0F + this.measure(var7, 15.0F) + 10.0F, 
                            var18 + 8.0F, 
                            13.0F, 
                            event2.role(), 
                            this.roleColor(event2.role()));
                        float var8 = var18 + 36.0F;
                        if (event2.voice().isEmpty()) {
                            for (String var10 : row.lines()) {
                                this.text(26.0F, var8, 14.0F, var10, -9738138);
                                var8 += 16.0F;
                            }
                        } else {
                            this.voiceMessage(event2.voice(), var8);
                        }
                        float var25 = Math.max(72.0F, var18);
                        float var26 = Math.min(402.0F, var18 + 29.0F);
                        if (var26 > var25) {
                            this.hit(26.0F, var25, 270.0F, var26 - var25, () -> {
                                if (!event2.author().equalsIgnoreCase(this.self())) {
                                    this.select(true, event2.author());
                                }
                            });
                        }
                    }
                    var18 += row.height();
                }
            } finally {
                this.opacity = opacity;
                GuiRenderer.popScissor();
            }
            if (this.maximumScroll > 0.0F) {
                float var19 = Math.max(20.0F, 108900.0F / this.contentHeight);
                this.rect(
                    384.0F, 
                    72.0F + (this.maximumScroll - this.scroll) / this.maximumScroll * (330.0F - var19), 
                    2.0F, 
                    var19, 
                    1.0F, 
                    Colors.multiplyAlpha(accent(), 0.44F), 
                    0);
            }
        } else {
            this.friendDirectory();
        }
    }

    @Override
    public void tick() {
        if (this.pendingReceipt != 0L && !IrcClient.INSTANCE.sendingDirect()) {
            if (IrcClient.INSTANCE.directReceipt() >= this.pendingReceipt) {
                if (this.pendingChannel.equals(this.channel())) {
                    if (!this.pendingVoice.isEmpty() && this.pendingVoice.equals(this.voice.draft())) {
                        this.discardComposer(Exit.SEND);
                    }
                    if (!this.pendingText.isEmpty() && this.pendingText.equals(this.input.getValue())) {
                        this.input.setValue("");
                    }
                }
                if (this.pendingText.equals(this.drafts.get(this.pendingChannel))) {
                    this.drafts.put(this.pendingChannel, "");
                }
            }
            this.pendingReceipt = 0L;
            this.pendingText = this.pendingVoice = this.pendingChannel = "";
        }
    }

    private void panel(float var1, float var2, float var3, float var4, float var5) {
        GuiRenderer.rect((this.x + var1) * this.unit, (this.y + var2) * this.unit, var3 * this.unit, var4 * this.unit)
            .radius(var5 * this.unit)
            .color(this.fade(-652403941))
            .blur(Math.max(140.0F * this.unit, 100.0F / this.minecraft.getWindow()
            .getGuiScale()), this.opacity)
            .blurTintScale(1.0F)
            .draw();
    }

    private void text(float var1, float var2, float var3, String var4, int var5) {
        GuiRenderer.text((this.x + var1) * this.unit, (this.y + var2) * this.unit, var3 * this.unit, IrcDisplayText.display(var4))
            .font(Fonts.sfPro(500))
            .color(this.fade(var5))
            .draw();
    }

    @Override
    protected void init() {
        String var1 = this.input == null ? this.drafts.getOrDefault(this.channel(), "") : this.input.getValue();
        this.input = new IrcEditBox();
        this.input.setValue(var1);
        this.input.setResponder(var1x -> {
            this.error = "";
            this.friendNotice = "";
            if (this.demo == null) {
                IrcClient.INSTANCE.clearError();
            }
        });
        this.addWidget(this.input);
        this.setInitialFocus(this.input);
        this.minecraft.onTextInputFocusChange(this, true);
        if (this.demo == null) {
            IrcClient.INSTANCE.connect();
        }
    }

    private void wave(float var1, float var2, float var3, float var4, float[] values, float var6, int var7) {
        float var8 = var3 / values.length;
        float var9 = Math.min(3.2F, var8 * 0.52F);
        for (int index = 0; index < values.length; index++) {
            float var11 = 3.0F + values[index] * (var4 - 3.0F);
            int var12 = Colors.lerp(-8819327, var7, Math.clamp(var6 * values.length - index, 0.0F, 1.0F));
            this.rect(var1 + index * var8, var2 - var11 / 2.0F, var9, var11, var9 / 2.0F, var12, 0);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void send() {
        if (!this.closing && !this.composerTransition.leaving() && (!this.friends || !IrcClient.INSTANCE.sendingDirect())) {
            this.sendPressedAt = System.nanoTime();
            if (!this.friends || this.demo != null || !this.addingFriend && !this.recipient.isEmpty()) {
                if (this.voice.recording()) {
                    this.voice.finish();
                } else if (this.voice.draft().isEmpty()) {
                    this.sendPressedAt = System.nanoTime();
                    String pendingText = this.input.getValue();
                    if (!pendingText.isBlank()) {
                        if (pendingText.codePointCount(0, pendingText.length()) > 500) {
                            this.error = "Не больше 500 символов в сообщении";
                        } else if (this.friends && this.recipient.isEmpty()) {
                            this.error = "Выбери собеседника";
                        } else if (this.demo != null) {
                            this.demo.send(this.friends ? this.recipient : "", pendingText);
                            this.input.setValue("");
                            this.scrollTarget = 0.0F;
                        } else if (!IrcClient.INSTANCE.connected()) {
                            this.error = "Нет соединения. Сообщение сохранено.";
                        } else {
                            long pendingReceipt = IrcClient.INSTANCE.directReceipt() + 1L;
                            if (IrcClient.INSTANCE.send(pendingText, this.friends ? this.recipient : "")) {
                                if (this.friends) {
                                    this.pendingReceipt = pendingReceipt;
                                    this.pendingText = pendingText;
                                    this.pendingChannel = this.channel();
                                } else {
                                    this.input.setValue("");
                                    this.drafts.put(this.channel(), "");
                                }
                                this.scrollTarget = 0.0F;
                                this.error = "";
                            } else {
                                this.error = IrcClient.INSTANCE.lastError();
                                if (this.error.isEmpty()) {
                                    this.error = "Не удалось отправить. Сообщение сохранено.";
                                }
                            }
                        }
                    }
                } else if (this.demo == null) {
                    long pendingReceipt2 = IrcClient.INSTANCE.directReceipt() + 1L;
                    if (IrcClient.INSTANCE.sendVoice(this.voice.draft(), this.friends ? this.recipient : "")) {
                        if (this.friends) {
                            this.pendingReceipt = pendingReceipt2;
                            this.pendingVoice = this.voice.draft();
                            this.pendingChannel = this.channel();
                        } else {
                            this.discardComposer(Exit.SEND);
                        }
                        this.scrollTarget = 0.0F;
                        this.error = "";
                    } else {
                        this.error = IrcClient.INSTANCE.lastError();
                    }
                }
            } else {
                this.addFriend(this.input.getValue());
            }
        }
    }

    private void hit(float var1, float var2, float w, float var4, Runnable runnable) {
        this.hits.add(new Hit(this.x + var1, this.y + var2, w, var4, runnable));
    }

    private void centered(float var1, float var2, float var3, String var4, int var5) {
        this.text(
            var1 - this.measure(var4, var3) / 2.0F, 
            Fonts.sfPro(500)
            .centeredTextY(var2 * this.unit, var3 * this.unit) / this.unit, 
            var3, 
            var4, 
            var5);
    }

    private void select(boolean friends, String recipient) {
        this.voice.discard();
        this.composerTransition.reset();
        this.input.active = true;
        this.drafts.put(this.channel(), this.input.getValue());
        this.friends = friends;
        this.addingFriend = false;
        this.channelReveal = 0.0F;
        this.messageShift = 0.0F;
        this.recipient = recipient;
        if (friends && this.recipient.isEmpty() && !this.contacts().isEmpty()) {
            this.recipient = this.contacts().getFirst();
        }
        if (friends) {
            var list = this.contacts();
            for (int contactOffset = 0; contactOffset < list.size(); contactOffset++) {
                if (((String) list.get(contactOffset)).equalsIgnoreCase(this.recipient)) {
                    if (contactOffset < this.contactOffset) {
                        this.contactOffset = contactOffset;
                    } else if (contactOffset >= this.contactOffset + 3) {
                        this.contactOffset = contactOffset - 3 + 1;
                    }
                    break;
                }
            }
        }
        this.input.setValue(this.drafts.getOrDefault(this.channel(), ""));
        if (friends && !this.recipient.isEmpty()) {
            IrcNotifications.read(this.recipient);
        }
        this.setFocused(this.input);
        this.input.setFocused(true);
        this.scroll = this.scrollTarget = 0.0F;
        this.error = "";
    }

    private void emptyState() {
        boolean var1 = this.demo != null || IrcClient.INSTANCE.connected();
        this.rect(179.0F, 185.0F, 44.0F, 44.0F, 15.0F, Colors.multiplyAlpha(accent(), 0.05F), Colors.multiplyAlpha(accent(), 0.07F));
        SdfTextRenderer.draw(
            IconFonts.FILLED_FONT, 
            this.friends ? "i" : "3", 
            (this.x + 191.0F) * this.unit, 
            (this.y + 197.0F) * this.unit, 
            20.0F, 
            20.0F, 
            this.unit, 
            this.fade(Colors.lerp(accent(), -1, 0.3F)));
        this.centered(201.0F, 253.0F, 16.0F, var1 ? (this.friends ? "Личные сообщения" : "Общий чат") : "Подключаемся к IRC", -395271);
        String var2 = !var1 ? IrcClient.INSTANCE.status() : (this.friends && 
            this.recipient.isEmpty() ? "Добавь друга: " + CommandManager.INSTANCE.getPrefix() + "friend add <ник>" : "Начни разговор первым");
        this.centered(201.0F, 279.0F, 12.0F, var2, -9738138);
    }

    private void rect(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
        GuiRenderer.rect((this.x + var1) * this.unit, (this.y + var2) * this.unit, var3 * this.unit, var4 * this.unit)
            .radius(var5 * this.unit)
            .color(this.fade(var6))
            .border(this.unit, this.fade(var7))
            .draw();
    }

    private List<String> contacts() {
        if (this.demo != null) {
            return IrcPreview.FRIENDS;
        } else {
            LinkedHashMap<String, String> map = new LinkedHashMap();
            for (String var3 : IrcContacts.get().names()) {
                map.put(var3.toLowerCase(Locale.ROOT), var3);
            }
            for (Event event : this.cachedMessages) {
                if (event.direct()) {
                    String var4 = event.author().equalsIgnoreCase(this.self()) ? event.recipient() : event.author();
                    map.putIfAbsent(var4.toLowerCase(Locale.ROOT), var4);
                }
            }
            map.remove(this.self().toLowerCase(Locale.ROOT));
            map.values().removeIf(var0 -> BlockedContacts.get().contains(var0));
            return List.copyOf(map.values());
        }
    }

    private static String time(float var0) {
        int var1 = Math.max(0, (int) var0);
        return "0:" + (var1 < 10 ? "0" : "") + var1;
    }

    private void avatar(String var1, float var2, float var3, float var4) {
        ProfileAvatarRenderer.draw(
            (this.x + var2) * this.unit, 
            (this.y + var3) * this.unit, 
            var4 * this.unit, 
            var4 / 2.0F * this.unit, 
            this.fade(-395271));
    }

    private void friendComposer(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        String var5 = !this.error.isEmpty() ? this.error : (this.friendNotice.isEmpty() ? "Добавить по нику Daamky" : this.friendNotice);
        this.text(26.0F, 409.0F, 11.0F, this.fit(var5, 11.0F, 350.0F), this.error.isEmpty() ? -4279355 : -28006);
        float var6 = this.animate("friend:add", this.inside(351.0F, 427.0F, 43.0F, 43.0F) ? 1.0F : 0.0F, 18.0F);
        float var7 = this.animate("friend:press", System.nanoTime() - this.sendPressedAt < 150000000L ? 1.0F : 0.0F, 22.0F);
        this.rect(12.0F, 427.0F, 330.0F, 43.0F, 15.0F, 184549375, this.error.isEmpty() ? 268435455 : 1728025242);
        this.rect(
            351.0F + var7, 
            427.0F + var7, 
            43.0F - 2.0F * var7, 
            43.0F - 2.0F * var7, 
            15.0F, 
            Colors.lerp(accent(), -395271, var6 * 0.2F), 
            0);
        this.plus(372.5F, 448.5F, -14344916);
        this.hit(351.0F, 427.0F, 43.0F, 43.0F, this::send);
        this.input.visible = true;
        this.input.active = true;
        this.input.unit = this.unit;
        this.input.opacity = this.opacity;
        this.input.placeholder = "Ник игрока…";
        this.input.setRectangle(Math.max(1, Math.round(298.0F * this.unit)), Math.max(1, Math.round(43.0F * this.unit)), Math.round((this.x + 12.0F + 16.0F) * this.unit), Math.round((this.y + 427.0F) * this.unit));
        this.input.extractRenderState(guiGraphicsExtractor, var2, var3, var4);
    }

    private void playbackIcon(float var1, float var2, float var3, float var4) {
        float opacity = this.opacity;
        this.opacity = opacity * (1.0F - var4);
        this.voiceIcon("play", var1 + var4 * 2.0F, var2 + var4 * 2.0F, var3 - var4 * 4.0F, -14344916);
        this.opacity = opacity * var4;
        this.voiceIcon("stop", var1 + (1.0F - var4) * 2.0F, var2 + (1.0F - var4) * 2.0F, var3 - (1.0F - var4) * 4.0F, -14344916);
        this.opacity = opacity;
    }

    private int fade(int var1) {
        return Colors.multiplyAlpha(var1, this.opacity);
    }

    @Override
    public void removed() {
        this.voice.discard();
        this.minecraft.onTextInputFocusChange(this, false);
        super.removed();
    }

    private static String voiceTime(String var0) {
        int var1 = Math.max(1, Math.round(var0.length() * 3 / 4.0F / 16000.0F));
        return time(var1);
    }

    public boolean reading(String var1) {
        return this.friends && !this.addingFriend && !this.closing && this.scrollTarget < 8.0F && this.recipient.equalsIgnoreCase(var1);
    }

    private void voiceIcon(String var1, float var2, float var3, float var4, int var5) {
        GuiRenderer.texture(
            (this.x + var2) * this.unit, 
            (this.y + var3) * this.unit, 
            var4 * this.unit, 
            var4 * this.unit, 
            Identifier.parse("daamky:textures/irc/" + var1 + ".svg"))
            .color(this.fade(var5))
            .draw();
    }

    @Override
    public void onClose() {
        this.voice.discard();
        if (!this.closing) {
            this.closing = true;
            this.closeAt = System.nanoTime();
        }
    }

    private void discardComposer(Exit exit) {
        this.voice.discard();
        this.composerTransition.show(Mode.TEXT, exit);
    }

    record Hit(float x, float y, float w, float h, Runnable action) {

        boolean contains(float var1, float var2) {
            return var1 >= this.x && var2 >= this.y && var1 < this.x + this.w && var2 < this.y + this.h;
        }
    }

    record Row(Event event, List<String> lines, float height) {
    }

    static final class VoiceMotion {

        long updated;

        float reveal;

        float press;

        float progress;

        float hover;

        long clicked;

        float active;

        private VoiceMotion() {
        }
    }
}
