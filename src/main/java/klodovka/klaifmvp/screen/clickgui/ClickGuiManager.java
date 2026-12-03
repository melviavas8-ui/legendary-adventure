package klodovka.klaifmvp.screen.clickgui;

import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class ClickGuiManager {
    private static DaamkyGui daamkyGui;
    private static boolean open;
    private static boolean restoreMouse;
    private static boolean editorSuspended;
    public static ClickGuiSurface GUI;

    private static DaamkyGui daamkyGui() {
        if (daamkyGui == null) daamkyGui = new DaamkyGui();
        return daamkyGui;
    }

    public static void applyConfiguredStyle(Minecraft client) {
        if (open && GUI != daamkyGui()) {
            if (GUI != null) GUI.release();
            GUI = daamkyGui();
            GUI.opening();
        }
    }

    public static boolean isVisible() {
        return !editorSuspended && !UnhookState.isActive() && (open || GUI != null && GUI.visible());
    }

    public static void resumeAfterReload(Minecraft client) {
        if (!open) toggle(client);
    }

    public static boolean isSearchFocused() {
        return open && GUI != null && GUI.searchFocused();
    }

    public static boolean toggle(Minecraft client) {
        if (editorSuspended || UnhookState.isActive()) return false;
        if (open) close(client);
        else if (client.level != null && client.player != null) openSurface(client, daamkyGui());
        return true;
    }

    public static boolean suspendForReload(Minecraft client) {
        boolean wasOpen = open;
        close(client);
        return wasOpen;
    }

    public static boolean isOpen() { return open; }

    public static void openAutoBuy(Minecraft client) {
        if (!UnhookState.isActive() && client.level != null && client.player != null) {
            DaamkyGui gui = daamkyGui();
            if (open) {
                if (GUI != gui) {
                    if (GUI != null) GUI.release();
                    GUI = gui;
                    GUI.opening();
                }
            } else openSurface(client, gui);
            gui.openAutoBuyPage();
        }
    }

    public static void openCosmetics(Minecraft client) {
        if (!UnhookState.isActive() && client.level != null && client.player != null) {
            DaamkyGui gui = daamkyGui();
            if (open) {
                if (GUI != gui) {
                    if (GUI != null) GUI.release();
                    GUI = gui;
                    GUI.opening();
                }
            } else openSurface(client, gui);
            gui.openCosmeticsPage();
        }
    }

    public static void discardViewModel() {
        editorSuspended = false;
        if (GUI != null) GUI.release();
    }

    public static void resumeFromViewModel(Minecraft client) {
        if (editorSuspended) {
            editorSuspended = false;
            open = true;
            KeyMapping.releaseAll();
            client.mouseHandler.releaseMouse();
            if (GUI != null) GUI.syncTextInput();
        }
    }

    public static void close(Minecraft client) {
        if (open) {
            open = false;
            if (GUI != null) GUI.release();
            if (restoreMouse && client.level != null && client.gui.screen() == null) client.mouseHandler.grabMouse();
        }
    }

    public static void invalidateRenderCaches() { }
    public static boolean blocksInput() { return open; }

    public static void suspendForViewModel() {
        editorSuspended = open;
        open = false;
        if (GUI != null) GUI.syncTextInput();
    }

    private ClickGuiManager() { }

    public static void handleScroll(double amount) {
        if (open && GUI != null) GUI.scroll(amount);
    }

    public static boolean isCapturingBind() { return open && GUI != null && GUI.capturingBind(); }

    private static void openSurface(Minecraft client, ClickGuiSurface surface) {
        if (GUI != null) GUI.release();
        GUI = surface;
        restoreMouse = client.mouseHandler.isMouseGrabbed();
        open = true;
        GUI.opening();
        KeyMapping.releaseAll();
        ModuleManager.INSTANCE.releaseHeldBinds();
        client.mouseHandler.releaseMouse();
    }
}
