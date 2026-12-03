package klodovka.klaifmvp.screen.clickgui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.IntConsumer;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.i18n.Language;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.BindMode;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.GlowIconRenderer;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.font.SdfTextRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.ProfileAvatarRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.screen.clickgui.CardLayout.Cell;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;

public final class DropdownGui implements GuiEventListener, ClickGuiSurface {

    private boolean selectAll;

    private final Set<Object> visibleEditors;

    private float mx;

    private float dragX;

    private long lastFrame;

    private float left;

    private int targetAccent;

    private IntConsumer bindCapture;

    private Object textContext;

    private final ClickGuiAnimation motion;

    private final Set<Module> expanded;

    private long layoutFrame;

    private float clipRight;

    private float dragW;

    private final List<Hit> hits;

    private Object captureOwner;

    private final ColorPicker picker;

    private static final int[] PALETTE = new int[] { 
        -4480, -8334854, AccentColors.DEFAULT_ACCENT, -6181377, -28004, -4852333, -5745161, -50325, 
        -16718337 };

    private final Map<String, SdfFont> fonts;

    private int scrollDrag;

    private float timeline;

    private static final String[] TITLES = new String[] { "Combat", "Movement", "Visuals", "Player", "Misc" };

    private float clipTop;

    private final float[] scroll;

    private boolean nativeTextFocus;

    private final Map<MarqueeKey, MarqueeState> marquees;

    private final Map<Setting<?>, SettingLayout> settingLayouts;

    private int captureIndex;

    private static final int FAINT = -10066077;

    private static final String[] ICONS = new String[] { "4", "h", "A", "i", "e" };

    private static final float ROW = 49.0F;

    private float languageTime = -1.0F;

    private static final int SURFACE = -652403941;

    private String query;

    private final Map<FitKey, String> fittedText;

    private float languageAlpha = 1.0F;

    private final Map<Module, klodovka.klaifmvp.screen.clickgui.DropdownGui.CardLayout> cardLayouts;

    private NumberSetting dragging;

    private int accent;

    private final Map<WidthKey, Float> widths;

    private float opacity;

    private float clipBottom;

    private float scrollGrab;

    private final float[] maxScroll;

    private StringSetting editing;

    private static final float GAP = 18.0F;

    private static final float PANEL_H = 653.0F;

    private static final int WHITE = -460552;

    private Language textLanguage;

    private float my;

    private float delta;

    private float scale;

    private static final int MUTED = -4210753;

    private static final int BORDER = 184549375;

    private static final float PANEL_W = 266.0F;

    private final float[] scrollTarget;

    private float top;

    private boolean search;

    private boolean languageSwitched;

    private int lastThemeAccent;

    private float clipLeft;

    private final ModuleSearch featureIndex;

    private void marqueeLabel(
        Object owner, 
        String channel, 
        float var3, 
        float var4, 
        float size, 
        String text, 
        int var7, 
        float var8, 
        boolean var9) {
        float var10 = this.measure(text, size);
        if (var10 <= var8) {
            this.text(var3, var4, size, text, var7);
        } else {
            MarqueeState marqueeState = this.marquees.computeIfAbsent(new MarqueeKey(owner, channel), marqueeKey -> new MarqueeState());
            if (var9 && !marqueeState.scrolling) {
                marqueeState.scrolling = true;
                marqueeState.elapsed = 0.0F;
            }
            float var12 = 40.0F;
            float var13 = 12.0F;
            float var14 = var10 + var13;
            float var15 = var14 / var12;
            float var16 = var15 + 0.6F;
            float var17 = 0.0F;
            if (marqueeState.scrolling) {
                marqueeState.elapsed = marqueeState.elapsed + this.delta;
                if (marqueeState.elapsed < var15) {
                    var17 = marqueeState.elapsed * var12;
                } else if (marqueeState.elapsed >= var16) {
                    marqueeState.scrolling = false;
                    marqueeState.elapsed = 0.0F;
                }
            }
            GuiRenderer.pushScissor(var3 * this.scale, (var4 - 1.0F) * this.scale, var8 * this.scale, (size + 4.0F) * this.scale);
            try {
                this.text(var3 - var17, var4, size, text, var7);
                if (var17 > 0.0F) {
                    this.text(var3 - var17 + var14, var4, size, text, var7);
                }
            } finally {
                GuiRenderer.popScissor();
            }
        }
    }

    private float settingHeight(Module module, Setting<?> setting) {
        return this.settingLayout(module, setting).height;
    }

    private List<Module> features(int var1) {
        return this.featureIndex.group(var1);
    }

    private int alpha(int var1) {
        return var1 & 16777215 | Math.round((var1 >>> 24) * this.opacity) << 24;
    }

    private void updateSlider() {
        this.dragging.setValue(this.dragging.getMin() + Math.max(0.0F, Math.min(1.0F, (this.mx - this.dragX) / this.dragW)) * (this.dragging.getMax() - this.dragging.getMin()));
    }

    @Override
    public void opening() {
        this.invalidateCaches();
        this.lastFrame = System.nanoTime();
    }

    private void segments(Module module, Setting<?> setting, String text, List<String> list, float var5, float var6, boolean var7) {
        this.marqueeLabel(
            setting, 
            "segmentsName", 
            var5 + 15.0F, 
            var6 + 13.0F, 
            15.0F, 
            text, 
            var7 ? -460552 : -5921375, 
            125.0F, 
            this.hovered(var5 + 15.0F, var6, 125.0F, 43.0F));
        String text2 = setting instanceof ModeSetting modeSetting ? Translations.option(module.getName(), setting.getName(), modeSetting.getValue()) : list.stream()
            .filter(((MultiSelectSetting) setting)::isSelected)
            .count() + "/" + list.size();
        this.right(var5 + 234.0F, var6 + 13.0F, 14.0F, this.fit(text2, 14.0F, 90.0F), var7 ? -460552 : -5921375);
        for (Cell cell : this.segmentCells(module, setting, list)) {
            String mode = cell.label();
            float var12 = var5 + 15.0F + cell.x();
            float var13 = var6 + 35.0F + cell.row() * 29;
            float var14 = cell.width();
            if (cell.x() == 0.0F) {
                this.box(var12, var13, 220.0F, 25.0F, 5.0F, 150994943, 369098751);
            } else {
                this.box(var12, var13 + 1.0F, 1.0F, 23.0F, 0.0F, 318767103, 0);
            }
            boolean var15 = setting instanceof ModeSetting modeSetting2 ? modeSetting2.is(mode) : ((MultiSelectSetting) setting).isSelected(mode);
            float var21 = this.animate(setting, "option:" + mode, var15 ? 1.0F : 0.0F, var15 ? 1.0F : 0.0F);
            float var17 = this.animate(setting, "optionHover:" + mode, this.hovered(var12, var13, var14, 25.0F) ? 1.0F : 0.0F, 0.0F);
            float var18 = 3.0F + (1.0F - var21) * 2.0F;
            this.box(
                var12 + var18, 
                var13 + 3.0F, 
                var14 - var18 * 2.0F, 
                19.0F, 
                4.0F, 
                mix(16777215, var7 ? this.accent : -7829368, var21), 
                0);
            this.box(var12 + 1.0F, var13 + 1.0F, var14 - 2.0F, 23.0F, 4.0F, mix(16777215, 318767103, var17), 0);
            String text3 = this.fit(Translations.option(module.getName(), setting.getName(), mode), 14.0F, var14 - 12.0F);
            this.text(
                var12 + (var14 - this.measure(text3, 14.0F)) / 2.0F, 
                var13 + 5.0F, 
                14.0F, 
                text3, 
                mix(var7 ? -4210753 : -5921375, -460552, var21));
            this.hit(var12, var13, var14, 25.0F, var2x -> {
                if (var2x == 1) {
                    if (setting instanceof ModeSetting modeSetting3) {
                        modeSetting3.setValue(mode);
                    } else {
                        ((MultiSelectSetting) setting).toggle(mode);
                    }
                }
            });
        }
    }

