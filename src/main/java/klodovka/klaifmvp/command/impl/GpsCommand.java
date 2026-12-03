package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Locale;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.AccentColors.Colors;
import klodovka.klaifmvp.render.TextureRegistry.Hud;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

public final class GpsCommand extends Command implements MinecraftAccess {

    private Double targetZ;

    private Double targetX;

    private int set(double targetX, double targetZ) {
        if (Double.isFinite(targetX) && Double.isFinite(targetZ)) {
            this.targetX = targetX;
            this.targetZ = targetZ;
            this.persist();
            ChatMessages.addText(Component.empty()
                .append(ChatMessages.gray("GPS: "))
                .append(ChatMessages.white(String.format(Locale.ROOT, "x: %.1f z: %.1f", targetX, targetZ))));
            return 1;
        } else {
            ChatMessages.addText(ChatMessages.red("Координаты GPS должны быть конечными числами."));
            return 0;
        }
    }

    private void persist() {
        Double var1 = this.targetX;
        Double var2 = this.targetZ;
        MenuConfig.save(json -> {
            json.remove("gps.name");
            if (var1 != null && var2 != null) {
                json.addProperty("gps.x", var1);
                json.addProperty("gps.z", var2);
            } else {
                json.remove("gps.x");
                json.remove("gps.z");
            }
        });
    }

    public GpsCommand() {
        super("gps", "Points toward GPS coordinates");
        double targetX = MenuConfig.getDouble("gps.x", Double.NaN);
        double targetZ = MenuConfig.getDouble("gps.z", Double.NaN);
        if (Double.isFinite(targetX) && Double.isFinite(targetZ)) {
            this.targetX = targetX;
            this.targetZ = targetZ;
        }
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (this.targetX != null && this.targetZ != null && mc.player != null && mc.level != null && mc.gameRenderer != null) {
            double var2 = this.targetX - mc.player.getX();
            double var4 = this.targetZ - mc.player.getZ();
            double var6 = Math.toRadians(mc.gameRenderer.mainCamera().yRot());
            double var8 = Math.sin(var6);
            double var10 = Math.cos(var6);
            float var12 = (float) Math.atan2(-(var4 * var10 - var2 * var8), -(var2 * var10 + var4 * var8));
            float var13 = event.getGuiGraphicsExtractor().guiWidth();
            float var14 = event.getGuiGraphicsExtractor().guiHeight();
            float x = var13 * 0.5F;
            float var16 = var14 * 0.41F - Math.min(118.0F, var14 * 0.32F);
            float width = 28.0F;
            Matrix3x2fStack pose = event.getGuiGraphicsExtractor().pose();
            pose.pushMatrix();
            pose.translate(x, var16);
            pose.rotate(var12);
            GuiRenderer.texture(-width * 0.5F, -width * 0.5F, width, width, Hud.ARROW_OUTLINE).color(AccentColors.getAccent()).draw();
            pose.popMatrix();
            long var19 = Math.round(Math.hypot(var2, var4));
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 8.5F;
            float y = sdfFont.centeredTextY(var16 + width * 0.48F, size);
            GuiRenderer.text(x, y, size, var19 + "m")
                .font(sdfFont)
                .atlasOnly()
                .style(FontWeight.MEDIUM)
                .align(TextAlignment.CENTER)
                .color(Colors.TEXT_TEXT)
                .draw();
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "gps <x> <z> | remove");
            return 0;
        });
        literalArgumentBuilder.then(RequiredArgumentBuilder.argument("x", DoubleArgumentType.doubleArg())
            .then(RequiredArgumentBuilder.argument("z", DoubleArgumentType.doubleArg())
            .executes(commandContext2 -> this.set(DoubleArgumentType.getDouble(commandContext2, "x"), DoubleArgumentType.getDouble(commandContext2, "z")))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("remove").executes(commandContext3 -> this.remove()));
    }

    private int remove() {
        this.targetX = null;
        this.targetZ = null;
        this.persist();
        ChatMessages.addText(ChatMessages.gray("GPS отключён."));
        return 1;
    }
}
