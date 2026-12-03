package klodovka.klaifmvp.dance;

import java.util.UUID;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.EntityRenderGeometry;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenPoint;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.voice.ProximityVoice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class SpeakingNameTag {

    private static final Identifier ICON = Identifier.parse("daamky:textures/hud/microphone.svg");

    private SpeakingNameTag() {
    }

    public static void renderAboveVanillaTags(Render2DEvent event) {
        if (!NameTagsModule.shouldHideVanillaTag()) {
            Minecraft client = event.getClient();
            if (client.level != null && client.player != null && client.gui.screen() == null && !ClickGuiManager.isOpen()) {
                float gameTimeDeltaPartialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                for (AbstractClientPlayer player : client.level.players()) {
                    if (isSpeaking(player.getUUID()) && 
                        !player.isInvisibleTo(client.player) && 
                        (player != client.player || 
                        !client.options.getCameraType()
                        .isFirstPerson()) && 
                        !player.isRemoved() && 
                        player.isAlive() && 
                        client.player.hasLineOfSight(player) && 
                        !(client.player.distanceToSqr(player) > 256.0)) {
                        Vec3 vector = WorldProjection.interpolatedPosition(player, gameTimeDeltaPartialTick)
                            .add(0.0, EntityRenderGeometry.height(player) + 0.5, 0.0);
                        ScreenPoint screenPoint = WorldProjection.projectToScreen(client, vector);
                        if (screenPoint != null) {
                            draw(screenPoint.x(), screenPoint.y() - 9.0F, 0.7F);
                        }
                    }
                }
            }
        }
    }

    public static void draw(float var0, float var1, float var2) {
        float width = 24.0F * var2;
        float y = var1 - width - 5.0F * var2;
        GuiRenderer.rect(var0 - width / 2.0F, y, width, width).radius(9.0F * var2).color(-450814935).draw();
        GuiRenderer.texture(var0 - 8.0F * var2, y + 4.0F * var2, 16.0F * var2, 16.0F * var2, ICON).color(AccentColors.getAccent()).draw();
    }

    public static boolean isSpeaking(UUID uUID) {
        return VoicePhrasePlayback.isSpeaking(uUID) || ProximityVoice.isSpeaking(uUID);
    }
}