    private void footerGlass(float var1, float var2, float var3, float var4, float var5, int var6) {
        GuiRenderer.rect(var1 * this.scale, var2 * this.scale, var3 * this.scale, var4 * this.scale)
            .radius(var5 * this.scale)
            .color(this.alpha(-652403941))
            .blur(55.0F * this.scale, this.opacity)
            .blurTintScale(1.0F)
            .border(this.scale, this.alpha(var6))
            .draw();
    }

    private static int columnOf(ModuleCategory moduleCategory) {
        return switch(moduleCategory) {
            case COMBAT ->
                0;
            case MOVEMENT ->
                1;
            case VISUAL ->
                2;
            case PLAYER ->
                3;
            case MISC, PVE ->
                4;
        };
    }

    private SettingLayout settingLayout(Module module, Setting<?> setting) {
        SettingLayout settingLayout = this.settingLayouts.computeIfAbsent(setting, setting2 -> new SettingLayout());
        if (!(setting instanceof ModeSetting) && !(setting instanceof MultiSelectSetting)) {
            if (!settingLayout.stateInitialized) {
                settingLayout.height = !(setting instanceof StringSetting) && !(setting instanceof ColorSetting) ? 43.0F : 67.0F;
            }
        } else {
            var list = setting instanceof ModeSetting modeSetting ? modeSetting.getModes() : ((MultiSelectSetting) setting).getVisibleOptions();
            if (settingLayout.language != Language.current() || !settingLayout.options.equals(list)) {
                settingLayout.options = List.copyOf(list);
                settingLayout.language = Language.current();
                settingLayout.cells = klodovka.klaifmvp.screen.clickgui.CardLayout.layout(list, 220.0F, var3x -> this.measure(Translations.option(module.getName(), setting.getName(), var3x), 14.0F));
            }
            settingLayout.height = 38 + (settingLayout.cells.isEmpty() ? 0 : (settingLayout.cells.getLast().row() + 1) * 29);
        }
        settingLayout.stateInitialized = true;
        return settingLayout;
    }

    private List<Cell> segmentCells(Module module, Setting<?> setting, List<String> list) {
        return this.settingLayout(module, setting).cells;
    }

    private String backspace(String var1) {
        return var1.isEmpty() ? var1 : var1.substring(0, var1.offsetByCodePoints(var1.length(), -1));
    }

    private String fit(String text, float size, float width) {
        if (this.measure(text, size) <= width) {
            return text;
        } else {
            FitKey fitKey = new FitKey(text, size, width);
            String var5 = this.fittedText.get(fitKey);
            if (var5 != null) {
                return var5;
            } else {
                String text2 = "...";
                if (this.measure(text2, size) > width) {
                    return "";
                } else {
                    while (!text.isEmpty() && this.measure(text + text2, size) > width) {
                        text = this.backspace(text);
                    }
                    var5 = text + text2;
                    this.fittedText.put(fitKey, var5);
                    return var5;
                }
            }
        }
    }

    @Override
    public boolean searchFocused() {
        return this.search;
    }

    private float measure(String text, float size) {
        WidthKey widthKey = new WidthKey(text, size);
        Float var4 = this.widths.get(widthKey);
        if (var4 == null) {
            var4 = this.font(text).measureWidth(text, size);
            this.widths.put(widthKey, var4);
        }
        return var4;
    }

    private void label(float var1, float var2, float size, String text, int var5, float width) {
        this.text(var1, var2, size, this.fit(text, size, width), var5);
    }

    @Override
    public void mouse(int var1, int var2) {
        this.pointer();
        if (this.picker.isOpen()) {
            this.picker.mouse(var1, var2, this.mx, this.my);
        } else if (var2 == 0) {
            if (var1 == 1) {
                if (this.dragging != null) {
                    this.updateSlider();
                }
                this.dragging = null;
                this.scrollDrag = -1;
            }
        } else if (var2 == 1) {
            if (this.bindCapture != null) {
                this.bindCapture.accept(BindSetting.mouse(var1));
                this.bindCapture = null;
                this.captureOwner = null;
            } else {
                this.search = false;
                this.editing = null;
                this.selectAll = false;
                for (int index = this.hits.size() - 1; index >= 0; index--) {
                    if (this.hits.get(index).contains(this.mx, this.my)) {
                        this.hits.get(index).action.accept(var1);
                        return;
                    }
                }
            }
        }
    }

    private klodovka.klaifmvp.screen.clickgui.DropdownGui.CardLayout cardLayout(Module module) {
        klodovka.klaifmvp.screen.clickgui.DropdownGui.CardLayout cardLayout = this.cardLayouts.computeIfAbsent(module, module2 -> new klodovka.klaifmvp.screen.clickgui.DropdownGui.CardLayout());
        boolean var3 = this.expanded.contains(module);
        int var4 = var3 ? 1 : 0;
        for (Setting setting : module.getSettings()) {
            if (!setting.isVisible()) {
                var4 = 31 * var4;
            } else {
                var4 = 31 * var4 + System.identityHashCode(setting) + 1;
                if (setting instanceof ModeSetting modeSetting) {
                    var4 = 31 * var4 + modeSetting.getModes().hashCode();
                } else if (setting instanceof MultiSelectSetting multiSelectSetting) {
                    var4 = 31 * var4 + multiSelectSetting.getVisibleOptions().hashCode();
                }
            }
        }
        int stateSignature = 31 * var4 + (module.supportsBinds() ? 1 : 0);
        if (!cardLayout.stateInitialized || cardLayout.stateSignature != stateSignature) {
            cardLayout.stateInitialized = true;
            cardLayout.stateSignature = stateSignature;
            cardLayout.settings.clear();
            float targetHeight = 49.0F;
            if (var3) {
                for (Setting setting2 : module.getSettings()) {
                    if (setting2.isVisible()) {
                        cardLayout.settings.add(setting2);
                        targetHeight += this.settingHeight(module, setting2);
                    }
                }
                if (module.supportsBinds()) {
                    targetHeight += 43.0F;
                }
            }
            cardLayout.targetHeight = targetHeight;
        }
        float var11 = this.animate(module, "height", cardLayout.targetHeight, 49.0F);
        cardLayout.height = !var3 && var11 - 49.0F < 0.75F ? 49.0F : var11;
        if (!var3 && cardLayout.height > 49.1F) {
            cardLayout.settings.clear();
            for (Setting setting3 : module.getSettings()) {
                if (setting3.isVisible()) {
                    cardLayout.settings.add(setting3);
                }
            }
        }
        return cardLayout;
    }

