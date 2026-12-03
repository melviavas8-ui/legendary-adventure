package klodovka.klaifmvp.module.impl.pve;

import java.util.OptionalLong;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.ScoreboardBalance;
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
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;

public final class ClanInvestModule extends AutomationModule {

    private long lastTick;

    private static final long CONFIRMATION_TIMEOUT_TICKS = 80L;

    private final TickRateLimiter commandCooldown;

    public final StringSetting currencyThreshold = this.register(new StringSetting("Currency Threshold", "1000000"));

    public final NumberSetting investPercentage = this.register(new NumberSetting("Invest Percentage", 30.0, 1.0, 100.0, 1.0, "%"));

    private long pendingAmount;

    private final StateMachine<State> machine = new StateMachine<>(State.ARMED);

    private static final long COMMAND_COOLDOWN_TICKS = 100L;

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.player != null && client.level != null) {
            long lastTick = client.level.getGameTime();
            this.lastTick = lastTick;
            if (ServerAdapters.current().profile() == ServerProfile.FUNTIME) {
                if (this.machine.is(State.WAITING_CONFIRMATION) && this.machine.ticksInState(lastTick) >= 80L) {
                    this.pendingAmount = 0L;
                    this.machine.transition(State.ARMED, lastTick);
                }
                int var5 = this.positiveThreshold();
                if (var5 > 0) {
                    OptionalLong optionalLong = ScoreboardBalance.read(client.player);
                    if (!optionalLong.isEmpty()) {
                        long asLong = optionalLong.getAsLong();
                        if (asLong < var5) {
                            this.pendingAmount = 0L;
                            this.machine.transition(State.ARMED, lastTick);
                        } else if (this.machine.is(State.ARMED) && this.commandCooldown.ready(lastTick)) {
                            long var9 = Math.min(2147483647L, asLong);
                            long pendingAmount = Math.max(1L, Math.min(2147483647L, var9 * Math.round(this.investPercentage.getValue()) / 100L));
                            ServerCommands.clanInvest(pendingAmount).ifPresent(var6x -> {
                                if (!this.claim(AutomationResource.CHAT)) {
                                    this.commandCooldown.defer(lastTick, 5L);
                                } else {
                                    try {
                                        ServerAdapter serverAdapter = ServerAdapters.current();
                                        serverAdapter.sendCommand(client.player, var6x);
                                        this.pendingAmount = pendingAmount;
                                        this.machine.transition(State.WAITING_CONFIRMATION, lastTick);
                                        this.commandCooldown.tryAcquire(lastTick, 100L);
                                    } finally {
                                        AutomationCoordinator.INSTANCE.release(this);
                                    }
                                }
                            });
                        }
                    }
                }
            }
        }
    }

    private void resetRuntime() {
        this.machine.reset(0L);
        this.commandCooldown.reset();
        this.pendingAmount = 0L;
        this.lastTick = 0L;
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            String var2 = ServerChatText.incomingText(event.getPacket());
            if (var2 != null) {
                String var3 = ServerAmounts.normalize(var2);
                Minecraft.getInstance().execute(() -> this.handleChat(var3));
            }
        }
    }

    private void handleChat(String var1) {
        if (this.isEnabled()) {
            if (!ServerAmounts.containsAny(var1, "/clan create - создать клан", "you are not in a clan") && 
                !ServerAmounts.containsAny(var1, "вы не можете пополнить баланс клана", "cannot deposit to the clan")) {
                if (this.machine.is(State.WAITING_CONFIRMATION) && 
                    ServerAmounts.containsAny(var1, "пополнил баланс казны", "clan treasury", "clan balance")) {
                    this.pendingAmount = 0L;
                    this.machine.transition(State.LATCHED, this.lastTick);
                }
            } else {
                this.setEnabled(false);
            }
        }
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.resetRuntime();
    }

    @Override
    protected void onPveDisable() {
        this.resetRuntime();
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.resetRuntime();
    }

    public ClanInvestModule() {
        super("ClanInvest", "Invests a percentage of the displayed balance after a threshold", -1, AutomationPriority.FEATURE);
        this.commandCooldown = new TickRateLimiter();
    }

    // $VF: Removed empty exception range
    private int positiveThreshold() {
        String var1 = this.currencyThreshold.getValue();
        if (var1 != null && var1.matches("\\d+")) {
            try {
                int var2 = Integer.parseInt(var1);
                return var2 > 0 ? var2 : -1;
            } catch (NumberFormatException failure) {
                return -1;
            }
        } else {
            return -1;
        }
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntime();
    }

    static enum State {

        ARMED, WAITING_CONFIRMATION, LATCHED
    }
}
