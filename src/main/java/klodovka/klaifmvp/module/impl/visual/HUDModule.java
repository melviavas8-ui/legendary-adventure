package klodovka.klaifmvp.module.impl.visual;

import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.hud.ArmorHud;
import klodovka.klaifmvp.hud.CooldownHud;
import klodovka.klaifmvp.hud.CoordinatesHud;
import klodovka.klaifmvp.hud.DynamicIslandHud;
import klodovka.klaifmvp.hud.HotbarHud;
import klodovka.klaifmvp.hud.HudBoundsRegistry;
import klodovka.klaifmvp.hud.HudBoundsRegistry.Bounds;
import klodovka.klaifmvp.hud.HudSettingsPanel;
import klodovka.klaifmvp.hud.InventoryHud;
import klodovka.klaifmvp.hud.KeybindHud;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.hud.PotionHud;
import klodovka.klaifmvp.hud.ScoreboardHud;
import klodovka.klaifmvp.hud.StaffHud;
import klodovka.klaifmvp.hud.TargetHud;
import klodovka.klaifmvp.hud.TotemHud;
import klodovka.klaifmvp.hud.WatermarkHud;
import klodovka.klaifmvp.irc.IrcButton;
import klodovka.klaifmvp.irc.IrcNotifications;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

public final class HUDModule extends Module {

    private final CoordinatesHud information;

    private final ScoreboardHud scoreboard;

    private static final float HUD_SCALE = 0.9F;

    public final ModeSetting colorMode = this.register(new ModeSetting("Color", "Gray", "Gray", "Black"));

    private final ArmorHud armour;

    private static HUDModule instance;

    private final KeybindHud keybinds;

    private final DynamicIslandHud island;

    private final TotemHud totemCount;

    private final StaffHud staffs;

    public final MultiSelectSetting elements = this.register(new MultiSelectSetting(
        "Elements", 
        List.of(
        "Watermark", 
        "Hotbar", 
        "Keybinds", 
        "Cooldowns", 
        "StaffList", 
        "Potions", 
        "Information", 
        "TargetHUD", 
        "Notifications", 
        "Armour", 
        "ServerHelper", 
        "MediaPlayer", 
        "Totem Count", 
        "Scoreboard"), 
        "Watermark", 
        "Hotbar", 
        "Keybinds", 
        "Cooldowns", 
        "StaffList", 
        "Potions", 
        "Information", 
        "TargetHUD", 
        "Notifications", 
        "Armour", 
        "ServerHelper", 
        "MediaPlayer", 
        "Totem Count", 
        "Scoreboard"));

    private static final float HOTBAR_SCALE = 0.75F;

    private final PotionHud potions;

    private final NotificationsHud notifications;

    private int lastGuiHeight;

    private static final int GRAY_PANEL_COLOR = Colors.rgba(29, 27, 27, 217);

    public final NumberSetting hudScale = this.register(new NumberSetting("HUD Scale", 1.0, 0.8, 1.5, 0.05, "x"));

    private final HudSettingsPanel scalePopup;

    private static final int BLACK_PANEL_COLOR = Colors.rgba(18, 18, 18, 217);

    private final TargetHud targetHud;

    private final InventoryHud serverHelper;

    private final WatermarkHud watermark;

    public final BooleanSetting removeGlowBlur = this.register(new BooleanSetting("Удалять свечение/блюр", false));

    private final HotbarHud hotbar;

    private final CooldownHud cooldowns;

    private int lastGuiWidth;

