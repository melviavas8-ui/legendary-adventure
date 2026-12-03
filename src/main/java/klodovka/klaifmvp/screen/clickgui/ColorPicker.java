package klodovka.klaifmvp.screen.clickgui;

import com.mojang.blaze3d.platform.Window;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.setting.ColorSetting;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

final class ColorPicker {

    private static final int[] PRESETS = new int[] { 
        -39060, -8001441, -14244, -36684, -1482026, -7606550, -8885761, -6368, 
        -12473857, -6729985, -1497650, -55219, -21900, -7940609, -4484627, -461331 };

    private long feedbackUntil;

    private static final float HISTORY_Y = 167.0F;

    private float x;

    private static final float WIDTH = 224.0F;

    private static final float HEIGHT = 242.0F;

    private static final float HUE_Y = 132.0F;

    private static final float TRACK = 204.0F;

    private float y;

    private int initial;

    private float progress;

    private ColorSetting setting;

    private String feedback = "";

    private static final float SV_HEIGHT = 112.0F;

    private ColorHistory history;

    private static final float INSET = 10.0F;

    private float scale;

    private int drag;

    private static final float ALPHA_Y = 150.0F;

    private HsvColor color;

    private static final Identifier HISTORY = Identifier.parse("daamky:textures/menu/clickgui/history.svg");

    private static final float SWATCH_Y = 191.0F;

    private void apply() {
        this.setting.setValue(this.color.argb());
    }

    void render(float scale, int var2, float var3, float var4, float var5) {
        if (this.isOpen()) {
            this.scale = scale;
            Window window = Minecraft.getInstance().getWindow();
            this.x = Math.max(8.0F, Math.min(window.getGuiScaledWidth() / scale - 224.0F - 8.0F, this.x));
            this.y = Math.max(8.0F, Math.min(window.getGuiScaledHeight() / scale - 242.0F - 8.0F, this.y));
            this.progress = Math.min(1.0F, this.progress + var3 * 9.0F);
            this.update(var4, var5);
            GuiRenderer.nextLayer();
            GuiRenderer.rect(this.x * scale, this.y * scale, 224.0F * scale, 242.0F * scale)
                .radius(8.0F * scale)
                .color(this.fade(-98493671))
                .border(scale, this.fade(956301311))
                .shadow(this.fade(1879048192), 12.0F * scale)
                .draw();
            GuiRenderer.pickerSurface(
                (this.x + 10.0F) * scale, 
                (this.y + 10.0F) * scale, 
                204.0F * scale, 
                112.0F * scale, 
                this.color.hue, 
                false, 
                4.0F * scale, 
                this.progress);
            this.marker(this.x + Math.clamp(10.0F + this.color.saturation * 204.0F, 14.0F, 210.0F), this.y + Math.clamp(10.0F + (1.0F - this.color.brightness) * 112.0F, 14.0F, 118.0F), this.color.rgb());
            GuiRenderer.pickerSurface(
                (this.x + 10.0F) * scale, 
                (this.y + 132.0F) * scale, 
                204.0F * scale, 
                6.0F * scale, 
                this.color.hue, 
                true, 
                3.0F * scale, 
                this.progress);
            this.marker(this.x + Math.clamp(10.0F + this.color.hue * 204.0F, 14.0F, 210.0F), this.y + 132.0F + 3.0F, Color.HSBtoRGB(this.color.hue, 1.0F, 1.0F));
            GuiRenderer.pickerAlpha(
                (this.x + 10.0F) * scale, 
                (this.y + 150.0F) * scale, 
                204.0F * scale, 
                6.0F * scale, 
                this.color.rgb(), 
                3.0F * scale, 
                this.progress);
            this.marker(this.x + Math.clamp(10.0F + this.color.opacity * 204.0F, 14.0F, 210.0F), this.y + 150.0F + 3.0F, -4212822);
            GuiRenderer.texture(
                (this.x + 10.0F) * scale, 
                (this.y + 167.0F + 1.0F) * scale, 
                13.0F * scale, 
                13.0F * scale, 
                HISTORY)
                .color(this.fade(-7569028))
                .draw();
            this.text(this.x + 29.0F, this.y + 167.0F, 14.0F, "History", -5858411);
            this.rect(this.x + 88.0F, this.y + 167.0F + 7.0F, 126.0F, 1.0F, 0.0F, -10860480, 0);
            var list = this.swatches();
            for (int index = 0; index < list.size(); index++) {
                float var9 = this.x + 10.0F + index % 9 * 23;
                float var10 = this.y + 191.0F + index / 9 * 23;
                int var11 = (Integer) list.get(index);
                boolean var12 = this.inside(var4, var5, 10 + index % 9 * 23, 191.0F + index / 9 * 23, 18.0F, 18.0F);
                this.rect(var9, var10, 18.0F, 18.0F, 5.0F, -10398387, 0);
                this.rect(
                    var9, 
                    var10, 
                    18.0F, 
                    18.0F, 
                    5.0F, 
                    var11, 
                    var11 == this.setting.getValue() ? -570425345 : (var12 ? -1711276033 : 402653184));
                if (var12 && this.drag == 0) {
                    this.hint(new HsvColor(var11).hex());
                }
            }
            if (this.drag == 3 || this.inside(var4, var5, 8.0F, 144.0F, 208.0F, 18.0F)) {
                this.hint(Math.round(this.color.opacity * 100.0F) + "%");
            }
            if (System.currentTimeMillis() < this.feedbackUntil) {
                this.hint(this.feedback);
            }
        }
    }

    ColorSetting setting() {
        return this.setting;
    }

    private void text(float var1, float var2, float var3, String var4, int var5) {
        GuiRenderer.text(var1 * this.scale, var2 * this.scale, var3 * this.scale, var4)
            .font(Fonts.getFontForText(var4, 500))
            .color(this.fade(var5))
            .draw();
    }

