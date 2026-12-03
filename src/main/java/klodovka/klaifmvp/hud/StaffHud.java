package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.hud.StaffEntries.Team;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.StaffCheckerRWModule;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.GlowIconRenderer;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.PlayerHeadRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiAnimation;
import klodovka.klaifmvp.staff.SocialPlayerSnapshot;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;

public final class StaffHud {

    private long lastScan;

    private boolean initialized;

    private float animatedWidth;

    private long previousFrame;

    private float x;

    private boolean dragging;

    private float dragOffsetY;

    private static final int ONLINE = Colors.rgb(106, 226, 72);

    private static final float MIN_WIDTH = 228.0F;

    private float dragOffsetX;

    private float height;

    private List<Row> roster;

    private ClientLevel currentLevel;

    private float panelVisibility;

    private final Map<String, AnimatedRow> animatedRows = new LinkedHashMap<>();

    private final StaffPresenceDelta arrivals;

    private float width;

    private static final int VANISH = Colors.rgb(255, 86, 86);

    private float y;

    private List<Row> collectRows(Minecraft client) {
        ClientPacketListener connection = client.getConnection();
        if (connection == null) {
            return List.of();
        } else {
            StaffCheckerRWModule enabled = ModuleManager.INSTANCE.getEnabled(StaffCheckerRWModule.class);
            if (enabled != null) {
                LinkedHashMap map = new LinkedHashMap();
                for (klodovka.klaifmvp.staff.StaffListTracker.Entry entry : enabled.entries()) {
                    this.putRow(client, map, entry.name(), entry.rank(), entry.statusLabel());
                }
                return List.copyOf(map.values());
            } else {
                ArrayList<klodovka.klaifmvp.hud.StaffEntries.Player> players = new ArrayList();
                for (PlayerInfo playerInfo : connection.getListedOnlinePlayers()) {
                    PlayerTeam team = playerInfo.getTeam();
                    String name = playerInfo.getProfile().name();
                    String var9 = playerInfo.getTabListDisplayName() == null ? "" : playerInfo.getTabListDisplayName()
                        .getString()
                        .replace(name, "");
                    String role = StaffEntries.roleFor(name, team == null ? "" : team.getPlayerPrefix()
                        .getString(), team == null ? "" : team.getPlayerSuffix()
                        .getString(), var9);
                    players.add(new klodovka.klaifmvp.hud.StaffEntries.Player(name, role));
                }
                ArrayList<Team> teams = new ArrayList();
                for (PlayerTeam playerTeam : client.level.getScoreboard().getPlayerTeams()) {
                    teams.add(new Team(StaffEntries.role(playerTeam.getPlayerPrefix()
                        .getString(), playerTeam.getPlayerSuffix()
                        .getString()), playerTeam.getPlayers()));
                }
                LinkedHashMap map2 = new LinkedHashMap();
                for (klodovka.klaifmvp.hud.StaffEntries.Entry entry2 : StaffEntries.collect(players, teams, client.player.getGameProfile()
                    .name())) {
                    this.putRow(client, map2, entry2.name(), entry2.role(), entry2.vanished() ? "Team" : "Online");
                }
                HashSet<UUID> uUIDs = new HashSet();
                HashSet<String> set = new HashSet();
                for (PlayerInfo playerInfo2 : connection.getListedOnlinePlayers()) {
                    uUIDs.add(playerInfo2.getProfile().id());
                    set.add(playerInfo2.getProfile().name().toLowerCase(Locale.ROOT));
                    if (playerInfo2.getGameMode() == GameType.SPECTATOR && 
                        !StaffEntries.roleFor(playerInfo2.getProfile()
                        .name(), playerInfo2.getTeam() == null ? "" : playerInfo2.getTeam()
                        .getPlayerPrefix()
                        .getString(), playerInfo2.getTeam() == null ? "" : playerInfo2.getTeam()
                        .getPlayerSuffix()
                        .getString())
                        .isEmpty()) {
                        this.putRow(
                            client, 
                            map2, 
                            playerInfo2.getProfile()
                            .name(), 
                            StaffEntries.roleFor(playerInfo2.getProfile()
                            .name(), playerInfo2.getTeam() == null ? "" : playerInfo2.getTeam()
                            .getPlayerPrefix()
                            .getString(), playerInfo2.getTeam() == null ? "" : playerInfo2.getTeam()
                            .getPlayerSuffix()
                            .getString()), 
                            "Spec");
                    }
                }
                for (klodovka.klaifmvp.staff.SocialPlayerSnapshot.Player player : SocialPlayerSnapshot.players()) {
                    if (!uUIDs.contains(player.id()) && 
                        !set.contains(player.name()
                        .toLowerCase(Locale.ROOT)) && 
                        !player.id()
                        .equals(client.player.getUUID())) {
                        String role2 = StaffEntries.roleFor(player.name());
                        for (PlayerTeam playerTeam2 : client.level.getScoreboard().getPlayerTeams()) {
                            if (playerTeam2.getPlayers().stream().anyMatch(var1x -> var1x.equalsIgnoreCase(player.name()))) {
                                role2 = StaffEntries.roleFor(player.name(), playerTeam2.getPlayerPrefix()
                                    .getString(), playerTeam2.getPlayerSuffix()
                                    .getString());
                                break;
                            }
                        }
                        if (!role2.isEmpty()) {
                            this.putRow(client, map2, player.name(), role2, player.group() == null ? "Voice" : "Group");
                        }
                    }
                }
                return map2.values().stream().sorted(Comparator.comparing(Row::name, String.CASE_INSENSITIVE_ORDER)).toList();
            }
        }
    }

