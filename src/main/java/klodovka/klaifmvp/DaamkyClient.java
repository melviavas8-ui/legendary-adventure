package klodovka.klaifmvp;

import klodovka.klaifmvp.account.AccountSwitcher;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.CombatTagTracker;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.combat.SentSprintState;
import klodovka.klaifmvp.combat.ServerTickClock;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.cosmetic.CosmeticSync;
import klodovka.klaifmvp.diagnostic.CrashDiagnostics;
import klodovka.klaifmvp.discord.DiscordPresence;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ClientStartEvent;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.i18n.Language;
import klodovka.klaifmvp.inventory.ChestQuickActions;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.irc.IrcClient;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.party.PartyClient;
import klodovka.klaifmvp.party.PartyMarkerRenderer;
import klodovka.klaifmvp.prank.BugPrankRenderer;
import klodovka.klaifmvp.prank.PrankController;
import klodovka.klaifmvp.prank.PrankOverlay;
import klodovka.klaifmvp.render.EntityRenderFrame;
import klodovka.klaifmvp.render.TextureRegistry;
import klodovka.klaifmvp.render.gui.ManagedTexture;
import klodovka.klaifmvp.render.world.WorldEffectRegistry;
import klodovka.klaifmvp.screen.clickgui.GuiInputRouter;
import klodovka.klaifmvp.util.NbtCapture;
import klodovka.klaifmvp.voice.ProximityVoice;
import net.fabricmc.api.ModInitializer;

public class DaamkyClient implements ModInitializer {

    @Subscribe
    public void onShutdown(ShutdownEvent event) {
        ProximityVoice.clear();
        IrcClient.INSTANCE.stop();
        PartyClient.stop();
        DiscordPresence.INSTANCE.stop();
    }

    public void onInitialize() {
        CrashDiagnostics.phase("Daamky initialization");
        Language.loadSaved();
        FriendManager.INSTANCE.initialize();
        ModuleManager.INSTANCE.initialize();
        CommandManager.INSTANCE.initialize();
        WorldEffectRegistry.bootstrap();
        EventBus.subscribe(ModuleManager.INSTANCE);
        EventBus.subscribe(CommandManager.INSTANCE);
        EventBus.subscribe(FriendManager.INSTANCE);
        EventBus.subscribe(IrcClient.INSTANCE);
        EventBus.subscribe(PartyMarkerRenderer.INSTANCE);
        EventBus.subscribe(CosmeticSync.INSTANCE);
        EventBus.subscribe(PrankController.INSTANCE);
        EventBus.subscribe(BugPrankRenderer.INSTANCE);
        EventBus.subscribe(PrankOverlay.INSTANCE);
        EventBus.subscribe(InventoryActionManager.INSTANCE);
        EventBus.subscribe(InventoryClickCoordinator.INSTANCE);
        EventBus.subscribe(InventoryCleanup.INSTANCE);
        EventBus.subscribe(ChestQuickActions.INSTANCE);
        EventBus.subscribe(ServerTickClock.INSTANCE);
        EventBus.subscribe(SentSprintState.INSTANCE);
        EventBus.subscribe(AutomationCoordinator.INSTANCE);
        EventBus.subscribe(CombatTagTracker.INSTANCE);
        EventBus.subscribe(NbtCapture.INSTANCE);
        EventBus.subscribe(new GuiInputRouter());
        EventBus.subscribe(this);
    }

    @Subscribe
    public void onClientStart(ClientStartEvent event) {
        CrashDiagnostics.phase("Client ready");
        AccountSwitcher.applyStartupAccount();
        NavigationService.INSTANCE.isAvailable();
        ManagedTexture.prewarm(TextureRegistry.all());
        DiscordPresence.INSTANCE.startAsync();
        PartyClient.init();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        EntityRenderFrame.clear();
        PartyClient.clearMarkers();
    }
}
