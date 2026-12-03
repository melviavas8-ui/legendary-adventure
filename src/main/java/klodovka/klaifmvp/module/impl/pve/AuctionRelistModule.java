package klodovka.klaifmvp.module.impl.pve;

import klodovka.klaifmvp.automation.AuctionLore;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.ContainerActions;
import klodovka.klaifmvp.automation.ServerAmounts;
import klodovka.klaifmvp.automation.ServerChatText;
import klodovka.klaifmvp.automation.ServerCommands;
import klodovka.klaifmvp.automation.StateMachine;
import klodovka.klaifmvp.automation.TickRateLimiter;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.server.ServerAdapter;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.server.ServerProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

public final class AuctionRelistModule extends AutomationModule {

    private final StateMachine<State> machine = new StateMachine<>(State.WAIT);

    private long lastTick;

    private final TickRateLimiter commandCooldown = new TickRateLimiter();

    private static final long MENU_TIMEOUT_TICKS = 80L;

    private static final long CYCLE_TICKS = 1200L;

    private long nextCycleTick;

    private int ownedContainerId = -1;

    private boolean resourcesClaimed;

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.resetRuntime(false);
    }

    private void waitForStorageMenu(Minecraft client, long enteredTick) {
        if (this.machine.ticksInState(enteredTick) > 80L) {
            this.finishCycle(client, enteredTick);
        } else if (ContainerActions.titleContains(client, "хранилище", "storage")) {
            AbstractContainerMenu abstractContainerMenu = client.player.containerMenu;
            int containerSlot = ContainerActions.findContainerSlot(abstractContainerMenu, stack -> AuctionLore.containsAny(
                stack, 
                "перевыставить", 
                "перевыстав", 
                "выставить снова", 
                "relist"));
            if (containerSlot < 0) {
                if (this.machine.ticksInState(enteredTick) >= 10L) {
                    this.ownedContainerId = abstractContainerMenu.containerId;
                    this.machine.transition(State.CLOSING, enteredTick);
                }
            } else {
                this.ownedContainerId = abstractContainerMenu.containerId;
                if (ContainerActions.click(client, abstractContainerMenu, containerSlot, 0, ContainerInput.PICKUP)) {
                    this.machine.transition(State.CLOSING, enteredTick);
                }
            }
        }
    }

    private static boolean isPlayerMoving(Minecraft client) {
        return client.player != null && client.player.getDeltaMovement().horizontalDistanceSqr() > 0.0025;
    }

    private void waitForAuctionMenu(Minecraft client, long enteredTick) {
        if (this.machine.ticksInState(enteredTick) > 80L) {
            this.finishCycle(client, enteredTick);
        } else if (ContainerActions.titleContains(client, "аукцион", "auction")) {
            AbstractContainerMenu abstractContainerMenu = client.player.containerMenu;
            int containerSlot = ContainerActions.findContainerSlot(abstractContainerMenu, stack -> AuctionLore.containsAny(
                stack, 
                "хранилище", 
                "storage", 
                "истекшие", 
                "expired", 
                "снятые товары"));
            if (containerSlot >= 0) {
                this.ownedContainerId = abstractContainerMenu.containerId;
                if (ContainerActions.click(client, abstractContainerMenu, containerSlot, 0, ContainerInput.PICKUP)) {
                    this.machine.transition(State.WAIT_STORAGE_MENU, enteredTick);
                }
            }
        }
    }

    private void beginCycle(long enteredTick) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.gui.screen() == null && client.player.containerMenu == client.player.inventoryMenu) {
            if (!this.claim(AutomationResource.INVENTORY, AutomationResource.SCREEN, AutomationResource.CHAT)) {
                this.nextCycleTick = enteredTick + 10L;
            } else {
                this.resourcesClaimed = true;
                this.machine.transition(State.OPEN_AUCTION, enteredTick);
            }
        } else {
            this.nextCycleTick = enteredTick + 20L;
        }
    }

    @Override
    protected void onPveDisable() {
        this.resetRuntime(true);
    }

    private void finishCycle(Minecraft client, long enteredTick) {
        if (this.isRecognizedMenu(client)) {
            ContainerActions.closeOwned(client, this.ownedContainerId);
        }
        this.ownedContainerId = -1;
        this.nextCycleTick = enteredTick + 1200L;
        this.machine.transition(State.WAIT, enteredTick);
        if (this.resourcesClaimed) {
            this.resourcesClaimed = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntime(false);
        this.nextCycleTick = this.lastTick + 1200L;
    }

    private boolean isRecognizedMenu(Minecraft client) {
        return ContainerActions.currentContainerId(client) == this.ownedContainerId && 
            ContainerActions.titleContains(
            client, 
            "аукцион", 
            "auction", 
            "хранилище", 
            "storage");
    }

    private void openAuction(Minecraft client, long enteredTick) {
        if (this.commandCooldown.ready(enteredTick)) {
            ServerAdapter serverAdapter = ServerAdapters.current();
            serverAdapter.auctionCommand().flatMap(ServerCommands::auctionRoot).ifPresentOrElse(var5 -> {
                serverAdapter.sendCommand(client.player, var5);
                this.commandCooldown.tryAcquire(enteredTick, 40L);
                this.machine.transition(State.WAIT_AUCTION_MENU, enteredTick);
            }, () -> this.finishCycle(client, enteredTick));
        }
    }

    public AuctionRelistModule() {
        super("AuctionRelist", "Periodically relists expired auction items", -1, AutomationPriority.FEATURE);
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            String var2 = ServerChatText.incomingText(event.getPacket());
            if (var2 != null && 
                ServerAmounts.containsAny(
                var2, 
                "аукцион недоступен", 
                "auction is unavailable", 
                "не удалось открыть аукцион", 
                "слишком часто")) {
                Minecraft.getInstance().execute(() -> {
                    if (this.isEnabled()) {
                        this.finishCycle(Minecraft.getInstance(), this.lastTick);
                    }
                });
            }
        }
    }

    private void resetRuntime(boolean var1) {
        Minecraft client = Minecraft.getInstance();
        if (var1 && this.isRecognizedMenu(client)) {
            ContainerActions.closeOwned(client, this.ownedContainerId);
        }
        this.machine.reset(0L);
        this.commandCooldown.reset();
        this.ownedContainerId = -1;
        if (this.resourcesClaimed) {
            this.resourcesClaimed = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
        this.nextCycleTick = 1200L;
        this.lastTick = 0L;
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.resetRuntime(true);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.player != null && client.level != null) {
            long lastTick = client.level.getGameTime();
            this.lastTick = lastTick;
            if (ServerAdapters.current().profile() == ServerProfile.FUNTIME) {
                switch((State) this.machine.state()) {
                    case WAIT:
                        if (lastTick >= this.nextCycleTick && !isPlayerMoving(client)) {
                            this.beginCycle(lastTick);
                        }
                        break;
                    case WAIT_STORAGE_MENU:
                        this.openAuction(client, lastTick);
                        break;
                    case OPEN_AUCTION:
                        this.waitForAuctionMenu(client, lastTick);
                        break;
                    case WAIT_AUCTION_MENU:
                        this.waitForStorageMenu(client, lastTick);
                        break;
                    case CLOSING:
                        if (this.machine.ticksInState(lastTick) >= 6L) {
                            this.finishCycle(client, lastTick);
                        }
                }
            } else {
                if (this.resourcesClaimed || !this.machine.is(State.WAIT)) {
                    this.finishCycle(client, lastTick);
                }
            }
        }
    }

    static enum State {

        WAIT, OPEN_AUCTION, WAIT_AUCTION_MENU, WAIT_STORAGE_MENU, CLOSING
    }
}
