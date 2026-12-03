package klodovka.klaifmvp.module.impl.misc;

import java.util.Set;
import java.util.UUID;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.dance.DanceAudio;
import klodovka.klaifmvp.dance.DanceController;
import klodovka.klaifmvp.dance.EmoteWheelScreen;
import klodovka.klaifmvp.dance.SpeakingNameTag;
import klodovka.klaifmvp.dance.VoicePhrasePlayback;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.irc.IrcClient;
import klodovka.klaifmvp.irc.IrcClient.Message;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.network.presence.DancePresenceClient;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.voice.MicrophoneDevice;
import klodovka.klaifmvp.voice.ProximityVoice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class GlobalsModule extends Module {

    public final MultiSelectSetting actions = this.register(new MultiSelectSetting(
        "Что делать", 
        Set.of("Игроки Daamky", "Косметика", "Танцы", "Фразы"), 
        "Игроки Daamky", 
        "Косметика", 
        "IRC Chat", 
        "Танцы", 
        "Фразы", 
        "Голосовой чат"));

    private static final int HEARTBEAT_INTERVAL_TICKS = 100;

    public final ModeSetting ircType;

    public final ButtonSetting refreshMicrophones;

    private long lastIrcRevision;

    public static final String DANCES = "Танцы";

    public static final String VOICE_CHAT = "Голосовой чат";

    public static final String IRC_CHAT = "IRC Chat";

    public static final String DAAMKY_PLAYERS = "Игроки Daamky";

    public static final String COSMETICS = "Косметика";

    public static final String IRC_TYPE_INTERFACE = "Интерфейс";

    public static final String PHRASES = "Фразы";

    public final BindSetting danceBind = this.register(new BindSetting("Бинд танцев и фраз", 10).visibleWhen(() -> this.actions.isSelected("Танцы") || 
        this.actions.isSelected("Фразы")));

    private int heartbeatTicks;

    public final NumberSetting danceMusicVolume;

    private boolean presenceEnabled;

    public final NumberSetting voiceMicrophoneBoost;

    public final ModeSetting ircMicrophone;

    public final MouseBindSetting voiceBind;

    public static final String IRC_TYPE_TEXT = "Текстовый";

    public final ButtonSetting voiceDiagnostics;

    public final NumberSetting voiceVolume;

    public final NumberSetting phraseVolume = this.register(new NumberSetting(
        "Громкость фраз", 
        75.0, 
        0.0, 
        100.0, 
        5.0, 
        "%").visibleWhen(() -> this.actions.isSelected("Фразы")));

    public static boolean isIrcInterfaceMode() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled != null && enabled.actions.isSelected("IRC Chat") && enabled.ircType.is("Интерфейс");
    }

    @Override
    public void onEnable() {
        this.heartbeatTicks = 100;
        this.presenceEnabled = false;
        this.lastIrcRevision = -1L;
        this.refreshMicrophones();
    }

    public static boolean isIrcTextMode() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled != null && enabled.actions.isSelected("IRC Chat") && enabled.ircType.is("Текстовый");
    }

    @Override
    public void onDisable() {
        ProximityVoice.clear();
        DanceController.reset();
        VoicePhrasePlayback.clear();
        DanceAudio.clear();
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() instanceof EmoteWheelScreen) {
            client.setScreenAndShow(null);
        }
        this.presenceEnabled = false;
        DancePresenceClient.INSTANCE.leave();
    }

    private void displayIrcMessage(Message message) {
        MutableComponent text = Component.empty();
        text.append(Component.literal("[IRC] ").withStyle(Style.EMPTY.withColor(AccentColors.getAccent() & 16777215)));
        String var3 = message.role();
        if (var3 != null && !var3.isEmpty()) {
            int var4 = switch(var3) {
                case "Owner", "Admin" ->
                    16739444;
                case "Designer", "Media", "Beta" ->
                    14263807;
                default ->
                    12499645;
            };
            text.append(Component.literal(var3).withStyle(Style.EMPTY.withColor(var4)));
            text.append(Component.literal(" | ").withStyle(Style.EMPTY.withColor(8947848)));
        }
        text.append(Component.literal(message.username()).withStyle(Style.EMPTY.withColor(16777215)));
        text.append(Component.literal(": ").withStyle(Style.EMPTY.withColor(8947848)));
        text.append(Component.literal(message.text()).withStyle(Style.EMPTY.withColor(11184810)));
        ChatMessages.addText(text);
    }

    @Subscribe(priority = 1000)
    public void onDanceKey(KeyboardInputEvent event) {
        if (this.handleDanceBind(BindSetting.key(event.getKey()), event.getAction())) {
            event.cancel();
        }
    }

    public static boolean isCosmeticsEnabled() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled != null && enabled.actions.isSelected("Косметика");
    }

    public static boolean shouldMark(UUID uUID) {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        if (enabled != null && enabled.actions.isSelected("Игроки Daamky")) {
            try {
                return DancePresenceClient.INSTANCE.isOnline(uUID);
            } catch (LinkageError | RuntimeException failure) {
                return false;
            }
        } else {
            return false;
        }
    }

    public static float danceMusicVolume() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled == null ? 0.0F : enabled.danceMusicVolume.getValue().floatValue() / 100.0F;
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (isPhrasesEnabled() || isVoiceEnabled()) {
            SpeakingNameTag.renderAboveVanillaTags(event);
        }
        Minecraft client = event.getClient();
        if (client.player != null && 
            client.gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            ProximityVoice.isSpeaking(client.player.getUUID())) {
            SpeakingNameTag.draw(client.getWindow().getGuiScaledWidth() / 2.0F, client.getWindow().getGuiScaledHeight() - 65, 0.65F);
        }
    }

    private boolean handleDanceBind(int openingBind, int var2) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() instanceof EmoteWheelScreen emoteWheelScreen) {
            if (!emoteWheelScreen.isOpeningBind(openingBind)) {
                return false;
            } else {
                if (var2 == 0) {
                    emoteWheelScreen.choose();
                }
                return true;
            }
        } else if (this.danceBind.matchesCode(openingBind) && 
            (isDancesEnabled() || 
            isPhrasesEnabled()) && 
            var2 == 1 && 
            client.gui.screen() == null && 
            client.player != null && 
            client.player.isAlive() && 
            !client.player.isSpectator() && 
            !ClickGuiManager.isOpen()) {
            client.setScreenAndShow(new EmoteWheelScreen(openingBind));
            return true;
        } else {
            return false;
        }
    }

    public static boolean isDancesEnabled() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled != null && enabled.actions.isSelected("Танцы");
    }

    @Subscribe(priority = 1100)
    public void onVoiceKey(KeyboardInputEvent event) {
        if (ProximityVoice.handleInput(this, BindSetting.key(event.getKey()), event.getAction())) {
            event.cancel();
        }
    }

    public GlobalsModule() {
        super("Globals", "Синхронизация между игроками Daamky", ModuleCategory.MISC, -1);
        this.danceMusicVolume = this.register(new NumberSetting(
            "Музыка танцев", 
            35.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.actions.isSelected("Танцы")));
        this.voiceBind = this.register(new MouseBindSetting("Кнопка голосового чата", 25).visibleWhen(() -> this.actions.isSelected("Голосовой чат")));
        this.voiceVolume = this.register(new NumberSetting(
            "Громкость голосов", 
            100.0, 
            0.0, 
            200.0, 
            5.0, 
            "%").visibleWhen(() -> this.actions.isSelected("Голосовой чат")));
        this.voiceMicrophoneBoost = this.register(new NumberSetting(
            "Усиление микрофона", 
            1.0, 
            0.25, 
            4.0, 
            0.25, 
            "x").visibleWhen(() -> this.actions.isSelected("Голосовой чат")));
        this.voiceDiagnostics = this.register(new ButtonSetting("Проверка голосового чата", "Проверить", ProximityVoice::showDiagnostics).visibleWhen(() -> this.actions.isSelected("Голосовой чат")));
        this.ircType = this.register(new ModeSetting("Тип IRC", "Интерфейс", "Текстовый", "Интерфейс").visibleWhen(() -> this.actions.isSelected("IRC Chat")));
        this.ircMicrophone = this.register(new ModeSetting("Микрофон", "По умолчанию", MicrophoneDevice.labels()
            .toArray(new String[0])).visibleWhen(() -> this.actions.isSelected("IRC Chat") || 
            this.actions.isSelected("Голосовой чат")));
        this.refreshMicrophones = this.register(new ButtonSetting("Обновить список", "Обновить", this::refreshMicrophones).visibleWhen(() -> this.actions.isSelected("IRC Chat") || 
            this.actions.isSelected("Голосовой чат")));
        this.lastIrcRevision = -1L;
    }

    public void refreshMicrophones() {
        try {
            this.ircMicrophone.updateModes(MicrophoneDevice.labels());
        } catch (LinkageError | RuntimeException failure) {
        }
    }

    @Subscribe(priority = 1000)
    public void onDanceMouse(MouseButtonInputEvent event) {
        if (this.handleDanceBind(BindSetting.mouse(event.getButton()), event.getAction())) {
            event.cancel();
        }
    }

    public static boolean isVoiceEnabled() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled != null && enabled.actions.isSelected("Голосовой чат");
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            ProximityVoice.tick(this);
            DanceController.tick();
            VoicePhrasePlayback.tick();
            DanceAudio.tick();
            if (this.actions.isSelected("Игроки Daamky") || this.actions.isSelected("Танцы") || this.actions.isSelected("Фразы")) {
                this.presenceEnabled = true;
                if (++this.heartbeatTicks >= (!this.actions.isSelected("Танцы") && !this.actions.isSelected("Фразы") ? 100 : 10)) {
                    this.heartbeatTicks = 0;
                    LocalPlayer player = event.getPlayer();
                    DancePresenceClient.INSTANCE.heartbeat(player.getUUID(), player.getGameProfile().name());
                }
            } else if (this.presenceEnabled) {
                this.presenceEnabled = false;
                DancePresenceClient.INSTANCE.leave();
            }
            if (this.actions.isSelected("IRC Chat") && this.ircType.is("Текстовый")) {
                IrcClient.INSTANCE.connect();
                long lastIrcRevision = IrcClient.INSTANCE.revision();
                if (this.lastIrcRevision == -1L) {
                    this.lastIrcRevision = lastIrcRevision;
                    return;
                }
                if (lastIrcRevision != this.lastIrcRevision) {
                    var messages = IrcClient.INSTANCE.messages();
                    long var5 = lastIrcRevision - this.lastIrcRevision;
                    int var7 = Math.max(0, messages.size() - (int) Math.min(var5, (long) messages.size()));
                    for (int index = var7; index < messages.size(); index++) {
                        Message message = (Message) messages.get(index);
                        if (!message.direct() && !IrcClient.INSTANCE.isBlocked(message.username())) {
                            this.displayIrcMessage(message);
                        }
                    }
                    this.lastIrcRevision = lastIrcRevision;
                }
            }
        }
    }

    public static float phraseVolume() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled == null ? 0.0F : enabled.phraseVolume.getValue().floatValue() / 100.0F;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        ProximityVoice.clear();
        DanceController.reset();
        VoicePhrasePlayback.clear();
        DanceAudio.clear();
        this.presenceEnabled = false;
        DancePresenceClient.INSTANCE.leave();
        this.heartbeatTicks = 100;
    }

    public static boolean isPhrasesEnabled() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled != null && enabled.actions.isSelected("Фразы");
    }

    @Subscribe(priority = 1100)
    public void onVoiceMouse(MouseButtonInputEvent event) {
        if (ProximityVoice.handleInput(this, BindSetting.mouse(event.getButton()), event.getAction())) {
            event.cancel();
        }
    }

    public static boolean isIrcEnabled() {
        GlobalsModule enabled = ModuleManager.INSTANCE.getEnabled(GlobalsModule.class);
        return enabled != null && enabled.actions.isSelected("IRC Chat");
    }
}
