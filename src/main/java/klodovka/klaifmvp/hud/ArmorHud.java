package klodovka.klaifmvp.hud;

import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class ArmorHud {

    private static final int SLOT_COLOR = Colors.rgba(255, 255, 255, 10);

    private static final float ITEM_SIZE = 16.0F;

    private static final float TRACK_WIDTH = 4.0F;

    private static final float WIDTH = 49.0F;

    private static final int TRACK_COLOR = Colors.rgba(255, 255, 255, 10);

    private static final float SLOT_RADIUS = 7.0F;

    private static final float PANEL_RADIUS = 15.0F;

    private static final float HEIGHT = 137.0F;

    private float height;

    private static final EquipmentSlot[] SLOTS = new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    private float dragOffsetY;

    private float dragOffsetX;

    private static final float DEFAULT_Y_FRACTION = 0.38F;

    private boolean dragging;

    private static final float SLOT_Y = 8.0F;

    private static final float DEFAULT_X_FRACTION = 0.98F;

    private float y;

    private static final float SLOT_STEP = 31.0F;

    private float x;

    private static final float SLOT_X = 7.0F;

    private float width;

    private static final float TRACK_Y = 3.0F;

    private boolean initialized;

    private static final float TRACK_X = 38.0F;

    private static final float SLOT_SIZE = 28.0F;

    private static final float BLUR = 33.0F;

    private static final float TRACK_HEIGHT = 22.0F;

    private void drawItems(Minecraft client, LocalPlayer player, float var3) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null) {
            GuiRenderer.flush();
            float var5 = 16.0F * var3;
            for (int index = 0; index < SLOTS.length; index++) {
                ItemStack itemBySlot = player.getItemBySlot(SLOTS[index]);
                if (!itemBySlot.isEmpty()) {
                    float var8 = this.x + 13.0F * var3;
                    float var9 = this.y + (8.0F + index * 31.0F + 6.0F) * var3;
                    drawItem(client, guiGraphicsExtractor, player, itemBySlot, var8, var9, var5, index);
                }
            }
        }
    }

    public void stopDrag(Minecraft client) {
        if (this.dragging) {
            this.dragging = false;
            float var2 = Math.max(1.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(1.0F, client.getWindow().getGuiScaledHeight() - this.height);
            MenuConfig.save(json -> {
                json.addProperty("hud.armour.x", InterpolationMath.clamp01(this.x / var2));
                json.addProperty("hud.armour.y", InterpolationMath.clamp01(this.y / var3));
            });
        }
    }

    private static void drawItem(
        Minecraft client, 
        GuiGraphicsExtractor guiGraphicsExtractor, 
        LocalPlayer player, 
        ItemStack stack, 
        float var4, 
        float var5, 
        float var6, 
        int var7) {
        float var8 = Math.max(1.0F, (float) client.getWindow().getGuiScale());
        float var9 = Math.round(var4 * var8) / var8;
        float var10 = Math.round(var5 * var8) / var8;
        Matrix3x2fStack pose = guiGraphicsExtractor.pose();
        pose.pushMatrix();
        pose.translate(var9, var10);
        pose.scale(var6 / 16.0F);
        guiGraphicsExtractor.item(player, stack, 0, 0, var7);
        pose.popMatrix();
    }

    private static float durability(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0F;
        } else {
            return stack.isDamageableItem() && 
                stack.getMaxDamage() > 0 ? InterpolationMath.clamp01((float) (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage()) : 1.0F;
        }
    }

    public void render(Minecraft client, float var2) {
        LocalPlayer player = client.player;
        if (player == null) {
            this.width = this.height = 0.0F;
        } else {
            this.width = 49.0F * var2;
            this.height = 137.0F * var2;
            this.initialize(client);
            this.clamp(client);
            HudBoundsRegistry.add("Armour", this.x, this.y, this.width, this.height);
            GuiRenderer.rect(this.x, this.y, this.width, this.height)
                .color(HUDModule.panelColor())
                .radius(15.0F * var2)
                .blur(33.0F * var2)
                .blurTintScale(1.0F)
                .draw();
            for (int index = 0; index < SLOTS.length; index++) {
                float y = this.y + (8.0F + index * 31.0F) * var2;
                GuiRenderer.rect(this.x + 7.0F * var2, y, 28.0F * var2, 28.0F * var2).color(SLOT_COLOR).radius(7.0F * var2).draw();
                float y2 = y + 3.0F * var2;
                GuiRenderer.rect(this.x + 38.0F * var2, y2, 4.0F * var2, 22.0F * var2).color(TRACK_COLOR).radius(2.0F * var2).draw();
                ItemStack itemBySlot = player.getItemBySlot(SLOTS[index]);
                float var8 = durability(itemBySlot);
                if (var8 > 0.0F) {
                    float height = 22.0F * var8 * var2;
                    GuiRenderer.rect(this.x + 38.0F * var2, y2 + 22.0F * var2 - height, 4.0F * var2, height)
                        .color(AccentColors.getAccent())
                        .radius(Math.min(2.0F * var2, height * 0.5F))
                        .draw();
                }
            }
            this.drawItems(client, player, var2);
        }
    }

    public void resetPosition() {
        this.dragging = false;
        this.initialized = false;
    }

    private void initialize(Minecraft client) {
        if (!this.initialized) {
            this.initialized = true;
            float var2 = Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height);
            this.x = MenuConfig.getFloat("hud.armour.x", 0.98F) * var2;
            this.y = MenuConfig.getFloat("hud.armour.y", 0.38F) * var3;
        }
    }

    public boolean isDragging() {
        return this.dragging;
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

    private void clamp(Minecraft client) {
        this.x = InterpolationMath.clamp(this.x, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width));
        this.y = InterpolationMath.clamp(this.y, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height));
    }

    public void dragTo(Minecraft client, float var2, float var3) {
        if (this.dragging) {
            this.x = var2 - this.dragOffsetX;
            this.y = var3 - this.dragOffsetY;
            this.clamp(client);
        }
    }
}
