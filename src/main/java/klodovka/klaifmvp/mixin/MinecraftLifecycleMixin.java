package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.File;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.diagnostic.ClientCrashSnapshot;
import klodovka.klaifmvp.diagnostic.CrashDiagnostics;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.EventPool;
import klodovka.klaifmvp.event.TickContext;
import klodovka.klaifmvp.event.client.AttackEvent;
import klodovka.klaifmvp.event.client.ClientStartEvent;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.event.client.UseItemEvent;
import klodovka.klaifmvp.event.client.WorldJoinEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.screen.ScreenOpenEvent;
import klodovka.klaifmvp.fakeplayer.FakePlayer;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.lifecycle.ResourceTransition;
import klodovka.klaifmvp.lifecycle.ResourceTransition.Scope;
import klodovka.klaifmvp.module.impl.combat.CrystalAuraModule;
import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import klodovka.klaifmvp.module.impl.movement.SpeedModule;
import klodovka.klaifmvp.module.impl.movement.TimerModule;
import klodovka.klaifmvp.neuro.RotationDatasetRecorder;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.render.WindowIcon;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.CrashReport;
import net.minecraft.client.GameLoadCookie;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftLifecycleMixin {

    private static final TickContext TICK_CONTEXT = new TickContext();

    @Unique
    private boolean daamky$joiningLevel;

    @Unique
    private boolean daamky$leavingLevel;

    @Unique
    private boolean daamky$runningTimerTick;

    @Unique
    private boolean daamky$closing;

    @Shadow
    public ClientLevel level;

    @Shadow
    private int rightClickDelay;

    @WrapMethod(method = "clearClientLevel")
    private void daamky$guardReconfiguration(Screen screen, Operation<Void> operation) {
        try (Scope scope = ResourceTransition.INSTANCE.enter()) {
            operation.call(new Object[] { screen });
        }
    }

    @WrapMethod(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V")
    private void daamky$guardDisconnect(Screen screen, boolean var2, boolean var3, Operation<Void> operation) {
        try (Scope scope = ResourceTransition.INSTANCE.enter()) {
            operation.call(new Object[] { screen, var2, var3 });
        }
    }

    @WrapOperation(method = { "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", "clearClientLevel" }, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreenAndShow(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private void daamky$showTeardownScreenWithoutNestedFrame(Minecraft client, Screen screen, Operation<Void> operation) {
        client.gui.setScreen(screen);
    }

    @WrapMethod(method = "reloadResourcePacks(ZLnet/minecraft/client/GameLoadCookie;)Ljava/util/concurrent/CompletableFuture;")
    private CompletableFuture<Void> daamky$guardPackReload(boolean var1, GameLoadCookie gameLoadCookie, Operation<CompletableFuture<Void>> operation) {
        Scope scope = ResourceTransition.INSTANCE.enter();
        try {
            CompletableFuture completableFuture = (CompletableFuture) operation.call(new Object[] { var1, gameLoadCookie });
            ResourceTransition.INSTANCE.trackReload(completableFuture, scope);
            return completableFuture;
        } catch (Throwable failure) {
            scope.close();
            throw failure;
        }
    }

    @Inject(method = "saveReportAndShutdownSoundManager(Lnet/minecraft/client/Minecraft;Ljava/io/File;Lnet/minecraft/CrashReport;I)I", at = @At("HEAD"))
    private static void daamky$saveCrash(
        Minecraft client, 
        File file, 
        CrashReport crashReport, 
        int var3, 
        CallbackInfoReturnable<Integer> callback) {
        ClientCrashSnapshot.crash(file, crashReport);
    }

    @Inject(method = "exitWorldAndClose", at = @At("RETURN"))
    private void daamky$cleanExit(CallbackInfo callback) {
        CrashDiagnostics.markCleanExit();
    }

    @Inject(method = { "stop", "exitWorldAndClose", "close" }, at = @At("HEAD"))
    private void daamky$beginClosing(CallbackInfo callback) {
        this.daamky$closing = true;
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void daamky$closeRecording(CallbackInfo callback) {
        RotationDatasetRecorder.INSTANCE.shutdown();
        NavigationService.INSTANCE.shutdown();
    }

    @Inject(method = "reloadResourcePacks(ZLnet/minecraft/client/GameLoadCookie;)Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"), cancellable = true)
    private void daamky$skipReloadDuringExit(boolean var1, GameLoadCookie gameLoadCookie, CallbackInfoReturnable<CompletableFuture<Void>> callback) {
        if (this.daamky$closing) {
            callback.setReturnValue(CompletableFuture.completedFuture(null));
        }
    }

    @Inject(method = "createTitle", at = @At("RETURN"), cancellable = true)
    private void daamky$replaceWindowTitle(CallbackInfoReturnable<String> callback) {
        if (!UnhookState.isActive()) {
            UserProfile userProfile = UserProfile.getInstance();
            String var3 = userProfile.username();
            String var4 = userProfile.profile("role");
            if (var4 == null || var4.isBlank()) {
                var4 = "User";
            }
            callback.setReturnValue("Daamky 26.3 [" + var3 + " - " + var4 + "] #3.7 " + userProfile.hasNativeSubscriptionData());
        }
    }

    @Inject(method = "onGameLoadFinished", at = @At("TAIL"))
    private void onClientStart(GameLoadCookie gameLoadCookie, CallbackInfo callback) {
        WindowIcon.ensureApplied();
        if (EventBus.hasListeners(ClientStartEvent.class)) {
            EventBus.call(EventPool.CLIENT_START.set((Minecraft) (Object) (Object) (Object) this));
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void onTick(CallbackInfo callback) {
        ClientCrashSnapshot.capture((Minecraft) (Object) (Object) (Object) this);
        if (!this.daamky$runningTimerTick && TimerModule.shouldSkipBaseTick()) {
            callback.cancel();
        } else if (EventBus.hasListeners(GameTickEvent.class)) {
            Minecraft client = (Minecraft) (Object) (Object) (Object) this;
            EventBus.call(EventPool.GAME_TICK.set(client, TICK_CONTEXT.begin(client)));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void runTimerTick(CallbackInfo callback) {
        if (!this.daamky$runningTimerTick && (TimerModule.consumeExtraTick() || SpeedModule.consumeExtraTick())) {
            this.daamky$runningTimerTick = true;
            try {
                ((Minecraft) (Object) (Object) (Object) this).tick();
            } finally {
                this.daamky$runningTimerTick = false;
            }
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void daamky$preserveCrystalMining(boolean var1, CallbackInfo callback) {
        if (InventoryActionManager.isToolSwapInProgress()) {
            callback.cancel();
        } else {
            if (CrystalAuraModule.controlsBlockBreaking() || NoClipModule.controlsBlockBreaking()) {
                callback.cancel();
            }
        }
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void onAttack(CallbackInfoReturnable<Boolean> callback) {
        if (InventoryActionManager.isToolSwapInProgress()) {
            callback.setReturnValue(false);
        } else if (!CrystalAuraModule.controlsBlockBreaking() && !NoClipModule.controlsBlockBreaking()) {
            Minecraft client = (Minecraft) (Object) (Object) (Object) this;
            if (client.player != null && 
                client.hitResult instanceof EntityHitResult entityHitResult && 
                FakePlayers.isFakePlayer(entityHitResult.getEntity())) {
                FakePlayers.handleAttack(client.player, (FakePlayer) entityHitResult.getEntity());
                callback.setReturnValue(false);
            } else if (EventBus.hasListeners(AttackEvent.class)) {
                if (EventBus.call(EventPool.ATTACK.set((Minecraft) (Object) (Object) (Object) this)).isCancelled()) {
                    callback.setReturnValue(false);
                }
            }
        } else {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void onStartUseItem(CallbackInfo callback) {
        if (EventBus.hasListeners(UseItemEvent.class)) {
            UseItemEvent event = new UseItemEvent();
            EventBus.call(event);
            if (event.isCancelled()) {
                this.rightClickDelay = 4;
                callback.cancel();
            }
        }
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void capturePreviousLevel(ClientLevel level, CallbackInfo callback) {
        this.daamky$joiningLevel = this.level == null;
        if (level == null) {
            this.daamky$leaveLevel();
        }
    }

    @Inject(method = "setLevel", at = @At("TAIL"))
    private void onSetLevel(ClientLevel level, CallbackInfo callback) {
        Minecraft client = (Minecraft) (Object) (Object) (Object) this;
        if (level != null) {
            this.daamky$leavingLevel = false;
            if (this.daamky$joiningLevel && EventBus.hasListeners(WorldJoinEvent.class)) {
                EventBus.call(EventPool.WORLD_JOIN.set(client, level));
            }
        }
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void onDisconnect(Screen screen, boolean transferring, boolean resetting, CallbackInfo callback) {
        if (EventBus.hasListeners(DisconnectEvent.class)) {
            EventBus.call(EventPool.DISCONNECT.set((Minecraft) (Object) (Object) (Object) this, screen, transferring, resetting));
        }
        this.daamky$leaveLevel();
    }

    @Inject(method = "clearClientLevel", at = @At("HEAD"))
    private void daamky$onClearClientLevel(Screen screen, CallbackInfo callback) {
        this.daamky$leaveLevel();
    }

    @Unique
    private void daamky$leaveLevel() {
        if (this.level != null && !this.daamky$leavingLevel) {
            this.daamky$leavingLevel = true;
            CrashDiagnostics.phase("Leaving world / resetting resources");
            Minecraft client = (Minecraft) (Object) (Object) (Object) this;
            RotationManager.clear();
            ClickGuiManager.close(client);
            if (EventBus.hasListeners(WorldLeaveEvent.class)) {
                EventBus.call(EventPool.WORLD_LEAVE.set(client, this.level));
            }
        }
    }

    @Inject(method = "setScreenAndShow", at = @At("HEAD"), cancellable = true)
    private void onSetScreen(Screen screen, CallbackInfo callback) {
        Minecraft client = (Minecraft) (Object) (Object) (Object) this;
        if (screen != null && EventBus.hasListeners(ScreenOpenEvent.class)) {
            if (EventBus.call(EventPool.SCREEN_OPEN.set(client, screen)).isCancelled()) {
                callback.cancel();
            }
        }
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void onShutdown(CallbackInfo callback) {
        if (EventBus.hasListeners(ShutdownEvent.class)) {
            EventBus.call(EventPool.SHUTDOWN.set((Minecraft) (Object) (Object) (Object) this));
        }
    }

    @Inject(method = "onResourceLoadFinished", at = @At("TAIL"))
    private void onResourceReload(GameLoadCookie gameLoadCookie, CallbackInfo callback) {
        CrashDiagnostics.phase("Resources loaded");
        if (EventBus.hasListeners(ResourceReloadEvent.class)) {
            EventBus.call(EventPool.RESOURCE_RELOAD.set((Minecraft) (Object) (Object) (Object) this));
        }
    }

    @Inject(method = "reloadResourcePacks", at = @At("HEAD"))
    private void daamky$resourceReloadStarted(CallbackInfoReturnable<CompletableFuture<Void>> callback) {
        CrashDiagnostics.phase("Loading / reloading resource packs");
    }
}
