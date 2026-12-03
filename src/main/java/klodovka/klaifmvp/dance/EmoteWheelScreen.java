package klodovka.klaifmvp.dance;

import java.util.Arrays;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class EmoteWheelScreen extends Screen {

    private float centerHover;

    private long pageChanged;

    private int phrasePage;

    private final long opened;

    private final float[] hover;

    private final int openingBind;

    private static final DanceStyle[] DANCES = DanceStyle.values();

    private boolean phrases;

    private long lastFrame;

    private int selected;

    private static final VoicePhrase[] PHRASES = new VoicePhrase[] { VoicePhrase.KING, VoicePhrase.PEPE, VoicePhrase.KISS, VoicePhrase.TRALALA, VoicePhrase.SAHUR, VoicePhrase.OLD_GOD_HERE, VoicePhrase.OLD_GOD_BALLS, VoicePhrase.OLD_GOD_SHUT_UP };

    private static final int PAGE_SIZE = 3;

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean var2) {
        if (this.isOpeningBind(BindSetting.mouse(mouseEvent.button()))) {
            return true;
        } else if (mouseEvent.button() == 1) {
            this.select(mouseEvent.x(), mouseEvent.y());
            this.choose();
            return true;
        } else if (mouseEvent.button() == 3) {
            this.onClose();
            return true;
        } else {
            return super.mouseClicked(mouseEvent, var2);
        }
    }

    public boolean isOpeningBind(int var1) {
        return this.openingBind == var1;
    }

    @Override
    public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
        if (this.phrases && var7 != 0.0) {
            int var9 = (PHRASES.length + 3 - 1) / 3;
            this.phrasePage = Math.floorMod(this.phrasePage + (var7 > 0.0 ? -1 : 1), var9);
            this.pageChanged = System.nanoTime();
            Arrays.fill(this.hover, 0.0F);
            this.select(var1, var3);
            return true;
        } else {
            return super.mouseScrolled(var1, var3, var5, var7);
        }
    }

    @Override
    public void mouseMoved(double var1, double var3) {
        this.select(var1, var3);
        super.mouseMoved(var1, var3);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
    }

    public void choose() {
        if (this.phrases && GlobalsModule.isPhrasesEnabled()) {
            if (this.selected >= 0 && this.selected < this.entries()) {
                VoicePhrasePlayback.play(this.phrase(this.selected));
            } else if (this.selected == -1) {
                VoicePhrasePlayback.stopSounds();
            }
        } else if (!this.phrases && GlobalsModule.isDancesEnabled()) {
            if (this.selected >= 0) {
                DanceController.play(DANCES[this.selected]);
            } else if (this.selected == -1) {
                DanceController.stop();
            }
        }
        this.onClose();
    }

    public static int selection(double var0, double var2, double var4, int var6) {
        double var7 = Math.hypot(var0, var2) / var4;
        if (var7 < 60.0) {
            return -1;
        } else if (var7 > 154.0) {
            return -2;
        } else {
            double var9 = Math.atan2(var2, var0) + (Math.PI / 2) + Math.PI / var6;
            var9 = (var9 + (Math.PI * 2)) % (Math.PI * 2);
            return (int) (var9 / (Math.PI * 2) * var6);
        }
    }

    public EmoteWheelScreen() {
        this(10);
    }

    public EmoteWheelScreen(int openingBind) {
        super(Component.literal("Танцы"));
        this.hover = new float[Math.max(3, DANCES.length)];
        this.pageChanged = System.nanoTime();
        this.phrases = !GlobalsModule.isDancesEnabled();
        this.selected = -2;
        this.opened = System.nanoTime();
        this.openingBind = openingBind;
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() == 41) {
            this.onClose();
            return true;
        } else if (this.isOpeningBind(BindSetting.key(keyEvent.key()))) {
            return true;
        } else if (keyEvent.key() == 43 && GlobalsModule.isPhrasesEnabled()) {
            if (GlobalsModule.isDancesEnabled()) {
                this.phrases = !this.phrases;
            } else {
                this.phrasePage = (this.phrasePage + 1) % ((PHRASES.length + 3 - 1) / 3);
            }
            this.selected = -2;
            this.pageChanged = System.nanoTime();
            Arrays.fill(this.hover, 0.0F);
            return true;
        } else if (keyEvent.key() == 40) {
            this.choose();
            return true;
        } else if (keyEvent.key() >= 30 && keyEvent.key() < 30 + this.entries()) {
            this.selected = keyEvent.key() - 30;
            this.choose();
            return true;
        } else {
            return super.keyPressed(keyEvent);
        }
    }

    private void select(double var1, double var3) {
        this.selected = selection(var1 - this.width / 2.0F, var3 - this.height / 2.0F, this.scale(), this.entries());
    }

    private float scale() {
        return 0.75F * Math.min(1.5F, Math.min(this.width / 370.0F, this.height / 410.0F));
    }

    private VoicePhrase phrase(int var1) {
        return PHRASES[this.phrasePage * 3 + var1];
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseEvent) {
        if (this.isOpeningBind(BindSetting.mouse(mouseEvent.button()))) {
            this.choose();
            return true;
        } else {
            return super.mouseReleased(mouseEvent);
        }
    }

    public static int selection(double var0, double var2, double var4) {
        return selection(var0, var2, var4, DANCES.length);
    }

    private static void label(float var0, float var1, String var2, float var3, int color) {
        SdfFont sdfFont = Fonts.sfPro(500);
        if (sdfFont.measureWidth(var2, 14.0F) <= var3) {
            text(var0, var1, 14.0F, var2, color, 500);
        } else {
            int var6 = -1;
            float var7 = Float.MAX_VALUE;
            for (int index = 0; index < var2.length(); index++) {
                if (var2.charAt(index) == ' ') {
                    float var9 = sdfFont.measureWidth(var2.substring(0, index), 14.0F);
                    float var10 = sdfFont.measureWidth(var2.substring(index + 1), 14.0F);
                    float var11 = Math.max(var9, var10);
                    if (var11 < var7) {
                        var7 = var11;
                        var6 = index;
                    }
                }
            }
            if (var6 < 0) {
                text(var0, var1, 14.0F, var2, color, 500);
            } else {
                text(var0, var1 - 8.0F, 14.0F, var2.substring(0, var6), color, 500);
                text(var0, var1 + 8.0F, 14.0F, var2.substring(var6 + 1), color, 500);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int entries() {
        return this.phrases ? Math.min(3, PHRASES.length - this.phrasePage * 3) : DANCES.length;
    }

    @Override
    public void tick() {
        if (this.minecraft.player != null && 
            this.minecraft.player.isAlive() && 
            (GlobalsModule.isDancesEnabled() || 
            GlobalsModule.isPhrasesEnabled())) {
            if (!this.minecraft.isWindowActive()) {
                this.onClose();
            } else if (this.phrases && !GlobalsModule.isPhrasesEnabled()) {
                this.phrases = false;
            } else if (!this.phrases && !GlobalsModule.isDancesEnabled()) {
                this.phrases = true;
            }
        } else {
            this.onClose();
        }
    }

    private static void text(float var0, float var1, float size, String var3, int color, int var5) {
        SdfFont sdfFont = Fonts.sfPro(var5);
        GuiRenderer.text(var0 - sdfFont.measureWidth(var3, size, 0.0F) / 2.0F, sdfFont.centeredTextY(var1, size), size, var3)
            .font(sdfFont)
            .atlasOnly()
            .color(color)
            .draw();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        this.select(var2, var3);
        long lastFrame = System.nanoTime();
        float var7 = this.lastFrame == 0L ? 0.016666668F : Math.min(0.05F, (float) (lastFrame - this.lastFrame) / 1.0E9F);
        this.lastFrame = lastFrame;
        float var8 = Math.clamp((float) (lastFrame - this.opened) / 2.4E8F, 0.0F, 1.0F);
        float var9 = 1.0F - (float) Math.pow(1.0F - var8, 3.0);
        float var10 = Math.clamp((float) (lastFrame - this.pageChanged) / 1.8E8F, 0.0F, 1.0F);
        float var22 = 1.0F - (float) Math.pow(1.0F - var10, 3.0);
        float var11 = this.scale();
        int accent = AccentColors.getAccent();
        RenderContext.enter2D(this.minecraft.gui, guiGraphicsExtractor, this.minecraft.getDeltaTracker());
        guiGraphicsExtractor.pose().pushMatrix();
        try {
            GuiRenderer.beginFrame();
            guiGraphicsExtractor.pose().translate(this.width / 2.0F, this.height / 2.0F);
            guiGraphicsExtractor.pose().scale(var11);
            GuiRenderer.rect(-154.0F, -154.0F, 308.0F, 308.0F)
                .radius(154.0F)
                .color(Colors.multiplyAlpha(-886035416, var9))
                .blur(18.0F * var11, var9)
                .border(3.0F, Colors.multiplyAlpha(-450288608, var9))
                .draw();
            for (int index = 0; index < this.entries(); index++) {
                this.hover[index] = this.hover[index] + ((this.selected == index ? 1 : 0) - this.hover[index]) * (1.0F - (float) Math.exp(-22.0F * var7));
                if (this.hover[index] > 0.001F) {
                    guiGraphicsExtractor.pose().pushMatrix();
                    guiGraphicsExtractor.pose().rotate((float) (index * Math.PI * 2.0 / this.entries()));
                    GuiRenderer.texture(
                        -151.0F, 
                        -151.0F, 
                        302.0F, 
                        302.0F, 
                        Identifier.parse("daamky:textures/emote/sector_" + this.entries() + ".svg"))
                        .color(Colors.multiplyAlpha(accent, var9 * this.hover[index]))
                        .draw();
                    guiGraphicsExtractor.pose().popMatrix();
                }
            }
            this.centerHover = this.centerHover + ((this.selected == -1 ? 1 : 0) - this.centerHover) * (1.0F - (float) Math.exp(-22.0F * var7));
            GuiRenderer.rect(-60.0F, -60.0F, 120.0F, 120.0F)
                .radius(60.0F)
                .color(Colors.multiplyAlpha(Colors.lerp(-1524819689, accent, this.centerHover * 0.65F), var9))
                .draw();
            for (int index2 = 0; index2 < this.entries(); index2++) {
                float var14 = (float) ((-Math.PI / 2) + index2 * Math.PI * 2.0 / this.entries());
                float var15 = this.entries() == 2 ? 105.0F : 101.0F;
                float var16 = (float) Math.cos(var14) * var15;
                float var17 = (float) Math.sin(var14) * var15 + (1.0F - var22) * 7.0F;
                String var18 = this.phrases ? this.phrase(index2).title : DANCES[index2].title;
                label(
                    var16, 
                    var17, 
                    var18, 
                    this.entries() != 2 && 
                    index2 != 0 ? 95.0F : 130.0F, 
                    Colors.multiplyAlpha(-329732, var9 * var22));
            }
            boolean var24 = GlobalsModule.isDancesEnabled() && GlobalsModule.isPhrasesEnabled();
            String var25 = BindSetting.describe(this.openingBind);
            text(
                0.0F, 
                -7.0F, 
                14.0F, 
                this.selected == -1 ? "Стоп" : (var24 ? var25 + "+TAB" : "Отпусти " + var25), 
                Colors.multiplyAlpha(-329732, var9), 
                500);
            String var26 = this.selected == -1 ? (this.phrases ? "Остановить звук" : "Остановить танец") : (var24 ? (this.phrases ? "Для танца" : "Для фраз") : "Для выбора");
            text(0.0F, 10.0F, this.selected == -1 ? 10.0F : 14.0F, var26, Colors.multiplyAlpha(-329732, var9), 500);
            if (this.phrases && PHRASES.length > 3) {
                int var27 = (PHRASES.length + 3 - 1) / 3;
                for (int index3 = 0; index3 < var27; index3++) {
                    GuiRenderer.rect((index3 - (var27 - 1) * 0.5F) * 9.0F - 2.0F, 30.0F, 4.0F, 4.0F)
                        .radius(2.0F)
                        .color(Colors.multiplyAlpha(index3 == this.phrasePage ? accent : -7700338, var9))
                        .draw();
                }
            }
            if (this.phrases && PHRASES.length > 3) {
                text(0.0F, 170.0F, 10.0F, "Колесо мыши - ещё фразы", Colors.multiplyAlpha(-2239009, var9), 500);
            }
            GuiRenderer.flush();
        } finally {
            guiGraphicsExtractor.pose().popMatrix();
            RenderContext.exit2D();
        }
    }

    @Override
    public boolean keyReleased(KeyEvent keyEvent) {
        if (this.isOpeningBind(BindSetting.key(keyEvent.key()))) {
            this.choose();
            return true;
        } else {
            return super.keyReleased(keyEvent);
        }
    }
}
