package klodovka.klaifmvp.screen.menu;

import com.mojang.blaze3d.Blaze3D;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.account.AccountProfiles;
import klodovka.klaifmvp.account.AccountProfiles.Profile;
import klodovka.klaifmvp.account.AccountServices;
import klodovka.klaifmvp.account.MicrosoftCredentialStore;
import klodovka.klaifmvp.account.MicrosoftLogin;
import klodovka.klaifmvp.account.MicrosoftLogin.Prompt;
import klodovka.klaifmvp.account.MicrosoftLogin.Session;
import klodovka.klaifmvp.account.auth.MicrosoftAuthConfig;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.font.SdfFont.Bounds;
import klodovka.klaifmvp.render.font.SdfFont.Line;
import klodovka.klaifmvp.render.font.SdfTextRenderer;
import klodovka.klaifmvp.render.gui.BorderRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer.RectBuilder;
import klodovka.klaifmvp.render.gui.ProfileAvatarRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiAnimation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class MainMenuScreen extends Screen {

    private final List<AccountHit> accountHits;

    private int focus;

    private String message;

    private boolean exitDrag;

    private boolean confirmClear;

    private AccountDialog accountDialog;

    private float scrollTarget;

    private Prompt microsoftPrompt;

    private MicrosoftLogin microsoftLogin;

    private String authStage;

    private float my;

    private static final Identifier LOGO = Identifier.parse("daamky:textures/hud/logo.svg");

    private final ClickGuiAnimation motion;

    private String deletePendingAccount;

    private int field;

    private float cy;

    private String authError;

    private volatile int authGeneration;

    private float mx;

    private float cx;

    private final List<DissolvingAccount> dissolving;

    private final List<Action> actions;

    private Profile loginProfile;

    private long previous;

    private String nickname;

    private float unit;

    private float maximumScroll;

    private float entrance;

    private boolean accounts;

    private float scroll;

    private float exitProgress;

    private final Map<String, MarqueeState> accountMarquees;

    private float delta;

    private static final int MUTED = -6907508;

    private final MicrosoftCredentialStore microsoftStore;

    private static final Identifier BACKGROUND = Identifier.parse("daamky:textures/menu/swamp-background.png");

    private final AccountProfiles profiles = new AccountProfiles();

    private String query;

    private float opacity;

    private static final int WHITE = -460552;

    private boolean selectAll;

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (this.accountDialog != AccountDialog.NONE) {
            if (keyEvent.key() == 41) {
                this.closeAccountDialog();
                return true;
            } else if (keyEvent.key() == 43) {
                this.focus = Math.floorMod(this.focus + ((keyEvent.modifiers() & 3) != 0 ? -1 : 1), Math.max(1, this.actions.size()));
                return true;
            } else {
                if (keyEvent.key() == 40 && this.focus >= 0 && this.focus < this.actions.size()) {
                    this.actions.get(this.focus).run.run();
                }
                return true;
            }
        } else if (keyEvent.key() == 41) {
            if (this.accounts && this.deletePendingAccount != null) {
                this.deletePendingAccount = null;
                this.message = Translations.ui("Deletion cancelled");
                return true;
            } else {
                this.onClose();
                return true;
            }
        } else if (keyEvent.key() == 43) {
            this.setField(0);
            this.focus = Math.floorMod(this.focus + ((keyEvent.modifiers() & 3) != 0 ? -1 : 1), Math.max(1, this.actions.size()));
            return true;
        } else if (keyEvent.key() == 40) {
            if (this.field == 1) {
                this.message = this.profiles.add(this.nickname) ? Translations.ui("Added") + " " + this.nickname : Translations.ui("Use a unique nickname: 3-16 letters, digits or _");
            } else if (this.focus >= 0 && this.focus < this.actions.size()) {
                this.actions.get(this.focus).run.run();
            }
            return true;
        } else if (this.field == 0) {
            return super.keyPressed(keyEvent);
        } else if (keyEvent.isSelectAll()) {
            this.selectAll = true;
            return true;
        } else if (keyEvent.key() != 42 && (keyEvent.key() != 76 || !this.selectAll)) {
            if (!keyEvent.isCopy() && !keyEvent.isCut()) {
                if (keyEvent.isPaste()) {
                    String clipboard = this.minecraft.keyboardHandler.getClipboard();
                    if (!clipboard.isEmpty()) {
                        clipboard.codePoints().forEach(var1x -> this.charTyped(new CharacterEvent(var1x)));
                    }
                    return true;
                } else {
                    return super.keyPressed(keyEvent);
                }
            } else {
                if (this.selectAll) {
                    this.minecraft.keyboardHandler.setClipboard(this.field == 1 ? this.nickname : this.query);
                    if (keyEvent.isCut()) {
                        if (this.field == 1) {
                            this.nickname = "";
                        } else {
                            this.query = "";
                            this.scrollTarget = 0.0F;
                        }
                        this.selectAll = false;
                    }
                }
                return true;
            }
        } else {
            String var2 = this.field == 1 ? this.nickname : this.query;
            String nickname = !this.selectAll && !var2.isEmpty() ? var2.substring(0, var2.offsetByCodePoints(var2.length(), -1)) : "";
            if (this.field == 1) {
                this.nickname = nickname;
            } else {
                this.query = nickname;
                this.scrollTarget = 0.0F;
            }
            this.selectAll = false;
            return true;
        }
    }

    @Override
    public void onClose() {
        if (this.accountDialog != AccountDialog.NONE) {
            this.closeAccountDialog();
        } else {
            if (this.accounts) {
                this.entrance = 0.0F;
            }
            this.accounts = false;
            this.setField(0);
            this.message = "";
            this.confirmClear = false;
            this.deletePendingAccount = null;
            this.accountMarquees.clear();
            this.dissolving.clear();
            this.focus = -1;
            this.exitDrag = false;
        }
    }

    private void button(String var1, String var2, float x, float y, float w, float var6, boolean var7, Runnable runnable) {
        this.button(var1, var2, x, y, w, var6, var7, runnable, false, false);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.accountDialog != AccountDialog.NONE) {
            return true;
        } else if (this.field != 0 && event.isAllowedChatCharacter()) {
            String nickname = this.selectAll ? "" : (this.field == 1 ? this.nickname : this.query);
            if (nickname.length() < (this.field == 1 ? 16 : 64)) {
                nickname = nickname + event.codepointAsString();
            }
            if (this.field == 1) {
                this.nickname = nickname;
            } else {
                this.query = nickname;
                this.scrollTarget = 0.0F;
            }
            this.selectAll = false;
            this.confirmClear = false;
            return true;
        } else {
            return false;
        }
    }

    private void marqueeAccountLabel(String var1, float var2, float var3, float var4, String var5, int var6, float var7, boolean var8) {
        float var9 = this.measure(var5, var4);
        if (var9 <= var7) {
            this.text(var2, var3, var4, var5, var6);
        } else {
            MarqueeState marqueeState = this.accountMarquees.computeIfAbsent(var1, var0 -> new MarqueeState());
            if (var8 && !marqueeState.scrolling) {
                marqueeState.scrolling = true;
                marqueeState.elapsed = 0.0F;
            }
            float var11 = 40.0F;
            float var12 = 12.0F;
            float var13 = var9 + var12;
            float var14 = var13 / var11;
            float var15 = var14 + 0.6F;
            float var16 = 0.0F;
            if (marqueeState.scrolling) {
                marqueeState.elapsed = marqueeState.elapsed + this.delta;
                if (marqueeState.elapsed < var14) {
                    var16 = marqueeState.elapsed * var11;
                } else if (marqueeState.elapsed >= var15) {
                    marqueeState.scrolling = false;
                    marqueeState.elapsed = 0.0F;
                }
            }
            GuiRenderer.pushScissor(var2 * this.unit, (var3 - 1.0F) * this.unit, var7 * this.unit, (var4 + 4.0F) * this.unit);
            try {
                this.text(var2 - var16, var3, var4, var5, var6);
                if (var16 > 0.0F) {
                    this.text(var2 - var16 + var13, var3, var4, var5, var6);
                }
            } finally {
                GuiRenderer.popScissor();
            }
        }
    }

    private void microsoftIcon(float var1, float var2, float var3) {
        float var4 = Math.max(0.8F, var3 * 0.09F);
        float var5 = (var3 - var4) / 2.0F;
        this.rect(var1, var2, var5, var5, 0.5F, -896990, 0);
        this.rect(var1 + var5 + var4, var2, var5, var5, 0.5F, -8406528, 0);
        this.rect(var1, var2 + var5 + var4, var5, var5, 0.5F, -16734993, 0);
        this.rect(var1 + var5 + var4, var2 + var5 + var4, var5, var5, 0.5F, -18176, 0);
    }

    private void beginDissolve(AccountHit accountHit) {
        if (this.dissolving.size() >= 12) {
            this.dissolving.removeFirst();
        }
        this.dissolving.add(new DissolvingAccount(accountHit));
    }

    private void icon(Identifier identifier, float var2, float var3, float var4, float var5, int var6) {
        GuiRenderer.texture(
            var2 * this.unit, 
            var3 * this.unit, 
            var4 * this.unit, 
            var5 * this.unit, 
            identifier)
            .color(this.fade(var6))
            .draw();
    }

    private int fade(int var1) {
        return (int) ((var1 >>> 24) * this.opacity) << 24 | var1 & 16777215;
    }

    private void rect(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
        RectBuilder rectBuilder = GuiRenderer.rect(var1 * this.unit, var2 * this.unit, var3 * this.unit, var4 * this.unit)
            .radius(var5 * this.unit)
            .color(this.fade(var6))
            .border(this.unit, this.fade(var7));
        if (var5 > 0.0F && var6 >>> 24 < 240 && var4 >= 28.0F) {
            rectBuilder.blur(25.0F * this.unit, this.opacity).blurTintScale(1.0F);
        }
        rectBuilder.draw();
    }

    private float visibleTextY(String var1, float var2, float var3) {
        SdfFont fontForText = Fonts.getFontForText(var1, 500);
        float var5 = Float.NEGATIVE_INFINITY;
        float var6 = Float.POSITIVE_INFINITY;
        for (Line line : fontForText.shape(var1).lines()) {
            for (int index = 0; index < line.glyphCount(); index++) {
                Bounds bounds = line.glyphAt(index).planeBounds();
                if (bounds != null) {
                    var5 = Math.max(var5, bounds.top());
                    var6 = Math.min(var6, bounds.bottom());
                }
            }
        }
        return Float.isFinite(var5) ? var3 - fontForText.ascender(var2) + (var5 + var6) * var2 / 2.0F : fontForText.centeredTextY(var3, var2);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseEvent) {
        if (mouseEvent.button() == 1 && this.exitDrag) {
            this.exitProgress = Math.max(0.0F, Math.min(1.0F, ((float) mouseEvent.x() / this.unit - (this.cx - 90.0F) - 15.0F) / 150.0F));
            this.exitDrag = false;
            if (this.exitProgress > 0.97F) {
                this.minecraft.stop();
            }
            return true;
        } else {
            return false;
        }
    }

    private boolean inside(float var1, float var2, float var3, float var4) {
        return this.mx >= var1 && this.my >= var2 && this.mx < var1 + var3 && this.my < var2 + var4;
    }

    private void setField(int field) {
        this.field = field;
        this.selectAll = false;
        if (this.minecraft != null) {
            this.minecraft.onTextInputFocusChange(this, field != 0);
        }
    }

    private void extractMenu(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        long previous = System.nanoTime();
        this.delta = this.previous == 0L ? 0.016666668F : Math.min(0.05F, (float) (previous - this.previous) / 1.0E9F);
        this.previous = previous;
        this.motion.begin(this.delta);
        this.unit = Math.min(this.width / 1280.0F, this.height / 720.0F);
        this.cx = this.width / this.unit / 2.0F;
        this.cy = this.height / this.unit / 2.0F;
        this.mx = var2 / this.unit;
        this.my = var3 / this.unit;
        RenderContext.enter2D(this.minecraft.gui, guiGraphicsExtractor, this.minecraft.getDeltaTracker());
        try {
            GuiRenderer.beginFrame();
            this.actions.clear();
            this.accountHits.clear();
            float var7 = Math.max(this.width / 1672.0F, this.height / 941.0F);
            GuiRenderer.texture(
                (this.width - 1672.0F * var7) / 2.0F, 
                (this.height - 941.0F * var7) / 2.0F, 
                1672.0F * var7, 
                941.0F * var7, 
                BACKGROUND)
                .draw();
            this.opacity = 1.0F;
            this.rect(0.0F, 0.0F, this.width / this.unit, this.height / this.unit, 0.0F, 2014123274, 0);
            this.entrance = Math.min(1.0F, this.entrance + this.delta / 0.32F);
            this.opacity = 1.0F - (float) Math.pow(1.0F - this.entrance, 3.0);
            this.icon(LOGO, this.cx - 25.0F, this.cy - 236.0F, 50.0F, 42.0F, accent());
            this.cy = this.cy + (1.0F - this.opacity) * 12.0F;
            if (this.accounts) {
                this.accounts();
            } else {
                this.main();
            }
            this.socials();
            if (this.accountDialog != AccountDialog.NONE) {
                this.accountDialog();
            }
            GuiRenderer.flush();
        } finally {
            RenderContext.exit2D();
        }
    }

    private void closeAccountDialog() {
        this.authGeneration++;
        if (this.microsoftLogin != null) {
            this.microsoftLogin.close();
        }
        this.microsoftLogin = null;
        this.microsoftPrompt = null;
        this.authError = "";
        this.authStage = "";
        this.loginProfile = null;
        this.accountDialog = AccountDialog.NONE;
        this.focus = -1;
        this.setField(0);
        this.actions.clear();
        this.accountHits.clear();
    }

    private void accounts() {
        float var1 = this.cx - 215.0F;
        float var2 = this.cy - 118.0F;
        float var3 = 430.0F;
        float var4 = 236.0F;
        this.rect(var1, var2, var3, var4, 22.0F, 1613443875, 268435455);
        ArrayList<Profile> profiles = new ArrayList<>(this.profiles.entries);
        for (DissolvingAccount dissolvingAccount : this.dissolving) {
            if (dissolvingAccount.age < 0.52F && !profiles.contains(dissolvingAccount.hit.profile())) {
                profiles.add(dissolvingAccount.hit.profile());
            }
        }
        var profiles2 = profiles.stream()
            .filter(profile -> profile.name()
            .toLowerCase(Locale.ROOT)
            .contains(this.query.toLowerCase(Locale.ROOT)))
            .sorted(Comparator.comparing(Profile::pinned)
            .reversed()
            .thenComparing(Profile::name, String.CASE_INSENSITIVE_ORDER))
            .toList();
        this.maximumScroll = Math.max(0, (profiles2.size() + 2) / 3 * 55 - 218);
        this.scrollTarget = Math.max(0.0F, Math.min(this.maximumScroll, this.scrollTarget));
        this.scroll = Math.min(this.maximumScroll, ClickGuiAnimation.approach(this.scroll, this.scrollTarget, this.delta, 18.0F));
        GuiRenderer.pushScissor((var1 + 8.0F) * this.unit, (var2 + 8.0F) * this.unit, (var3 - 16.0F) * this.unit, (var4 - 16.0F) * this.unit);
        try {
            if (profiles2.isEmpty() && this.dissolving.isEmpty()) {
                this.centered(
                    this.cx, 
                    var2 + 100.0F, 
                    14.0F, 
                    Translations.ui(this.query.isEmpty() ? "Add your first nickname below" : "No accounts found"), 
                    -6907508);
            }
            for (int index = 0; index < profiles2.size(); index++) {
                Profile profile2 = (Profile) profiles2.get(index);
                float var9 = var1 + 10.0F + index % 3 * 137;
                float var10 = var2 + 8.0F + index / 3 * 55 - this.scroll;
                if (this.profiles.entries.contains(profile2)) {
                    float x = this.motion.sample(profile2.name(), "layout-x", var9, var9, 17.0F);
                    float var28 = this.motion.sample(profile2.name(), "layout-y", var10, var10, 17.0F);
                    if (!(var28 + 47.0F < var2 + 8.0F) && !(var28 > var2 + var4 - 8.0F)) {
                        boolean var11 = profile2.name()
                            .equalsIgnoreCase(this.minecraft.getUser()
                            .getName()) && 
                            (!profile2.microsoft() || 
                            profile2.microsoftId()
                            .equals(this.minecraft.getUser()
                            .getProfileId()
                            .toString()) && 
                            !this.minecraft.getUser()
                            .getAccessToken()
                            .equals("0"));
                        float var12 = this.motion.sample(
                            profile2.name(), 
                            "hover", 
                            this.inside(x, var28, 132.0F, 47.0F) ? 1.0F : 0.0F, 
                            0.0F, 
                            15.0F);
                        float var13 = this.motion.sample(profile2.name(), "selected", var11 ? 1.0F : 0.0F, 0.0F, 16.0F);
                        this.rect(x, var28, 132.0F, 47.0F, 16.0F, 18 + (int) (var12 * 10.0F + var13 * 12.0F) << 24 | 16777215, 318767103);
                        if (var13 > 0.01F) {
                            BorderRenderer.dashedBorder(
                                x * this.unit, 
                                var28 * this.unit, 
                                132.0F * this.unit, 
                                47.0F * this.unit, 
                                16.0F * this.unit, 
                                this.unit, 
                                this.fade((int) (var13 * 255.0F) << 24 | accent() & 16777215));
                        }
                        this.avatar(x + 8.0F, var28 + 9.0F, 29.0F, profile2.avatar());
                        if (profile2.microsoft()) {
                            this.rect(x + 27.0F, var28 + 28.0F, 12.0F, 12.0F, 4.0F, -14340576, 0);
                            this.microsoftIcon(x + 29.0F, var28 + 30.0F, 8.0F);
                        }
                        float var14 = Math.max(9.0F, Math.min(12.0F, 816.0F / Math.max(1.0F, this.measure(profile2.name(), 12.0F))));
                        this.text(x + 43.0F, var28 + 11.0F, var14, this.fit(profile2.name(), var14, 68.0F), -460552);
                        boolean var15 = profile2.name().equalsIgnoreCase(this.deletePendingAccount);
                        String var16 = var15 ? Translations.ui("Click again to delete") : (profile2.microsoft() ? "Microsoft" : profile2.activity());
                        this.marqueeAccountLabel(
                            profile2.name(), 
                            x + 43.0F, 
                            var28 + 26.0F, 
                            10.0F, 
                            var16, 
                            var15 ? accent() : -6907508, 
                            68.0F, 
                            this.inside(x, var28, 132.0F, 47.0F));
                        float var17 = this.motion.sample(
                            profile2.name(), 
                            "pinned", 
                            profile2.pinned() ? 1.0F : 0.0F, 
                            profile2.pinned() ? 1.0F : 0.0F, 
                            18.0F);
                        float var18 = this.motion.sample(
                            profile2.name(), 
                            "star-hover", 
                            this.inside(x + 111.0F, var28, 21.0F, 47.0F) ? 1.0F : 0.0F, 
                            0.0F, 
                            18.0F);
                        float var19 = 10.0F + var18 * 2.0F;
                        this.designIcon(
                            IconFonts.OUTLINE_FONT, 
                            "M", 
                            x + 121.0F - var19 / 2.0F, 
                            var28 + 23.5F - var19 / 2.0F, 
                            var19, 
                            var19, 
                            -4604754);
                        if (var17 > 0.01F) {
                            this.designIcon(
                                IconFonts.OUTLINE_FONT, 
                                "L", 
                                x + 121.0F - var19 / 2.0F, 
                                var28 + 23.5F - var19 / 2.0F, 
                                var19, 
                                var19, 
                                (int) (var17 * 255.0F) << 24 | 16769420);
                        }
                        float y = Math.max(var2 + 8.0F, var28);
                        float var21 = Math.min(var2 + var4 - 8.0F, var28 + 47.0F);
                        if (var21 > y) {
                            this.accountHits.add(new AccountHit(profile2, x, y, 132.0F, var21 - y));
                            this.actions.add(new Action(x, y, 111.0F, var21 - y, () -> {
                                this.deletePendingAccount = null;
                                this.selectAccount(profile2);
                            }));
                            this.actions.add(new Action(x + 111.0F, y, 21.0F, var21 - y, () -> this.profiles.pin(profile2)));
                        }
                    }
                }
            }
            this.renderDissolvingAccounts();
        } finally {
            GuiRenderer.popScissor();
        }
        this.field("Nickname...", this.nickname, this.cx - 196.0F, var2 + var4 + 10.0F, 124.0F, 1);
        this.field("Search...", this.query, this.cx - 67.0F, var2 + var4 + 10.0F, 124.0F, 2);
        this.button("Random", "c", this.cx + 62.0F, var2 + var4 + 10.0F, 124.0F, 36.0F, true, () -> {
            String nickname;
            do {
                nickname = "Player" + ThreadLocalRandom.current().nextInt(100000, 999999);
            } while (!this.profiles.add(nickname));
            this.nickname = nickname;
            this.message = Translations.ui("Added") + " " + nickname;
        });
        this.button(
            this.confirmClear ? "Confirm clear" : "Clear All", 
            "P", 
            this.cx - 94.0F, 
            var2 + var4 + 55.0F, 
            188.0F, 
            35.0F, 
            true, 
            () -> {
            if (this.confirmClear) {
                for (AccountHit accountHit : this.accountHits) {
                    if (!accountHit.profile().pinned()) {
                        this.beginDissolve(accountHit);
                        this.accountMarquees.remove(accountHit.profile().name());
                    }
                }
                for (Profile profile3 : List.copyOf(this.profiles.entries)) {
                    if (!profile3.pinned()) {
                        this.forgetMicrosoft(profile3);
                    }
                }
                this.profiles.clearNonPinned();
                this.deletePendingAccount = null;
                this.scrollTarget = Math.min(this.scrollTarget, this.maximumScroll);
                this.confirmClear = false;
                this.message = Translations.ui("Account list cleared");
            } else {
                this.confirmClear = true;
                this.message = Translations.ui("Click again to clear saved profiles");
            }
        });
        if (!this.message.isEmpty() || this.field == 1) {
            this.centered(
                this.cx, 
                var2 + var4 + 101.0F, 
                11.0F, 
                this.message.isEmpty() ? Translations.ui("Enter to add nickname") : this.message, 
                -6907508);
        }
        this.footerButton("Back", "t", this.cx, this.height / this.unit - 56.0F, true, false, this::onClose);
        this.footerButton("Microsoft", "", 24.0F, this.height / this.unit - 56.0F, false, true, this::startMicrosoftAdd);
    }

    private void selectAccount(Profile loginProfile) {
        this.closeAccountDialog();
        this.loginProfile = loginProfile;
        this.accountDialog = AccountDialog.MICROSOFT;
        int var2 = this.authGeneration;
        CompletableFuture<Session> completableFuture;
        if (loginProfile.microsoft()) {
            this.microsoftLogin = new MicrosoftLogin(this.microsoftStore);
            completableFuture = this.microsoftLogin.login(UUID.fromString(loginProfile.microsoftId()), authStage -> this.authStage(var2, authStage));
        } else {
            UUID uUID = UUID.nameUUIDFromBytes(("OfflinePlayer:" + loginProfile.name()).getBytes(StandardCharsets.UTF_8));
            completableFuture = CompletableFuture.completedFuture(new Session(loginProfile.name(), uUID, "0"));
        }
        completableFuture.<Session>thenCompose(session -> {
            this.authStage(var2, "Переключаем аккаунт…");
            return AccountServices.apply(
                session.name(), 
                session.uuid(), 
                session.accessToken(), 
                loginProfile.microsoft(), 
                () -> var2 != this.authGeneration)
                .thenApply(var1xx -> session);
        }).whenComplete((session2, failure) -> this.minecraft.execute(() -> {
            if (var2 == this.authGeneration) {
                if (failure != null) {
                    this.authError = MicrosoftLogin.errorMessage(failure);
                } else {
                    Profile profile = loginProfile.microsoft() ? this.profiles.addMicrosoft(session2.name(), session2.uuid()) : loginProfile;
                    this.profiles.rememberSelection(profile);
                    this.message = Translations.ui("Selected") + " " + session2.name();
                    this.closeAccountDialog();
                }
            }
        }));
    }

    public MainMenuScreen() {
        super(Component.literal("Daamky"));
        this.actions = new ArrayList<>();
        this.accountHits = new ArrayList<>();
        this.accountMarquees = new HashMap<>();
        this.dissolving = new ArrayList<>();
        this.motion = new ClickGuiAnimation();
        this.focus = -1;
        this.nickname = "";
        this.query = "";
        this.message = "";
        this.accountDialog = AccountDialog.NONE;
        this.microsoftStore = new MicrosoftCredentialStore();
        this.authStage = "";
        this.authError = "";
        this.unit = 1.0F;
        this.opacity = 1.0F;
    }

    private void text(float var1, float var2, float var3, String var4, int var5) {
        GuiRenderer.text(var1 * this.unit, var2 * this.unit, var3 * this.unit, var4)
            .font(Fonts.getFontForText(var4, 500))
            .color(this.fade(var5))
            .draw();
    }

    private void renderDissolvingAccounts() {
        var iterator = this.dissolving.iterator();
        while (iterator.hasNext()) {
            DissolvingAccount dissolvingAccount = (DissolvingAccount) iterator.next();
            dissolvingAccount.age = dissolvingAccount.age + this.delta;
            if (dissolvingAccount.age >= 1.15F) {
                iterator.remove();
            } else {
                AccountHit accountHit = dissolvingAccount.hit;
                Profile profile = accountHit.profile();
                float var5 = Math.max(9.0F, Math.min(12.0F, 816.0F / Math.max(1.0F, this.measure(profile.name(), 12.0F))));
                float opacity = this.opacity;
                for (int index = 0; index < 44; index++) {
                    float var8 = (float) Math.sin(index * 2.37 + profile.avatar()) * 0.035F;
                    float var9 = Math.clamp((index / 43.0F - dissolvingAccount.age / 0.46F + 0.18F + var8) / 0.18F, 0.0F, 1.0F);
                    float var28 = var9 * var9 * (3.0F - 2.0F * var9);
                    if (!(var28 < 0.005F)) {
                        this.opacity = opacity * var28;
                        GuiRenderer.pushScissor((accountHit.x() + index * 3) * this.unit, accountHit.y() * this.unit, 3.0F * this.unit, 47.0F * this.unit);
                        try {
                            GuiRenderer.rect(accountHit.x() * this.unit, accountHit.y() * this.unit, 132.0F * this.unit, 47.0F * this.unit)
                                .radius(16.0F * this.unit)
                                .color(this.fade(675236153))
                                .border(this.unit, this.fade(553648127))
                                .draw();
                            this.avatar(accountHit.x() + 8.0F, accountHit.y() + 9.0F, 29.0F, profile.avatar());
                            this.text(accountHit.x() + 43.0F, accountHit.y() + 11.0F, var5, this.fit(profile.name(), var5, 68.0F), -460552);
                            this.text(
                                accountHit.x() + 43.0F, 
                                accountHit.y() + 26.0F, 
                                10.0F, 
                                this.fit(profile.activity(), 10.0F, 68.0F), 
                                -6907508);
                        } finally {
                            GuiRenderer.popScissor();
                            this.opacity = opacity;
                        }
                    }
                }
                Random random = new Random(profile.name().hashCode());
                for (int index2 = 0; index2 < 84; index2++) {
                    float var29 = 5.0F + random.nextFloat() * 122.0F;
                    float var10 = 7.0F + random.nextFloat() * 33.0F;
                    float var11 = 18.0F + random.nextFloat() * 32.0F;
                    float var12 = 12.0F + random.nextFloat() * 30.0F;
                    float var13 = 0.45F + random.nextFloat() * 0.85F;
                    float var14 = random.nextFloat() * 6.28F;
                    float var15 = dissolvingAccount.age - var29 / 132.0F * 0.46F;
                    if (!(var15 < 0.0F) && !(var15 > 0.65F)) {
                        float var16 = var15 / 0.65F;
                        float var17 = Math.min(1.0F, var15 / 0.065F) * (1.0F - var16) * (1.0F - var16);
                        float var18 = var11 * var16;
                        float var19 = -var12 * var16 + 12.0F * var16 * var16 + (float) Math.sin(var16 * 3.0F + var14) * var16 * 3.0F;
                        float var20 = accountHit.x() + var29 + var18;
                        float var21 = accountHit.y() + var10 + var19;
                        float var22 = var13 * (1.0F - 0.65F * var16);
                        this.opacity = opacity * var17;
                        int var23 = index2 % 4 == 0 ? accent() : (index2 % 3 == 0 ? -4335684 : -1380893);
                        this.rect(
                            var20 - var22 * 2.0F, 
                            var21 - var22 * 2.0F, 
                            var22 * 4.0F, 
                            var22 * 4.0F, 
                            var22 * 2.0F, 
                            var23 & 16777215 | 335544320, 
                            0);
                        this.rect(var20 - var22, var21 - var22, var22 * 2.0F, var22 * 2.0F, var22, var23 & 16777215 | -1140850688, 0);
                    }
                }
                this.opacity = opacity;
            }
        }
    }

    private void accountDialog() {
        this.actions.clear();
        this.accountHits.clear();
        this.rect(0.0F, 0.0F, this.width / this.unit, this.height / this.unit, 0.0F, -1257631736, 0);
        float var1 = this.cx - 215.0F;
        float var2 = this.cy - 114.0F;
        this.rect(var1, var2, 430.0F, 228.0F, 22.0F, -265604317, 822083583);
        if (this.loginProfile != null && !this.loginProfile.microsoft()) {
            this.designIcon(IconFonts.FILLED_FONT, "v", this.cx - 11.0F, var2 + 18.0F, 22.0F, 22.0F, accent());
        } else {
            this.microsoftIcon(this.cx - 11.0F, var2 + 18.0F, 22.0F);
        }
        this.centered(
            this.cx, 
            var2 + 49.0F, 
            17.0F, 
            this.loginProfile == null ? Translations.ui("Microsoft account") : this.fit(this.loginProfile.name(), 17.0F, 370.0F), 
            -460552);
        if (this.authError.isEmpty()) {
            this.centered(this.cx, var2 + 79.0F, 11.0F, this.fit(this.authStage, 11.0F, 390.0F), -6907508);
        } else {
            String var3 = this.authError;
            while (this.measure(var3, 11.0F) > 390.0F && var3.contains(" ")) {
                var3 = var3.substring(0, var3.lastIndexOf(32));
            }
            this.centered(this.cx, var2 + 79.0F, 11.0F, this.fit(var3, 11.0F, 390.0F), -20579);
            if (var3.length() < this.authError.length()) {
                this.centered(
                    this.cx, 
                    var2 + 95.0F, 
                    11.0F, 
                    this.fit(this.authError.substring(var3.length())
                    .trim(), 11.0F, 390.0F), 
                    -20579);
            }
        }
        if (this.microsoftPrompt != null && this.authError.isEmpty()) {
            this.centered(this.cx, var2 + 102.0F, 23.0F, this.microsoftPrompt.code(), -460552);
            this.button(
                "Copy code", 
                "c", 
                var1 + 38.0F, 
                var2 + 141.0F, 
                168.0F, 
                30.0F, 
                false, 
                () -> this.minecraft.keyboardHandler.setClipboard(this.microsoftPrompt.code()));
            this.button("Open browser", "3", var1 + 224.0F, var2 + 141.0F, 168.0F, 30.0F, true, this::openMicrosoftBrowser);
        } else if (!this.authError.isEmpty()) {
            boolean var5 = this.loginProfile != null && this.loginProfile.microsoft();
            this.button("Try again", "E", var5 ? var1 + 38.0F : this.cx - 85.0F, var2 + 128.0F, var5 ? 168.0F : 170.0F, 32.0F, true, () -> {
                if (this.loginProfile == null) {
                    this.startMicrosoftAdd();
                } else {
                    this.selectAccount(this.loginProfile);
                }
            });
            if (var5) {
                this.button("Sign in again", "v", var1 + 224.0F, var2 + 128.0F, 168.0F, 32.0F, false, this::startMicrosoftAdd);
            }
        } else {
            float var6 = (float) (System.nanoTime() % 1500000000L) / 1.5E9F;
            for (int index = 0; index < 3; index++) {
                this.rect(
                    this.cx - 15.0F + index * 12, 
                    var2 + 124.0F, 
                    6.0F, 
                    6.0F, 
                    3.0F, 
                    mix(-10919346, accent(), (float) (0.5 + 0.5 * Math.sin(var6 * Math.PI * 2.0 - index))), 
                    0);
            }
        }
        this.button("Cancel", "t", this.cx - 60.0F, var2 + 182.0F, 120.0F, 28.0F, false, this::closeAccountDialog);
    }

    private void main() {
        String var1 = Translations.ui("Welcome back") + ", ";
        String var2 = UserProfile.getInstance().username();
        float var3 = this.measure(var1 + var2, 14.0F);
        float var4 = this.cx - (var3 + 22.0F) / 2.0F + 22.0F;
        int var5 = this.profiles.entries.stream()
            .filter(profile -> profile.name()
            .equalsIgnoreCase(this.minecraft.getUser()
            .getName()))
            .mapToInt(Profile::avatar)
            .findFirst()
            .orElse(0);
        float var6 = this.cy - 89.0F + Fonts.getFontForText(var1, 500).textHeight(14.0F) / 2.0F;
        if (ProfileAvatarRenderer.hasCustomAvatar()) {
            ProfileAvatarRenderer.draw(
                (var4 - 22.0F) * this.unit, 
                (var6 - 7.0F) * this.unit, 
                14.0F * this.unit, 
                3.22F * this.unit, 
                this.fade(-1));
        } else {
            this.avatar(var4 - 22.0F, var6 - 7.0F, 14.0F, var5);
        }
        this.text(var4, this.cy - 89.0F, 14.0F, var1, -460552);
        this.text(var4 + this.measure(var1, 14.0F), this.cy - 89.0F, 14.0F, var2, accent());
        this.button(
            "Multiplayer", 
            "z", 
            this.cx - 194.0F, 
            this.cy - 59.0F, 
            178.0F, 
            40.0F, 
            false, 
            () -> this.minecraft.setScreenAndShow(new JoinMultiplayerScreen(this)));
        this.button(
            "Singleplayer", 
            "T", 
            this.cx - 10.0F, 
            this.cy - 59.0F, 
            192.0F, 
            40.0F, 
            false, 
            () -> this.minecraft.setScreenAndShow(new SelectWorldScreen(this)));
        this.button(
            "Settings", 
            "d", 
            this.cx - 194.0F, 
            this.cy - 12.0F, 
            376.0F, 
            40.0F, 
            false, 
            () -> this.minecraft.setScreenAndShow(new OptionsScreen(this, this.minecraft.options)));
        this.button("Accounts", "v", this.cx - 117.0F, this.cy + 35.0F, 234.0F, 40.0F, false, () -> {
            this.accounts = true;
            this.entrance = 0.0F;
            this.focus = -1;
            this.setField(0);
            this.exitDrag = false;
            this.deletePendingAccount = null;
        });
        float var7 = this.height / this.unit - 74.0F;
        this.rect(this.cx - 96.0F, var7, 192.0F, 40.0F, 14.0F, 620756991, 587202559);
        if (this.exitDrag) {
            this.exitProgress = Math.max(0.0F, Math.min(1.0F, (this.mx - (this.cx - 90.0F) - 15.0F) / 150.0F));
        } else {
            this.exitProgress = ClickGuiAnimation.approach(this.exitProgress, 0.0F, this.delta, 16.0F);
        }
        this.rect(this.cx - 90.0F + this.exitProgress * 150.0F, var7 + 6.0F, 28.0F, 28.0F, 9.0F, 369098751, 369098751);
        this.designIcon(IconFonts.FILLED_FONT, "y", this.cx - 81.0F + this.exitProgress * 150.0F, var7 + 15.0F, 10.0F, 10.0F, -8946320);
        String var8 = Translations.ui("Slide to exit");
        float var9 = this.cx - 52.0F;
        float var10 = 140.0F;
        float var11 = Math.min(12.0F, 12.0F * var10 / Math.max(var10, this.measure(var8, 12.0F)));
        float var12 = var9 + (var10 - this.measure(var8, var11)) / 2.0F;
        this.text(var12, var7 + (40.0F - var11) / 2.0F, var11, var8, -7565180);
        this.actions.add(new Action(this.cx - 90.0F + this.exitProgress * 150.0F, var7 + 6.0F, 28.0F, 28.0F, () -> this.exitDrag = true));
    }

    @Override
    public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
        if (this.accountDialog != AccountDialog.NONE) {
            return true;
        } else if (this.accounts && 
            var1 / this.unit >= this.cx - 215.0F && 
            var1 / this.unit <= this.cx + 215.0F && 
            var3 / this.unit >= this.cy - 118.0F && 
            var3 / this.unit <= this.cy + 118.0F) {
            this.scrollTarget = Math.max(0.0F, Math.min(this.maximumScroll, this.scrollTarget - (float) var7 * 35.0F));
            return true;
        } else {
            return false;
        }
    }

    private void avatar(float var1, float var2, float var3, int var4) {
        GuiRenderer.texture(
            var1 * this.unit, 
            var2 * this.unit, 
            var3 * this.unit, 
            var3 * this.unit, 
            Identifier.parse("daamky:textures/menu/accounts/head_" + Math.floorMod(var4, 7) + ".png"))
            .radius(var3 * 0.23F * this.unit)
            .color(this.fade(-1))
            .draw();
    }

    private static int mix(int var0, int var1, float var2) {
        int var3 = 0;
        for (byte var4 = 0; var4 <= 24; var4 += 8) {
            var3 |= Math.round((var0 >>> var4 & 0xFF) * (1.0F - var2) + (var1 >>> var4 & 0xFF) * var2) << var4;
        }
        return var3;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean var2) {
        float var3 = (float) mouseEvent.x() / this.unit;
        float var4 = (float) mouseEvent.y() / this.unit;
        if (this.accountDialog != AccountDialog.NONE && mouseEvent.button() != 1) {
            return true;
        } else if (mouseEvent.button() == 3 && this.accounts) {
            for (int index = this.accountHits.size() - 1; index >= 0; index--) {
                AccountHit accountHit = this.accountHits.get(index);
                if (accountHit.contains(var3, var4)) {
                    String deletePendingAccount = accountHit.profile().name();
                    if (deletePendingAccount.equalsIgnoreCase(this.deletePendingAccount)) {
                        if (this.profiles.remove(accountHit.profile())) {
                            this.forgetMicrosoft(accountHit.profile());
                            this.beginDissolve(accountHit);
                            this.message = Translations.ui("Account removed") + " " + deletePendingAccount;
                        }
                        this.deletePendingAccount = null;
                        this.accountMarquees.remove(deletePendingAccount);
                        this.scrollTarget = Math.min(this.scrollTarget, this.maximumScroll);
                    } else {
                        this.deletePendingAccount = deletePendingAccount;
                        this.message = Translations.ui("Right-click again to delete");
                        MarqueeState marqueeState = this.accountMarquees.computeIfAbsent(deletePendingAccount, var0 -> new MarqueeState());
                        marqueeState.elapsed = 0.0F;
                        marqueeState.scrolling = false;
                    }
                    this.setField(0);
                    this.selectAll = false;
                    this.focus = -1;
                    return true;
                }
            }
            return false;
        } else if (mouseEvent.button() != 1) {
            return false;
        } else {
            this.setField(0);
            this.selectAll = false;
            this.focus = -1;
            for (int index2 = this.actions.size() - 1; index2 >= 0; index2--) {
                if (this.actions.get(index2).contains(var3, var4)) {
                    this.actions.get(index2).run.run();
                    return true;
                }
            }
            this.confirmClear = false;
            return true;
        }
    }

    private void openMicrosoftBrowser() {
        if (this.microsoftPrompt != null) {
            try {
                Blaze3D.openUri(this.microsoftPrompt.uri());
            } catch (Exception failure) {
            }
        }
    }

    private void designIcon(Identifier identifier, String var2, float var3, float var4, float var5, float var6, int var7) {
        SdfTextRenderer.draw(identifier, var2, var3 * this.unit, var4 * this.unit, var5, var6, this.unit, this.fade(var7));
    }

    private void authStage(int var1, String authStage) {
        this.minecraft.execute(() -> {
            if (var1 == this.authGeneration) {
                this.authStage = authStage;
            }
        });
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void footerButton(String var1, String var2, float var3, float y, boolean var5, boolean var6, Runnable runnable) {
        float w = (float) Math.ceil(this.measure(Translations.ui(var1), 12.0F) + 10.0F + 8.0F + 20.0F);
        this.button(var1, var2, var5 ? var3 - w / 2.0F : var3, y, w, 28.0F, false, runnable, var6, true);
    }

    private void startMicrosoftAdd() {
        this.closeAccountDialog();
        this.accountDialog = AccountDialog.MICROSOFT;
        int var1 = this.authGeneration;
        this.microsoftLogin = new MicrosoftLogin(this.microsoftStore);
        this.microsoftLogin.add(microsoftPrompt -> this.minecraft.execute(() -> {
            if (var1 == this.authGeneration) {
                this.microsoftPrompt = microsoftPrompt;
                this.openMicrosoftBrowser();
            }
        }), authStage -> this.authStage(var1, authStage)).whenComplete((session, failure) -> this.minecraft.execute(() -> {
            if (var1 == this.authGeneration) {
                if (failure != null) {
                    this.authError = MicrosoftLogin.errorMessage(failure);
                } else {
                    this.profiles.addMicrosoft(session.name(), session.uuid());
                    this.nickname = session.name();
                    this.message = Translations.ui("Added") + " " + session.name();
                    this.closeAccountDialog();
                }
            }
        }));
    }

    // $VF: Removed empty exception range
    private void field(String var1, String var2, float x, float y, float w, int field) {
        String var13 = Translations.ui(var1);
        this.rect(x, y, w, 36.0F, 10.0F, 402653183, this.field == field ? accent() : 318767103);
        float var7 = w - 34.0F;
        float var8 = this.measure(var2, 12.0F);
        float var9 = this.field == field ? Math.max(0.0F, var8 - var7 + 2.0F) : 0.0F;
        GuiRenderer.pushScissor((x + 9.0F) * this.unit, (y + 7.0F) * this.unit, var7 * this.unit, 22.0F * this.unit);
        try {
            if (this.field == field && this.selectAll && !var2.isEmpty()) {
                this.rect(x + 10.0F - var9, y + 9.0F, var8, 18.0F, 2.0F, 1694498816 | accent() & 16777215, 0);
            }
            this.text(
                x + 10.0F - var9, 
                y + 11.0F, 
                12.0F, 
                var2.isEmpty() && 
                this.field != field ? var13 : var2, 
                var2.isEmpty() ? -6907508 : -460552);
            if (this.field == field && !this.selectAll && System.nanoTime() / 500000000L % 2L == 0L) {
                this.rect(x + 10.0F + var8 - var9, y + 10.0F, 1.0F, 16.0F, 0.0F, -460552, 0);
            }
        } finally {
            GuiRenderer.popScissor();
        }
        this.designIcon(
            field == 1 ? IconFonts.FILLED_FONT : IconFonts.OUTLINE_FONT, 
            field == 1 ? "v" : "1", 
            x + w - 20.0F, 
            y + 13.0F, 
            9.0F, 
            9.0F, 
            -6907508);
        this.actions.add(new Action(x, y, w, 36.0F, () -> this.setField(field)));
    }

    private String fit(String var1, float var2, float var3) {
        if (this.measure(var1, var2) <= var3) {
            return var1;
        } else {
            while (!var1.isEmpty() && this.measure(var1 + "...", var2) > var3) {
                var1 = var1.substring(0, var1.offsetByCodePoints(var1.length(), -1));
            }
            return var1 + "...";
        }
    }

    private void forgetMicrosoft(Profile profile) {
        if (profile.microsoft()) {
            CompletableFuture.runAsync(() -> {
                try {
                    this.microsoftStore.remove(UUID.fromString(profile.microsoftId()));
                } catch (Exception failure) {
                    this.minecraft.execute(() -> this.message = "Не удалось удалить сохранённый вход Microsoft.");
                }
            }, MicrosoftAuthConfig.executor());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        if (this.accounts) {
            NameProtection.withFriendNamesVisible(() -> this.extractMenu(guiGraphicsExtractor, var2, var3, var4));
        } else {
            this.extractMenu(guiGraphicsExtractor, var2, var3, var4);
        }
    }

    private float measure(String var1, float var2) {
        return Fonts.getFontForText(var1, 500).measureWidth(var1, var2);
    }

    private void centered(float var1, float var2, float var3, String var4, int var5) {
        this.text(var1 - this.measure(var4, var3) / 2.0F, var2, var3, var4, var5);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return this.accounts;
    }

    private void social(String var1, String var2, float var3, float var4) {
        float var5 = this.motion.sample(
            var1, 
            "social-hover", 
            !this.inside(var3 - 5.0F, var4 - 5.0F, 24.0F, 24.0F) && 
            this.focus != this.actions.size() ? 0.0F : 1.0F, 
            0.0F, 
            16.0F);
        String var6 = var1.equals("discord") ? "7" : "K";
        this.designIcon(IconFonts.FILLED_FONT, var6, var3, var4, 13.0F, 13.0F, mix(-8946320, accent(), var5));
        this.actions.add(new Action(var3 - 5.0F, var4 - 5.0F, 24.0F, 24.0F, () -> Blaze3D.openUri(URI.create(var2))));
    }

    private static int accent() {
        return AccentColors.getAccent();
    }

    @Override
    public void removed() {
        this.closeAccountDialog();
        this.setField(0);
        this.dissolving.clear();
        super.removed();
    }

    private void button(
        String var1, 
        String var2, 
        float x, 
        float y, 
        float w, 
        float var6, 
        boolean var7, 
        Runnable runnable, 
        boolean var9, 
        boolean var10) {
        int var11 = this.actions.size();
        float var12 = this.motion.sample(var1, "hover", !this.inside(x, y, w, var6) && this.focus != var11 ? 0.0F : 1.0F, 0.0F, 16.0F);
        String var13 = Translations.ui(var1);
        this.rect(x, y, w, var6, 13.0F, var7 ? accent() : 32 + (int) (var12 * 15.0F) << 24 | 16777215, 553648127);
        if (!var7 && var12 > 0.01F) {
            BorderRenderer.dashedBorder(
                x * this.unit, 
                y * this.unit, 
                w * this.unit, 
                var6 * this.unit, 
                13.0F * this.unit, 
                this.unit, 
                this.fade((int) (var12 * 255.0F) << 24 | accent() & 16777215));
        }
        float var14 = this.measure(var13, 12.0F);
        float var15 = x + (w - var14 - (var10 ? 18 : 20)) / 2.0F;
        if (var9) {
            this.microsoftIcon(var15, y + (var6 - 10.0F) / 2.0F, 10.0F);
        } else {
            this.designIcon(
                IconFonts.FILLED_FONT, 
                var2, 
                var15, 
                y + (var6 - 10.0F) / 2.0F, 
                10.0F, 
                10.0F, 
                var7 ? -460552 : mix(-8946832, accent(), var12));
        }
        float var16 = var10 ? this.visibleTextY(var13, 12.0F, y + var6 / 2.0F) : y + (var6 - 12.0F) / 2.0F;
        this.text(var15 + 18.0F, var16, 12.0F, var13, var7 ? -460552 : mix(-6117990, -460552, var12));
        this.actions.add(new Action(x, y, w, var6, runnable));
    }

    private void socials() {
        float var1 = this.height / this.unit - (this.accounts ? 89 : 99);
        this.social("discord", "https://discord.gg/AUEYy5vSW", this.cx - 20.0F, var1);
        this.social("telegram", "https://t.me/daamky_dlc", this.cx + 6.0F, var1);
    }

    static enum AccountDialog {

        NONE, MICROSOFT
    }

    record AccountHit(Profile profile, float x, float y, float w, float h) {

        boolean contains(float var1, float var2) {
            return var1 >= this.x && var2 >= this.y && var1 < this.x + this.w && var2 < this.y + this.h;
        }
    }

    record Action(float x, float y, float w, float h, Runnable run) {

        boolean contains(float var1, float var2) {
            return var1 >= this.x && var2 >= this.y && var1 < this.x + this.w && var2 < this.y + this.h;
        }
    }

    static final class DissolvingAccount {

        final AccountHit hit;

        float age;

        DissolvingAccount(AccountHit hit) {
            this.hit = hit;
        }
    }

    static final class MarqueeState {

        float elapsed;

        boolean scrolling;

        private MarqueeState() {
        }
    }
}