    @Override
    public boolean visible() {
        return this.timeline > 0.0F;
    }

    public DropdownGui() {
        this.expanded = Collections.newSetFromMap(new IdentityHashMap<>());
        this.hits = new ArrayList<>();
        this.marquees = new HashMap<>();
        this.scroll = new float[5];
        this.scrollTarget = new float[5];
        this.maxScroll = new float[5];
        this.motion = new ClickGuiAnimation();
        this.featureIndex = new ModuleSearch(module -> columnOf(module.getCategory()), ModuleManager::isShownInMenu);
        this.cardLayouts = new IdentityHashMap<>();
        this.settingLayouts = new IdentityHashMap<>();
        this.fonts = boundedCache(2048);
        this.widths = boundedCache(4096);
        this.fittedText = boundedCache(2048);
        this.clipLeft = -Float.MAX_VALUE;
        this.clipRight = Float.MAX_VALUE;
        this.captureIndex = -1;
        this.scrollDrag = -1;
        this.visibleEditors = Collections.newSetFromMap(new IdentityHashMap<>());
        this.scale = 1.0F;
        this.accent = AccentColors.getAccent();
        this.targetAccent = this.accent;
        this.lastThemeAccent = this.accent;
        this.query = "";
        this.picker = new ColorPicker();
    }

    @Override
    public void syncTextInput() {
        boolean nativeTextFocus = ClickGuiManager.isOpen() && (this.search || this.editing != null || this.picker.isOpen());
        if (nativeTextFocus != this.nativeTextFocus) {
            this.nativeTextFocus = nativeTextFocus;
            this.mc().onTextInputFocusChange(this, nativeTextFocus);
        }
    }

    public void invalidateCaches() {
        this.cardLayouts.clear();
        this.settingLayouts.clear();
        this.fonts.clear();
        this.widths.clear();
        this.fittedText.clear();
    }

    @Override
    public void release() {
        this.dragging = null;
        this.bindCapture = null;
        this.captureOwner = null;
        this.editing = null;
        this.picker.close();
        this.search = false;
        this.selectAll = false;
        this.scrollDrag = -1;
        this.expanded.clear();
        this.motion.clear();
        this.hits.clear();
        this.marquees.clear();
        this.invalidateCaches();
        this.syncTextInput();
    }

    private void capture(Object captureOwner, IntConsumer intConsumer) {
        this.capture(captureOwner, -1, intConsumer);
    }

    @Override
    public boolean isFocused() {
        return this.nativeTextFocus;
    }

    @Override
    public void key(KeyEvent keyEvent) {
        int var2 = keyEvent.key();
        int var3 = keyEvent.modifiers();
        if (this.picker.isOpen()) {
            this.picker.key(var2, var3);
        } else if (this.bindCapture != null) {
            if (var2 != 41) {
                this.bindCapture.accept(var2 != 76 && var2 != 42 ? BindSetting.key(var2) : -1);
            }
            this.bindCapture = null;
            this.captureOwner = null;
        } else if (var2 == 41) {
            if (!this.search && this.editing == null) {
                ClickGuiManager.close(this.mc());
            } else {
                this.search = false;
                this.editing = null;
            }
        } else if (var2 == 9 && (var3 & 192) != 0) {
            this.search = true;
            this.editing = null;
            this.selectAll = true;
        } else if (!keyEvent.isSelectAll() || !this.search && this.editing == null) {
            if (var2 == 40) {
                this.editing = null;
                this.search = false;
            } else {
                if (var2 == 42 || var2 == 76 && this.selectAll) {
                    if (this.search) {
                        this.query = this.selectAll ? "" : this.backspace(this.query);
                        this.resetScroll();
                    }
                    if (this.editing != null) {
                        this.editing.setValue(this.selectAll ? "" : this.backspace(this.editing.getValue()));
                    }
                    this.selectAll = false;
                }
                if (!keyEvent.isCopy() && !keyEvent.isCut() || !this.selectAll || !this.search && this.editing == null) {
                    if (keyEvent.isPaste()) {
                        String clipboard = this.mc().keyboardHandler.getClipboard();
                        if (clipboard != null) {
                            clipboard.codePoints().filter(var0 -> !Character.isISOControl(var0)).forEach(this::character);
                        }
                    }
                } else {
                    String var10001 = this.search ? this.query : this.editing.getValue();
                    this.mc().keyboardHandler.setClipboard(var10001);
                    if (keyEvent.isCut()) {
                        if (this.search) {
                            this.query = "";
                            this.resetScroll();
                        } else {
                            this.editing.setValue("");
                        }
                        this.selectAll = false;
                    }
                }
            }
        } else {
            this.selectAll = true;
        }
    }

    private void right(float var1, float var2, float var3, String var4, int var5) {
        GuiRenderer.text(var1 * this.scale, (var2 + 3.0F * (1.0F - this.languageAlpha)) * this.scale, var3 * this.scale, var4)
            .font(this.font(var4))
            .align(TextAlignment.RIGHT)
            .color(this.alpha(mix(var5 & 16777215, var5, this.languageAlpha)))
            .draw();
    }

    private float animate(Object var1, String var2, float var3, float var4) {
        return this.motion.sample(var1, var2, var3, var4, 18.0F);
    }

