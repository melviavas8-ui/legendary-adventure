package klodovka.klaifmvp.automation.navigation;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.event.events.RenderEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.render.WorldProjection;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;

public final class BaritoneOverlay {

    private BaritoneOverlay() {
    }

    public static void render() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null) {
            Matrix4f matrix = WorldProjection.levelProjectionCopy();
            if (matrix != null) {
                PoseStack pose = new PoseStack();
                pose.last().pose().set(WorldProjection.cameraViewPose(client.gameRenderer.mainCamera()));
                RenderEvent event = new RenderEvent(client.getDeltaTracker().getGameTimeDeltaPartialTick(false), pose, matrix);
                for (IBaritone iBaritone : BaritoneAPI.getProvider().getAllBaritones()) {
                    iBaritone.getGameEventHandler().onRenderPass(event);
                }
            }
        }
    }
}
