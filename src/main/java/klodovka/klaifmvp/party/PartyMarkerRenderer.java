package klodovka.klaifmvp.party;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenPoint;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class PartyMarkerRenderer implements MinecraftAccess {

    public static final PartyMarkerRenderer INSTANCE = new PartyMarkerRenderer();

    private static final Identifier PARTY_WAYPOINT = Identifier.fromNamespaceAndPath("daamky", "textures/hud/party-waypoint.png");

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        Minecraft client = event.getClient();
        if (client != null && client.player != null && client.level != null && !PartyClient.getMarkers().isEmpty()) {
            for (PartyMember partyMember : PartyClient.getMarkers()) {
                Player worldPlayer = findWorldPlayer(client, partyMember.username());
                double var6 = worldPlayer == null ? partyMember.x() : worldPlayer.getX();
                double var8 = worldPlayer == null ? partyMember.y() + 5.0 : worldPlayer.getY() + 5.0;
                double var10 = worldPlayer == null ? partyMember.z() : worldPlayer.getZ();
                Vec3 vector = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.pos;
                Vec3 vector2 = new Vec3(var6, var8, var10).subtract(vector);
                double var14 = vector2.length();
                if (!(var14 < 0.001)) {
                    ScreenPoint screenPoint = WorldProjection.projectToScreen(client, vector.add(vector2.normalize()
                        .scale(Math.min(var14, 64.0))));
                    if (screenPoint != null) {
                        float var17 = (float) Math.hypot(var6 - client.player.getX(), var10 - client.player.getZ());
                        this.drawMarker(screenPoint.x(), screenPoint.y(), partyMember.username(), Math.round(var17), partyMember.health());
                    }
                }
            }
        }
    }

    private static void drawCentered(float var0, float y, String var2) {
        SdfFont fontForText = Fonts.getFontForText(var2, 500);
        float var4 = fontForText.measureWidth(var2, 11.0F);
        GuiRenderer.text(var0 - var4 * 0.5F, y, 11.0F, var2).style(FontWeight.MEDIUM).color(-1).draw();
    }

    private static String shorten(String var0, int var1) {
        if (var0 != null && var0.length() > var1) {
            return var0.substring(0, Math.max(1, var1 - 1)) + "…";
        } else {
            return var0 == null ? "?" : var0;
        }
    }

    private static Player findWorldPlayer(Minecraft client, String var1) {
        if (var1 != null && client.level != null) {
            for (Player player : client.level.players()) {
                if (player.getGameProfile().name().equalsIgnoreCase(var1)) {
                    return player;
                }
            }
            return null;
        } else {
            return null;
        }
    }

    private void drawMarker(float var1, float var2, String var3, long var4, float var6) {
        float width = 24.0F;
        float var8 = var2 - 36.0F;
        GuiRenderer.texture(var1 - width * 0.5F, var8 - width * 0.5F, width, width, PARTY_WAYPOINT).draw();
        String var9 = var4 + "m";
        drawCentered(var1, var8 + width * 0.5F + 3.0F, var9);
        drawCentered(var1, var8 + width * 0.5F + 14.0F, shorten(var3, 24));
    }

    private PartyMarkerRenderer() {
    }
}
