package klodovka.klaifmvp.discord;

import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class DiscordPresence {

    private final Object lifecycleLock = new Object();

    private final DiscordRichPresence presence = new DiscordRichPresence();

    private final DiscordEventHandlers handlers = new DiscordEventHandlers();

    private volatile boolean running;

    public static final DiscordPresence INSTANCE = new DiscordPresence();

    private DiscordRpcLibrary rpc;

    private Thread updateThread;

    private static final String SITE_URL = "https://daamkydlc.fun/";

    private static final String APPLICATION_ID = "1546203547874369556";

    private static final String RPC_IMAGE_URL = "https://i.imgur.com/NgzcMaQ.gif";

    private static final String TELEGRAM_URL = "https://t.me/daamky_dlc";

    private Thread callbackThread;

    public void start() {
        synchronized (this.lifecycleLock) {
            if (!UnhookState.isActive()) {
                if (!this.running) {
                    try {
                        this.rpc = DiscordNativeLibrary.load();
                        this.rpc.Discord_Initialize("1546203547874369556", this.handlers, true, "");
                        this.presence.startTimestamp = System.currentTimeMillis() / 1000L;
                        this.running = true;
                        this.updatePresence();
                        this.updateThread = daemon("Discord-RPC-Updater", this::presenceLoop);
                        this.callbackThread = daemon("Discord-RPC-Callbacks", this::callbackLoop);
                        this.updateThread.start();
                        this.callbackThread.start();
                    } catch (Throwable failure) {
                        this.running = false;
                        this.rpc = null;
                    }
                }
            }
        }
    }

    private static String activityText() {
        Minecraft client = Minecraft.getInstance();
        if (client.hasSingleplayerServer()) {
            return "Playing on Singleplayer";
        } else {
            ServerData currentServer = client.getCurrentServer();
            return currentServer != null && 
                currentServer.ip != null && 
                !currentServer.ip.isBlank() ? "Playing on " + currentServer.ip : "Watching Main Menu";
        }
    }

    private static void interrupt(Thread thread) {
        if (thread != null && thread != Thread.currentThread()) {
            thread.interrupt();
        }
    }

    public boolean isRunning() {
        return this.running;
    }

    private static String value(String var0, String var1) {
        return var0 != null && !var0.isBlank() ? var0 : var1;
    }

    private void updatePresence() {
        synchronized (this.lifecycleLock) {
            if (this.running && this.rpc != null) {
                UserProfile userProfile = UserProfile.getInstance();
                String partyId = value(userProfile.profile("username"), "Unknown");
                String var4 = value(userProfile.profile("uid"), "0");
                String var5 = value(userProfile.profile("role"), "Unknown");
                this.presence.details = "Build: 26.3 Fabric";
                this.presence.state = activityText();
                this.presence.partyId = partyId;
                this.presence.partySize = 1;
                this.presence.partyMax = 2;
                this.presence.partyPrivacy = "1";
                this.presence.joinSecret = "daamky-party:" + var4;
                this.presence.instance = 1;
                this.presence.largeImageKey = "https://i.imgur.com/NgzcMaQ.gif";
                this.presence.largeImageText = var5 + "(" + var4 + ")";
                this.presence.button_label_1 = "Telegram";
                this.presence.button_url_1 = "https://t.me/daamky_dlc";
                this.presence.button_label_2 = "Site";
                this.presence.button_url_2 = "https://daamkydlc.fun/";
                this.rpc.Discord_UpdatePresence(this.presence);
            }
        }
    }

    private DiscordPresence() {
        this.handlers.joinGame = var0 -> {
        };
    }

    public void stop() {
        synchronized (this.lifecycleLock) {
            this.running = false;
            interrupt(this.updateThread);
            interrupt(this.callbackThread);
            this.updateThread = null;
            this.callbackThread = null;
            if (this.rpc != null) {
                try {
                    this.rpc.Discord_ClearPresence();
                    this.rpc.Discord_Shutdown();
                } catch (Throwable failure) {
                }
                this.rpc = null;
            }
        }
    }

    private static Thread daemon(String var0, Runnable runnable) {
        Thread thread = new Thread(runnable, var0);
        thread.setDaemon(true);
        return thread;
    }

    private void presenceLoop() {
        while (this.running) {
            try {
                Thread.sleep(2000L);
                if (this.running) {
                    this.updatePresence();
                }
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
                return;
            } catch (Throwable failure2) {
                this.stop();
                return;
            }
        }
    }

    public void startAsync() {
        Thread thread = new Thread(() -> {
            try {
                Thread.sleep(200L);
                this.start();
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
            }
        }, "Discord-RPC-Starter");
        thread.setDaemon(true);
        thread.start();
    }

    private void callbackLoop() {
        while (this.running) {
            try {
                synchronized (this.lifecycleLock) {
                    if (!this.running || this.rpc == null) {
                        return;
                    }
                    this.rpc.Discord_RunCallbacks();
                }
                Thread.sleep(15000L);
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
                return;
            } catch (Throwable failure2) {
                this.stop();
                return;
            }
        }
    }
}
