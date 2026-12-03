package klodovka.klaifmvp.module.impl.pve;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.Optional;
import java.util.regex.Pattern;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.auth.ServerAuthPrompt;
import klodovka.klaifmvp.automation.auth.ServerAuthPrompt.Prompt;
import klodovka.klaifmvp.automation.auth.ServerCredentialStore;
import klodovka.klaifmvp.automation.auth.ServerCredentialStore.Scope;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

public final class AutoAuthModule extends AutomationModule {

    private ClientPacketListener connection;

    public static final String MODE_GENERATED = "Generated";

    private final ArrayDeque<Prompt> pendingPrompts;

    public final NumberSetting cooldown;

    private final ServerCredentialStore credentialStore;

    private static final long RESOURCE_RETRY_MILLIS = 250L;

    private final EnumSet<Prompt> handledPrompts;

    public final ModeSetting passwordMode = this.register(new ModeSetting("Mode", "Generated", "Generated", "Custom Password"));

    private static final Pattern SAFE_PASSWORD = Pattern.compile("[A-Za-z0-9!@#$%^&*()_+\\-=.,:?~]{4,64}");

    private long nextActionAt;

    private static final long CREDENTIAL_RETRY_MILLIS = 5000L;

    public final StringSetting customPassword = this.register(this.customPasswordSetting());

    public static final String MODE_CUSTOM = "Custom Password";

    static boolean isValidPassword(String var0) {
        return var0 != null && SAFE_PASSWORD.matcher(var0).matches();
    }

    private void syncConnection(Minecraft client) {
        ClientPacketListener connection = client.getConnection();
        if (connection != this.connection) {
            this.connection = connection;
            this.pendingPrompts.clear();
            this.handledPrompts.clear();
            this.nextActionAt = 0L;
        }
    }

    private Optional<String> resolvePassword(Scope scope) throws IOException, GeneralSecurityException {
        if (this.passwordMode.is("Generated")) {
            return Optional.of(this.credentialStore.generatedPassword(scope));
        } else {
            String var2 = this.customPassword.getValue();
            if (!var2.isEmpty()) {
                if (!isValidPassword(var2)) {
                    return Optional.empty();
                } else {
                    this.credentialStore.saveCustomPassword(scope, var2);
                    this.customPassword.setValue("");
                    return Optional.of(var2);
                }
            } else {
                return this.credentialStore.loadCustomPassword(scope).filter(AutoAuthModule::isValidPassword);
            }
        }
    }

    @Override
    protected void onPveDisable() {
        this.resetRuntimeState();
        this.customPassword.setValue("");
    }

    private void resetRuntimeState() {
        this.connection = null;
        this.pendingPrompts.clear();
        this.handledPrompts.clear();
        this.nextActionAt = 0L;
        AutomationCoordinator.INSTANCE.release(this);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        this.syncConnection(client);
        if (client.player != null && client.level != null && client.getCurrentServer() != null && this.connection != null) {
            Prompt prompt = this.nextPrompt();
            if (prompt != null) {
                long var4 = System.currentTimeMillis();
                if (var4 >= this.nextActionAt) {
                    Scope scope2 = scope(client);
                    Optional optional;
                    try {
                        optional = this.resolvePassword(scope2);
                    } catch (GeneralSecurityException | IOException failure) {
                        this.nextActionAt = var4 + 5000L;
                        return;
                    }
                    if (optional.isEmpty()) {
                        this.nextActionAt = var4 + 5000L;
                    } else if (!this.claim(AutomationResource.CHAT)) {
                        this.nextActionAt = var4 + 250L;
                    } else {
                        String var8 = command(prompt, (String) optional.get());
                        boolean var9 = false;
                        try {
                            client.player.connection.sendCommand(var8);
                            var9 = true;
                        } catch (RuntimeException failure2) {
                            this.nextActionAt = var4 + 250L;
                        } finally {
                            AutomationCoordinator.INSTANCE.release(this);
                        }
                        if (var9) {
                            this.pendingPrompts.removeFirstOccurrence(prompt);
                            this.handledPrompts.add(prompt);
                            this.nextActionAt = var4 + Math.round(this.cooldown.getValue() * 1000.0);
                        }
                    }
                }
            }
        }
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntimeState();
    }

    static String incomingText(Packet<?> packet) {
        if (packet instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            return clientboundSystemChatPacket.content().getString();
        } else if (packet instanceof ClientboundDisguisedChatPacket clientboundDisguisedChatPacket) {
            return clientboundDisguisedChatPacket.message().getString();
        } else {
            return packet instanceof ClientboundPlayerChatPacket clientboundPlayerChatPacket ? clientboundPlayerChatPacket.unsignedContent()
                .map(Component::getString)
                .orElseGet(() -> clientboundPlayerChatPacket.body()
                .content()) : null;
        }
    }

    AutoAuthModule(ServerCredentialStore credentialStore) {
        super("AutoAuth", "Automatically responds to server login and registration prompts", -1, AutomationPriority.FEATURE);
        this.cooldown = this.register(new NumberSetting("Cooldown", 3.0, 1.0, 15.0, 0.5, " s"));
        this.pendingPrompts = new ArrayDeque<>();
        this.handledPrompts = EnumSet.noneOf(Prompt.class);
        this.credentialStore = credentialStore;
    }

    private Prompt nextPrompt() {
        while (!this.pendingPrompts.isEmpty() && this.handledPrompts.contains(this.pendingPrompts.peekFirst())) {
            this.pendingPrompts.removeFirst();
        }
        return this.pendingPrompts.peekFirst();
    }

    public AutoAuthModule() {
        this(new ServerCredentialStore());
    }

    private void enqueue(Minecraft client, Prompt prompt) {
        this.syncConnection(client);
        if (this.connection != null && !this.handledPrompts.contains(prompt) && !this.pendingPrompts.contains(prompt)) {
            this.pendingPrompts.addLast(prompt);
        }
    }

    private StringSetting customPasswordSetting() {
        StringSetting stringSetting = new StringSetting("Password", "", 64).secret();
        stringSetting.nonPersistent();
        stringSetting.visibleWhen(() -> this.passwordMode.is("Custom Password"));
        return stringSetting;
    }

    private static String command(Prompt prompt, String var1) {
        return switch(prompt) {
            case LOGIN ->
                "login " + var1;
            case REGISTER ->
                "register " + var1 + " " + var1;
        };
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.resetRuntimeState();
        this.customPassword.setValue("");
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.resetRuntimeState();
    }

    private static Scope scope(Minecraft client) {
        ServerData currentServer = client.getCurrentServer();
        String account = client.player != null ? client.player.getGameProfile().name() : client.getUser().getName();
        return new Scope(currentServer.ip, account);
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            String var2 = incomingText(event.getPacket());
            var optional = ServerAuthPrompt.parse(var2);
            if (!optional.isEmpty()) {
                Minecraft client = Minecraft.getInstance();
                client.execute(() -> {
                    if (this.isEnabled()) {
                        this.enqueue(client, (Prompt) optional.get());
                    }
                });
            }
        }
    }
}
