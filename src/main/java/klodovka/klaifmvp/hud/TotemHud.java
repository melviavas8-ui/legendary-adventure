package klodovka.klaifmvp.hud;

import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

public final class TotemHud {

    private float width;

    private float dragOffsetX;

    private static final float DEFAULT_Y_FRACTION = 0.9F;

    private static final float ITEM_SIZE = 32.0F;

    private static final float DEFAULT_X_FRACTION = 0.98F;

    private float dragOffsetY;

    private ItemStack icon;

    private float x;

    private boolean initialized;

    private static final float SIZE = 38.0F;

    private float y;

    private float height;

    private boolean dragging;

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
                json.addProperty("hud.totemCount.x", InterpolationMath.clamp01(this.x / var2));
                json.addProperty("hud.totemCount.y", InterpolationMath.clamp01(this.y / var3));
            });
        }
    }

    private static int countTotems(Player player) {
        int var1 = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(Items.TOTEM_OF_UNDYING)) {
                var1 += stack.getCount();
            }
        }
        ItemStack offhandItem = player.getOffhandItem();
        if (offhandItem.is(Items.TOTEM_OF_UNDYING)) {
            var1 += offhandItem.getCount();
        }
        return var1;
    }

    public void dragTo(Minecraft client, float var2, float var3) {
        if (this.dragging) {
            this.x = var2 - this.dragOffsetX;
            this.y = var3 - this.dragOffsetY;
            this.clamp(client);
        }
    }

    private void initialize(Minecraft client) {
        if (!this.initialized) {
            this.initialized = true;
            float var2 = Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height);
            this.x = MenuConfig.getFloat("hud.totemCount.x", 0.98F) * var2;
            this.y = MenuConfig.getFloat("hud.totemCount.y", 0.9F) * var3;
        }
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

    public boolean isDragging() {
        return this.dragging;
    }

    private void clamp(Minecraft client) {
        this.x = InterpolationMath.clamp(this.x, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width));
        this.y = InterpolationMath.clamp(this.y, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height));
    }

    public void render(Minecraft client, float var2) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (client.player != null && guiGraphicsExtractor != null) {
            this.width = this.height = 38.0F * var2;
            this.initialize(client);
            this.clamp(client);
            HudBoundsRegistry.add("Totem Count", this.x, this.y, this.width, this.height);
            if (this.icon == null) {
                this.icon = new ItemStack(Items.TOTEM_OF_UNDYING);
            }
            GuiRenderer.flush();
            float var4 = Math.max(1.0F, (float) client.getWindow().getGuiScale());
            float var5 = Math.round((this.x + 2.0F * var2) * var4) / var4;
            float var6 = Math.round((this.y + 2.0F * var2) * var4) / var4;
            Matrix3x2fStack pose = guiGraphicsExtractor.pose();
            pose.pushMatrix();
            try {
                pose.translate(var5, var6);
                pose.scale(32.0F * var2 / 16.0F);
                guiGraphicsExtractor.item(client.player, this.icon, 0, 0, 0);
            } finally {
                pose.popMatrix();
            }
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 13.0F * var2;
            String var10 = Integer.toString(countTotems(client.player));
            float x = this.x + 36.0F * var2;
            float y = sdfFont.centeredTextY(this.y + 31.0F * var2, size);
            GuiRenderer.text(x + var2, y + var2, size, var10)
                .font(sdfFont)
                .style(FontWeight.MEDIUM)
                .color(Colors.rgba(0, 0, 0, 230))
                .align(TextAlignment.RIGHT)
                .draw();
            GuiRenderer.text(x, y, size, var10).font(sdfFont).style(FontWeight.MEDIUM).color(-1).align(TextAlignment.RIGHT).draw();
        } else {
            this.width = this.height = 0.0F;
        }
    }
}