    private void drawPanel(int scrollDrag) {
        float var2 = this.left + scrollDrag * 284.0F;
        GuiRenderer.rect(var2 * this.scale, this.top * this.scale, 266.0F * this.scale, 653.0F * this.scale)
            .radius(25.0F * this.scale)
            .color(this.alpha(-652403941))
            .blur(55.0F * this.scale, this.opacity)
            .blurTintScale(1.0F)
            .draw();
        this.box(var2 + 8.0F, this.top + 10.0F, 250.0F, 66.0F, 12.0F, 100663295, 184549375);
        float var3 = this.measure(TITLES[scrollDrag], 21.0F);
        float var4 = var2 + (266.0F - var3 - 34.0F) / 2.0F;
        GlowIconRenderer.drawFont(
            IconFonts.FILLED_FONT, 
            ICONS[scrollDrag], 
            var4 * this.scale, 
            (this.top + 33.5F) * this.scale, 
            16.0F, 
            21.0F, 
            this.scale, 
            15.0F, 
            this.alpha(this.accent));
        this.text(var4 + 32.0F, this.top + 30.0F, 21.0F, TITLES[scrollDrag], -460552);
        List<Module> modules = this.features(scrollDrag);
        float var6 = 0.0F;
        for (Module module : modules) {
            var6 += this.cardHeight(module) + 10.0F;
        }
        float var14 = Math.max(0.0F, var6 - 10.0F);
        this.maxScroll[scrollDrag] = Math.max(0.0F, var14 - 559.0F);
        this.scrollTarget[scrollDrag] = ClickGuiAnimation.clampScroll(this.scrollTarget[scrollDrag], var14, 559.0F);
        if (this.scrollDrag == scrollDrag && this.maxScroll[scrollDrag] > 0.0F) {
            float var15 = Math.max(24.0F, 312481.0F / var14);
            this.scrollTarget[scrollDrag] = Math.max(0.0F, Math.min(1.0F, (this.my - this.top - 84.0F - this.scrollGrab) / (559.0F - var15))) * this.maxScroll[scrollDrag];
            this.scroll[scrollDrag] = this.scrollTarget[scrollDrag];
        }
        this.scroll[scrollDrag] = ClickGuiAnimation.clampScroll(ClickGuiAnimation.approach(this.scroll[scrollDrag], this.scrollTarget[scrollDrag], this.delta, 20.0F), var14, 559.0F);
        this.clipTop = this.top + 84.0F;
        this.clipBottom = this.top + 653.0F - 10.0F;
        GuiRenderer.pushScissor((var2 + 7.0F) * this.scale, this.clipTop * this.scale, 252.0F * this.scale, (this.clipBottom - this.clipTop) * this.scale);
        try {
            float var16 = this.clipTop - this.scroll[scrollDrag];
            if (modules.isEmpty()) {
                this.text(var2 + 22.0F, var16 + 20.0F, 16.0F, Translations.ui("No modules found"), -10066077);
            }
            for (Module module2 : modules) {
                float var10 = this.cardHeight(module2);
                if (var16 + var10 >= this.clipTop && var16 < this.clipBottom) {
                    this.card(module2, var2 + 8.0F, var16, var10);
                }
                var16 += var10 + 10.0F;
            }
        } finally {
            GuiRenderer.popScissor();
        }
        if (this.maxScroll[scrollDrag] > 0.0F) {
            float var17 = Math.max(24.0F, 312481.0F / var14);
            float var19 = this.top + 84.0F + (559.0F - var17) * this.scroll[scrollDrag] / this.maxScroll[scrollDrag];
            float var20 = this.animate(TITLES[scrollDrag], "scrollHover", !this.hovered(var2 + 254.0F, this.top + 84.0F, 12.0F, 559.0F) && 
                this.scrollDrag != scrollDrag ? 0.0F : 1.0F, 0.0F);
            this.box(var2 + 260.0F, var19, 2.0F + var20, var17, 2.0F, mix(905969663, this.accent, var20 * 0.65F), 0);
            this.hit(var2 + 254.0F, this.top + 84.0F, 12.0F, 559.0F, var4x -> {
                if (var4x == 1) {
                    this.scrollDrag = scrollDrag;
                    this.scrollGrab = this.my >= var19 && this.my < var19 + var17 ? this.my - var19 : var17 / 2.0F;
                }
            });
        }
        this.clipTop = 0.0F;
        this.clipBottom = this.mc().getWindow().getGuiScaledHeight() / this.scale;
    }

    private float chip(Object var1, String var2, float var3, float var4, String text, boolean var6, boolean var7, boolean var8) {
        text = this.fit(text, 13.0F, 112.0F);
        float var9 = this.measure(text, 13.0F) + 12.0F;
        float var10 = Math.max(var9, this.animate(var1, var2 + "Width", var9, var9));
        float var11 = this.animate(var1, var2 + "Active", !var6 && !var8 ? 0.0F : 1.0F, var6 ? 1.0F : 0.0F);
        float var12 = this.animate(var1, var2 + "Hover", this.hovered(var3 - var10, var4, var10, 20.0F) ? 1.0F : 0.0F, 0.0F);
        int var13 = mix(150994943, var7 ? this.accent : -7829368, var11);
        this.box(var3 - var10, var4, var10, 20.0F, 4.0F, mix(var13, 905969663, var12 * 0.2F), var8 ? this.accent : 184549375);
        this.text(var3 - var10 + 6.0F, var4 + 3.0F, 13.0F, text, mix(-6710891, -460552, var11));
        return var10;
    }

    private boolean hovered(float var1, float var2, float var3, float var4) {
        return this.mx >= var1 && 
            this.mx < var1 + var3 && 
            this.my >= Math.max(var2, this.clipTop) && 
            this.my < Math.min(var2 + var4, this.clipBottom);
    }

    @Override
    public void setFocused(boolean var1) {
    }

    private void divider(float var1, float var2) {
        this.box(var1 + 1.0F, var2, 248.0F, 1.0F, 0.0F, 150994943, 0);
    }

    private void capture(Object captureOwner, int captureIndex, IntConsumer bindCapture) {
        this.captureIndex = captureIndex;
        this.bindCapture = bindCapture;
        this.captureOwner = captureOwner;
        this.search = false;
        this.editing = null;
    }

    private void box(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
        if (!(var2 + var4 < this.clipTop) && !(var2 > this.clipBottom)) {
            GuiRenderer.rect(var1 * this.scale, var2 * this.scale, var3 * this.scale, var4 * this.scale)
                .radius(var5 * this.scale)
                .color(this.alpha(var6))
                .border(var7 == 0 ? 0.0F : this.scale, this.alpha(var7))
                .draw();
        }
    }

    @Override
    public void character(int var1) {
        if (this.picker.isOpen()) {
            this.picker.character(var1);
        } else if (Character.isValidCodePoint(var1) && !Character.isISOControl(var1)) {
            String var2 = new String(Character.toChars(var1));
            if (this.search && (this.selectAll || this.query.length() < 128)) {
                this.query = (this.selectAll ? "" : this.query) + var2;
                this.resetScroll();
            } else if (this.editing != null) {
                this.editing.setValue((this.selectAll ? "" : this.editing.getValue()) + var2);
            }
            this.selectAll = false;
        }
    }