    public static float hotbarDecorationScale(Minecraft client) {
        if (!customHotbarActive()) {
            return 1.0F;
        } else {
            float var1 = instance != null ? instance.hudScale.getValue().floatValue() : 1.0F;
            return var1 * 2.0F / Math.max(1, client.getWindow().getGuiScale());
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.scalePopup.close();
        this.notifications.closeSettings();
        this.notifications.resetDurabilityWarnings();
        this.targetHud.closeSettings();
        this.potions.tickWarnings(Minecraft.getInstance(), false);
        this.staffs.clearAnimation();
        this.totemCount.stopDrag(Minecraft.getInstance());
        this.scoreboard.stopDrag(Minecraft.getInstance());
        this.totemCount.resetPosition();
        this.scoreboard.resetPosition();
        this.cooldowns.clearAnimation();
        this.island.close(Minecraft.getInstance());
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        this.potions.tickWarnings(event.getClient(), this.elements.isSelected("Potions"));
        this.notifications.tickDurability(event.getClient(), this.elements.isSelected("Notifications"));
    }

    @Subscribe
    public void onShutdown(ShutdownEvent event) {
        this.staffs.stopDrag(Minecraft.getInstance());
        this.totemCount.stopDrag(Minecraft.getInstance());
        this.scoreboard.stopDrag(Minecraft.getInstance());
        this.island.close(Minecraft.getInstance());
    }

    private void restoreLayoutAfterResize(Minecraft client) {
        int lastGuiWidth = client.getWindow().getGuiScaledWidth();
        int lastGuiHeight = client.getWindow().getGuiScaledHeight();
        if (lastGuiWidth != this.lastGuiWidth || lastGuiHeight != this.lastGuiHeight) {
            this.lastGuiWidth = lastGuiWidth;
            this.lastGuiHeight = lastGuiHeight;
            if (!this.keybinds.isDragging()) {
                this.keybinds.resetPosition();
            }
            if (!this.cooldowns.isDragging()) {
                this.cooldowns.resetPosition();
            }
            if (!this.targetHud.isDragging()) {
                this.targetHud.resetPosition();
            }
            if (!this.armour.isDragging()) {
                this.armour.resetPosition();
            }
            if (!this.serverHelper.isDragging()) {
                this.serverHelper.resetPosition();
            }
            if (!this.totemCount.isDragging()) {
                this.totemCount.resetPosition();
            }
            if (!this.scoreboard.isDragging()) {
                this.scoreboard.resetPosition();
            }
            if (!this.staffs.isDragging()) {
                this.staffs.resetPosition();
            }
        }
    }

    public static float hotbarDecorationOffset(Minecraft client) {
        return customHotbarActive() ? instance.hotbar.decorationOffset(client) : 0.0F;
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        Minecraft client = MinecraftAccess.mc;
        if (client != null && (event.getButton() == 1 || event.getButton() == 3)) {
            if (event.getAction() == 0) {
                if (event.getButton() == 1) {
                    if (this.scalePopup.release()) {
                        event.cancel();
                    }
                    if (this.staffs.isDragging()) {
                        this.staffs.stopDrag(client);
                        event.cancel();
                    }
                    if (this.totemCount.isDragging()) {
                        this.totemCount.stopDrag(client);
                        event.cancel();
                    }
                    if (this.scoreboard.isDragging()) {
                        this.scoreboard.stopDrag(client);
                        event.cancel();
                    }
                    if (this.keybinds.isDragging()) {
                        this.keybinds.stopDrag(client);
                        event.cancel();
                    }
                    if (this.targetHud.isDragging()) {
                        this.targetHud.stopDrag(client);
                        event.cancel();
                    }
                    if (this.cooldowns.isDragging()) {
                        this.cooldowns.stopDrag(client);
                        event.cancel();
                    }
                    if (this.armour.isDragging()) {
                        this.armour.stopDrag(client);
                        event.cancel();
                    }
                    if (this.serverHelper.isDragging()) {
                        this.serverHelper.stopDrag(client);
                        event.cancel();
                    }
                }
            } else if (event.getAction() == 1 && client.gui.screen() instanceof ChatScreen) {
                float scaledXPos = (float) client.mouseHandler.getScaledXPos(client.getWindow());
                float scaledYPos = (float) client.mouseHandler.getScaledYPos(client.getWindow());
                if (!client.gui.screen()
                    .children()
                    .stream()
                    .anyMatch(var2x -> var2x instanceof IrcButton ircButton && 
                    ircButton.isMouseOver(scaledXPos, scaledYPos))) {
                    if (this.scalePopup.click(scaledXPos, scaledYPos, event.getButton())) {
                        event.cancel();
                    } else {
                        if (event.getButton() == 3) {
                            Bounds bounds = HudBoundsRegistry.hit(scaledXPos, scaledYPos);
                            if (bounds != null) {
                                this.scalePopup.open(bounds);
                                if ("TargetHUD".equals(bounds.key()) && this.isVisible("TargetHUD")) {
                                    this.notifications.closeSettings();
                                    this.targetHud.clickSettings(client, scaledXPos, scaledYPos, event.getButton());
                                } else if ("Notifications".equals(bounds.key()) && this.isVisible("Notifications")) {
                                    this.targetHud.closeSettings();
                                    this.notifications.click(client, scaledXPos, scaledYPos, event.getButton());
                                } else {
                                    this.targetHud.closeSettings();
                                    this.notifications.closeSettings();
                                }
                                event.cancel();
                                return;
                            }
                        }
                        if (this.isVisible("TargetHUD") && 
                            this.targetHud.clickSettings(client, scaledXPos, scaledYPos, event.getButton())) {
                            this.notifications.closeSettings();
                            event.cancel();
                        } else if (this.isVisible("Notifications") && 
                            this.notifications.click(client, scaledXPos, scaledYPos, event.getButton())) {
                            event.cancel();
                        } else {
                            this.scalePopup.close();
                            if ((this.isVisible("MediaPlayer") || 
                                this.island.showingNotice()) && 
                                this.island.click(scaledXPos, scaledYPos, event.getButton())) {
                                event.cancel();
                            } else if (event.getButton() == 1) {
                                if (this.isVisible("Scoreboard") && 
                                    this.scoreboard.startDrag(scaledXPos, scaledYPos) || 
                                    this.isVisible("Totem Count") && 
                                    this.totemCount.startDrag(scaledXPos, scaledYPos) || 
                                    this.isVisible("StaffList") && 
                                    this.staffs.startDrag(scaledXPos, scaledYPos) || 
                                    this.isVisible("ServerHelper") && 
                                    this.serverHelper.startDrag(scaledXPos, scaledYPos) || 
                                    this.isVisible("Armour") && 
                                    this.armour.startDrag(scaledXPos, scaledYPos) || 
                                    this.isVisible("TargetHUD") && 
                                    this.targetHud.startDrag(scaledXPos, scaledYPos) || 
                                    this.isVisible("Cooldowns") && 
                                    this.cooldowns.startDrag(scaledXPos, scaledYPos) || 
                                    this.isVisible("Keybinds") && 
                                    this.keybinds.startDrag(scaledXPos, scaledYPos)) {
                                    event.cancel();
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean isVisible(String var1) {
        return this.elements.isSelected(var1);
    }

    private void renderHud(Render2DEvent event) {
        Minecraft client = event.getClient();
        if (client != null && client.player != null) {
            HudBoundsRegistry.clear();
            this.restoreLayoutAfterResize(client);
            float var3 = this.hudScale.getValue().floatValue();
            float unit = 0.9F * var3 / Math.max(1, client.getWindow().getGuiScale());
            if (!this.isVisible("MediaPlayer") && IrcNotifications.active() == null && !this.island.showingNotice()) {
                this.island.close(client);
            } else {
                this.island.render(client, unit);
            }
            if (!this.isVisible("Keybinds") && this.keybinds.isDragging()) {
                this.keybinds.stopDrag(client);
            } else if (this.keybinds.isDragging()) {
                if (client.gui.screen() instanceof ChatScreen) {
                    this.keybinds.dragTo(client, (float) client.mouseHandler.getScaledXPos(client.getWindow()), (float) client.mouseHandler.getScaledYPos(client.getWindow()));
                } else {
                    this.keybinds.stopDrag(client);
                }
            }
            if (this.cooldowns.isDragging()) {
                if (this.isVisible("Cooldowns") && client.gui.screen() instanceof ChatScreen) {
                    this.cooldowns.dragTo(client, (float) client.mouseHandler.getScaledXPos(client.getWindow()), (float) client.mouseHandler.getScaledYPos(client.getWindow()));
                } else {
                    this.cooldowns.stopDrag(client);
                }
            }
            if (!this.isVisible("TargetHUD") && this.targetHud.isDragging()) {
                this.targetHud.stopDrag(client);
            } else if (this.targetHud.isDragging()) {
                if (client.gui.screen() instanceof ChatScreen) {
                    this.targetHud.dragTo(client, (float) client.mouseHandler.getScaledXPos(client.getWindow()), (float) client.mouseHandler.getScaledYPos(client.getWindow()));
                } else {
                    this.targetHud.stopDrag(client);
                }
            }
            if (!this.isVisible("Armour") && this.armour.isDragging()) {
                this.armour.stopDrag(client);
            } else if (this.armour.isDragging()) {
                if (client.gui.screen() instanceof ChatScreen) {
                    this.armour.dragTo(client, (float) client.mouseHandler.getScaledXPos(client.getWindow()), (float) client.mouseHandler.getScaledYPos(client.getWindow()));
                } else {
                    this.armour.stopDrag(client);
                }
            }
            if (!this.isVisible("ServerHelper") && this.serverHelper.isDragging()) {
                this.serverHelper.stopDrag(client);
            } else if (this.serverHelper.isDragging()) {
                if (client.gui.screen() instanceof ChatScreen) {
                    this.serverHelper.dragTo(client, (float) client.mouseHandler.getScaledXPos(client.getWindow()), (float) client.mouseHandler.getScaledYPos(client.getWindow()));
                } else {
                    this.serverHelper.stopDrag(client);
                }
            }
            if (this.totemCount.isDragging()) {
                if (this.isVisible("Totem Count") && client.gui.screen() instanceof ChatScreen) {
                    this.totemCount.dragTo(client, (float) client.mouseHandler.getScaledXPos(client.getWindow()), (float) client.mouseHandler.getScaledYPos(client.getWindow()));
                } else {
                    this.totemCount.stopDrag(client);
                }
            }
            if (this.scoreboard.isDragging()) {
                if (this.isVisible("Scoreboard") && client.gui.screen() instanceof ChatScreen) {
                    this.scoreboard.dragTo(client, (float) client.mouseHandler.getScaledXPos(client.getWindow()), (float) client.mouseHandler.getScaledYPos(client.getWindow()));
                } else {
                    this.scoreboard.stopDrag(client);
                }
            }
            if (this.staffs.isDragging()) {
                if (this.isVisible("StaffList") && client.gui.screen() instanceof ChatScreen) {
                    this.staffs.dragTo(client, (float) client.mouseHandler.getScaledXPos(client.getWindow()), (float) client.mouseHandler.getScaledYPos(client.getWindow()));
                } else {
                    this.staffs.stopDrag(client);
                }
            }
            if (this.isVisible("Watermark")) {
                this.watermark.render(client, this.scaled("Watermark", unit));
            }
            if (this.isVisible("Notifications")) {
                this.notifications.render(client, this.scaled("Notifications", unit));
            }
            if (this.isVisible("Keybinds")) {
                this.keybinds.render(client, this.scaled("Keybinds", unit));
            }
            this.cooldowns.render(client, this.scaled("Cooldowns", unit), this.isVisible("Cooldowns"));
            this.staffs.render(client, this.scaled("StaffList", unit), this.isVisible("StaffList"));
            if (this.isVisible("Potions")) {
                this.potions.render(client, this.scaled("Potions", unit));
            }
            if (this.isVisible("Information")) {
                this.information.render(client, this.scaled("Information", unit));
            }
            if (this.isVisible("TargetHUD")) {
                this.targetHud.render(client, this.scaled("TargetHUD", unit));
            }
            if (this.isVisible("Armour")) {
                this.armour.render(client, this.scaled("Armour", unit));
            }
            if (this.isVisible("ServerHelper")) {
                this.serverHelper.render(client, this.scaled("ServerHelper", unit));
            }
            float var5 = 0.75F * var3 / Math.max(1, client.getWindow().getGuiScale());
            if (this.isVisible("Hotbar")) {
                this.hotbar.render(client, this.scaled("Hotbar", var5));
            }
            if (this.isVisible("Totem Count")) {
                this.totemCount.render(client, this.scaled("Totem Count", unit));
            }
            if (this.isVisible("Scoreboard")) {
                this.scoreboard.render(client, this.scaled("Scoreboard", unit));
            }
            if (this.isVisible("TargetHUD")) {
                this.targetHud.renderSettings(client, unit, this.scalePopup);
            } else {
                this.targetHud.closeSettings();
            }
            if (this.isVisible("Notifications")) {
                this.notifications.renderSettings(client, unit, this.scalePopup);
            } else {
                this.notifications.closeSettings();
            }
            this.scalePopup.render(client, unit);
        }
    }

    public HUDModule() {
        super("HUD", "HUD customization settings", ModuleCategory.VISUAL, -1);
        this.island = new DynamicIslandHud();
        this.watermark = new WatermarkHud();
        this.keybinds = new KeybindHud();
        this.cooldowns = new CooldownHud();
        this.notifications = new NotificationsHud();
        this.potions = new PotionHud();
        this.information = new CoordinatesHud();
        this.hotbar = new HotbarHud();
        this.targetHud = new TargetHud();
        this.armour = new ArmorHud();
        this.serverHelper = new InventoryHud();
        this.staffs = new StaffHud();
        this.totemCount = new TotemHud();
        this.scoreboard = new ScoreboardHud();
        this.lastGuiWidth = -1;
        this.lastGuiHeight = -1;
        this.scalePopup = new HudSettingsPanel();
        instance = this;
    }

    public static int hotbarStatsHalfWidth(Minecraft client, int var1) {
        return customHotbarActive() ? instance.hotbar.statsHalfWidth(hotbarDecorationScale(client), var1) : var1;
    }

    @Override
    public void onDisable() {
        this.scalePopup.close();
        this.notifications.closeSettings();
        this.notifications.resetDurabilityWarnings();
        this.targetHud.closeSettings();
        this.potions.tickWarnings(Minecraft.getInstance(), false);
        this.staffs.stopDrag(Minecraft.getInstance());
        this.staffs.clearAnimation();
        this.totemCount.stopDrag(Minecraft.getInstance());
        this.scoreboard.stopDrag(Minecraft.getInstance());
        this.cooldowns.stopDrag(Minecraft.getInstance());
        this.cooldowns.clearAnimation();
        this.island.close(Minecraft.getInstance());
    }

    public static boolean customScoreboardActive() {
        return instance != null && instance.isEnabled() && instance.elements.isSelected("Scoreboard");
    }

    public static int panelColor(int var0) {
        return Colors.withAlpha(panelColor(), var0);
    }

    public static int panelColor() {
        HUDModule hUDModule = instance;
        return hUDModule != null && hUDModule.colorMode.is("Black") ? BLACK_PANEL_COLOR : GRAY_PANEL_COLOR;
    }

    @Subscribe(priority = -100)
    public void onRender2D(Render2DEvent event) {
        GuiRenderer.withEffects(!this.removeGlowBlur.getValue(), () -> this.renderHud(event));
    }

    private float scaled(String var1, float var2) {
        return var2 * this.scalePopup.scaleFor(var1);
    }

    public static boolean customHotbarActive() {
        Minecraft client = Minecraft.getInstance();
        return instance != null && 
            instance.isEnabled() && 
            instance.elements.isSelected("Hotbar") && 
            client.player != null && 
            !client.player.isSpectator();
    }

    public void resetLayout() {
        this.staffs.resetPosition();
        this.keybinds.resetPosition();
        this.cooldowns.resetPosition();
        this.targetHud.resetPosition();
        this.armour.resetPosition();
        this.serverHelper.resetPosition();
        this.totemCount.resetPosition();
        this.scoreboard.resetPosition();
    }

    public static boolean customPotionsActive() {
        return instance != null && instance.isEnabled() && instance.elements.isSelected("Potions");
    }
}
