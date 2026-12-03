package klodovka.klaifmvp.screen.clickgui;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.input.CharacterInputEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.render.FinalGuiRenderEvent;
import klodovka.klaifmvp.event.screen.ScreenKeyEvent;
import klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;

public final class GuiInputRouter {

    static KeyEvent keyEvent(KeyboardInputEvent event) {
        return new KeyEvent(event.getKey(), event.getScanCode(), event.getModifiers());
    }

    @Subscribe(priority = 1000)
    public void character(CharacterInputEvent event) {
        if (ClickGuiManager.isOpen()) {
            ClickGuiManager.GUI.character(event.getCodePoint());
            event.cancel();
        }
    }

    @Subscribe(priority = 1000)
    public void screenMouse(ScreenMouseButtonEvent event) {
        if (ClickGuiManager.isOpen()) {
            event.cancel();
        }
    }

    @Subscribe(priority = 1000)
    public void screenKey(ScreenKeyEvent event) {
        if (ClickGuiManager.isOpen()) {
            event.cancel();
        }
    }

    @Subscribe
    public void resourceReload(ResourceReloadEvent event) {
        ClickGuiManager.invalidateRenderCaches();
    }

    @Subscribe(priority = 1000)
    public void mouse(MouseButtonInputEvent event) {
        if (ClickGuiManager.isOpen()) {
            ClickGuiManager.GUI.mouse(event.getButton(), event.getAction());
            ClickGuiManager.GUI.syncTextInput();
            event.cancel();
        }
    }

    @Subscribe
    public void render(FinalGuiRenderEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.player != null && ClickGuiManager.isVisible()) {
            ClickGuiManager.applyConfiguredStyle(client);
            RenderContext.enter2D(event.getGui(), event.getGuiGraphicsExtractor(), event.getDeltaTracker());
            try {
                GuiRenderer.beginFrame();
                GuiRenderer.setBackdropBlurScale(1.0F);
                ClickGuiManager.GUI.render();
                GuiRenderer.flush();
            } finally {
                RenderContext.exit2D();
            }
        }
    }

    @Subscribe(priority = 1000)
    public void keyboard(KeyboardInputEvent event) {
        if (event.getKey() != 68) {
            if (event.getAction() == 1 && 
                event.getKey() == 229 && 
                !ClickGuiManager.isCapturingBind() && 
                !(Minecraft.getInstance().gui.screen() instanceof ChatScreen)) {
                Minecraft client = Minecraft.getInstance();
                if (ClickGuiManager.isOpen() || client.level != null && client.player != null) {
                    ClickGuiManager.toggle(client);
                    event.cancel();
                    return;
                }
            }
            if (ClickGuiManager.isOpen()) {
                if (event.getAction() == 1 || event.getAction() == -1 && !ClickGuiManager.isCapturingBind()) {
                    ClickGuiManager.GUI.key(keyEvent(event));
                }
                event.cancel();
            }
        }
    }
}