    private void resetScroll() {
        Arrays.fill(this.scroll, 0.0F);
        Arrays.fill(this.scrollTarget, 0.0F);
    }

    private void setting(Module module, Setting<?> setting, float var3, float var4, boolean var5) {
        this.divider(var3, var4);
        int var6 = var5 ? -460552 : -5921375;
        String text = Translations.setting(module.getName(), setting.getName());
        float var8 = this.animate(setting, "hover", this.hovered(var3, var4, 250.0F, this.settingHeight(module, setting)) ? 1.0F : 0.0F, 0.0F);
        this.box(var3 + 1.0F, var4 + 1.0F, 248.0F, this.settingHeight(module, setting) - 2.0F, 4.0F, mix(16777215, 117440511, var8), 0);
        if (setting instanceof ButtonSetting buttonSetting && buttonSetting.isFullWidth()) {
            float var27 = this.hovered(var3 + 10.0F, var4 + 6.0F, 230.0F, 31.0F) ? 1.0F : 0.0F;
            this.box(var3 + 10.0F, var4 + 6.0F, 230.0F, 31.0F, 6.0F, mix(620756991, this.accent, 0.24F + var27 * 0.12F), 855638015);
            String text2 = this.fit(Translations.ui(buttonSetting.getButtonLabel()), 14.0F, 210.0F);
            this.text(var3 + 125.0F - this.measure(text2, 14.0F) / 2.0F, var4 + 14.0F, 14.0F, text2, -460552);
            this.hit(var3 + 10.0F, var4 + 6.0F, 230.0F, 31.0F, var1x -> {
                if (var1x == 1) {
                    buttonSetting.press();
                }
            });
        } else if (!(setting instanceof ModeSetting) && !(setting instanceof MultiSelectSetting)) {
            float var26 = 180.0F;
            if (setting instanceof BooleanSetting booleanSetting) {
                float var17 = this.animate(booleanSetting, "checked", booleanSetting.getValue() ? 1.0F : 0.0F, booleanSetting.getValue() ? 1.0F : 0.0F);
                int var18 = var5 ? this.accent : mix(-7829368, this.accent, 0.35F);
                this.box(var3 + 216.0F, var4 + 12.0F, 17.0F, 17.0F, 5.0F, mix(167772159, var18, var17), mix(369098751, 16777215, var17));
                if (var17 > 0.001F) {
                    float var19 = 12.0F * (0.7F + 0.3F * var17);
                    this.fontIcon(
                        IconFonts.FILLED_FONT, 
                        "a", 
                        var3 + 224.5F - var19 / 2.0F, 
                        var4 + 20.5F - var19 / 2.0F, 
                        var19, 
                        var19, 
                        mix(16777215, -460552, var17));
                }
                this.hit(var3, var4, 250.0F, 43.0F, var1x -> {
                    if (var1x == 1) {
                        booleanSetting.setValue(!booleanSetting.getValue());
                    }
                });
            } else if (setting instanceof NumberSetting dragging) {
                String formattedValue = dragging.getFormattedValue();
                String var32 = Translations.suffix(dragging.getSuffix());
                float var34 = Math.max(this.measure(formattedValue + var32, 15.0F), 38.0F);
                float var20 = Math.min(72.0F, this.measure(text, 17.0F));
                float dragX = var3 + 15.0F + var20 + 15.0F;
                float dragW = Math.max(45.0F, var3 + 235.0F - var34 - 15.0F - dragX);
                float var23 = var4 + 19.0F;
                this.marqueeLabel(
                    setting, 
                    "numberName", 
                    var3 + 15.0F, 
                    var4 + 12.0F, 
                    17.0F, 
                    text, 
                    var6, 
                    var20, 
                    this.hovered(var3 + 15.0F, var4, var20, 43.0F));
                float var24 = var3 + 235.0F - this.measure(formattedValue + var32, 15.0F);
                this.text(var24, var4 + 13.0F, 15.0F, formattedValue, var6);
                this.text(
                    var24 + this.measure(formattedValue, 15.0F), 
                    var4 + 13.0F, 
                    15.0F, 
                    var32, 
                    var5 ? this.accent : mix(-6710887, this.accent, 0.4F));
                float var25 = this.animate(dragging, "progress", (float) dragging.getProgress(), (float) dragging.getProgress());
                if (this.dragging == dragging) {
                    var25 = (float) dragging.getProgress();
                }
                this.box(dragX, var23, dragW, 8.0F, 4.0F, 318767103, 0);
                this.box(dragX, var23, dragW * var25, 8.0F, 4.0F, var5 ? this.accent : mix(-6710887, this.accent, 0.35F), 0);
                this.box(dragX + dragW * var25 - 5.5F, var23 - 1.5F, 11.0F, 11.0F, 6.0F, -460552, 0);
                this.hit(dragX - 6.0F, var4, dragW + 12.0F, 43.0F, var4x -> {
                    if (var4x == 1) {
                        this.dragging = dragging;
                        this.dragX = dragX;
                        this.dragW = dragW;
                        this.updateSlider();
                    } else if (var4x == 3) {
                        dragging.reset();
                    }
                });
            } else if (setting instanceof MouseBindSetting mouseBindSetting) {
                var26 = 209.0F - this.chip(
                    mouseBindSetting, 
                    "bind", 
                    var3 + 234.0F, 
                    var4 + 11.0F, 
                    this.captureOwner == mouseBindSetting ? "..." : (mouseBindSetting.isBound() ? Translations.bindCombination(mouseBindSetting.getDisplayValue())
                    .toUpperCase(Locale.ROOT) : Translations.ui("n/a")), 
                    mouseBindSetting.isBound(), 
                    true, 
                    this.captureOwner == mouseBindSetting);
                this.hit(var3, var4, 250.0F, 43.0F, var2x -> {
                    if (var2x == 1) {
                        this.capture(mouseBindSetting, mouseBindSetting::setValue);
                    } else if (var2x == 3) {
                        mouseBindSetting.clear();
                    }
                });
            } else if (setting instanceof BindSetting bindSetting) {
                var26 = 209.0F - this.chip(
                    bindSetting, 
                    "bind", 
                    var3 + 234.0F, 
                    var4 + 11.0F, 
                    this.captureOwner == bindSetting ? "..." : (bindSetting.isBound() ? Translations.bind(bindSetting.getDisplayValue()) : Translations.ui("n/a")), 
                    bindSetting.isBound(), 
                    true, 
                    this.captureOwner == bindSetting);
                this.hit(var3, var4, 250.0F, 43.0F, var2x -> {
                    if (var2x == 1) {
                        this.capture(bindSetting, bindSetting::setSingle);
                    } else if (var2x == 3) {
                        bindSetting.clear();
                    }
                });
            } else if (setting instanceof StringSetting editing) {
                float var30 = this.animate(editing, "focus", this.editing == editing ? 1.0F : 0.0F, 0.0F);
                this.box(var3 + 14.0F, var4 + 35.0F, 222.0F, 24.0F, 5.0F, 167772159, mix(184549375, this.accent, var30));
                if (this.editing == editing && this.selectAll) {
                    this.box(var3 + 19.0F, var4 + 38.0F, 210.0F, 18.0F, 3.0F, mix(16777215, this.accent, 0.25F), 0);
                }
                String var33 = editing.isSecret() ? "•".repeat(editing.getValue()
                    .codePointCount(0, editing.getValue()
                    .length())) : editing.getValue();
                this.label(var3 + 20.0F, var4 + 40.0F, 14.0F, var33 + (this.editing == editing ? "|" : ""), var6, 209.0F);
                this.hit(var3 + 14.0F, var4 + 35.0F, 222.0F, 24.0F, var2x -> {
                    if (var2x == 1) {
                        this.editing = editing;
                    }
                });
            } else if (setting instanceof ColorSetting colorSetting) {
                this.box(var3 + 216.0F, var4 + 12.0F, 18.0F, 18.0F, 5.0F, colorSetting.getValue(), 184549375);
                float var31 = this.animate(colorSetting, "focus", this.picker.setting() == colorSetting ? 1.0F : 0.0F, 0.0F);
                this.box(var3 + 14.0F, var4 + 35.0F, 222.0F, 24.0F, 5.0F, 167772159, mix(184549375, this.accent, var31));
                this.text(var3 + 20.0F, var4 + 40.0F, 14.0F, String.format("#%06X", colorSetting.getValue() & 16777215), var6);
                this.hit(var3, var4, 250.0F, 67.0F, var4x -> {
                    if (var4x == 1) {
                        this.picker.open(
                            colorSetting, 
                            var3 + 250.0F, 
                            var4, 
                            this.mc()
                            .getWindow()
                            .getGuiScaledWidth() / this.scale, 
                            this.mc()
                            .getWindow()
                            .getGuiScaledHeight() / this.scale);
                    }
                });
            } else if (setting instanceof ButtonSetting buttonSetting2) {
                var26 = 209.0F - this.chip(
                    buttonSetting2, 
                    "button", 
                    var3 + 234.0F, 
                    var4 + 11.0F, 
                    Translations.ui(buttonSetting2.getButtonLabel()), 
                    true, 
                    var5, 
                    false);
                this.hit(var3, var4, 250.0F, 43.0F, var1x -> {
                    if (var1x == 1) {
                        buttonSetting2.press();
                    }
                });
            }
            if (!(setting instanceof NumberSetting)) {
                this.marqueeLabel(
                    setting, 
                    "name", 
                    var3 + 15.0F, 
                    var4 + 13.0F, 
                    15.0F, 
                    text, 
                    var6, 
                    var26, 
                    this.hovered(var3 + 15.0F, var4, var26, 43.0F));
            }
        } else {
            this.segments(module, setting, text, this.settingLayout(module, setting).options, var3, var4, var5);
        }
    }

