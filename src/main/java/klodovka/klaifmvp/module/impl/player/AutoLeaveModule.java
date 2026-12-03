package klodovka.klaifmvp.module.impl.player;

import java.util.List;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.RoleFinder;
import klodovka.klaifmvp.automation.SafeCommand;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

public final class AutoLeaveModule extends AutomationModule {

    private long clearStartedAt;

    public final ModeSetting action = this.register(new ModeSetting("Action", "Server Command", "Disconnect", "Server Command"));

    public final MultiSelectSetting conditions;

    private ClientPacketListener connection;

    private boolean dangerLatched;

    public static final String CONDITION_LOW_HEALTH = "Low Health";

    private long nextActionAt;

    public final NumberSetting leaveDistance;

    public static final String CONDITION_NEARBY_PLAYER = "Nearby Player";

    public static final String CONDITION_MODERATOR = "Moderator";

    public final NumberSetting cooldown;

    public static final String ACTION_DISCONNECT = "Disconnect";

    private static final long CLEAR_DEBOUNCE_MILLIS = 500L;

    public final StringSetting command = this.register(this.commandSetting());

    public static final String ACTION_SERVER_COMMAND = "Server Command";

    public final NumberSetting minimumHealth;

    private boolean hasDanger(Minecraft client, LocalPlayer player, ClientLevel level) {
        if (this.conditions.isSelected("Low Health") && player.getHealth() <= this.minimumHealth.getValue().floatValue()) {
            return true;
        } else {
            return this.conditions.isSelected("Moderator") && 
                RoleFinder.find(client, player)
                .isPresent() ? true : this.conditions.isSelected("Nearby Player") && 
                nearbyNonFriend(player, level, this.leaveDistance.getValue());
        }
    }

    private void clearLatchAfterDebounce(long clearStartedAt) {
        if (!this.dangerLatched) {
            this.clearStartedAt = 0L;
        } else if (this.clearStartedAt == 0L) {
            this.clearStartedAt = clearStartedAt;
        } else {
            if (clearStartedAt - this.clearStartedAt >= 500L) {
                this.dangerLatched = false;
                this.clearStartedAt = 0L;
            }
        }
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntimeState();
    }

    // $VF: Removed empty exception range
    private boolean performAction(Minecraft client, LocalPlayer player) {
        if (this.action.is("Disconnect")) {
            client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
            return true;
        } else {
            var optional = SafeCommand.normalize(this.command.getValue());
            if (!optional.isEmpty() && this.claim(AutomationResource.CHAT)) {
                boolean var5;
                try {
                    player.connection.sendCommand((String) optional.get());
                    return true;
                } catch (RuntimeException failure) {
                    var5 = false;
                } finally {
                    AutomationCoordinator.INSTANCE.release(this);
                }
                return var5;
            } else {
                return false;
            }
        }
    }

    private void syncConnection(Minecraft client) {
        ClientPacketListener connection = client.getConnection();
        if (connection != this.connection) {
            this.connection = connection;
            this.clearDebounceState();
            AutomationCoordinator.INSTANCE.release(this);
        }
    }

    static boolean nearbyNonFriend(LocalPlayer player, ClientLevel level, double var2) {
        double var4 = var2 * var2;
        for (Player player2 : level.players()) {
            if (player2 != player && 
                !player2.getUUID()
                .equals(player.getUUID()) && 
                player2.isAlive() && 
                !player2.isCreative() && 
                !player2.isSpectator() && 
                !FriendManager.INSTANCE.isFriend(player2.getGameProfile()
                .name()) && 
                player.distanceToSqr(player2) <= var4) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.resetRuntimeState();
    }

    private StringSetting commandSetting() {
        return new StringSetting("Command", "/hub", 64).visibleWhen(() -> this.action.is("Server Command"));
    }

    public AutoLeaveModule() {
        super("AutoLeave", "Leaves when health, nearby players, or moderator presence becomes unsafe", ModuleCategory.PLAYER, -1, AutomationPriority.EMERGENCY);
        this.conditions = this.register(new MultiSelectSetting(
            "Conditions", 
            List.of("Low Health", "Moderator", "Nearby Player"), 
            "Low Health", 
            "Moderator", 
            "Nearby Player"));
        this.minimumHealth = this.register(new NumberSetting(
            "Minimum Health", 
            5.0, 
            1.0, 
            20.0, 
            0.5, 
            " HP").visibleWhen(() -> this.conditions.isSelected("Low Health")));
        this.leaveDistance = this.register(new NumberSetting(
            "Trigger Distance", 
            10.0, 
            1.0, 
            100.0, 
            1.0, 
            " blocks").visibleWhen(() -> this.conditions.isSelected("Nearby Player")));
        this.cooldown = this.register(new NumberSetting("Cooldown", 5.0, 1.0, 30.0, 1.0, " s"));
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        this.syncConnection(client);
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player != null && level != null && client.getConnection() != null && client.getCurrentServer() != null) {
            long clearStartedAt = System.currentTimeMillis();
            if (!player.isCreative() && !player.isSpectator()) {
                boolean hasDanger = this.hasDanger(client, player, level);
                if (!hasDanger) {
                    this.clearLatchAfterDebounce(clearStartedAt);
                } else {
                    this.clearStartedAt = 0L;
                    if (!this.dangerLatched && clearStartedAt >= this.nextActionAt) {
                        if (this.performAction(client, player)) {
                            this.dangerLatched = true;
                            this.nextActionAt = clearStartedAt + Math.round(this.cooldown.getValue() * 1000.0);
                        }
                    }
                }
            } else {
                this.clearLatchAfterDebounce(clearStartedAt);
            }
        }
    }

    private void clearDebounceState() {
        this.dangerLatched = false;
        this.clearStartedAt = 0L;
        this.nextActionAt = 0L;
    }

    @Override
    protected void onPveDisable() {
        this.resetRuntimeState();
    }

    private void resetRuntimeState() {
        this.connection = null;
        this.clearDebounceState();
        AutomationCoordinator.INSTANCE.release(this);
    }
}
