package klodovka.klaifmvp.module.impl.pve;

import java.util.Locale;
import klodovka.klaifmvp.automation.navigation.NavigationPolicy;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.server.ServerProfile;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;

public final class PveManagerModule extends Module {

    public static final PveManagerModule INSTANCE = new PveManagerModule();

    public final NumberSetting minimumToolDurability;

    public final NumberSetting minimumHealth;

    public final NumberSetting anarchy;

    public static final String SERVER_AUTO = "Auto";

    public static final String SERVER_HOLYWORLD = "HolyWorld";

    public final StringSetting homeName;

    public final NumberSetting playerRadius;

    public static final String SERVER_REALLYWORLD = "ReallyWorld";

    public final ModeSetting serverProfile;

    public final BooleanSetting currentState;

    public final StringSetting clanName;

    public static final String SERVER_FUNTIME = "FunTime";

    public final BooleanSetting pauseNearPlayers;

    public static final String SERVER_GENERIC = "Generic";

    public final BooleanSetting debugLogging;

    public final BooleanSetting rotate = this.register(new BooleanSetting("Rotate", true));

    @Override
    public boolean isToggleable() {
        return false;
    }

    public String resolvedClanName() {
        return this.clanName.getValue().trim();
    }

    public ServerProfile resolveServerProfile(Minecraft client) {
        String var2 = this.serverProfile.getValue().trim().toLowerCase(Locale.ROOT);
        return switch(var2) {
            case "generic" ->
                ServerProfile.GENERIC;
            case "funtime" ->
                ServerProfile.FUNTIME;
            case "holyworld" ->
                ServerProfile.HOLYWORLD;
            case "reallyworld" ->
                ServerProfile.REALLYWORLD;
            default ->
                ServerProfile.detect(client);
        };
    }

    private PveManagerModule() {
        super("PveManager", "Shared server, identity, rotation and safety settings for PvE", ModuleCategory.PVE, -1);
        this.serverProfile = this.register(new ModeSetting(
            "Server Profile", 
            "Auto", 
            "Auto", 
            "Generic", 
            "FunTime", 
            "HolyWorld", 
            "ReallyWorld"));
        this.homeName = this.register(new StringSetting("Home Name", "", 32));
        this.clanName = this.register(new StringSetting("Clan Name", "", 32));
        this.anarchy = this.register(new NumberSetting("Anarchy", 1.0, 1.0, 999.0, 1.0, ""));
        this.minimumHealth = this.register(new NumberSetting("Minimum Health", 12.0, 1.0, 20.0, 1.0, ""));
        this.minimumToolDurability = this.register(new NumberSetting("Minimum Tool Durability", 15.0, 1.0, 80.0, 1.0, "%"));
        this.pauseNearPlayers = this.register(new BooleanSetting("Pause Near Players", true));
        this.playerRadius = this.register(new NumberSetting(
            "Player Radius", 
            16.0, 
            0.0, 
            96.0, 
            1.0, 
            " blocks").visibleWhen(this.pauseNearPlayers::getValue));
        this.debugLogging = this.register(new BooleanSetting("Debug Logging", true));
        this.currentState = this.register(new BooleanSetting("Current State", false));
    }

    public NavigationPolicy configureNavigation(NavigationPolicy navigationPolicy) {
        return navigationPolicy.withViewRotation(this.rotate.getValue());
    }

    public int resolvedAnarchy() {
        return this.anarchy.getValue().intValue();
    }

    @Override
    public boolean supportsBinds() {
        return false;
    }

    public String resolvedHomeName() {
        return this.homeName.getValue().trim();
    }
}