    private void panel(int scrollDrag) {
        float top = this.top;
        float left = this.left;
        float opacity = this.opacity;
        float opacity2 = ClickGuiAnimation.panelProgress(this.timeline, scrollDrag);
        if (!(opacity2 <= 0.0F)) {
            this.opacity = opacity2;
            this.top += 30.0F * (1.0F - opacity2);
            this.left += (2 - scrollDrag) * 24 * (1.0F - opacity2);
            try {
                this.drawPanel(scrollDrag);
            } finally {
                this.top = top;
                this.left = left;
                this.opacity = opacity;
            }
        }
    }

    private SdfFont font(String var1) {
        SdfFont sdfFont = this.fonts.get(var1);
        if (sdfFont != null) {
            return sdfFont;
        } else {
            SdfFont sdfFont2 = Fonts.sfPro(500);
            SdfFont sdfFont3 = !sdfFont2.shape(var1).missingGlyphs() ? sdfFont2 : Fonts.getFontForText(var1, 500);
            this.fonts.put(var1, sdfFont3);
            return sdfFont3;
        }
    }

    @Override
    public void render() {
        long lastFrame = System.nanoTime();
        this.delta = this.lastFrame == 0L ? 0.016666668F : Math.min(0.05F, (float) (lastFrame - this.lastFrame) / 1.0E9F);
        this.lastFrame = lastFrame;
        this.motion.begin(this.delta);
        if (this.languageTime >= 0.0F) {
            this.languageTime = this.languageTime + this.delta;
            if (this.languageTime >= 0.14F && !this.languageSwitched) {
                Language.toggle();
                this.languageSwitched = true;
            }
            float var3 = Math.min(1.0F, this.languageTime / 0.28F);
            this.languageAlpha = Math.abs(2.0F * var3 - 1.0F);
            this.languageAlpha = this.languageAlpha * this.languageAlpha * (3.0F - 2.0F * this.languageAlpha);
            if (var3 >= 1.0F) {
                this.languageTime = -1.0F;
                this.languageAlpha = 1.0F;
            }
        }
        this.syncTextInput();
        Object textContext = NameProtection.cacheKey();
        if (textContext != this.textContext || this.textLanguage != Language.current()) {
            this.invalidateCaches();
            this.textContext = textContext;
            this.textLanguage = Language.current();
        }
        this.layoutFrame++;
        this.featureIndex.refresh(ModuleManager.INSTANCE.getFeatures(), this.query.strip().toLowerCase(Locale.ROOT), Language.current());
        int lastThemeAccent = AccentColors.getAccent();
        if (lastThemeAccent != this.lastThemeAccent) {
            this.lastThemeAccent = lastThemeAccent;
            this.targetAccent = lastThemeAccent;
        }
        int accent = -16777216;
        for (int index = 0; index <= 16; index += 8) {
            accent |= Math.round(this.animate(this, "accent" + index, this.targetAccent >>> index & 0xFF, this.accent >>> index & 0xFF)) << index;
        }
        this.accent = accent;
        this.timeline = Math.max(0.0F, Math.min(1.0F, this.timeline + (ClickGuiManager.isOpen() ? 1 : -1) * this.delta / 0.46F));
        this.opacity = ClickGuiAnimation.panelProgress(this.timeline, 2);
        float guiScaledWidth = this.mc().getWindow().getGuiScaledWidth();
        float guiScaledHeight = this.mc().getWindow().getGuiScaledHeight();
        this.scale = Math.min(guiScaledWidth / 1920.0F, guiScaledHeight / 1080.0F);
        this.left = (guiScaledWidth / this.scale - 1402.0F) / 2.0F;
        this.top = (guiScaledHeight / this.scale - 653.0F) / 2.0F;
        this.pointer();
        if (this.dragging != null) {
            this.updateSlider();
        }
        this.hits.clear();
        this.visibleEditors.clear();
        this.clipTop = 0.0F;
        this.clipBottom = guiScaledHeight / this.scale;
        for (int index2 = 0; index2 < 5; index2++) {
            this.panel(index2);
        }
        this.footer();
        if (this.picker.isOpen() && !this.visibleEditors.contains(this.picker.setting())) {
            this.picker.close();
        }
        this.picker.render(this.scale, this.accent, this.delta, this.mx, this.my);
        if (this.editing != null && !this.visibleEditors.contains(this.editing)) {
            this.editing = null;
        }
        if (this.captureOwner != null && !this.visibleEditors.contains(this.captureOwner)) {
            this.bindCapture = null;
            this.captureOwner = null;
        }
        if (this.dragging != null && !this.visibleEditors.contains(this.dragging)) {
            this.dragging = null;
        }
    }

