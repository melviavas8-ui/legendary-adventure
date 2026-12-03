package klodovka.klaifmvp.prank;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.render.FinalGuiRenderEvent;
import klodovka.klaifmvp.prank.BugPrankAnimation.Bug;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BugPrankRenderer {

    private final BugPrankAnimation swarm = new BugPrankAnimation();

    public static final BugPrankRenderer INSTANCE = new BugPrankRenderer();

    private static final Logger LOGGER = LoggerFactory.getLogger(BugPrankRenderer.class);

    @Subscribe
    public void reload(ResourceReloadEvent event) {
        this.swarm.clear();
    }

    @Subscribe(priority = -1000)
    public void render(FinalGuiRenderEvent event) {
        Minecraft client = event.getClient();
        if (UnhookState.isActive()) {
            this.swarm.clear();
        } else {
            long previous = System.nanoTime() / 1000000L;
            boolean var5 = this.swarm.active(previous);
            if (this.swarm.showWhenFocused(previous, client.isWindowActive())) {
                if (!var5) {
                    LOGGER.info("Bug effect is visible for 60 seconds");
                }
                GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
                int guiScaledWidth = client.getWindow().getGuiScaledWidth();
                int guiScaledHeight = client.getWindow().getGuiScaledHeight();
                for (Bug bug : this.swarm.advance(previous, guiScaledWidth, guiScaledHeight)) {
                    guiGraphicsExtractor.pose().pushMatrix();
                    try {
                        guiGraphicsExtractor.pose()
                            .translate(bug.x * guiScaledWidth, bug.y * guiScaledHeight)
                            .rotate(bug.angle + (float) (Math.PI / 2))
                            .scale(bug.size, bug.size);
                        drawBug(guiGraphicsExtractor, bug.phase, bug.shell);
                    } finally {
                        guiGraphicsExtractor.pose().popMatrix();
                    }
                }
            }
        }
    }

    private static void line(GuiGraphicsExtractor guiGraphicsExtractor, float var1, float var2, float var3, float var4, int var5) {
        guiGraphicsExtractor.pose().pushMatrix();
        try {
            guiGraphicsExtractor.pose().translate(var1, var2).rotate((float) Math.atan2(var4 - var2, var3 - var1));
            guiGraphicsExtractor.fill(0, 0, Math.max(1, Math.round((float) Math.hypot(var3 - var1, var4 - var2))), 1, var5);
        } finally {
            guiGraphicsExtractor.pose().popMatrix();
        }
    }

    private static void ellipse(GuiGraphicsExtractor guiGraphicsExtractor, float var1, float var2, float var3, float var4, int var5) {
        for (int index = (int) Math.floor(var2 - var4); index < Math.ceil(var2 + var4); index++) {
            float var7 = (index + 0.5F - var2) / var4;
            float var8 = var3 * (float) Math.sqrt(Math.max(0.0F, 1.0F - var7 * var7));
            int var9 = Math.round(var1 - var8);
            int var10 = Math.round(var1 + var8);
            if (var10 > var9) {
                guiGraphicsExtractor.fill(var9, index, var10, index + 1, var5);
            }
        }
    }

    public void clear() {
        this.swarm.clear();
    }

    @Subscribe
    public void leave(WorldLeaveEvent event) {
        this.swarm.clear();
    }

    public void start() {
        if (!UnhookState.isActive()) {
            this.swarm.request(System.nanoTime() / 1000000L);
            LOGGER.info("Bug effect request received; waiting for the game window to be active (up to 60 seconds)");
        }
    }

    private BugPrankRenderer() {
    }

    private static void drawBug(GuiGraphicsExtractor guiGraphicsExtractor, float var1, int var2) {
        ellipse(guiGraphicsExtractor, 1.5F, 3.0F, 7.0F, 12.0F, 385875968);
        ellipse(guiGraphicsExtractor, 1.0F, 3.0F, 5.5F, 10.0F, 570425344);
        for (int var6 : new int[] { -1, 1 }) {
            for (int index = 0; index < 3; index++) {
                float var8 = (float) Math.sin(var1 + index * Math.PI + (var6 < 0 ? Math.PI : 0.0));
                float var9 = -5 + index * 5;
                float var10 = var6 * (8.0F + var8);
                float var11 = var9 + (index - 1) * 3 + var8 * 2.0F;
                float var12 = var6 * (12.0F + var8 * 1.5F);
                float var13 = var9 + (index - 1) * 5 - var8 * 3.0F;
                line(guiGraphicsExtractor, var6 * 3, var9, var10, var11, -10865378);
                line(guiGraphicsExtractor, var10, var11, var12, var13, -13098221);
                line(guiGraphicsExtractor, var12, var13, var12 + var6 * 2, var13 + 2.0F, -14608882);
                line(guiGraphicsExtractor, var10, var11, var10 + var6 * 1.7F, var11 + 2.0F, -13098221);
            }
        }
        ellipse(guiGraphicsExtractor, 0.0F, 2.0F, 5.7F, 10.0F, -13886960);
        for (int index2 = 0; index2 < 5; index2++) {
            float var17 = index2 * 2.4F;
            ellipse(guiGraphicsExtractor, 0.0F, var17, 5.4F - index2 * 0.45F, 2.5F, -11719655);
            line(guiGraphicsExtractor, -4.0F + index2 * 0.4F, var17 + 1.5F, 4.0F - index2 * 0.4F, var17 + 1.5F, -14149361);
        }
        ellipse(guiGraphicsExtractor, -2.0F, 1.0F, 3.2F, 9.0F, var2);
        ellipse(guiGraphicsExtractor, 2.0F, 1.0F, 3.2F, 9.0F, var2);
        for (int var22 : new int[] { -1, 1 }) {
            line(guiGraphicsExtractor, var22 * 1, -6.0F, var22 * 4, 5.0F, 1214259472);
            line(guiGraphicsExtractor, var22 * 2, -5.0F, var22 * 3, 8.0F, 1214259472);
            line(guiGraphicsExtractor, var22 * 3, -4.0F, var22 * 4, 2.0F, 1439537752);
            line(guiGraphicsExtractor, var22 * 1, -4.0F, var22 * 4, 1.0F, 1430267155);
            line(guiGraphicsExtractor, var22 * 1, 0.0F, var22 * 3, 6.0F, 1430267155);
        }
        line(guiGraphicsExtractor, 0.0F, -6.0F, 0.0F, 9.0F, -13426668);
        ellipse(guiGraphicsExtractor, 0.0F, -7.0F, 4.6F, 4.5F, -7579600);
        ellipse(guiGraphicsExtractor, 0.0F, -7.0F, 3.3F, 3.8F, -12769768);
        line(guiGraphicsExtractor, -2.0F, -9.0F, -2.0F, -6.0F, -4552879);
        line(guiGraphicsExtractor, 2.0F, -9.0F, 2.0F, -6.0F, -4552879);
        ellipse(guiGraphicsExtractor, 0.0F, -11.0F, 2.6F, 2.8F, -13623018);
        ellipse(guiGraphicsExtractor, -2.0F, -12.0F, 0.8F, 1.2F, -15594231);
        ellipse(guiGraphicsExtractor, 2.0F, -12.0F, 0.8F, 1.2F, -15594231);
        for (int var23 : new int[] { -1, 1 }) {
            float var24 = (float) Math.sin(var1 * 0.4F + var23) * 2.0F;
            float var25 = var23 * (6.0F + var24 * 0.3F);
            line(guiGraphicsExtractor, var23 * 1.5F, -12.0F, var25, -18.0F, -10010074);
            line(guiGraphicsExtractor, var25, -18.0F, var23 * 10 + var24, -24.0F, -11849185);
            line(guiGraphicsExtractor, var23 * 10 + var24, -24.0F, var23 * 13 + var24, -26.0F + var24, -1153816292);
            line(guiGraphicsExtractor, var23 * 1.5F, 10.0F, var23 * 3, 13.0F, -12901098);
        }
    }
}
