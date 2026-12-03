package klodovka.klaifmvp.module.impl.movement;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayDeque;
import java.util.Deque;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.SentSprintState;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.screen.ScreenCloseEvent;
import klodovka.klaifmvp.event.screen.ScreenOpenEvent;
import klodovka.klaifmvp.input.InputState;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.mixin.KeyMappingAccessor;
import klodovka.klaifmvp.mixin.LocalPlayerSprintAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.GodModeModule;
import klodovka.klaifmvp.module.impl.player.ClickPearlModule;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.entity.player.Input;

public final class GuiMoveModule extends Module implements MinecraftAccess {

    private boolean restoreMovementKeys;

    private int stoppedTicks;

    private Input sentInput;

    private ClientLevel inputLevel;

    private ClientLevel queuedLevel;

    private boolean replayingPackets;

    private final Deque<Packet<?>> delayedPackets;

    private static final int STOP_TICKS = 2;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "Bypass", "Bypass"));

    private LocalPlayer inputPlayer;

    private ClientPacketListener queuedConnection;

    private boolean processingPackets;

    private LocalPlayer queuedPlayer;

    private ClientPacketListener inputConnection;

    private boolean stopTickStarted;

    private void flushPackets() {
        this.replayingPackets = true;
        try {
            while (!this.delayedPackets.isEmpty()) {
                this.queuedConnection.send(this.delayedPackets.removeFirst());
            }
        } finally {
            this.replayingPackets = false;
            this.cleanupQueue();
        }
    }

    public static boolean isClickPipelineBusy() {
        GuiMoveModule enabled = getEnabled();
        return enabled != null && (enabled.processingPackets || !enabled.delayedPackets.isEmpty());
    }

    private void stopSprinting() {
        LocalPlayer player = mc.player;
        player.setSprinting(false);
        if (player instanceof LocalPlayerSprintAccessor localPlayerSprintAccessor) {
            localPlayerSprintAccessor.daamky$setSprintTriggerTime(0);
            if (SentSprintState.isServerSprinting()) {
                localPlayerSprintAccessor.daamky$setWasSprinting(true);
            }
        }
    }

    private void rememberSession() {
        if (this.delayedPackets.isEmpty()) {
            this.queuedPlayer = mc.player;
            this.queuedLevel = mc.level;
            this.queuedConnection = mc.player.connection;
        }
    }

    public static GuiMoveModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(GuiMoveModule.class);
    }

    public static boolean shouldStopMovement() {
        if (ClickPearlModule.isFastSwapActive()) {
            return false;
        } else {
            GuiMoveModule enabled = getEnabled();
            return enabled != null && enabled.processingPackets;
        }
    }

    private boolean needsMovementPause() {
        LocalPlayer player = mc.player;
        boolean var2 = player == this.inputPlayer && mc.level == this.inputLevel && player.connection == this.inputConnection;
        return player.isSprinting() || 
            SentSprintState.isServerSprinting() || 
            player.input != null && 
            hasMovementInput(player.input.keyPresses) || 
            var2 && 
            hasMovementInput(this.sentInput);
    }

    private void restoreHeldMovementKeys() {
        if (this.restoreMovementKeys && 
            this.screen() == null && 
            !ClickGuiManager.isOpen() && 
            mc.options != null && 
            mc.getWindow() != null && 
            mc.isWindowActive()) {
            KeyMapping[] maps = new KeyMapping[] { mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump, mc.options.keyShift, mc.options.keySprint };
            for (KeyMapping map : maps) {
                map.setDown(isKeyDown(map));
            }
            this.restoreMovementKeys = false;
        }
    }

    @Subscribe(priority = -1000)
    public void onPlayerInput(KeyboardMovementEvent event) {
        if (this.processingPackets) {
            event.clearMovement(false, false);
        } else if (shouldBlockGuiSneaking()) {
            event.setShift(false);
        }
    }

    // $VF: Removed empty exception range
    @Override
    public void onDisable() {
        try {
            if (!this.delayedPackets.isEmpty() && this.isSameSession() && mc.player.containerMenu == mc.player.inventoryMenu) {
                this.stopSprinting();
                this.flushPackets();
            }
        } finally {
            this.restoreHeldMovementKeys();
            this.cleanup();
        }
    }

    @Subscribe
    public void onScreenOpen(ScreenOpenEvent event) {
        if (this.processingPackets && event.getScreen() instanceof InventoryScreen) {
            event.cancel();
        }
    }

    public static boolean isInventoryScreenActive() {
        GuiMoveModule enabled = getEnabled();
        return enabled != null && (enabled.screen() instanceof InventoryScreen || enabled.screen() instanceof CreativeModeInventoryScreen);
    }

    public static boolean shouldBlockGuiSneaking() {
        GuiMoveModule enabled = getEnabled();
        return ClickGuiManager.isOpen() || 
            enabled != null && 
            (enabled.screen() instanceof InventoryScreen || 
            enabled.screen() instanceof CreativeModeInventoryScreen);
    }

    private boolean isSameSession() {
        return mc.player != null && 
            mc.player == this.queuedPlayer && 
            mc.level == this.queuedLevel && 
            mc.player.connection == this.queuedConnection;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.cleanup();
    }

    private void beginFlush() {
        this.processingPackets = true;
        this.stopTickStarted = false;
        this.stoppedTicks = 0;
        this.stopSprinting();
    }

    @Subscribe(priority = -1000)
    public void onPlayerTick(PlayerTickEvent event) {
        if (this.processingPackets) {
            if (!this.isSameSession() || mc.player.containerMenu != mc.player.inventoryMenu) {
                this.cleanup();
            } else if (event.isPre()) {
                this.stopTickStarted = true;
                this.stopSprinting();
            } else if (this.stopTickStarted) {
                this.stopTickStarted = false;
                if (++this.stoppedTicks >= 2 && !mc.player.isSprinting() && !SentSprintState.isServerSprinting()) {
                    this.flushPackets();
                }
            }
        }
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        Packet<?> packet = event.getPacket();
        if (event.getPhase() == Phase.POST) {
            if (packet instanceof ServerboundPlayerInputPacket inputPacket) {
                this.inputPlayer = mc.player;
                this.inputLevel = mc.level;
                this.inputConnection = mc.player.connection;
                this.sentInput = inputPacket.input();
            }
            return;
        }
        if (this.replayingPackets) {
            return;
        }
        if (packet instanceof ServerboundContainerClickPacket && InventoryClickCoordinator.isAuthorizedClientSwap(packet)) {
            return;
        }
        if (ClickPearlModule.isFastSwapActive() && !this.processingPackets) {
            return;
        }
        if (GodModeModule.isManagedInventoryPacket(packet)) {
            return;
        }
        if (packet instanceof ServerboundContainerClickPacket click && 
            click.containerId() == mc.player.inventoryMenu.containerId && 
            mc.player.containerMenu == mc.player.inventoryMenu && 
            (this.screen() instanceof InventoryScreen || 
            this.processingPackets)) {
            if (this.processingPackets || !this.delayedPackets.isEmpty() || this.needsMovementPause()) {
                this.rememberSession();
                this.delayedPackets.addLast(packet);
                event.cancel();
            }
            return;
        }
        if (packet instanceof ServerboundContainerClosePacket close && 
            close.getContainerId() == mc.player.inventoryMenu.containerId && 
            !InventoryClickCoordinator.hasPendingClientClose()) {
            this.restoreMovementKeys = true;
            if (this.processingPackets || !this.delayedPackets.isEmpty() || this.needsMovementPause()) {
                if (!this.processingPackets) {
                    this.rememberSession();
                    this.delayedPackets.addLast(packet);
                    this.beginFlush();
                }
                event.cancel();
            }
            return;
        }
        if (packet instanceof ServerboundPlayerInputPacket inputPacket) {
            if (this.processingPackets || shouldBlockGuiSneaking() && inputPacket.input().shift()) {
                Input input = inputPacket.input();
                event.setPacket(new ServerboundPlayerInputPacket(this.processingPackets ? Input.EMPTY : new Input(
                    input.forward(), 
                    input.backward(), 
                    input.left(), 
                    input.right(), 
                    input.jump(), 
                    false, 
                    input.sprint())));
            }
            return;
        }
        if (this.processingPackets && 
            packet instanceof ServerboundPlayerCommandPacket command && 
            command.getAction() == Action.START_SPRINTING) {
            event.cancel();
            return;
        }
        if (this.processingPackets && 
            (packet instanceof ServerboundInteractPacket || 
            packet instanceof ServerboundUseItemPacket || 
            packet instanceof ServerboundUseItemOnPacket)) {
            event.cancel();
        }
    }

    private void cleanupQueue() {
        this.delayedPackets.clear();
        this.queuedPlayer = null;
        this.queuedLevel = null;
        this.queuedConnection = null;
        this.processingPackets = false;
        this.stopTickStarted = false;
        this.stoppedTicks = 0;
    }

    @Subscribe
    public void onScreenClose(ScreenCloseEvent event) {
        if (event.getScreen() instanceof InventoryScreen) {
            this.restoreMovementKeys = true;
        }
    }

    public static Input screenInput() {
        GuiMoveModule module = getEnabled();
        boolean clickGuiOpen = ClickGuiManager.isOpen();
        if (mc.player == null) {
            return null;
        }
        if (clickGuiOpen) {
            if (ClickGuiManager.isSearchFocused() || ClickGuiManager.isCapturingBind()) {
                return null;
            }
        } else if (module == null || 
            !(module.screen() instanceof InventoryScreen || 
            module.screen() instanceof CreativeModeInventoryScreen)) {
            return null;
        }
        if (shouldStopMovement()) {
            return Input.EMPTY;
        }
        return new Input(
            isKeyDown(mc.options.keyUp), 
            isKeyDown(mc.options.keyDown), 
            isKeyDown(mc.options.keyLeft), 
            isKeyDown(mc.options.keyRight), 
            isKeyDown(mc.options.keyJump), 
            false, 
            isKeyDown(mc.options.keySprint));
    }

    private void cleanup() {
        this.cleanupQueue();
        this.restoreMovementKeys = false;
        this.inputPlayer = null;
        this.inputLevel = null;
        this.inputConnection = null;
        this.sentInput = Input.EMPTY;
    }

    private static boolean isKeyDown(KeyMapping map) {
        Key key = ((KeyMappingAccessor) map).getKey();
        return key.getType() == Type.MOUSE ? InputState.isMouseButtonDown(key.getValue()) : InputConstants.isKeyDown(key.getValue());
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (mc.player == null || mc.level == null || mc.player.connection == null) {
            this.cleanup();
            return;
        }
        if (!this.delayedPackets.isEmpty() && (!this.isSameSession() || mc.player.containerMenu != mc.player.inventoryMenu)) {
            this.cleanup();
            return;
        }
        if (!this.processingPackets && !this.delayedPackets.isEmpty() && !(this.screen() instanceof InventoryScreen)) {
            this.delayedPackets.addLast(new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
            this.beginFlush();
        }
        this.restoreHeldMovementKeys();
    }

    public GuiMoveModule() {
        super("GuiMove", "Move in inventory and apply queued item moves after closing it", ModuleCategory.MOVEMENT, -1);
        this.delayedPackets = new ArrayDeque<>();
        this.sentInput = Input.EMPTY;
    }

    private static boolean hasMovementInput(Input input) {
        return input.forward() || input.backward() || input.left() || input.right() || input.jump() || input.shift();
    }
}