    private void footer() {
        float var1 = this.left + 568.0F;
        float var2 = this.top + 653.0F + 22.0F;
        float var3 = 194.0F;
        float var4 = 10.0F;
        float var5 = 62.0F;
        float var6 = this.animate(this, "searchFocus", this.search ? 1.0F : 0.0F, 0.0F);
        this.footerGlass(var1, var2, var3, 42.0F, 13.0F, mix(16777215, this.accent, var6));
        if (this.search && this.selectAll && !this.query.isEmpty()) {
            this.box(
                var1 + 10.0F, 
                var2 + 11.0F, 
                Math.min(150.0F, this.measure(this.query, 15.0F) + 4.0F), 
                21.0F, 
                3.0F, 
                mix(16777215, this.accent, 0.25F), 
                0);
        }
        this.label(
            var1 + 12.0F, 
            var2 + 13.0F, 
            15.0F, 
            this.query.isEmpty() && 
            !this.search ? Translations.ui("Search something...") : this.query + (this.search ? "|" : ""), 
            this.query.isEmpty() && 
            !this.search ? -10066077 : -460552, 
            150.0F);
        this.fontIcon(IconFonts.FILLED_FONT, "P", var1 + 170.0F, var2 + 15.0F, 12.0F, 12.0F, -10066077);
        this.hit(var1, var2, var3, 42.0F, var1x -> {
            if (var1x == 1) {
                this.search = true;
            }
        });
        float var7 = var1 + var3 + var4;
        float var8 = this.animate(this, "languageHover", this.hovered(var7, var2, var5, 42.0F) ? 1.0F : 0.0F, 0.0F);
        this.footerGlass(var7, var2, var5, 42.0F, 13.0F, mix(184549375, this.accent, var8));
        String text = Language.shortLabel();
        this.text(var7 + (var5 - this.measure(text, 15.0F)) / 2.0F, var2 + 13.0F, 15.0F, text, mix(-4210753, this.accent, var8));
        this.hit(var7, var2, var5, 42.0F, var1x -> {
            if (var1x == 1) {
                if (this.languageTime < 0.0F) {
                    this.languageTime = 0.0F;
                    this.languageSwitched = false;
                }
                this.search = false;
                this.selectAll = false;
            }
        });
        float var10 = var1 + 51.0F;
        float var11 = var2 + 54.0F;
        this.footerGlass(var10, var11, 164.0F, 53.0F, 16.0F, 0);
        this.box(var10 + 9.0F, var11 + 9.0F, 35.0F, 35.0F, 9.0F, -13290701, 0);
        ProfileAvatarRenderer.draw(
            (var10 + 9.0F) * this.scale, 
            (var11 + 9.0F) * this.scale, 
            35.0F * this.scale, 
            9.0F * this.scale, 
            this.alpha(-460552));
        UserProfile userProfile = UserProfile.getInstance();
        this.label(var10 + 53.0F, var11 + 10.0F, 16.0F, userProfile.username(), -460552, 70.0F);
        this.label(var10 + 53.0F, var11 + 31.0F, 12.0F, "Uid: " + userProfile.uid(), this.accent, 70.0F);
        for (int index = 0; index < PALETTE.length; index++) {
            int var14 = PALETTE[index];
            boolean var15 = var14 == -4480;
            int var16 = var15 ? AccentColors.rainbowAccent() : var14;
            boolean var17 = var15 ? AccentColors.isRainbow() : !AccentColors.isRainbow() && var14 == this.targetAccent;
            float var18 = var10 + 125.0F + index % 3 * 13;
            float var19 = var11 + 9.0F + index / 3 * 13;
            float var20 = this.animate(this, "palette" + index, this.hovered(var18 - 2.0F, var19 - 2.0F, 13.0F, 13.0F) ? 1.0F : 0.0F, 0.0F);
            this.box(var18 - var20, var19 - var20, 9.0F + var20 * 2.0F, 9.0F + var20 * 2.0F, 6.0F, var16, var17 ? -1862270977 : 0);
            this.hit(var18 - 2.0F, var19 - 2.0F, 13.0F, 13.0F, var2x -> {
                if (var2x == 1) {
                    AccentColors.setAccentColor(var14);
                    this.targetAccent = AccentColors.getAccent();
                }
            });
        }
    }

    private Minecraft mc() {
        return Minecraft.getInstance();
    }

    private void fontIcon(Identifier identifier, String var2, float var3, float var4, float var5, float var6, int var7) {
        SdfTextRenderer.draw(identifier, var2, var3 * this.scale, var4 * this.scale, var5, var6, this.scale, this.alpha(var7));
    }

    private static <K, V> Map<K, V> boundedCache(final int var0) {
        return new LinkedHashMap<K, V>(128, 0.75F, true) {

            @Override
            protected boolean removeEldestEntry(Entry<K, V> entry) {
                return this.size() > var0;
            }
        };
    }

    private static int mix(int var0, int var1, float var2) {
        float var5 = Math.max(0.0F, Math.min(1.0F, var2));
        int var3 = 0;
        for (byte var4 = 0; var4 <= 24; var4 += 8) {
            var3 |= Math.round((var0 >>> var4 & 0xFF) * (1.0F - var5) + (var1 >>> var4 & 0xFF) * var5) << var4;
        }
        return var3;
    }