    private static void drawStatus(String var0, float var1, float var2, float var3, float var4, float var5) {
        if (!(var5 <= 0.0F)) {
            drawText(var0, var1 + (var3 - textWidth(var0, 11.0F)) * 0.5F * var4, var2 + 8.0F * var4, 11.0F * var4, -1, var5);
        }
    }

    private static float textWidth(String var0, float var1) {
        return font(var0).measureWidth(var0, var1, var1 * FontWeight.MEDIUM.letterSpacingEm());
    }

    public StaffHud() {
        this.roster = List.of();
        this.arrivals = new StaffPresenceDelta();
        this.animatedWidth = 228.0F;
    }

    public void dragTo(Minecraft client, float var2, float var3) {
        if (this.dragging) {
            this.x = var2 - this.dragOffsetX;
            this.y = var3 - this.dragOffsetY;
            this.clamp(client);
        }
    }

    public void render(Minecraft client, float height, boolean var3) {
        if (client.player != null && client.level != null) {
            if (this.currentLevel != client.level) {
                this.clearAnimation();
                this.currentLevel = client.level;
            }
            long previousFrame = System.nanoTime();
            float var6 = this.previousFrame == 0L ? 0.016666668F : Math.min(0.1F, (float) (previousFrame - this.previousFrame) / 1.0E9F);
            this.previousFrame = previousFrame;
            if (var3 && (this.lastScan == 0L || previousFrame - this.lastScan >= 200000000L)) {
                this.roster = this.collectRows(client);
                for (String var8 : this.arrivals.update(this.roster.stream().map(Row::name).toList())) {
                    NotificationsHud.staffArrived(var8);
                }
                this.lastScan = previousFrame;
            }
            if (!var3) {
                this.arrivals.reset();
            }
            List<Row> rows = var3 ? this.roster : List.of();
            for (AnimatedRow animatedRow : this.animatedRows.values()) {
                animatedRow.present = false;
            }
            for (Row row : rows) {
                AnimatedRow animatedRow2 = this.animatedRows.computeIfAbsent(row.key(), var1x -> new AnimatedRow(row));
                animatedRow2.row = row;
                animatedRow2.present = true;
            }
            var iterator = this.animatedRows.values().iterator();
            while (iterator.hasNext()) {
                AnimatedRow animatedRow3 = (AnimatedRow) iterator.next();
                animatedRow3.visibility = ClickGuiAnimation.approach(animatedRow3.visibility, animatedRow3.present ? 1.0F : 0.0F, var6, 16.0F);
                animatedRow3.vanish = ClickGuiAnimation.approach(animatedRow3.vanish, animatedRow3.row.vanished() ? 1.0F : 0.0F, var6, 14.0F);
                if (!animatedRow3.present && animatedRow3.visibility == 0.0F) {
                    iterator.remove();
                }
            }
            boolean var35 = var3 && client.gui.screen() instanceof ChatScreen;
            boolean var38 = !rows.isEmpty() || var35;
            this.panelVisibility = ClickGuiAnimation.approach(this.panelVisibility, var38 ? 1.0F : 0.0F, var6, 14.0F);
            if (this.animatedRows.isEmpty() && this.panelVisibility == 0.0F) {
                this.width = this.height = 0.0F;
                this.animatedWidth = 228.0F;
            } else {
                float var39 = 228.0F;
                float var11 = 0.0F;
                for (AnimatedRow animatedRow4 : this.animatedRows.values()) {
                    Row row2 = animatedRow4.row;
                    var39 = Math.max(var39, 35.0F + textWidth(row2.name(), 14.0F) + 3.0F + textWidth(row2.role(), 14.0F) + 12.0F + statusWidth(row2) + 10.0F);
                    var11 += animatedRow4.visibility;
                }
                this.animatedWidth = ClickGuiAnimation.approach(this.animatedWidth, var39, var6, 18.0F);
                this.width = this.animatedWidth * height;
                float var40 = var11 <= 0.001F ? 44.0F : 54.0F + Math.max(0.0F, var11 - 1.0F) * 24.0F + 16.0F + 11.0F;
                this.height = var40 * height;
                this.initialize(client, height);
                this.clamp(client);
                HudBoundsRegistry.add("StaffList", this.x, this.y, this.width, this.height);
                float y = this.y + 5.0F * (1.0F - this.panelVisibility) * height;
                GuiRenderer.rect(this.x, y, this.width, this.height)
                    .radius(15.0F * height)
                    .color(Colors.multiplyAlpha(HUDModule.panelColor(), this.panelVisibility))
                    .blur(33.0F * height, this.panelVisibility)
                    .blurTintScale(1.0F)
                    .draw();
                GlowIconRenderer.drawFont(
                    IconFonts.FILLED_FONT, 
                    "J", 
                    this.x + 15.0F * height, 
                    y + 16.5F * height, 
                    11.0F, 
                    12.5F, 
                    height, 
                    15.0F, 
                    Colors.multiplyAlpha(AccentColors.getAccent(), this.panelVisibility));
                drawText("Staffs", this.x + 35.0F * height, y + 23.0F * height, 15.0F * height, -1, this.panelVisibility);
                GuiRenderer.rect(this.x, y + 43.0F * height, this.width, height)
                    .color(Colors.multiplyAlpha(100663295, this.panelVisibility))
                    .draw();
                GuiRenderer.pushScissor(this.x, y + 44.0F * height, this.width, Math.max(0.0F, this.height - 49.0F * height));
                try {
                    float var42 = 54.0F;
                    for (AnimatedRow animatedRow5 : this.animatedRows.values()) {
                        Row row3 = animatedRow5.row;
                        float var18 = this.panelVisibility * animatedRow5.visibility;
                        float y2 = y + (var42 + 6.0F * (1.0F - animatedRow5.visibility)) * height;
                        PlayerHeadRenderer.draw(
                            this.x + 13.0F * height, 
                            y2, 
                            16.0F * height, 
                            row3.skin(), 
                            4.0F * height, 
                            Colors.multiplyAlpha(-1, var18));
                        float x = this.x + 35.0F * height;
                        float var21 = statusWidth(row3);
                        float x2 = this.x + this.width - (var21 + 10.0F) * height;
                        GuiRenderer.pushScissor(x, y2 - height, Math.max(0.0F, x2 - x - 8.0F * height), 19.0F * height);
                        try {
                            drawText(row3.name(), x, y2 + 8.0F * height, 14.0F * height, -1, var18);
                            drawText(
                                row3.role(), 
                                x + (textWidth(row3.name(), 14.0F) + 3.0F) * height, 
                                y2 + 8.0F * height, 
                                14.0F * height, 
                                1090519039, 
                                var18);
                        } finally {
                            GuiRenderer.popScissor();
                        }
                        int var23 = row3.status().equals("Spec") ? VANISH : Colors.rgb(235, 174, 67);
                        GuiRenderer.rect(x2, y2, var21 * height, 16.0F * height)
                            .radius(4.0F * height)
                            .color(Colors.multiplyAlpha(Colors.lerp(ONLINE, var23, animatedRow5.vanish), var18))
                            .draw();
                        drawStatus(
                            row3.vanished() ? "Online" : row3.status(), 
                            x2, 
                            y2 - 2.0F * animatedRow5.vanish * height, 
                            var21, 
                            height, 
                            var18 * (1.0F - animatedRow5.vanish));
                        drawStatus(
                            row3.status(), 
                            x2, 
                            y2 + 2.0F * (1.0F - animatedRow5.vanish) * height, 
                            var21, 
                            height, 
                            var18 * animatedRow5.vanish);
                        var42 += 24.0F * animatedRow5.visibility;
                    }
                } finally {
                    GuiRenderer.popScissor();
                }
            }
        } else {
            this.clearAnimation();
        }
    }

