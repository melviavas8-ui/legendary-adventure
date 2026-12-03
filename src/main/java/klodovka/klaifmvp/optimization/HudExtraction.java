package klodovka.klaifmvp.optimization;

import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.EventPool;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudExtraction {

    private static final Render2DEvent MINIMAL_TAGS_EVENT = new Render2DEvent();

    public static void extractMinimalTags(Minecraft client, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        if (!HandsEditorScreen.active()) {
            NameTagsModule enabled = ModuleManager.INSTANCE.getEnabled(NameTagsModule.class);
            if (enabled != null && client.level != null && !client.gui.hud.isHidden()) {
                RenderContext.enter2D(null, guiGraphicsExtractor, deltaTracker);
                try {
                    GuiRenderer.beginFrame();
                    enabled.renderMinimalHud(MINIMAL_TAGS_EVENT.set(client, null, guiGraphicsExtractor, deltaTracker));
                    GuiRenderer.flush();
                } finally {
                    RenderContext.exit2D();
                }
            }
        }
    }

    private HudExtraction() {
    }

    // $VF: Removed empty exception range
    public static void extract(Minecraft client, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        if (!HandsEditorScreen.active()) {
            RenderContext.enter2D(null, guiGraphicsExtractor, deltaTracker);
            try {
                GuiRenderer.beginFrame();
                if (EventBus.hasListeners(Render2DEvent.class)) {
                    EventBus.call(EventPool.RENDER_2D.set(client, null, guiGraphicsExtractor, deltaTracker));
                }
                GuiRenderer.flush();
            } finally {
                RenderContext.exit2D();
            }
        }
    }
}
