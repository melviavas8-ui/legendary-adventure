package klodovka.klaifmvp.command.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandActions;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.render.HudBounds;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenBounds;
import klodovka.klaifmvp.render.WorldProjection.ScreenPoint;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class WaypointCommand extends Command implements MinecraftAccess {

    private final List<Waypoint> waypoints = new ArrayList<>();

    private static final float SCALE = 0.348F;

    private static final String CONFIG_KEY = "way.points";

    private static final int PANEL_COLOR = -651417817;

    private static final int ICON_BACKGROUND = 184549375;

    private static final int MUTED_TEXT = 1090519039;

    private int add(CommandContext<Object> commandContext) {
        String name = StringArgumentType.getString(commandContext, "name").trim();
        double x = DoubleArgumentType.getDouble(commandContext, "x");
        double y = DoubleArgumentType.getDouble(commandContext, "y");
        double z = DoubleArgumentType.getDouble(commandContext, "z");
        return this.addWaypoint(name, x, y, z);
    }

    private void load() {
        JsonArray array = MenuConfig.getArray("way.points");
        if (array != null) {
            for (JsonElement element : array) {
                if (element.isJsonObject()) {
                    JsonObject asJsonObject = element.getAsJsonObject();
                    try {
                        String asString = asJsonObject.get("server").getAsString();
                        String asString2 = asJsonObject.get("name").getAsString();
                        double asDouble = asJsonObject.get("x").getAsDouble();
                        double asDouble2 = asJsonObject.get("y").getAsDouble();
                        double asDouble3 = asJsonObject.get("z").getAsDouble();
                        if (!asString2.isBlank() && 
                            asString2.length() <= 40 && 
                            Double.isFinite(asDouble) && 
                            Double.isFinite(asDouble2) && 
                            Double.isFinite(asDouble3)) {
                            this.waypoints.add(new Waypoint(asString, asString2, asDouble, asDouble2, asDouble3));
                        }
                    } catch (RuntimeException failure) {
                    }
                }
            }
        }
    }

    private static void addRegion(List<ScreenBounds> screenBoundsList, float minX, float minY, float maxX, float maxY) {
        if (maxX > minX && maxY > minY) {
            screenBoundsList.add(new ScreenBounds(minX, minY, maxX, maxY));
        }
    }

    private void save() {
        JsonArray array = new JsonArray();
        for (Waypoint waypoint : this.waypoints) {
            JsonObject json = new JsonObject();
            json.addProperty("server", waypoint.server());
            json.addProperty("name", waypoint.name());
            json.addProperty("x", waypoint.x());
            json.addProperty("y", waypoint.y());
            json.addProperty("z", waypoint.z());
            array.add(json);
        }
        MenuConfig.save(json2 -> json2.add("way.points", array));
    }

    private int list() {
        String var1 = this.serverKey();
        List<Waypoint> waypoints = this.waypoints.stream().filter(waypoint -> waypoint.server().equals(var1)).toList();
        if (waypoints.isEmpty()) {
            ChatMessages.addText(ChatMessages.gray("Список меток пуст."));
            return 1;
        } else {
            ChatMessages.addText(ChatMessages.gray("Список меток:"));
            for (Waypoint waypoint2 : waypoints) {
                String var5 = CommandManager.INSTANCE.getPrefix() + "way remove " + waypoint2.name();
                MutableComponent text = Component.literal(" [Удалить]")
                    .withStyle(Style.EMPTY.withColor(16733525)
                    .withClickEvent(CommandActions.forCommand(var5))
                    .withHoverEvent(new ShowText(Component.literal("Удалить " + waypoint2.name()))));
                String var7 = String.format(Locale.ROOT, " (%.1f, %.1f, %.1f)", waypoint2.x(), waypoint2.y(), waypoint2.z());
                ChatMessages.addText(Component.empty()
                    .append(ChatMessages.white(waypoint2.name()))
                    .append(ChatMessages.gray(var7))
                    .append(text));
            }
            ChatMessages.addText(ChatMessages.gray("Всего: " + waypoints.size()));
            return 1;
        }
    }

    private int clear() {
        String var1 = this.serverKey();
        int var2 = (int) this.waypoints.stream().filter(waypoint -> waypoint.server().equals(var1)).count();
        this.waypoints.removeIf(waypoint2 -> waypoint2.server().equals(var1));
        this.save();
        ChatMessages.addText(ChatMessages.gray("Удалено меток: " + var2));
        return 1;
    }

    public WaypointCommand() {
        super("way", "World waypoint markers");
        this.load();
    }

    private void drawMarker(Waypoint waypoint, ScreenPoint screenPoint) {
        float width = 72.035995F;
        float height = 28.188F;
        float x = screenPoint.x() - width / 2.0F;
        float y = screenPoint.y() - height - 3.48F;
        float var7 = 5.22F;
        GuiRenderer.rect(x + 23.664F, y + height - 1.0F, 24.708F, 3.48F).color(-651417817).radius(var7).blur(11.483999F).draw();
        GuiRenderer.rect(x, y, width, height).color(-651417817).radius(var7).blur(11.483999F).draw();
        GuiRenderer.rect(x + 3.48F, y + 3.48F, 21.576F, 21.576F).color(184549375).radius(var7).draw();
        float x2 = x + 14.268F;
        float var9 = y + 14.268F;
        GuiRenderer.rect(x2 - 3.48F, var9 - 3.48F, 6.96F, 6.96F).color(1090519039).radius(3.48F).draw();
        GuiRenderer.text(x2, var9 - 4.1759996F, 8.351999F, "!")
            .style(FontWeight.MEDIUM)
            .align(TextAlignment.CENTER)
            .color(-651417817)
            .draw();
        float x3 = x + 28.536F;
        GuiRenderer.text(x3, y + 7.3079996F, 5.568F, this.visibleName(waypoint.name())).style(FontWeight.MEDIUM).color(-1).draw();
        long var11 = Math.round(Math.hypot(waypoint.x() - mc.player.getX(), waypoint.z() - mc.player.getZ()));
        GuiRenderer.text(x3, y + 14.268F, 5.568F, var11 + "m").style(FontWeight.MEDIUM).color(1090519039).draw();
    }

    private int remove(CommandContext<Object> commandContext) {
        String var2 = StringArgumentType.getString(commandContext, "name").trim();
        String var3 = this.serverKey();
        boolean var4 = this.waypoints.removeIf(waypoint -> waypoint.server().equals(var3) && waypoint.name().equalsIgnoreCase(var2));
        if (!var4) {
            ChatMessages.addText(ChatMessages.gray("Метка не найдена: " + var2));
            return 0;
        } else {
            this.save();
            ChatMessages.addText(ChatMessages.gray("Метка удалена: " + var2));
            return 1;
        }
    }

    private int addWaypoint(String name, double x, double y, double z) {
        if (name.isEmpty() || name.length() > 40 || name.chars().anyMatch(Character::isISOControl)) {
            ChatMessages.addText(ChatMessages.red("Название метки: от 1 до 40 символов без переносов строк."));
            return 0;
        } else if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
            String server = this.serverKey();
            this.waypoints.removeIf(waypoint -> waypoint.server().equals(server) && waypoint.name().equalsIgnoreCase(name));
            this.waypoints.add(new Waypoint(server, name, x, y, z));
            this.save();
            ChatMessages.addText(Component.empty()
                .append(ChatMessages.gray("Метка "))
                .append(ChatMessages.white(name))
                .append(ChatMessages.gray(" добавлена.")));
            return 1;
        } else {
            ChatMessages.addText(ChatMessages.red("Координаты должны быть конечными числами."));
            return 0;
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "way add <название> | add <x> <y> <z> <название> | remove <название> | clear | list");
            return 0;
        });
        LiteralArgumentBuilder literalArgumentBuilder2 = LiteralArgumentBuilder.literal("add");
        literalArgumentBuilder2.then(RequiredArgumentBuilder.argument("x", DoubleArgumentType.doubleArg())
            .then(RequiredArgumentBuilder.argument("y", DoubleArgumentType.doubleArg())
            .then(RequiredArgumentBuilder.argument("z", DoubleArgumentType.doubleArg())
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.greedyString())
            .executes(this::add)))));
        literalArgumentBuilder2.then(RequiredArgumentBuilder.argument("name", StringArgumentType.greedyString()).executes(this::addHere));
        literalArgumentBuilder.then(literalArgumentBuilder2);
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("remove")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.greedyString())
            .suggests(this::suggestNames)
            .executes(this::remove)));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("clear").executes(commandContext2 -> this.clear()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("list").executes(commandContext3 -> this.list()));
    }

    private String visibleName(String var1) {
        float var2 = 40.02F;
        float var3 = 5.568F;
        SdfFont fontForText = Fonts.getFontForText(var1, 500);
        if (fontForText.measureWidth(var1, var3) <= var2) {
            return var1;
        } else {
            int var5 = var1.length();
            while (var5 > 1 && fontForText.measureWidth(var1.substring(0, var5) + "…", var3) > var2) {
                var5--;
            }
            return var1.substring(0, var5) + "…";
        }
    }

    private int addHere(CommandContext<Object> commandContext) {
        if (mc.player != null && mc.level != null) {
            String name = StringArgumentType.getString(commandContext, "name").trim();
            Vec3 vector = mc.player.position();
            return this.addWaypoint(name, vector.x, vector.y, vector.z);
        } else {
            ChatMessages.addText(ChatMessages.red("Нужно быть в мире, чтобы поставить метку на текущем месте."));
            return 0;
        }
    }

    private String serverKey() {
        return mc.getCurrentServer() != null && 
            mc.getCurrentServer().ip != null ? mc.getCurrentServer().ip.toLowerCase(Locale.ROOT) : "singleplayer";
    }

    private static double distanceSquared(double var0, double var2, double var4, double var6, double var8, double var10) {
        double var12 = var0 - var6;
        double var14 = var2 - var8;
        double var16 = var4 - var10;
        return var12 * var12 + var14 * var14 + var16 * var16;
    }

    private static List<ScreenBounds> subtract(List<ScreenBounds> screenBoundsList, ScreenBounds screenBounds) {
        if (screenBounds != null && !screenBoundsList.isEmpty()) {
            ArrayList<ScreenBounds> screenBoundsList2 = new ArrayList();
            for (ScreenBounds screenBounds2 : screenBoundsList) {
                if (!intersects(screenBounds2.minX(), screenBounds2.minY(), screenBounds2.maxX(), screenBounds2.maxY(), screenBounds)) {
                    screenBoundsList2.add(screenBounds2);
                } else {
                    float maxX = Math.max(screenBounds2.minX(), screenBounds.minX());
                    float maxY = Math.max(screenBounds2.minY(), screenBounds.minY());
                    float minX = Math.min(screenBounds2.maxX(), screenBounds.maxX());
                    float minY = Math.min(screenBounds2.maxY(), screenBounds.maxY());
                    addRegion(screenBoundsList2, screenBounds2.minX(), screenBounds2.minY(), screenBounds2.maxX(), maxY);
                    addRegion(screenBoundsList2, screenBounds2.minX(), minY, screenBounds2.maxX(), screenBounds2.maxY());
                    addRegion(screenBoundsList2, screenBounds2.minX(), maxY, maxX, minY);
                    addRegion(screenBoundsList2, minX, maxY, screenBounds2.maxX(), minY);
                }
            }
            return screenBoundsList2;
        } else {
            return screenBoundsList;
        }
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (mc.player != null && mc.level != null) {
            String var2 = this.serverKey();
            for (Waypoint waypoint : this.waypoints) {
                if (waypoint.server().equals(var2)) {
                    ScreenPoint screenPoint = WorldProjection.projectToScreen(mc, new Vec3(waypoint.x(), waypoint.y(), waypoint.z()));
                    if (screenPoint != null) {
                        for (ScreenBounds screenBounds : this.visibleMarkerRegions(waypoint, screenPoint)) {
                            GuiRenderer.pushScissor(screenBounds.minX(), screenBounds.minY(), screenBounds.width(), screenBounds.height());
                            try {
                                this.drawMarker(waypoint, screenPoint);
                            } finally {
                                GuiRenderer.popScissor();
                            }
                        }
                    }
                }
            }
        }
    }

    private CompletableFuture<Suggestions> suggestNames(CommandContext<Object> commandContext, SuggestionsBuilder suggestionsBuilder) {
        String var3 = suggestionsBuilder.getRemaining().toLowerCase(Locale.ROOT);
        String var4 = this.serverKey();
        for (Waypoint waypoint : this.waypoints) {
            if (waypoint.server().equals(var4) && waypoint.name().toLowerCase(Locale.ROOT).startsWith(var3)) {
                suggestionsBuilder.suggest(waypoint.name());
            }
        }
        return suggestionsBuilder.buildFuture();
    }

    private static boolean intersects(float var0, float var1, float var2, float var3, ScreenBounds screenBounds) {
        return screenBounds != null && 
            var0 < screenBounds.maxX() && 
            var2 > screenBounds.minX() && 
            var1 < screenBounds.maxY() && 
            var3 > screenBounds.minY();
    }

    private List<ScreenBounds> visibleMarkerRegions(Waypoint waypoint, ScreenPoint screenPoint) {
        float var3 = 72.035995F;
        float var4 = 31.668F;
        float var5 = 4.1759996F;
        float minX = screenPoint.x() - var3 / 2.0F - var5;
        float minY = screenPoint.y() - var4 - var5;
        float maxX = minX + var3 + 2.0F * var5;
        float maxY = minY + var4 + 2.0F * var5;
        ArrayList list = new ArrayList();
        list.add(new ScreenBounds(minX, minY, maxX, maxY));
        List<ScreenBounds> screenBoundsList = subtract(list, HudBounds.scoreboard());
        CameraRenderState cameraRenderState = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        double var12 = cameraRenderState.pos.x();
        double var14 = cameraRenderState.pos.y();
        double var16 = cameraRenderState.pos.z();
        double var18 = distanceSquared(var12, var14, var16, waypoint.x(), waypoint.y(), waypoint.z());
        for (AbstractClientPlayer player : mc.level.players()) {
            if (player != mc.player && !player.isSpectator() && !player.isInvisible()) {
                AABB boundingBox = player.getBoundingBox();
                if (!(distanceSquared(
                    var12, 
                    var14, 
                    var16, 
                    (boundingBox.minX + boundingBox.maxX) * 0.5, 
                    (boundingBox.minY + boundingBox.maxY) * 0.5, 
                    (boundingBox.minZ + boundingBox.maxZ) * 0.5) >= var18)) {
                    ScreenBounds screenBounds = WorldProjection.projectBoxBounds(
                        mc, 
                        boundingBox.minX, 
                        boundingBox.minY, 
                        boundingBox.minZ, 
                        boundingBox.maxX, 
                        boundingBox.maxY, 
                        boundingBox.maxZ);
                    if (intersects(minX, minY, maxX, maxY, screenBounds)) {
                        screenBoundsList = subtract(screenBoundsList, screenBounds);
                        if (screenBoundsList.isEmpty()) {
                            break;
                        }
                    }
                }
            }
        }
        return screenBoundsList;
    }

    record Waypoint(String server, String name, double x, double y, double z) {
    }
}