    private static float statusWidth(Row row) {
        return Math.max(42.0F, textWidth(row.status(), 11.0F) + 10.0F);
    }

    private void initialize(Minecraft client, float var2) {
        if (!this.initialized) {
            this.initialized = true;
            float var3 = Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var4 = Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height);
            this.x = MenuConfig.getFloat("hud.staffs.x", 20.0F * var2 / Math.max(1.0F, var3)) * var3;
            this.y = MenuConfig.getFloat("hud.staffs.y", 370.0F * var2 / Math.max(1.0F, var4)) * var4;
        }
    }

    private static SdfFont font(String var0) {
        return var0.codePoints().anyMatch(var0x -> var0x >= 1024 && var0x <= 1279) ? Fonts.googleSans(500) : Fonts.sfPro(500);
    }

    public void stopDrag(Minecraft client) {
        if (this.dragging) {
            this.dragging = false;
            float var2 = Math.max(1.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(1.0F, client.getWindow().getGuiScaledHeight() - this.height);
            MenuConfig.save(json -> {
                json.addProperty("hud.staffs.x", InterpolationMath.clamp01(this.x / var2));
                json.addProperty("hud.staffs.y", InterpolationMath.clamp01(this.y / var3));
            });
        }
    }

    private static void drawText(String var0, float x, float var2, float size, int var4, float var5) {
        SdfFont sdfFont = font(var0);
        GuiRenderer.text(x, sdfFont.centeredTextY(var2, size), size, var0)
            .font(sdfFont)
            .style(FontWeight.MEDIUM)
            .color(Colors.multiplyAlpha(var4, var5))
            .draw();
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

    public void resetPosition() {
        this.dragging = false;
        this.initialized = false;
    }

    private void putRow(Minecraft client, Map<String, Row> map, String name, String role, String status) {
        if (!name.equalsIgnoreCase(client.player.getGameProfile().name())) {
            String key = name.toLowerCase(Locale.ROOT);
            PlayerInfo playerInfoIgnoreCase = client.getConnection().getPlayerInfoIgnoreCase(name);
            AnimatedRow animatedRow = this.animatedRows.get(key);
            Identifier identifier = playerInfoIgnoreCase != null ? playerInfoIgnoreCase.getSkin()
                .body()
                .texturePath() : (animatedRow != null ? animatedRow.row.skin() : DefaultPlayerSkin.getDefaultTexture());
            boolean vanished = status.equals("Spec") || 
                status.equals("Vanish") || 
                status.startsWith("Chat ") || 
                status.equals("Voice") || 
                status.equals("Group") || 
                status.equals("Team");
            map.put(key, new Row(key, name, role, vanished, status, identifier));
        }
    }

    public void clearAnimation() {
        this.arrivals.reset();
        this.animatedRows.clear();
        this.roster = List.of();
        this.currentLevel = null;
        this.previousFrame = this.lastScan = 0L;
        this.panelVisibility = this.width = this.height = 0.0F;
        this.animatedWidth = 228.0F;
        this.dragging = false;
    }

    private void clamp(Minecraft client) {
        this.x = InterpolationMath.clamp(this.x, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width));
        this.y = InterpolationMath.clamp(this.y, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height));
    }

    static final class AnimatedRow {

        private float vanish;

        private Row row;

        private boolean present;

        private float visibility;

        private AnimatedRow(Row row) {
            this.row = row;
            this.vanish = row.vanished() ? 1.0F : 0.0F;
        }
    }

    record Row(String key, String name, String role, boolean vanished, String status, Identifier skin) {
    }
}