    private void card(Module module, float var2, float var3, float var4) {
        boolean enabled = module.isEnabled();
        float var6 = this.animate(module, "enabled", enabled ? 1.0F : 0.0F, enabled ? 1.0F : 0.0F);
        float var7 = this.animate(module, "hover", this.hovered(var2, var3, 250.0F, 49.0F) ? 1.0F : 0.0F, 0.0F);
        this.box(var2, var3, 250.0F, var4, 12.0F, mix(mix(100663295, 218103807, var6), 335544319, var7), 184549375);
        if (this.captureIndex == -1 && this.captureOwner == module) {
            this.visibleEditors.add(module);
            this.label(var2 + 15.0F, var3 + 15.0F, 16.0F, Translations.ui("Press a key..."), this.accent, 174.0F);
        } else {
            this.label(var2 + 15.0F, var3 + 15.0F, 17.0F, module.getName(), mix(-4210753, -460552, var6), 174.0F);
        }
        this.fontIcon(
            IconFonts.FILLED_FONT, 
            "w", 
            module.isToggleable() ? var2 + 199.0F : var2 + 221.0F, 
            var3 + 20.0F, 
            11.0F, 
            11.0F, 
            this.expanded.contains(module) ? this.accent : -10066077);
        if (module.isToggleable()) {
            this.box(var2 + 216.0F, var3 + 18.0F, 23.0F, 15.0F, 8.0F, mix(385875967, this.accent, var6), 0);
            this.box(var2 + 219.0F + 8.0F * var6, var3 + 21.0F, 9.0F, 9.0F, 5.0F, -460552, 0);
        }
        this.hit(var2, var3, 250.0F, 49.0F, var3x -> {
            if (var3x == 2) {
                if (module.supportsBinds()) {
                    this.capture(module, module::setBind);
                }
            } else if (var3x == 3 || var3x == 1 && (this.mx >= var2 + 192.0F && this.mx < var2 + 216.0F || !module.isToggleable())) {
                if (!this.expanded.remove(module)) {
                    this.expanded.add(module);
                }
            } else if (var3x == 1) {
                module.toggle();
            }
        });
        if (!(var4 <= 49.1F)) {
            float clipTop = this.clipTop;
            float clipBottom = this.clipBottom;
            float opacity = this.opacity;
            this.opacity = this.opacity * Math.min(1.0F, Math.max(0.0F, (var4 - 49.0F) / 18.0F));
            this.clipTop = Math.max(this.clipTop, var3 + 49.0F);
            this.clipBottom = Math.min(this.clipBottom, var3 + var4);
            GuiRenderer.pushScissor(var2 * this.scale, this.clipTop * this.scale, 250.0F * this.scale, Math.max(0.0F, this.clipBottom - this.clipTop) * this.scale);
            try {
                float var11 = var3 + 49.0F;
                for (Setting setting : this.cardLayout(module).settings) {
                    if (var11 + this.settingHeight(module, setting) > this.clipTop && var11 < this.clipBottom) {
                        this.visibleEditors.add(setting);
                        this.setting(module, setting, var2, var11, enabled);
                    }
                    var11 += this.settingHeight(module, setting);
                }
                if (module.supportsBinds()) {
                    this.divider(var2, var11);
                    this.text(var2 + 15.0F, var11 + 13.0F, 15.0F, Translations.ui("Bind mode"), -4210753);
                    this.chip(
                        module, 
                        "bindMode", 
                        var2 + 234.0F, 
                        var11 + 10.0F, 
                        Translations.option(module.getResolvedBindMode() == BindMode.HOLD ? "Hold" : "Toggle"), 
                        false, 
                        true, 
                        false);
                    this.hit(var2, var11, 250.0F, 43.0F, var1x -> {
                        if (var1x == 1) {
                            module.setBindMode(module.getResolvedBindMode() == BindMode.HOLD ? BindMode.TOGGLE : BindMode.HOLD);
                        }
                    });
                }
            } finally {
                GuiRenderer.popScissor();
                this.clipTop = clipTop;
                this.clipBottom = clipBottom;
                this.opacity = opacity;
            }
        }
    }

    @Override
    public void scroll(double var1) {
        if (!this.picker.isOpen()) {
            if (this.dragging == null && this.scrollDrag < 0) {
                this.pointer();
                for (int index = 0; index < 5; index++) {
                    if (this.mx >= this.left + index * 284.0F && 
                        this.mx < this.left + index * 284.0F + 266.0F && 
                        this.my >= this.top && 
                        this.my < this.top + 653.0F) {
                        this.scrollTarget[index] = Math.max(0.0F, Math.min(this.maxScroll[index], this.scrollTarget[index] - (float) var1 * 40.0F));
                    }
                }
            }
        }
    }

    private void pointer() {
        this.mx = (float) this.mc().mouseHandler.getScaledXPos(this.mc().getWindow()) / this.scale;
        this.my = (float) this.mc().mouseHandler.getScaledYPos(this.mc().getWindow()) / this.scale;
    }

    @Override
    public boolean capturingBind() {
        return this.bindCapture != null;
    }

    private float cardHeight(Module module) {
        return this.cardLayout(module).height;
    }

    private void text(float var1, float var2, float var3, String var4, int var5) {
        GuiRenderer.text(var1 * this.scale, (var2 + 3.0F * (1.0F - this.languageAlpha)) * this.scale, var3 * this.scale, var4)
            .font(this.font(var4))
            .color(this.alpha(mix(var5 & 16777215, var5, this.languageAlpha)))
            .draw();
    }

    private void hit(float var1, float var2, float var3, float var4, IntConsumer intConsumer) {
        float y = Math.max(var2, this.clipTop);
        float var7 = Math.min(var2 + var4, this.clipBottom);
        float x = Math.max(var1, this.clipLeft);
        float var9 = Math.min(var1 + var3, this.clipRight);
        if (var7 > y && var9 > x && this.timeline > 0.98F) {
            this.hits.add(new Hit(x, y, var9 - x, var7 - y, intConsumer));
        }
    }

    @Override
    public void key(int var1, int var2) {
        this.key(new KeyEvent(var1, var1, var2));
    }

    static final class CardLayout {

        final List<Setting<?>> settings;

        long frame = -1L;

        int stateSignature;

        float targetHeight = 49.0F;

        float height = 49.0F;

        boolean stateInitialized;

        private CardLayout() {
            this.settings = new ArrayList<>();
        }
    }

    record FitKey(String text, float size, float width) {
    }

    record Hit(float x, float y, float w, float h, IntConsumer action) {

        boolean contains(float var1, float var2) {
            return var1 >= this.x && var2 >= this.y && var1 < this.x + this.w && var2 < this.y + this.h;
        }
    }

    record MarqueeKey(Object owner, String channel) {
    }

    static final class MarqueeState {

        private float elapsed;

        private boolean scrolling;

        private MarqueeState() {
        }
    }

    static final class SettingLayout {

        Language language;

        boolean stateInitialized;

        List<Cell> cells;

        List<String> options;

        long frame = -1L;

        float height;

        private SettingLayout() {
            this.options = List.of();
            this.cells = List.of();
        }
    }

    record WidthKey(String text, float size) {
    }
}
