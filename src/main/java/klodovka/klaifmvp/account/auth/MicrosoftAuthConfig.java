package klodovka.klaifmvp.account.auth;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public final class MicrosoftAuthConfig {

    public static final String CLIENT_ID = "54fd49e4-2103-4044-9603-2b028c814ec3";

    public static final String USER_AGENT = "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)";

    public static final Duration TIMEOUT = Duration.ofSeconds(20L);

    private static final ScheduledExecutorService EXECUTOR = Executors.newScheduledThreadPool(4, var0 -> {
        Thread var1 = new Thread(var0, "Daamky Microsoft auth");
        var1.setDaemon(true);
        return var1;
    });

    public static ScheduledExecutorService executor() {
        return EXECUTOR;
    }

    private MicrosoftAuthConfig() {
    }
}