    void key(int var1, int var2) {
        KeyboardHandler keyboardHandler = Minecraft.getInstance().keyboardHandler;
        boolean var4 = (var2 & 192) != 0;
        if (var1 != 41 && var1 != 40) {
            if (var4 && var1 == 6) {
                keyboardHandler.setClipboard(this.color.hex());
                this.feedback = "Copied";
                this.feedbackUntil = System.currentTimeMillis() + 1200L;
            }
            if (var4 && var1 == 25) {
                Integer var5 = HsvColor.parse(keyboardHandler.getClipboard());
                if (var5 != null) {
                    this.color.set(var5);
                    this.apply();
                    this.remember();
                    this.feedback = this.color.hex();
                } else {
                    this.feedback = "Invalid HEX";
                }
                this.feedbackUntil = System.currentTimeMillis() + 1600L;
            }
            if (var1 == 76) {
                this.color.set(this.setting.getDefaultValue());
                this.apply();
                this.remember();
            }
        } else {
            this.close();
        }
    }

    void open(ColorSetting setting, float var2, float var3, float var4, float var5) {
        if (this.history == null) {
            this.history = new ColorHistory(MenuConfig.getArray("pickerRecentColors"));
        }
        this.setting = setting;
        this.initial = setting.getValue();
        this.color = new HsvColor(this.initial);
        this.x = Math.max(8.0F, Math.min(var4 - 224.0F - 8.0F, var2));
        this.y = Math.max(8.0F, Math.min(var5 - 242.0F - 8.0F, var3));
        this.progress = 0.0F;
        this.drag = 0;
        this.feedbackUntil = 0L;
    }

    private boolean inside(float var1, float var2, float var3, float var4, float var5, float var6) {
        return var1 >= this.x + var3 && var1 < this.x + var3 + var5 && var2 >= this.y + var4 && var2 < this.y + var4 + var6;
    }

    private List<Integer> swatches() {
        ArrayList<Integer> list = new ArrayList<>(this.history.colors());
        for (int var5 : PRESETS) {
            if (list.size() < 16 && !list.contains(var5)) {
                list.add(var5);
            }
        }
        return list;
    }

    private int fade(int var1) {
        return var1 & 16777215 | Math.round((var1 >>> 24) * this.progress) << 24;
    }

    private void rect(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
        GuiRenderer.rect(var1 * this.scale, var2 * this.scale, var3 * this.scale, var4 * this.scale)
            .radius(var5 * this.scale)
            .color(this.fade(var6))
            .border(this.scale, this.fade(var7))
            .draw();
    }

    private void update(float var1, float var2) {
        if (this.drag == 1) {
            this.color.saturation = HsvColor.clamp((var1 - this.x - 10.0F) / 204.0F);
            this.color.brightness = 1.0F - HsvColor.clamp((var2 - this.y - 10.0F) / 112.0F);
        }
        if (this.drag == 2) {
            this.color.hue = HsvColor.clamp((var1 - this.x - 10.0F) / 204.0F);
        }
        if (this.drag == 3) {
            this.color.opacity = HsvColor.clamp((var1 - this.x - 10.0F) / 204.0F);
        }
        if (this.drag != 0) {
            this.apply();
        }
    }

    private void marker(float var1, float var2, int secondaryColor) {
        GuiRenderer.nextLayer();
        GuiRenderer.pickerMarker(var1 * this.scale, var2 * this.scale, 12.0F * this.scale, secondaryColor, this.progress);
    }

    void character(int var1) {
    }

    void close() {
        if (this.setting != null && this.setting.getValue() != this.initial) {
            this.remember();
        }
        this.setting = null;
        this.drag = 0;
    }

    void mouse(int var1, int var2, float var3, float var4) {
        if (var2 == 0) {
            if (var1 == 1) {
                this.update(var3, var4);
                if (this.drag != 0) {
                    this.remember();
                }
                this.drag = 0;
            }
        } else if (var2 == 1) {
            if (!this.inside(var3, var4, 0.0F, 0.0F, 224.0F, 242.0F)) {
                this.close();
            } else if (var1 == 3) {
                this.color.set(this.initial);
                this.apply();
                this.remember();
            } else if (var1 == 1) {
                var list = this.swatches();
                for (int index = 0; index < list.size(); index++) {
                    if (this.inside(var3, var4, 10 + index % 9 * 23, 191.0F + index / 9 * 23, 18.0F, 18.0F)) {
                        this.color.set((Integer) list.get(index));
                        this.apply();
                        this.remember();
                        return;
                    }
                }
                if (this.inside(var3, var4, 10.0F, 10.0F, 204.0F, 112.0F)) {
                    this.drag = 1;
                } else if (this.inside(var3, var4, 7.0F, 126.0F, 210.0F, 18.0F)) {
                    this.drag = 2;
                } else if (this.inside(var3, var4, 7.0F, 144.0F, 210.0F, 18.0F)) {
                    this.drag = 3;
                }
                this.update(var3, var4);
            }
        }
    }

    private void remember() {
        if (this.history.remember(this.setting.getValue())) {
            MenuConfig.save(json -> json.add("pickerRecentColors", this.history.save()));
        }
    }

    boolean isOpen() {
        return this.setting != null;
    }

    private void hint(String var1) {
        float var2 = Fonts.getFontForText(var1, 500).measureWidth(var1, 11.0F) + 8.0F;
        this.rect(this.x + 224.0F - 10.0F - var2, this.y + 167.0F, var2, 14.0F, 3.0F, -14607591, 0);
        this.text(this.x + 224.0F - 6.0F - var2, this.y + 167.0F + 2.0F, 11.0F, var1, -2239798);
    }
}
